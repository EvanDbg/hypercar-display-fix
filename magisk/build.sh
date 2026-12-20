#!/bin/bash
set -eu
cd "$(dirname "$0")"
SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}
LIB="$SDK/platforms/android-36/android.jar"
D8="$SDK/build-tools/36.0.0/d8"
mkdir -p build
javac --release 8 -d build src/Policy.java src/Lease.java src/Rejoin.java src/MapRule.java src/Roster.java src/Orphan.java test/OrphanTest.java test/LiveCaseTest.java test/MapRuleTest.java test/TurnoverTest.java test/RejoinTest.java test/PolicyTest.java test/LeaseTest.java test/LeaseCycleTest.java
java -cp build PolicyTest
java -cp build LeaseTest
java -cp build LeaseCycleTest
java -cp build RejoinTest
java -cp build MapRuleTest
java -cp build TurnoverTest
java -cp build LiveCaseTest
java -cp build OrphanTest
out=$(mktemp -d "$PWD/build/classes.XXXXXX")
trap 'rm -rf -- "$out"' EXIT
javac --release 8 -cp "$LIB" -d "$out" src/*.java
target=module/guard.jar
"$D8" --min-api 34 --lib "$LIB" --output "$target" "$out"/*.class
shasum -a 256 "$target"
if [ "$target" = module/guard.jar ]; then
  for file in module/*.sh; do sh -n "$file"; done
  (cd module; zip -q -X -FS ../build/HyperCar-Display-Fix-v2.0.0-beta6.zip module.prop skip_mount guard.jar *.sh)
  unzip -t build/HyperCar-Display-Fix-v2.0.0-beta6.zip
fi
