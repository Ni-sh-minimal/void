#!/bin/bash
# Builds Void.apk with aapt, javac, dx, zipalign and apksigner.
set -e; cd "$(dirname "$0")"; J=/usr/lib/android-sdk/platforms/android-23/android.jar; rm -rf out/b; mkdir -p out/b/gen out/b/cls
aapt package -f -m -J out/b/gen -M AndroidManifest.xml -S res -A assets -I $J -F out/b/u.apk
javac -nowarn -source 8 -target 8 -bootclasspath $J -d out/b/cls out/b/gen/app/lehar/R.java src/app/lehar/*.java
dalvik-exchange --dex --min-sdk-version=26 --output=out/b/classes.dex out/b/cls
(cd out/b && aapt add u.apk classes.dex >/dev/null)
zipalign -f -p 4 out/b/u.apk out/b/a.apk
[ -f lehar.jks ] || keytool -genkeypair -keystore lehar.jks -storepass lehar-local -alias lehar -keyalg RSA -keysize 2048 -validity 12000 -dname "CN=Void" 
apksigner sign --ks lehar.jks --ks-pass pass:lehar-local --out Void.apk out/b/a.apk
apksigner verify --verbose Void.apk | head -4; ls -la Void.apk
