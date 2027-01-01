package io.github.flixcarp.top50;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** El lunes a las 14:00 y el arranque del móvil. */
public class Avisos extends BroadcastReceiver {
    static final String LUNES = "io.github.flixcarp.top50.LUNES";

    static void programar(Context c) {
        PendingIntent p = PendingIntent.getBroadcast(c, 1, new Intent(LUNES, null, c, Avisos.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Datos.proximoLunes(System.currentTimeMillis()), p);
    }

    @Override public void onReceive(Context c, Intent i) {
        programar(c);
        if (LUNES.equals(i.getAction())) Novedades.pedir(c);
        Widget.pintar(c);
    }
}
