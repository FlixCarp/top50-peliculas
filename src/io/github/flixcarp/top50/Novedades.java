package io.github.flixcarp.top50;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;

/** Baja en segundo plano las plataformas revisadas. Si falla o llega algo raro, se queda lo que había. */
public class Novedades extends JobService {
    /** Las novedades son un extra: si el sistema rechaza el encargo, la app sigue. */
    static void pedir(Context c) {
        try { encargar(c); } catch (RuntimeException e) { android.util.Log.w("Top50", "Sin encargo: " + e); }
    }

    private static void encargar(Context c) {
        JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        js.schedule(new JobInfo.Builder(1, new ComponentName(c, Novedades.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(30 * 60000L, JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());
    }

    static void pedirSiToca(Context c) {
        if (System.currentTimeMillis() - Datos.prefs(c).getLong("bajado", 0) > 24 * 3600000L) pedir(c);
    }

    @Override public boolean onStartJob(final JobParameters p) {
        new Thread() {
            @Override public void run() {
                boolean bien = false;
                try { bajar(Novedades.this); bien = true; } catch (Exception e) { android.util.Log.w("Top50", "Sin novedades: " + e); }
                Widget.pintar(Novedades.this);
                jobFinished(p, !bien);
            }
        }.start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters p) { return true; }

    static void bajar(Context c) throws IOException {
        String agenda = pedirTexto("semana.json"), web = pedirTexto("index.html"), pelis = pedirTexto("disponibilidad.json");
        if (!Datos.agendaBuena(agenda) || Datos.peliculas(pelis) == null || Web.adaptar(web, "") == null) throw new IOException("contenido inesperado");
        boolean cambia = !web.equals(Datos.texto(c, "index.html"));
        guardar(c, "index.html", web);
        guardar(c, "semana.json", agenda);
        guardar(c, "disponibilidad.json", pelis);
        Datos.prefs(c).edit().putLong("bajado", System.currentTimeMillis()).putBoolean("recargar", cambia || Datos.prefs(c).getBoolean("recargar", false)).commit();
        android.util.Log.i("Top50", "Novedades al dia, cambia=" + cambia);
    }

    private static String pedirTexto(String nombre) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(Datos.WEB + nombre).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(30000);
        try {
            if (h.getResponseCode() != 200) throw new IOException("respuesta " + h.getResponseCode());
            return new String(Datos.leer(h.getInputStream()), "UTF-8");
        } finally { h.disconnect(); }
    }

    private static void guardar(Context c, String nombre, String s) throws IOException {
        File t = new File(c.getFilesDir(), nombre + ".tmp");
        FileOutputStream o = new FileOutputStream(t);
        try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
        if (!t.renameTo(new File(c.getFilesDir(), nombre))) throw new IOException("no se pudo guardar");
    }
}
