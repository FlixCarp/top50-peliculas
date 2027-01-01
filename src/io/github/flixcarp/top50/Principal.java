package io.github.flixcarp.top50;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import org.json.JSONArray;

public class Principal extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> archivos;
    private boolean lista;
    private int destino;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Aplicacion.contarFallo(this)) return;
        web = new WebView(this);
        web.setBackgroundColor(0xff0d0b12);
        setContentView(web);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(true);
        web.getSettings().setTextZoom(Math.min(web.getSettings().getTextZoom(), 115));
        web.addJavascriptInterface(new Puente(), "App");
        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest q) { return servir(q.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) { fuera(Uri.parse(u)); return true; }
            @Override public void onPageFinished(WebView v, String u) { lista = true; ir(); }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (archivos != null) archivos.onReceiveValue(null);
                archivos = cb;
                Intent i = new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try { startActivityForResult(i, 1); } catch (ActivityNotFoundException e) { archivos = null; return false; }
                return true;
            }
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage m) { android.util.Log.i("Top50", "web: " + m.message() + " @" + m.lineNumber()); return true; }
        });
        leerDestino(getIntent());
        Datos.prefs(this).edit().putBoolean("recargar", false).apply();
        web.loadUrl(Datos.WEB);
        Avisos.programar(this);
        Novedades.pedirSiToca(this);
    }

    /** Todo sale de la app: la web nunca va a internet. */
    private WebResourceResponse servir(Uri u) {
        if (!"http".equals(u.getScheme()) && !"https".equals(u.getScheme())) return null;
        try {
            if (!u.toString().startsWith(Datos.WEB)) throw new java.io.IOException("fuera");
            String n = u.getPath().substring(Uri.parse(Datos.WEB).getPath().length());
            if (n.isEmpty() || n.equals("index.html")) {
                String extra = new String(Datos.leer(getAssets().open("app.js")), "UTF-8"), s = Web.adaptar(Datos.texto(this, "index.html"), extra);
                if (s == null) s = Web.adaptar(new String(Datos.leer(getAssets().open("web/index.html")), "UTF-8"), extra);
                return new WebResourceResponse("text/html", "UTF-8", new ByteArrayInputStream(s.getBytes("UTF-8")));
            }
            InputStream in = getAssets().open("web/" + n);
            String t = n.endsWith(".jpg") ? "image/jpeg" : n.endsWith(".png") ? "image/png" : n.endsWith(".woff2") ? "font/woff2" : "application/json";
            return new WebResourceResponse(t, null, in);
        } catch (Exception e) {
            return new WebResourceResponse("text/plain", "UTF-8", 404, "No", null, new ByteArrayInputStream(new byte[0]));
        }
    }

    private void fuera(Uri u) {
        if (!"https".equals(u.getScheme()) && !"http".equals(u.getScheme())) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "No hay ninguna app para abrir el enlace", Toast.LENGTH_LONG).show(); }
    }

    private void leerDestino(Intent i) {
        Uri u = i == null ? null : i.getData();
        if (u != null && "top50".equals(u.getScheme())) try { destino = Integer.parseInt(u.getLastPathSegment()); } catch (NumberFormatException e) { destino = 0; }
    }

    private void ir() {
        if (lista && destino > 0) { web.evaluateJavascript("window.irA&&irA(" + destino + ")", null); destino = 0; }
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); leerDestino(i); }

    @Override protected void onStart() {
        super.onStart();
        if (web == null || !lista) return;
        if (Datos.prefs(this).getBoolean("recargar", false)) { Datos.prefs(this).edit().putBoolean("recargar", false).apply(); lista = false; web.reload(); }
        else web.evaluateJavascript("window.refrescar&&refrescar()", null);
        Novedades.pedirSiToca(this);
    }

    @Override protected void onPause() { super.onPause(); if (web != null) web.onPause(); }
    @Override protected void onResume() { super.onResume(); if (web != null) { web.onResume(); ir(); } }

    @Override public void onBackPressed() {
        if (web == null) { finish(); return; }
        web.evaluateJavascript("!!(window.atras&&atras())", new ValueCallback<String>() {
            @Override public void onReceiveValue(String s) { if (!"true".equals(s)) moveTaskToBack(true); }
        });
    }

    @Override protected void onActivityResult(int q, int r, Intent d) {
        if (q != 1 || archivos == null) return;
        Uri[] u = null;
        if (r == RESULT_OK && d != null) {
            if (d.getClipData() != null) {
                u = new Uri[d.getClipData().getItemCount()];
                for (int i = 0; i < u.length; i++) u[i] = d.getClipData().getItemAt(i).getUri();
            } else if (d.getData() != null) u = new Uri[]{d.getData()};
        }
        archivos.onReceiveValue(u); archivos = null;
    }

    final class Puente {
        @JavascriptInterface public int semana() { return Datos.actual(Principal.this); }
        @JavascriptInterface public String vistas() { return new JSONArray(Datos.vistas(Principal.this)).toString(); }
        @JavascriptInterface public void vista(int r, boolean si) { Datos.marcar(Principal.this, r, si); Widget.pintar(Principal.this); }
        @JavascriptInterface public boolean faltaWidget() { return Widget.ids(Principal.this).length == 0 && anclar(false); }
        @JavascriptInterface public void ponerWidget() { anclar(true); }
    }

    // requestPinAppWidget es posterior a la API con la que se compila: se llama por su nombre
    private boolean anclar(boolean hazlo) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(this);
            if (!(Boolean) AppWidgetManager.class.getMethod("isRequestPinAppWidgetSupported").invoke(m)) return false;
            if (hazlo) AppWidgetManager.class.getMethod("requestPinAppWidget", ComponentName.class, Bundle.class, android.app.PendingIntent.class).invoke(m, new ComponentName((Context) this, Widget.class), null, null);
            return true;
        } catch (Exception e) { return false; }
    }
}
