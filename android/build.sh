#!/usr/bin/env bash
# Crea MisCuentas.apk sin Android Studio ni Gradle.  Uso: bash android/build.sh
set -euo pipefail
cd "$(dirname "$0")"
TOOLS="${ANDROID_TOOLS:-$HOME/android-tools}"
export JAVA_HOME=$(echo "$TOOLS"/jdk/*)
export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLS/sdk/build-tools/35.0.0"
JAR="$TOOLS/sdk/platforms/android-35/android.jar"

rm -rf build && mkdir -p build/res/drawable build/classes build/dex
cp ../assets/icon-192.png build/res/drawable/icon.png
"$BT/aapt2.exe" compile --dir build/res -o build/res.zip
"$BT/aapt2.exe" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 35 --java build/gen build/res.zip
javac -Xlint:-options -encoding UTF-8 --release 11 -classpath "$JAR" -d build/classes src/cl/cuentas/app/*.java build/gen/cl/cuentas/app/R.java
java -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$JAR" --output build/dex $(find build/classes -name '*.class')
jar uf build/base.apk -C build/dex classes.dex
"$BT/zipalign.exe" -f 4 build/base.apk build/aligned.apk

# La firma permite instalar versiones nuevas encima sin perder datos: no la borres.
if [ ! -f firma.jks ]; then
  head -c 24 /dev/urandom | base64 | tr -d '/+=' > firma.pass
  keytool -genkeypair -keystore firma.jks -storepass:file firma.pass -alias cuentas \
    -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Mis Cuentas"
fi
java -jar "$BT/lib/apksigner.jar" sign --ks firma.jks --ks-pass file:firma.pass --out ../MisCuentas.apk build/aligned.apk
java -jar "$BT/lib/apksigner.jar" verify ../MisCuentas.apk
echo "Listo: MisCuentas.apk"
