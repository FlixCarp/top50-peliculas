package io.github.flixcarp.top50;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Build;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.PrintWriter;
import java.io.StringWriter;

/** Si la app se cierra por un error, lo guarda y lo enseña al abrirla otra vez, para poder enviarlo. */
public class Aplicacion extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler antes = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StringWriter w = new StringWriter();
                    e.printStackTrace(new PrintWriter(w));
                    getSharedPreferences("fallo", MODE_PRIVATE).edit().putString("fallo", "Top 50 Sensacine 1.1, " + Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE + "\n\n" + w).commit();
                } catch (Throwable x) { /* no se pudo guardar */ }
                if (antes != null) antes.uncaughtException(t, e);
            }
        });
    }

    static boolean contarFallo(final Activity a) {
        final String s = a.getSharedPreferences("fallo", MODE_PRIVATE).getString("fallo", null);
        if (s == null) return false;
        a.getSharedPreferences("fallo", MODE_PRIVATE).edit().clear().commit();
        LinearLayout l = new LinearLayout(a);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(40, 60, 40, 40);
        TextView t = new TextView(a);
        t.setText("La app se cerró por un error. Envía este texto a Claude para corregirlo.");
        t.setTextSize(18);
        l.addView(t);
        Button e = new Button(a);
        e.setText("Compartir el error");
        e.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, s), "Compartir el error")); }
        });
        l.addView(e);
        Button o = new Button(a);
        o.setText("Abrir la app");
        o.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { a.recreate(); } });
        l.addView(o);
        TextView x = new TextView(a);
        x.setText(s); x.setTextSize(12); x.setTextIsSelectable(true);
        l.addView(x);
        ScrollView z = new ScrollView(a);
        z.addView(l);
        a.setContentView(z);
        return true;
    }
}
