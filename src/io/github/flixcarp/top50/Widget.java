package io.github.flixcarp.top50;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONArray;

public class Widget extends AppWidgetProvider {
    static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class)); }

    static void pintar(Context c) { for (int id : ids(c)) pintar(c, id); }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { Avisos.programar(c); Novedades.pedirSiToca(c); for (int id : ids) pintar(c, id); }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { pintar(c, id); }

    private static void pintar(Context c, int id) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Bundle o = m.getAppWidgetOptions(id);
        int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        int lw = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH), lh = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
        if (w < 60 || h < 60) { w = 360; h = 200; }
        RemoteViews v = vista(c, w, h);
        m.updateAppWidget(id, lw < 60 || lh < 60 || (lw == w && lh == h) ? v : new RemoteViews(vista(c, lw, lh), v));
    }

    private static int lineas(String s, Typeface t, float dp, float ancho) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(t); p.setTextSize(dp * 4);
        for (String x : s.split(" ")) if (p.measureText(x) > ancho * 4) return 99;
        return new StaticLayout(s, p, (int) (ancho * 4), Layout.Alignment.ALIGN_NORMAL, 1, 0, false).getLineCount();
    }

    private static float ancho(String s, Typeface t, float dp) { Paint p = new Paint(); p.setTypeface(t); p.setTextSize(dp); return p.measureText(s); }

    static RemoteViews vista(Context c, int w, int h) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        int r = Datos.actual(c);
        boolean vista = Datos.vistas(c).contains("" + r);
        JSONArray f = Datos.ficha(c, r), sitio = Datos.agenda(c).optJSONArray("pelis").optJSONArray(r - 1), botones = sitio.optJSONArray(1);
        String titulo = f.optString(0), sobre = f.optString(1);
        int acento = Color.parseColor(f.optString(2)), fondo = Color.parseColor(f.optString(3));
        Typeface fina = Typeface.create("sans-serif", Typeface.NORMAL), negra = Typeface.create("sans-serif-condensed", Typeface.BOLD);
        float e = Math.min(1.3f, Math.max(1, c.getResources().getConfiguration().fontScale)), d = c.getResources().getDisplayMetrics().density;

        boolean lado = w >= 250 && h < 280;
        int mx = w < 170 ? 14 : 20, my = h < 150 ? 10 : h < 215 ? 12 : 16;
        float texto = lado ? w * .56f - mx - 4 : w - 2 * mx, alto = lado ? h - 2 * my - 44 : h * (h < 280 ? .84f : .6f) - my - 46;
        // El título más grande que deja sitio a la descripción; si no cabe ni así, va sin ella.
        float num = 20, tit = 15; boolean con = false;
        int ls = lineas(sobre, fina, 13 * e, texto);
        busca:
        for (int pasada = 0; pasada < 2; pasada++)
            for (float n : new float[]{34, 28, 22}) for (float t : new float[]{38, 34, 30, 27, 24, 21, 18, 16}) {
                if (pasada == 0 && t < 18) continue;
                int lt = lineas(titulo, negra, t * e, texto);
                float usa = n * e * 1.2f + lt * t * e * 1.18f + 2 + (pasada == 0 ? ls * 13 * e * 1.2f + 6 : 0);
                if (lt < 9 && usa <= alto) { num = n; tit = t; con = pasada == 0; break busca; }
            }
        int px = (int) (mx * d), py = (int) (my * d), der = (int) ((w - mx - texto) * d) - px;
        v.setViewPadding(R.id.caja, px, py, 0, py);
        for (int id : new int[]{R.id.titulo, R.id.sobre}) v.setViewPadding(id, 0, (int) ((id == R.id.sobre ? 4 : 2) * d), Math.max(0, der) + px, lado || (con && id == R.id.titulo) ? 0 : (int) (10 * d));
        v.setViewVisibility(R.id.hueco_arriba, lado ? View.GONE : View.VISIBLE);
        v.setViewVisibility(R.id.hueco, lado ? View.VISIBLE : View.GONE);
        poner(v, R.id.numero, "" + r, num * e, acento);
        poner(v, R.id.cuando, "Esta semana", 13 * e, 0xdbffffff);
        poner(v, R.id.titulo, titulo, tit * e, Color.WHITE);
        poner(v, R.id.sobre, sobre, 13 * e, 0xdbffffff);
        v.setViewVisibility(R.id.sobre, con ? View.VISIBLE : View.GONE);

        // Los botones que caben en una línea. «Vista» está siempre.
        float queda = w - 2 * mx;
        String marca = vista ? "✓ Vista" : "Marcar vista";
        float pv = ancho(marca, negra, 14 * e) + 26;
        int n = Math.min(2, botones.length());
        String[] nombres = new String[n];
        for (int i = 0; i < n; i++) nombres[i] = botones.optJSONArray(i).optString(0);
        if (n > 0 && ancho(nombres[0], negra, 14 * e) + 32 + pv > queda) nombres[0] = nombres[0].replaceAll(" en .*$| Plus\\+$", "");
        if (!vista && ancho(n > 0 ? nombres[0] : sitio.optString(0), negra, 14 * e) + 32 + pv > queda) { marca = "Vista"; pv = ancho(marca, negra, 14 * e) + 26; }
        if (ancho(n > 0 ? nombres[0] : sitio.optString(0), negra, 14 * e) + 32 + pv > queda) { marca = "✓"; pv = ancho(marca, negra, 14 * e) + 30; }
        if (n == 2 && ancho(nombres[0], negra, 14 * e) + ancho(nombres[1], negra, 14 * e) + 62 + pv > queda) n = 1;
        int[] huecos = {R.id.p1, R.id.p2};
        for (int i = 0; i < 2; i++) {
            v.setViewVisibility(huecos[i], i < n ? View.VISIBLE : View.GONE);
            if (i >= n) continue;
            poner(v, huecos[i], nombres[i], 14 * e, fondo);
            Intent a = new Intent(Intent.ACTION_VIEW, Uri.parse(botones.optJSONArray(i).optString(1))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            v.setOnClickPendingIntent(huecos[i], PendingIntent.getActivity(c, 10 + i, a, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            v.setContentDescription(huecos[i], "Abrir " + titulo + " en " + nombres[i]);
        }
        v.setViewVisibility(R.id.donde, n == 0 ? View.VISIBLE : View.GONE);
        poner(v, R.id.donde, sitio.optString(0), 14 * e, Color.WHITE);
        poner(v, R.id.vista, marca, 14 * e, Color.WHITE);
        v.setInt(R.id.vista, "setBackgroundResource", vista ? R.drawable.pastilla_vista : R.drawable.pastilla_hueca);
        v.setContentDescription(R.id.vista, vista ? titulo + ", vista. Quitar la marca" : "Marcar " + titulo + " como vista");
        v.setOnClickPendingIntent(R.id.vista, Avisos.alternar(c, r, !vista));
        Intent abrir = new Intent(c, Principal.class).setData(Uri.parse("top50://pelicula/" + r)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(c, 3, abrir, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        v.setImageViewBitmap(R.id.escena, escena(c, r, w, h, lado, fondo));
        return v;
    }

    private static void poner(RemoteViews v, int id, String s, float dp, int color) {
        v.setTextViewText(id, s); v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp); v.setTextColor(id, color);
    }

    /** La escena a la medida del widget, con un velo del color de la película detrás del texto. */
    private static Bitmap escena(Context c, int r, int w, int h, boolean lado, int fondo) {
        float k = Math.min(2f, 900f / Math.max(w, h));
        int W = Math.max(1, (int) (w * k)), H = Math.max(1, (int) (h * k));
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas z = new Canvas(b);
        z.drawColor(fondo);
        try {
            Bitmap s = BitmapFactory.decodeStream(c.getAssets().open("web/w/" + (lado ? "a" : "b") + r + ".jpg"));
            float q = Math.max((float) W / s.getWidth(), (float) H / s.getHeight()), sw = W / q, sh = H / q, x = (s.getWidth() - sw) / 2, y = (s.getHeight() - sh) / 2;
            z.drawBitmap(s, new Rect((int) x, (int) y, (int) (x + sw), (int) (y + sh)), new RectF(0, 0, W, H), new Paint(Paint.FILTER_BITMAP_FLAG));
            s.recycle();
        } catch (Exception e) { /* queda el color de fondo */ }
        int velo = (fondo & 0xffffff) | 0xe0000000, nada = fondo & 0xffffff;
        Paint p = new Paint();
        p.setShader(lado ? new LinearGradient(W * .54f, 0, W * .72f, 0, velo, nada, Shader.TileMode.CLAMP) : new LinearGradient(0, H * (h < 280 ? .3f : .5f), 0, H * (h < 280 ? .08f : .34f), velo, nada, Shader.TileMode.CLAMP));
        z.drawRect(0, 0, W, H, p);
        return b;
    }
}
