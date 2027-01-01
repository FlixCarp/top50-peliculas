# Instala la app en el emulador y la usa como una persona
P=io.github.flixcarp.top50
foto(){ adb exec-out screencap -p > /tmp/$1.png; }
ver(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | sed 's/<node/\n<node/g' > /tmp/u.xml; }
tocar(){ ver; b=$(grep -E "(text|content-desc)=\"[^\"]*($1)" /tmp/u.xml | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); set -- $b "$1"; [ $# -lt 5 ] && { echo "NO ENCUENTRO: $1"; grep -oE '(text|content-desc)="[^"]+"' /tmp/u.xml | head -30 | tr '\n' ' '; echo; return 1; }; echo "toco $5 en $(( ($1+$3)/2 )),$(( ($2+$4)/2 ))"; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 3; }
prefs(){ adb shell cat /data/data/$P/shared_prefs/top50.xml | grep -vE "^<\?|map>"; }
sleep 20; adb root; sleep 4; adb wait-for-device
adb shell setprop persist.sys.timezone Europe/Madrid; adb shell settings put global auto_time 0; adb shell settings put global window_animation_scale 0
adb install pruebas/top50.apk
adb logcat -c; adb shell am start -W -n $P/.Principal; sleep 15; foto 01-inicio; adb shell pidof $P && echo "ABIERTA" || echo "SE HA CERRADO"
adb logcat -d | grep -A25 "FATAL EXCEPTION" | head -60
tocar "Lista"; foto 02-lista; tocar "Resurrection: vista"; foto 03-lista-marcada; prefs
adb shell input keyevent BACK; sleep 2; foto 04-atras
tocar "Buscar"; adb shell input keyevent BACK; adb shell input swipe 500 1900 500 300 200; sleep 2; foto 05-pelicula
echo "--- widget"; adb install -r pruebas/con-prueba.apk; adb shell am start -n $P/.Prueba; sleep 5; foto 06-pedir; tocar "Add to home|Add automatically"; sleep 2
adb shell input keyevent HOME; sleep 6; foto 07-widget; ver; grep $P /tmp/u.xml | grep -oE '(text|content-desc|bounds)="[^"]+"' | tr '\n' ' '; echo
tocar "Abrir "; sleep 6; foto 08-plataforma; adb shell dumpsys activity activities | grep -m4 -E "ResumedActivity|dat="
adb shell input keyevent HOME; sleep 2; tocar "Esta semana"; sleep 4; foto 09-abre-pelicula
echo "--- descarga"; prefs | grep bajado; adb shell ls -la /data/data/$P/files
echo "--- lunes 14:00"; adb shell input keyevent HOME; adb shell dumpsys alarm | grep -A4 "$P" | grep -E "LUNES|when=|origWhen" | head -6
adb shell date 010413582027.00; sleep 8; adb shell date; prefs | grep -E "semana|peli"; adb shell date 010413592027.50; sleep 60; adb shell date; prefs; foto 10-lunes
echo "--- sin conexion"; adb shell am force-stop $P; adb shell svc wifi disable; adb shell svc data disable; sleep 3; adb shell am start -W -n $P/.Principal; sleep 10; foto 11-sin-conexion
echo "--- errores"; adb logcat -d | grep -E "AndroidRuntime|FATAL|Top50|RemoteViews|AppWidget" | tail -50
