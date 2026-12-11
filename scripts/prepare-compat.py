#!/usr/bin/env python3
"""Stage only the public JARs under test and hash-pinned runtime dependencies."""
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from urllib.request import Request, urlopen
import argparse, hashlib, json, shutil, zipfile, tomllib

root = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser()
parser.add_argument('fixture', choices=['origins', 'legacy', 'extra', 'neo'])
parser.add_argument('--local-mods', type=Path, help='Include local Etherology and Twilight Forest in extra')
args = parser.parse_args()
mods = root/'testmod/build/compat'/args.fixture/'mods'
cache = root/'testmod/build/downloads'
cache.mkdir(parents=True, exist_ok=True)
mods.mkdir(parents=True, exist_ok=True)
for path in mods.glob('*.jar'):
    path.unlink()
expected = {'antimagick', 'antimagick_irons_spells', 'antimagick_cc_tweaked', 'antimagick_neoorigins' if args.fixture == 'neo' else 'antimagick_origins'}
if args.fixture == 'extra':
    expected.update({'antimagick_ars_nouveau','antimagick_aether','antimagick_bonfires','antimagick_deeperdarker',
                     'antimagick_bomd','antimagick_companions','antimagick_avm_staff'})
    if args.local_mods:
        for name in ['etherology', 'twilightforest']:
            path, = args.local_mods.glob(name+'-*.jar')
            shutil.copyfile(path,mods/path.name)
            expected.add('antimagick_'+name)
for jar in (root/'build/release').glob('*.jar'):
    with zipfile.ZipFile(jar) as archive:
        name = tomllib.loads(archive.read('META-INF/neoforge.mods.toml').decode())['mods'][0]['modId']
    if name in expected:
        expected.remove(name)
        shutil.copyfile(jar, mods/jar.name)
if expected:
    raise SystemExit('Run packageRelease first. Missing '+str(expected))

def fetch(row):
    if row['group'] not in {'base',args.fixture,'origins' if args.fixture=='extra' else None}:
        return
    name = row['filename']
    if not row['url'].startswith(('https://cdn.modrinth.com/data/', 'https://edge.forgecdn.net/files/')) or Path(name).name != name:
        raise ValueError(name)
    path = cache/name
    if not path.exists() or hashlib.sha512(path.read_bytes()).hexdigest() != row['sha512']:
        with urlopen(Request(row['url'],headers={'User-Agent':'arcforgelab/anti-magic-mod (compatibility tests)'}),timeout=90) as response:
            data = response.read()
        if hashlib.sha512(data).hexdigest() != row['sha512']:
            raise ValueError('Checksum mismatch for '+name)
        path.write_bytes(data)
    shutil.copyfile(path,mods/name)

with ThreadPoolExecutor(4) as pool:
    list(pool.map(fetch,json.loads((root/'testmod/mods.lock.json').read_text())))
print('Staged',len(list(mods.glob('*.jar'))),'JARs for',args.fixture)
