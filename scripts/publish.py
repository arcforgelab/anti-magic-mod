#!/usr/bin/env python3
"""Publish verified files only. Offline by default. Never replace a public version."""
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.error import HTTPError
import argparse
import hashlib
import json
import os
import re
import subprocess
import uuid

ROOT = Path(__file__).resolve().parents[1]
DIST = ROOT/'build/release'
REPO = 'arcforgelab/anti-magic-mod'
GH = f'https://api.github.com/repos/{REPO}'
MR = 'https://api.modrinth.com/v2'
VERSION = re.search(r'^mod_version=(.+)$', (ROOT/'gradle.properties').read_text(), re.M)[1]
ADDON = re.search(r'^addon_version=(.+)$', (ROOT/'gradle.properties').read_text(), re.M)[1]
TAG = 'v'+VERSION
NOTES = ROOT/f'docs/releases/{VERSION}.md'
CORE = 'TJNGC5Rp'
# Project and required target. Origins has two mutually exclusive implementations.
PROJECTS = {
    'antimagick': (CORE, None),
    'antimagick_ars_nouveau': ('zniFP3AP','TKB6INcv'),
    'antimagick_neoorigins': ('Ef2BIfFi','RUtQ9kfe'),
    'antimagick_twilightforest': ('M9XFaRcA','file:twilightforest'),
    'antimagick_deeperdarker': ('Nb2BEHYW','fnAffV0n'),
    'antimagick_bomd': ('bcN8PUVW','hFUzfDsn'),
    'antimagick_aether': ('A8xsKqL8','YhmgMVyu'),
    'antimagick_companions': ('ROHVD3GG','ArBFNu9T'),
    'antimagick_bonfires': ('i6dG7qUY','amg8VIPH'),
    'antimagick_avm_staff': ('qh98GaDZ','wV3GnJUf'),
    'antimagick_irons_spells': (os.getenv('MR_IRON'), 's4OWxYQQ'),
    'antimagick_cc_tweaked': (os.getenv('MR_CC'), 'gu7yAYhd'),
    'antimagick_origins': (os.getenv('MR_ORIGINS'), 'file:origins'),
    'antimagick_etherology': (os.getenv('MR_ETHEROLOGY'), 'file:etherology')
}
NEW_ADDONS = {
    'antimagick_irons_spells': ('anti-magick-irons-spells', "Iron's Spells 'n Spellbooks"),
    'antimagick_cc_tweaked': ('anti-magick-cc-tweaked', 'CC: Tweaked'),
    'antimagick_origins': ('anti-magick-origins', 'Origins'),
    'antimagick_etherology': ('anti-magick-etherology', 'Etherology'),
}

def version_of(mod):
    return VERSION if mod == 'antimagick' else ADDON

def files():
    return {mod: DIST/f"{mod}-{version_of(mod)}{'-public' if mod == 'antimagick' else ''}.jar" for mod in PROJECTS}

def request(url, method='GET', data=None, content_type='application/json', missing=False):
    if url.startswith(GH+'/') or url.startswith(f'https://uploads.github.com/repos/{REPO}/'):
        token = 'Bearer '+os.environ['GH_TOKEN']
    elif url.startswith(MR+'/'):
        read_token = os.getenv('MODRINTH_READ_TOKEN') if method == 'GET' else None
        token = read_token or os.environ['MODRINTH_TOKEN']
    else:
        raise ValueError('Unknown API')
    if isinstance(data, dict):
        data = json.dumps(data).encode()
    headers = {'Authorization': token, 'Content-Type': content_type, 'User-Agent': REPO}
    try:
        with urlopen(Request(url, data=data, method=method, headers=headers), timeout=90) as response:
            return json.load(response)
    except HTTPError as error:
        if missing and error.code == 404:
            return None
        raise

def github(sha, notes):
    if request(GH+'/commits/main')['sha'] != sha:
        raise ValueError('Only the current main commit can ship')
    ref = GH+'/git/ref/tags/'+TAG
    tag = request(ref, missing=True)
    if tag and tag['object']['sha'] != sha:
        raise ValueError('Refusing to move a tag')
    releases = request(GH+'/releases?per_page=100')
    release = next((r for r in releases if r['tag_name'] == TAG), None)
    if release and release['target_commitish'] != sha:
        raise ValueError('Release belongs to another commit')
    if not release:
        if tag:
            raise ValueError('A tag already exists without a matching draft')
        release = request(GH+'/releases','POST',dict(tag_name=TAG,target_commitish=sha,draft=True,
            name=f'Anti Magick {VERSION} · Minecraft 1.21.1',body=notes))
    endpoint = GH+'/releases/'+str(release['id'])
    expected = {p.name:'sha256:'+hashlib.sha256(p.read_bytes()).hexdigest() for p in DIST.iterdir()}
    def assets(record):
        return {a['name']:a.get('digest') for a in record['assets']}
    uploaded = assets(release)
    if release['draft']:
        if release['body'].strip() != notes.strip():
            raise ValueError('Draft notes changed')
        for name in expected.keys() - uploaded.keys():
            request(f"https://uploads.github.com/repos/{REPO}/releases/{release['id']}/assets?name={name}",
                    'POST', (DIST/name).read_bytes(), 'application/octet-stream')
        if assets(request(endpoint)) != expected or request(GH+'/commits/main')['sha'] != sha:
            raise ValueError('Release digest mismatch or newer main commit')
        request(endpoint, 'PATCH', {'draft':False})
    published = request(endpoint)
    if published['draft'] or assets(published) != expected or request(ref)['object']['sha'] != sha:
        raise ValueError('Release verification failed')
    print(published['html_url'])
    if os.getenv('GITHUB_OUTPUT'):
        with open(os.environ['GITHUB_OUTPUT'],'a') as output:
            print('created='+str(release['draft']).lower(), file=output)

def check_published_release(sha):
    if request(GH+'/commits/main')['sha'] != sha:
        raise ValueError('Only the current main commit can publish')
    tag_sha = request(GH+'/git/ref/tags/'+TAG)['object']['sha']
    release = request(GH+'/releases/tags/'+TAG)
    if (release['draft'] or release['prerelease'] or release['tag_name'] != TAG or
            release['target_commitish'] != tag_sha or release['body'].strip() != NOTES.read_text().strip()):
        raise ValueError('Release or tag mismatch')
    assets = {a['name']:a['digest'] for a in release['assets'] if a['state'] == 'uploaded'}
    actual = {f.name:'sha256:'+hashlib.sha256(f.read_bytes()).hexdigest() for f in DIST.iterdir()}
    if len(release['assets']) != len(actual) or assets != actual:
        raise ValueError('Downloaded files do not match the published release')
    print('Verified', TAG, 'at', tag_sha, 'against', len(actual), 'GitHub release assets')

def check_addon_projects():
    ids = [project for project,_ in PROJECTS.values() if project]
    if len(ids) != len(set(ids)):
        raise ValueError('Duplicate Modrinth project ID')
    for mod,(slug,_) in NEW_ADDONS.items():
        project = PROJECTS[mod][0]
        if not project:
            raise ValueError('Missing Modrinth project for '+mod)
        record = request(MR+'/project/'+project)
        # Modrinth infers the type from the first uploaded file.
        if record['id'] != project or record['slug'] != slug:
            raise ValueError('Unexpected Modrinth project for '+mod)

def metadata(mod, notes):
    project, target = PROJECTS[mod]
    dependencies = []
    if target:
        dependencies.append(dict(project_id=CORE,dependency_type='required'))
        if mod == 'antimagick_origins':
            # Either implementation satisfies the same mod ID. Never install both.
            dependencies.extend(dict(project_id=id_,dependency_type='optional') for id_ in ('QaMa6tXQ','LL8MjxJr'))
            notes = 'Choose **one** of [Origins (NeoForge)](https://modrinth.com/mod/origins-neoforge) or [Origins Legacy: NeoForged](https://modrinth.com/mod/origins-legacy-neoforged). One is required.\n\n'+notes
        elif mod == 'antimagick_etherology':
            notes = 'Requires **Etherology for NeoForge** (mod ID `etherology`, version 1.0.0 or later). The Fabric project with the same name is a different mod.\n\n'+notes
        else:
            key = 'file_name' if target.startswith('file:') else 'project_id'
            dependencies.append({key:target.removeprefix('file:'),'dependency_type':'required'})
    name = f'Anti Magick {version_of(mod)} · {mod}'
    if mod in NEW_ADDONS:
        name = f'Anti Magick: {NEW_ADDONS[mod][1]} {version_of(mod)}'
    return dict(project_id=project,name=name,version_number=version_of(mod),
                game_versions=['1.21.1'],loaders=['neoforge'],version_type='release',featured=True,
                file_parts=['file'],primary_file='file',changelog=notes,dependencies=dependencies)

def modrinth(mod, jar, notes):
    meta = metadata(mod, notes)
    project = meta['project_id']
    if not project:
        print('No Modrinth project configured for',mod)
        return
    sha = hashlib.sha512(jar.read_bytes()).hexdigest()
    versions = request(f'{MR}/project/{project}/version')
    existing = [v for v in versions if v['version_number'] == version_of(mod)]
    if not existing:
        boundary = uuid.uuid4().hex
        body = (f'--{boundary}\r\nContent-Disposition: form-data; name="data"\r\n'
                f'Content-Type: application/json\r\n\r\n{json.dumps(meta)}\r\n'
                f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{jar.name}"\r\n'
                'Content-Type: application/java-archive\r\n\r\n').encode()+jar.read_bytes()+f'\r\n--{boundary}--\r\n'.encode()
        version = request(MR+'/version','POST',body,'multipart/form-data; boundary='+boundary)
        existing = [request(MR+'/version/'+version['id'])]
    record, = existing
    if (record['project_id'] != project or record['version_number'] != version_of(mod) or
            [file['hashes']['sha512'] for file in record['files']] != [sha]):
        raise ValueError(f'Conflicting Modrinth version for {mod}')
    if mod in NEW_ADDONS:
        expected = {(dep['project_id'],dep['dependency_type']) for dep in meta['dependencies']}
        actual = {(dep.get('project_id'),dep['dependency_type']) for dep in record['dependencies']}
        if (record['game_versions'] != meta['game_versions'] or record['loaders'] != meta['loaders'] or
                record['version_type'] != meta['version_type'] or record['files'][0]['filename'] != jar.name or
                not record['files'][0]['primary'] or expected != actual):
            raise ValueError(f'Unexpected Modrinth metadata for {mod}')
    print('Verified',mod,record['id'])

def main():
    parser = argparse.ArgumentParser()
    mode = parser.add_mutually_exclusive_group()
    for name in ('plan','github','modrinth','modrinth-addons'):
        mode.add_argument('--'+name,action='store_true')
    args = parser.parse_args()
    subprocess.run(['python3',str(ROOT/'scripts/package.py'),'--check'],check=True)
    notes = NOTES.read_text().strip()
    if VERSION not in notes or set(files().values()) != set(DIST.glob('*.jar')):
        raise ValueError('Review release inventory and version notes')
    for project,_ in PROJECTS.values():
        if project and not re.fullmatch('[a-zA-Z0-9]{8}',project):
            raise ValueError('Expected a Modrinth project ID')
    if args.github or args.modrinth or args.modrinth_addons:
        if os.environ.get('GITHUB_REPOSITORY') != REPO or os.environ.get('GITHUB_REF') != 'refs/heads/main':
            raise ValueError('Publish only from the upstream main workflow')
        if args.github:
            github(os.environ['GITHUB_SHA'],notes)
        elif args.modrinth_addons:
            check_published_release(os.environ['GITHUB_SHA'])
            check_addon_projects()
            for mod in NEW_ADDONS:
                modrinth(mod,files()[mod],notes)
        else:
            for mod,jar in files().items():
                modrinth(mod,jar,notes)
    else:
        print(TAG, 'GitHub:',len(files()),'JARs. Modrinth:',sum(bool(p) for p,_ in PROJECTS.values()),'projects')

if __name__ == '__main__':
    main()
