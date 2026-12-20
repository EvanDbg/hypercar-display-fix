#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}; TOOLS="$SDK/build-tools/36.0.0"; ANDROID="$SDK/platforms/android-36/android.jar"
mkdir -p lib build/test
if [ ! -f lib/api.aar ]; then curl -fsSL --max-time 30 https://repo.maven.apache.org/maven2/io/github/libxposed/api/102.0.0/api-102.0.0.aar -o lib/api.aar; fi
printf '%s  lib/api.aar\n' 423484a6e1807e7a423c4b88fcd8176d104318259d91791877fed88fe91479d0 | shasum -a 256 -c -
unzip -oq lib/api.aar classes.jar -d lib
javac --release 17 -d build/test src/Gate.java test/*.java
java -cp build/test cc.evan.hclab.LabTest
java -cp build/test cc.evan.hclab.ReceiverTest
java -cp build/test cc.evan.hclab.InteractivityTest
TMP=$(mktemp -d "$PWD/build/work.XXXXXXXX"); trap 'rm -rf -- "$TMP"' EXIT
mkdir "$TMP/bin"
javac --release 17 -classpath "$ANDROID:lib/classes.jar" -d "$TMP/bin" src/*.java
"$TOOLS/d8" --min-api 36 --lib "$ANDROID" --classpath lib/classes.jar --output "$TMP" "$TMP"/bin/cc/evan/hclab/*.class
"$TOOLS/aapt2" link -o "$TMP/base.apk" -I "$ANDROID" --manifest AndroidManifest.xml
(cd "$TMP" && zip -X -q base.apk classes.dex)
(cd meta && zip -X -q "$TMP/base.apk" META-INF/xposed/*)
"$TOOLS/zipalign" -f 4 "$TMP/base.apk" build/group-lab-unsigned.apk
"$TOOLS/zipalign" -c 4 build/group-lab-unsigned.apk
python3 verify.py
"$TOOLS/aapt2" dump badging build/group-lab-unsigned.apk
