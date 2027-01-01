P=io.github.flixcarp.top50
foto(){ adb exec-out screencap -p > /tmp/$1.png; }
ver(){ adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb shell cat /sdcard/u.xml | sed 's/<node/\n<node/g' > /tmp/u.xml; }
tocar(){ for k in 1 2 3 4 5; do ver; b=$(grep -E "(text|content-desc)=\"[^\"]*($1)" /tmp/u.xml | head -1 | grep -oE 'bounds="[^"]+"' | grep -oE '[0-9]+' | tr '\n' ' '); [ -n "$b" ] && break; sleep 3; done; [ -z "$b" ] && { echo "NO ENCUENTRO: $1"; return 1; }; set -- $b "$1"; echo "toco $5"; adb shell input tap $(( ($1+$3)/2 )) $(( ($2+$4)/2 )); sleep 3; }
vistas(){ adb shell cat /data/data/$P/shared_prefs/top50.xml | tr -d '\n' | grep -oE '<set name="vistas">.*' | grep -oE '[^>]*</string>|</set>' | sed '/set/q' | tr '\n' ' '; echo; }
sleep 20; adb root; sleep 4; adb wait-for-device; adb shell settings put global window_animation_scale 0
adb install pruebas/con-prueba.apk; adb shell am start -W -n $P/.Principal; sleep 20
tocar "Lista"; sleep 2; foto 01-lista; tocar "Resurrection: vista"; tocar "Hope: vista"; echo "vistas:"; vistas; foto 02-marcadas; tocar "Resurrection: vista"; echo "desmarco:"; vistas
tocar "Vistas 1"; foto 03-filtro; adb shell input keyevent BACK; sleep 3; foto 04-atras; adb shell dumpsys activity activities | grep -m1 ResumedActivity
adb shell am start -n $P/.Prueba; sleep 6; foto 05-vista-previa; adb shell input keyevent BACK
adb shell am force-stop $P; adb shell am start -W -n $P/.Principal; sleep 10; echo "tras reiniciar:"; vistas; tocar "Lista"; foto 06-reinicio
adb logcat -d | grep -E "FATAL|Top50" | tail
