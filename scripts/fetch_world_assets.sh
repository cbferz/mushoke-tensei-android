#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT="$ROOT/app/src/main/assets/world"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

rm -rf "$OUT"
mkdir -p "$OUT/nature/ultimate-stylized" "$OUT/nature/mega-kit" "$OUT/kenney"

echo "[assets] Fetching pinned CC0 nature libraries..."

git clone --quiet --depth 1 --filter=blob:none --sparse \
  https://github.com/tilakpatell/tilakverse-assets.git "$TMP/quaternius"
git -C "$TMP/quaternius" checkout --quiet 85064399bbdacc0e8cc50807179490314bc4ff1c
git -C "$TMP/quaternius" sparse-checkout set \
  quaternius/stylized-nature-pack/glTF \
  quaternius/stylized-nature-pack/Textures \
  quaternius/stylized-nature-megakit/glTF \
  quaternius/stylized-nature-megakit/Textures

cp -a "$TMP/quaternius/quaternius/stylized-nature-pack/glTF" \
  "$OUT/nature/ultimate-stylized/"
cp -a "$TMP/quaternius/quaternius/stylized-nature-pack/glTF" \
  "$OUT/nature/ultimate-stylized/glTF_Mobile"
cp -a "$TMP/quaternius/quaternius/stylized-nature-pack/Textures" \
  "$OUT/nature/ultimate-stylized/Textures_HD"
cp -a "$TMP/quaternius/quaternius/stylized-nature-megakit/glTF" \
  "$OUT/nature/mega-kit/"
cp -a "$TMP/quaternius/quaternius/stylized-nature-megakit/glTF" \
  "$OUT/nature/mega-kit/glTF_Mobile"

git clone --quiet --depth 1 --filter=blob:none --sparse \
  https://github.com/shorepine/kenney.git "$TMP/kenney"
git -C "$TMP/kenney" checkout --quiet 3694c6879e487c108f55677be7dd2ca75b07cc3b
git -C "$TMP/kenney" sparse-checkout set 3d/nature
mkdir -p "$OUT/kenney/nature"
find "$TMP/kenney/3d/nature" -maxdepth 1 -type f -name '*.glb' -exec cp -t "$OUT/kenney/nature" {} +

cp "$TMP/kenney/LICENSE.txt" "$OUT/kenney/LICENSE.txt"

cat > "$OUT/ASSET_CREDITS.txt" <<'EOF'
AETHER VALLEY — WORLD ASSET CREDITS

All included third-party assets below are CC0 1.0 and may be used and redistributed
in the game. The original source pages are listed for provenance.

1) Ultimate Stylized Nature Pack — Quaternius
   63 nature models; glTF models and standard texture maps.
   License: CC0 1.0
   https://quaternius.com/packs/ultimatestylizednature.html

2) Stylized Nature MegaKit — Quaternius
   116 nature models; glTF models and standard texture maps.
   License: CC0 1.0
   https://quaternius.com/packs/stylizednaturemegakit.html

3) Nature Kit — Kenney
   Nature props in GLB format.
   License: Creative Commons CC0
   https://kenney.nl/assets/nature-kit

The original Quaternius glTF files and high-resolution maps are retained as the
high-detail source library. Separate glTF_Mobile copies have their textures resized
to a maximum 2048 px and are the versions loaded by the game to limit GPU memory.

The game uses only a curated selection of the models at runtime. The remaining
models are bundled as the offline world asset library for future areas and updates.
EOF

python3 -m venv "$TMP/venv"
"$TMP/venv/bin/pip" install --quiet --disable-pip-version-check "Pillow==11.1.0"

"$TMP/venv/bin/python" - "$OUT" <<'PY'
import os, sys
from pathlib import Path
from PIL import Image

root = Path(sys.argv[1])

# Keep the default runtime texture set phone-friendly. Original high-resolution
# maps remain in Textures_HD for a later optional quality setting.
for pack in (root / "nature" / "ultimate-stylized" / "glTF_Mobile",
             root / "nature" / "mega-kit" / "glTF_Mobile"):
    for image_path in pack.iterdir():
        if image_path.suffix.lower() not in {".png", ".jpg", ".jpeg"}:
            continue
        try:
            with Image.open(image_path) as image:
                if max(image.size) > 2048:
                    image.thumbnail((2048, 2048), Image.Resampling.LANCZOS)
                    image.save(image_path, optimize=True)
        except Exception as exc:
            raise SystemExit(f"Could not prepare mobile texture {image_path}: {exc}")

files = [p for p in root.rglob("*") if p.is_file()]
total = sum(p.stat().st_size for p in files)
models = sum(1 for p in files if p.suffix.lower() in {".gltf", ".glb"})
print(f"[assets] {len(files)} files, {models} model files, {total:,} bytes ({total/1048576:.1f} MiB)")
if total < 350_000_000:
    raise SystemExit(f"World asset library is below the 350 MiB target: {total} bytes")
PY
