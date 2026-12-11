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


if __name__ == '__main__':
    unittest.main()
