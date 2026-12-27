"""Package the verified mod and checksum for a public GitHub pre-release."""
from pathlib import Path
import hashlib
import shutil
from verify_assets import verify

verify()
root = Path(__file__).resolve().parents[1]
output = root / 'dist'
output.mkdir(exist_ok=True)
version = next(line.split('=', 1)[1] for line in (root / 'gradle.properties').read_text().splitlines() if line.startswith('version='))
jar = root / f'build/libs/dejvax-road-builder-{version}.jar'
destination = output / jar.name
shutil.copy2(jar, destination)
digest = hashlib.sha256(destination.read_bytes()).hexdigest()
(output / 'SHA256SUMS.txt').write_text(f'{digest}  {destination.name}\n', encoding='ascii')
print(f'{destination.name}: {digest}')
