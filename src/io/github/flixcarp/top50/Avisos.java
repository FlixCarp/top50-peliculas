package io.github.flixcarp.top50;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

/** El lunes a las 14:00, el arranque del móvil y el botón de vista del widget. */
public class Avisos extends BroadcastReceiver {
    static final String LUNES = "io.github.flixcarp.top50.LUNES", VISTA = "io.github.flixcarp.top50.VISTA";

    static void programar(Context c) {
        PendingIntent p = PendingIntent.getBroadcast(c, 1, new Intent(LUNES, null, c, Avisos.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Datos.proximoLunes(System.currentTimeMillis()), p);
    }

    static PendingIntent alternar(Context c, int r, boolean si) {
        Intent i = new Intent(VISTA, Uri.parse("top50://vista/" + r + "/" + (si ? 1 : 0)), c, Avisos.class);
        return PendingIntent.getBroadcast(c, 2, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onReceive(Context c, Intent i) {
        if (VISTA.equals(i.getAction()) && i.getData() != null) {
            java.util.List<String> s = i.getData().getPathSegments();
            Datos.marcar(c, Integer.parseInt(s.get(0)), "1".equals(s.get(1)));
        } else {
            programar(c);
            if (LUNES.equals(i.getAction())) Novedades.pedir(c);
        }
        Widget.pintar(c);
    }
}
