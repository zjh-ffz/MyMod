#!/usr/bin/env bash
# OpenPGP Tool Android — 无 Gradle 构建脚本
# 需要：Android SDK（platforms;android-34、build-tools;34.0.0）、JDK 17+
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
CP="$AJ:lib/bcprov-jdk15on-1.70.jar:lib/bcpg-jdk15on-1.70.jar:lib/gson-2.10.1.jar"

rm -rf out && mkdir -p out/gen out/classes out/dex
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -I "$AJ" --manifest AndroidManifest.xml -o out/base.apk out/res.zip --java out/gen
javac -source 8 -target 8 -cp "$CP" -d out/classes $(find src out/gen -name "*.java")
"$BT/d8" --release --min-api 26 --lib "$AJ" --output out/dex \
  $(find out/classes -name "*.class") \
  lib/bcprov-jdk15on-1.70.jar lib/bcpg-jdk15on-1.70.jar lib/gson-2.10.1.jar
cp out/base.apk out/unsigned.apk
(cd out/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk
echo "Built: out/aligned.apk (unsigned)"
echo "Sign with: $BT/apksigner sign --ks <keystore.jks> --ks-key-alias <alias> --out app-signed.apk out/aligned.apk"
