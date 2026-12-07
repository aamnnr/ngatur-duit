#!/usr/bin/env sh
# Render svg/<lang>/*.svg -> png/<lang>/*.png dengan resvg. Butuh folder fonts/ berisi bobot statis Plus Jakarta Sans
# (resvg belum mendukung variable font; buat dengan fontTools instancer dari res/font/plus_jakarta_sans.ttf).
cd "$(dirname "$0")"
FONTS=${FONTS:-fonts}
for f in svg/*/*.svg; do
  lang=$(basename "$(dirname "$f")")
  n="$lang/$(basename "$f" .svg)"
  mkdir -p "png/$lang"
  npx -y @resvg/resvg-js-cli@2.6.2-beta.1 --no-system-font \
    --font-file "$FONTS/PJS-400.ttf" --font-file "$FONTS/PJS-500.ttf" --font-file "$FONTS/PJS-600.ttf" \
    --font-file "$FONTS/PJS-700.ttf" --font-file "$FONTS/PJS-800.ttf" \
    --font-default-family "Plus Jakarta Sans" "$f" "png/$n.png" >/dev/null && echo "png/$n.png"
done
