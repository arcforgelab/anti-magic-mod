"""Exercise release failure paths with a local artifact copy and fake HTTP responses."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
from unittest.mock import patch

import package
import publish


class DistributionTests(unittest.TestCase):
    def test_unexpected_or_changed_output(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp)/'release'
            shutil.copytree(package.DIST,path)
            with patch.object(package,'DIST',path):
                extra = path/'extra.jar'
                extra.touch()
                with self.assertRaisesRegex(ValueError,'unexpected release files'):
                    package.build(check=True)
                extra.unlink()
                (path/'SHA256SUMS').write_text('')
                with self.assertRaisesRegex(ValueError,'Checksum mismatch'):
                    package.build(check=True)

    def test_no_silent_startup_failure(self):
        for text,valid in [('BUILD SUCCESSFUL',False), ('All 10 required tests passed',False),
                           ('All 11 required tests passed\nInjectionError',False),
                           ('All 11 required tests passed :)',True)]:
            with self.subTest(result=text), tempfile.NamedTemporaryFile('w') as log:
                log.write(text)
                log.flush()
                rc = subprocess.run([str(package.ROOT/'scripts/verify.sh'),'--check-log',log.name,'11'],
                                    capture_output=True).returncode
                self.assertEqual(rc == 0,valid)

    def test_github_refuses_stale_commit_or_tag(self):
        with patch.object(publish,'request',return_value={'sha':'new'}):
            with self.assertRaisesRegex(ValueError,'current main'):
                publish.github('old','notes')
        with patch.object(publish,'request',side_effect=[{'sha':'current'}, {'object':{'sha':'other'}}]):
            with self.assertRaisesRegex(ValueError,'move a tag'):
                publish.github('current','notes')

    def test_draft_resume_and_duplicate(self):
        release = {'id':42, 'tag_name':publish.TAG, 'target_commitish':'sha', 'draft':True, 'body':'notes',
                   'html_url':'https://example.invalid/release', 'assets':[]}
        def api(url,method='GET',data=None,content_type=None,missing=False):
            if url.endswith('/commits/main'):
                return {'sha':'sha'}
            if '/git/ref/tags/' in url:
                return None if release['draft'] else {'object':{'sha':'sha'}}
            if '/releases?' in url:
                return [dict(release)]
            if method == 'POST' and 'assets?name=' in url:
                release['assets'].append({'name':url.split('=')[-1],'digest':'sha256:'+hashlib.sha256(data).hexdigest()})
            if method == 'PATCH':
                self.assertEqual(15,len(release['assets']))
                release.update(data)
            return dict(release)
        with patch.object(publish,'request',side_effect=api), patch.dict(os.environ,{'GITHUB_OUTPUT':''}):
            publish.github('sha','notes')
            self.assertFalse(release['draft'])
            publish.github('sha','notes')
            self.assertEqual(15,len(release['assets']))
            release['assets'][0]['digest']='invalid'
            with self.assertRaisesRegex(ValueError,'verification failed'):
                publish.github('sha','notes')

    def test_modrinth_dependencies_and_conflict(self):
        slug='antimagick_neoorigins'
        meta=publish.metadata(slug,'notes')
        self.assertEqual([d['project_id'] for d in meta['dependencies']], [publish.CORE,'RUtQ9kfe'])
        self.assertEqual(meta['file_parts'],['file'])
        version={'version_number':meta['version_number'],'project_id':meta['project_id'],
                 'files':[{'hashes':{'sha512':'different'}}]}
        with patch.object(publish,'request',return_value=[version]) as http:
            with self.assertRaisesRegex(ValueError,'Conflicting'):
                publish.modrinth(slug,publish.files()[slug],'notes')
            self.assertEqual(http.call_count,1)

    def test_existing_release_requires_original_tag_and_hashes(self):
        release = dict(draft=False,prerelease=False,tag_name=publish.TAG,target_commitish='tag',
                       body=publish.NOTES.read_text(),assets=[
                           dict(name=f.name,state='uploaded',digest='sha256:'+hashlib.sha256(f.read_bytes()).hexdigest())
                           for f in publish.DIST.iterdir()])
        def verify():
            with patch.object(publish,'request',side_effect=[{'sha':'later'}, {'object':{'sha':'tag'}}, release]):
                publish.check_published_release('later')
        verify()
        release['target_commitish']='later'
        with self.assertRaisesRegex(ValueError,'tag mismatch'):
            verify()
        release['target_commitish']='tag'
        release['assets'][0]['digest']='changed'
        with self.assertRaisesRegex(ValueError,'published release'):
            verify()

    def test_modrinth_draft_read_token_is_not_used_for_uploads(self):
        with patch.dict(os.environ,{'MODRINTH_READ_TOKEN':'read','MODRINTH_TOKEN':'upload'}), \
                patch.object(publish,'urlopen') as http:
            http.return_value.__enter__.return_value.read.return_value=b'{}'
            publish.request(publish.MR+'/project/aaaa0001')
            publish.request(publish.MR+'/version','POST',b'payload')
            self.assertEqual([c.args[0].get_header('Authorization') for c in http.call_args_list],
                             ['read','upload'])

    def test_draft_upload_and_retry(self):
        mod='antimagick_cc_tweaked'
        jar=publish.files()[mod]
        with patch.dict(publish.PROJECTS,{mod:('aaaa0001','gu7yAYhd')}):
            record=dict(publish.metadata(mod,'notes'),id='test',files=[dict(
                filename=jar.name,primary=True,hashes={'sha512':hashlib.sha512(jar.read_bytes()).hexdigest()})])
            with patch.object(publish,'request',side_effect=[[],{'id':'test'},record,[record]]) as http:
                publish.modrinth(mod,jar,'notes')
                publish.modrinth(mod,jar,'notes')
                self.assertEqual(http.call_count,4)
                self.assertEqual(http.call_args_list[1].args[:2],(publish.MR+'/version','POST'))
                self.assertIn(jar.read_bytes(),http.call_args_list[1].args[2])
            record['dependencies'].append(dict(project_id='wrongmod',dependency_type='required'))
            with patch.object(publish,'request',return_value=[record]) as http:
                with self.assertRaisesRegex(ValueError,'metadata'):
                    publish.modrinth(mod,jar,'notes')
                self.assertEqual(http.call_count,1)

    def test_new_modrinth_projects_and_optional_targets(self):
        configured = {mod:(f'aaaa000{i}',publish.PROJECTS[mod][1]) for i,mod in enumerate(publish.NEW_ADDONS)}
        with patch.dict(publish.PROJECTS,configured):
            projects = {p:publish.NEW_ADDONS[m][0] for m,(p,_) in configured.items()}
            def lookup(url):
                key = url.rsplit('/',1)[1]
                return dict(id=key,slug=projects[key])
            with patch.object(publish,'request',side_effect=lookup):
                publish.check_addon_projects()
                projects['aaaa0000']='wrong-project'
                with self.assertRaisesRegex(ValueError,'Unexpected Modrinth project'):
                    publish.check_addon_projects()
            for mod in configured:
                deps=publish.metadata(mod,'notes')['dependencies']
                self.assertEqual(deps[0],dict(project_id=publish.CORE,dependency_type='required'))
                if mod=='antimagick_origins':
                    self.assertEqual({d['project_id'] for d in deps[1:] if d['dependency_type']=='optional'},
                                     {'QaMa6tXQ','LL8MjxJr'})
                elif mod=='antimagick_etherology':
                    self.assertEqual(len(deps),1)
                else:
                    self.assertEqual(deps[1]['project_id'],publish.PROJECTS[mod][1])


if __name__ == '__main__':
    unittest.main()
