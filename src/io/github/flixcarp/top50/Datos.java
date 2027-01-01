package io.github.flixcarp.top50;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Set;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/** La agenda, la película de la semana y las vistas. Las vistas solo viven en este móvil. */
final class Datos {
    static final String WEB = "https://flixcarp.github.io/top50-peliculas/";
    static final int HORA = 14;                       // la semana empieza el lunes a las 14:00
    private static final long DIA = 86400000L;

    private Datos() {}

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("top50", Context.MODE_PRIVATE); }

    static byte[] leer(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        } finally { in.close(); }
    }

    /** Lo descargado, si lo hay; si no, lo que vino con la app. */
    static String texto(Context c, String nombre) throws IOException {
        File f = new File(c.getFilesDir(), nombre);
        return new String(leer(f.exists() ? new FileInputStream(f) : c.getAssets().open("web/" + nombre)), "UTF-8");
    }

    static boolean agendaBuena(String s) {
        try {
            JSONObject d = new JSONObject(s);
            JSONArray o = d.getJSONArray("orden"), p = d.getJSONArray("pelis");
            if (o.length() < 50 || p.length() != 50) return false;
            for (int i = 0; i < o.length(); i++) if (o.getInt(i) < 1 || o.getInt(i) > 50) return false;
            for (int i = 0; i < 50; i++) {
                JSONArray l = p.getJSONArray(i).getJSONArray(1);
                for (int k = 0; k < l.length(); k++) if (!l.getJSONArray(k).getString(1).startsWith("https://")) return false;
            }
            inicio(d);
            return true;
        } catch (Exception e) { return false; }
    }

    static JSONObject agenda(Context c) {
        try {
            String s = texto(c, "semana.json");
            if (agendaBuena(s)) return new JSONObject(s);
        } catch (Exception e) { /* se usa la que vino con la app */ }
        try { return new JSONObject(new String(leer(c.getAssets().open("web/semana.json")), "UTF-8")); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** [título, descripción, acento, fondo] */
    static JSONArray ficha(Context c, int r) {
        try { return new JSONArray(new String(leer(c.getAssets().open("films.json")), "UTF-8")).getJSONArray(r - 1); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static long inicio(JSONObject d) {
        String[] x = d.optString("inicio").split("-");
        return dia(Integer.parseInt(x[0]), Integer.parseInt(x[1]) - 1, Integer.parseInt(x[2]));
    }

    private static long dia(int a, int m, int d) {
        Calendar u = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        u.clear(); u.set(a, m, d);
        return u.getTimeInMillis() / DIA;
    }

    static int semana(JSONObject agenda, long ahora) {
        Calendar l = Calendar.getInstance();
        l.setTimeInMillis(ahora); l.add(Calendar.HOUR_OF_DAY, -HORA);
        long n = dia(l.get(Calendar.YEAR), l.get(Calendar.MONTH), l.get(Calendar.DAY_OF_MONTH)) - inicio(agenda);
        return (int) Math.max(0, Math.floorDiv(n, 7L));
    }

    /** El próximo lunes a las 14:00, hora del móvil. */
    static long proximoLunes(long ahora) {
        Calendar l = Calendar.getInstance();
        l.setTimeInMillis(ahora);
        l.set(Calendar.HOUR_OF_DAY, HORA); l.set(Calendar.MINUTE, 0); l.set(Calendar.SECOND, 1); l.set(Calendar.MILLISECOND, 0);
        while (l.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY || l.getTimeInMillis() <= ahora) l.add(Calendar.DAY_OF_MONTH, 1);
        return l.getTimeInMillis();
    }

    static synchronized Set<String> vistas(Context c) { return new HashSet<String>(prefs(c).getStringSet("vistas", new HashSet<String>())); }

    static synchronized void marcar(Context c, int r, boolean si) {
        if (r < 1 || r > 50) return;
        Set<String> v = vistas(c);
        if (si) v.add("" + r); else v.remove("" + r);
        prefs(c).edit().putStringSet("vistas", v).commit();
    }

    /** La película de esta semana. Se decide una vez y no cambia hasta el lunes, aunque la marques como vista. */
    static synchronized int actual(Context c) {
        JSONObject a = agenda(c);
        int w = semana(a, System.currentTimeMillis());
        SharedPreferences p = prefs(c);
        int ya = p.getInt("peli", 0);
        if (ya > 0 && p.getInt("semana", -1) == w) return ya;
        Set<String> propuestas = new HashSet<String>(p.getStringSet("propuestas", new HashSet<String>()));
        int r = elegir(a.optJSONArray("orden"), w, vistas(c), propuestas);
        propuestas.add("" + r);
        p.edit().putInt("semana", w).putInt("peli", r).putStringSet("propuestas", propuestas).commit();
        return r;
    }

    /** La siguiente de la agenda que ni has visto ni ha salido ya. Cuando han salido todas, vuelven las que no has visto. */
    static int elegir(JSONArray orden, int w, Set<String> vistas, Set<String> propuestas) {
        int n = orden.length();
        for (int vuelta = 0; vuelta < 2; vuelta++) {
            for (int i = 0; i < n; i++) {
                String r = "" + orden.optInt((w + i) % n);
                if (!vistas.contains(r) && !propuestas.contains(r)) return Integer.parseInt(r);
            }
            propuestas.clear();
        }
        return orden.optInt(w % n);                   // las has visto todas
    }
}
