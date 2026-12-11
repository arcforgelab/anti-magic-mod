#!/usr/bin/env python3
"""Fetch the pinned, optional energy compatibility matrix into disposable build data."""
import hashlib
import json
from pathlib import Path
import urllib.request

root = Path(__file__).resolve().parent.parent
manifest = json.loads((root / 'scripts/energy-test-mods.json').read_text())
out = root / 'core/build/energy-test-mods'
out.mkdir(parents=True, exist_ok=True)
expected = {f['filename'] for f in manifest['files']}
extra = [p.name for p in out.glob('*.jar') if p.name not in expected]
if extra:
    raise SystemExit('Move unlisted test JARs out of core/build/energy-test-mods first: ' + ', '.join(extra))
for entry in manifest['files']:
    path = out / entry['filename']
    if path.is_file() and hashlib.sha512(path.read_bytes()).hexdigest() == entry['sha512']:
        continue
    with urllib.request.urlopen(entry['url'], timeout=120) as response:
        data = response.read()
    if hashlib.sha512(data).hexdigest() != entry['sha512']:
        raise SystemExit('Checksum mismatch: ' + entry['filename'])
    path.write_bytes(data)
print(f"Verified {len(expected)} optional test JARs; integration tests require NeoForge {manifest['neo_version']}.")
