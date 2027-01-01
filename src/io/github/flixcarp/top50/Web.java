package io.github.flixcarp.top50;

/** Añade a la web lo que solo tiene la app: la lista y las vistas. */
final class Web {
    private static final String FIN = "\n}\n</script>\n</body>", HOY = "const hoy=()=>{", SW = "if('serviceWorker'in navigator", TITULO = "<strong>Top 50 Sensacine</strong>";

    private Web() {}

    /** null si la página no tiene la forma esperada. */
    static String adaptar(String web, String extra) {
        if (web == null || !web.contains("const F=[") || !web.contains(HOY) || !web.contains(SW) || !web.contains(TITULO)) return null;
        int fin = web.lastIndexOf(FIN);
        if (fin < 0) return null;
        return (web.substring(0, fin) + "\n" + extra + web.substring(fin))
                .replace(HOY, HOY + "{const r=App.semana();if(r>0)return r-1}").replace(SW, "if(0").replace(TITULO, "<strong>Top 50</strong>");
    }
}
