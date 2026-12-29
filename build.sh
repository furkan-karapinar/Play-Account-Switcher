#!/usr/bin/env bash
# Builds PlayAccountSwitcher.apk without Gradle. Needs bash, JDK 17+, and the Android SDK (platform 36, build-tools 36.0.0).
#   ./build.sh                       signed with the Android debug key
#   KEYSTORE=my.keystore KEY_PASS=... ./build.sh
#   EXTRA_RES=dir OUT=name.apk PACKAGE=other.name ./build.sh     resource overlay, output name, package name
set -euo pipefail
cd "$(dirname "$0")"
win() { if command -v cygpath >/dev/null; then cygpath -m "$1"; else echo "$1"; fi; }
SDK=$(win "${ANDROID_HOME:-$([ -n "${LOCALAPPDATA:-}" ] && echo "$LOCALAPPDATA/Android/Sdk" || echo "$HOME/Android/Sdk")}")
B=$SDK/build-tools/36.0.0; J=$SDK/platforms/android-36/android.jar
O=$(win "$(mktemp -d)"); trap 'rm -rf "$O"' EXIT
OUT=${OUT:-PlayAccountSwitcher.apk}; KEYSTORE=${KEYSTORE:-$HOME/.android/debug.keystore}
export KEY_PASS=${KEY_PASS:-android}
mkdir "$O/c"
"$B/aapt2" compile --dir res -o "$O/res.zip"
extra=()
if [ -n "${EXTRA_RES:-}" ]; then "$B/aapt2" compile --dir "$EXTRA_RES" -o "$O/extra.zip"; extra+=(-R "$O/extra.zip" --auto-add-overlay); fi
if [ -n "${PACKAGE:-}" ]; then extra+=(--rename-manifest-package "$PACKAGE"); fi
"$B/aapt2" link -I "$J" --manifest AndroidManifest.xml --java "$O/r" -o "$O/u.apk" ${extra[@]+"${extra[@]}"} "$O/res.zip"
javac --release 17 -encoding UTF-8 -cp "$J" -d "$O/c" ${SRC:-src}/tr/playhesap/*.java "$O/r/tr/playhesap/R.java"
java -cp "$B/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 31 --lib "$J" --output "$O" $(find "$O/c" -name '*.class')
jar uf "$O/u.apk" -C "$O" classes.dex
"$B/zipalign" -f -p 4 "$O/u.apk" "$O/a.apk"
java -jar "$B/lib/apksigner.jar" sign --ks "$(win "$KEYSTORE")" --ks-pass env:KEY_PASS --out "$OUT" "$O/a.apk"
rm -f "$OUT.idsig"
ls -l "$OUT"
