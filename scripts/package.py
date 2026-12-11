#!/usr/bin/env python3
"""Package the tested public artifacts. Never glob the Core directory for uploads."""
from pathlib import Path
import hashlib, json, re, shutil, struct, sys, tomllib, zipfile

ROOT = Path(__file__).resolve().parents[1]
PROPS = dict(line.split('=',1) for line in (ROOT/'gradle.properties').read_text().splitlines() if '=' in line)
VERSION = PROPS['mod_version']
ADDON = PROPS['addon_version']
DIST = ROOT/'build/release'
CORE = ROOT/f'core/build/libs/antimagick-{VERSION}-public.jar'
META = 'META-INF/neoforge.mods.toml'
MANIFEST = 'META-INF/MANIFEST.MF'

def image(jar, name, sizes):
    data = jar.read(name)
    if data[:8] != b'\x89PNG\r\n\x1a\n' or struct.unpack('>II',data[16:24]) not in sizes:
        raise ValueError(f'Unexpected PNG or dimensions in {name}')

def assets(jar, mod):
    image(jar, mod['logoFile'], {(256,256)})
    root = 'assets/'+mod['modId']+'/'
    languages = [name for name in jar.namelist() if name.startswith(root+'lang/') and name.endswith('.json')]
    if languages:
        en, ru = (json.loads(jar.read(root+'lang/'+locale+'.json')) for locale in ('en_us','ru_ru'))
        if en.keys() != ru.keys():
            raise ValueError(f"Missing translation keys in {root} {en.keys() ^ ru.keys()}")
    if mod['modId'] != 'antimagick':
        return
    for name in ('generator','containment_frame','flux_emitter','observation_glass','field_compressor',
                 'relay','linker','maintenance_wrench','author_key'):
        jar.getinfo(root+'models/item/'+name+'.json')
        if name not in ('linker','maintenance_wrench','author_key'):
            jar.getinfo(root+'blockstates/'+name+'.json')
    for name in jar.namelist():
        if not name.startswith((root+'models/',root+'blockstates/')) or not name.endswith('.json'):
            continue
        model = json.loads(jar.read(name))
        for target in re.findall(r'"(?:parent|model)"\s*:\s*"antimagick:([^"]+)"',jar.read(name).decode()):
            jar.getinfo(root+'models/'+target+'.json')
        for texture in model.get('textures',{}).values():
            if texture.startswith('antimagick:'):
                image(jar,root+'textures/'+texture.split(':')[1]+'.png',{(16,16),(32,32)})

def validate(jar, version):
    if jar.testzip() is not None:
        raise ValueError(f'Corrupt JAR {jar.filename}')
    metadata = tomllib.loads(jar.read(META).decode())
    if len(metadata['mods']) != 1:
        raise ValueError('Expected exactly one module')
    for mod in metadata['mods']:
        assets(jar, mod)
        if mod['version'] != version:
            raise ValueError(f'Bad version in {jar.filename}')
    for name in jar.namelist():
        if name.endswith('.class') and (not name.startswith('dev/arcforgelab/antimagick/') or
                any(marker in name.lower() for marker in ['gametest', 'visualqa', 'materialprices', 'consolematerialcommands']) or
                any(op in jar.read(name) for op in [b'fabricate',b'auxpower'])):
            raise ValueError(f'Unexpected class {name}')
    for mix in metadata.get('mixins', []):
        config = json.loads(jar.read(mix['config']))
        for side in ('mixins', 'client', 'server'):
            for name in config.get(side, []):
                jar.getinfo((config['package'] + '.' + name).replace('.', '/') + '.class')
    return metadata

def build(check=False):
    if not all(re.fullmatch(r'\d+\.\d+\.\d+', v) for v in (VERSION, ADDON)):
        raise ValueError('Check release versions in gradle.properties')
    if DIST.resolve() != DIST:
        raise ValueError('Untrusted output directory')
    DIST.mkdir(parents=True, exist_ok=True)
    parts = [CORE]
    ids = set()
    for module in sorted((ROOT/'addons').glob('*/build.gradle')):
        addon = re.search(r"addon_id = '([a-z0-9_]+)'", module.read_text())[1]
        if addon in ids:
            raise ValueError(f'Duplicate add-on {addon}')
        ids.add(addon)
        parts.append(module.parent/f'build/libs/{addon}-{ADDON}.jar')
    if len(ids) != 13:
        raise ValueError('Check the add-on inventory')
    names = {path.name for path in parts} | {'SHA256SUMS'}
    files = list(DIST.iterdir())
    if any(p.is_symlink() or not p.is_file() for p in files):
        raise ValueError('Unexpected directory or link in release output')
    if check and names != {p.name for p in files}:
        raise ValueError('Missing or unexpected release files')
    if not check:
        for path in files:
            if path.name not in names:
                if not re.fullmatch(r'antimagick(_[a-z0-9_]+)?-\d+\.\d+\.\d+(-public)?\.jar', path.name):
                    raise ValueError(f'Unexpected file {path}')
                path.unlink()
    for source in parts:
        target = DIST/source.name
        with zipfile.ZipFile(target if check else source) as jar:
            meta = validate(jar, VERSION if source == CORE else ADDON)
            mod = meta['mods'][0]['modId']
            if source == CORE:
                if mod != 'antimagick' or 'AntiMagick-Edition: public' not in jar.read(MANIFEST).decode().splitlines():
                    raise ValueError('Only the public Core can be distributed')
            else:
                if source.name != f'{mod}-{ADDON}.jar':
                    raise ValueError('Mismatched add-on')
                core, = [d for d in meta['dependencies'][mod] if d['modId'] == 'antimagick']
                if core['type'] != 'required' or core['versionRange'] != PROPS['addon_core_version_range']:
                    raise ValueError('Invalid Core dependency')
        if not check:
            shutil.copyfile(source, target)
    sums = ''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n'
                                        for p in sorted(DIST.glob('*.jar')))
    if check:
        if (DIST/'SHA256SUMS').read_text() != sums:
            raise ValueError('Checksum mismatch')
    else:
        (DIST/'SHA256SUMS').write_text(sums)
    print('Verified' if check else 'Prepared',len(parts),'public JARs in',DIST)

if __name__ == '__main__':
    build(check=sys.argv[1:] == ["--check"])
