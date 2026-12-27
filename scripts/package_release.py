"""Package the verified mod for a private GitHub ALPHA pre-release."""
from pathlib import Path
import hashlib
import shutil
from verify_assets import verify

verify()
root = Path(__file__).resolve().parents[1]
output = root / 'dist'
output.mkdir(exist_ok=True)
jar = root / 'build/libs/dejvax-road-builder-0.1.0-alpha.jar'
destination = output / jar.name
shutil.copy2(jar, destination)
digest = hashlib.sha256(destination.read_bytes()).hexdigest()
(output / 'SHA256SUMS.txt').write_text(f'{digest}  {destination.name}\n', encoding='ascii')
print(f'{destination.name}: {digest}')
