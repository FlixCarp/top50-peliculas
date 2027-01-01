#!/bin/bash
# Compila y firma la app. Necesita: aapt zipalign apksigner dalvik-exchange android-sdk-platform-23 y un JDK.
# La clave va aparte (CLAVE=ruta, CLAVE_PASS=contraseña). Sin la misma clave, Android no deja actualizar la app instalada.
set -e; cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS
J=/usr/lib/android-sdk/platforms/android-23/android.jar; O=salida; rm -rf $O; mkdir -p $O/gen $O/clases
aapt package -f -m -J $O/gen -M AndroidManifest.xml -S res -A assets -I $J -F $O/a.apk
javac -Xlint:-options -nowarn --release 8 -cp $J -d $O/clases $(find src $O/gen -name '*.java') 2>&1 | grep -v "^Note" || true
dalvik-exchange --dex --min-sdk-version=26 --output=$O/classes.dex $O/clases
(cd $O && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 $O/a.apk $O/b.apk
apksigner sign --ks "$CLAVE" --ks-pass "pass:$CLAVE_PASS" --out $O/top50.apk $O/b.apk
apksigner verify --print-certs $O/top50.apk | head -2; ls -la $O/top50.apk
