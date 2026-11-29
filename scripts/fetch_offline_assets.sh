#!/usr/bin/env bash
# Usage: fetch_offline_assets.sh <assets_dir>
# Pulls OCR engine, English OCR data and UI fonts from npm and lays them out under <assets_dir>/vendor/{ocr,fonts}
set -euo pipefail
OUT="${1:?assets dir}"
TMP="$(mktemp -d)"
( cd "$TMP" && npm init -y >/dev/null && npm install --no-audit --no-fund --silent \
    tesseract.js@5.0.4 tesseract.js-core@5.0.0 @tesseract.js-data/eng@1.0.0 @fontsource/inter@5.1.0 @fontsource/fraunces@5.1.0 )
N="$TMP/node_modules"
mkdir -p "$OUT/vendor/ocr/lang" "$OUT/vendor/fonts"
cp "$N/tesseract.js/dist/tesseract.min.js" "$N/tesseract.js/dist/worker.min.js" "$OUT/vendor/ocr/"
cp "$N"/tesseract.js-core/tesseract-core*.wasm.js "$OUT/vendor/ocr/"
cp "$N/@tesseract.js-data/eng/4.0.0_best_int/eng.traineddata.gz" "$OUT/vendor/ocr/lang/"
for w in 400 500 600 700; do cp "$N/@fontsource/inter/files/inter-latin-$w-normal.woff2" "$OUT/vendor/fonts/"; done
for w in 500 600; do cp "$N/@fontsource/fraunces/files/fraunces-latin-$w-normal.woff2" "$OUT/vendor/fonts/"; done
rm -rf "$TMP"
du -sh "$OUT/vendor/ocr" "$OUT/vendor/fonts"
