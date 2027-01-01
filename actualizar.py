#!/usr/bin/env python3
"""Aplica disponibilidad.json a la web y al widget. Uso:

  python3 actualizar.py 2027-01-04 [--sin-revisar 5,9]

La fecha es la del día de la revisión; --sin-revisar lista los puestos que no se pudieron
comprobar, que conservan su fecha anterior. Regenera las 50 fichas de index.html, la agenda
semanal y semana.json (lo que lee el widget). No tocar esas partes a mano: cambia
disponibilidad.json y vuelve a ejecutar. --comprobar solo valida.

En cada película: p = [[plataforma, modalidad, enlace], ...]; c = aviso si no está en ninguna;
k = nota breve opcional; j = nombre de la ficha en justwatch.com/es/pelicula/.
Modalidad: "Suscripción", "Gratis…", "Plan…" (incluida) · "Desde 3,99 €", "Alquiler o compra" · "Compra, 13,99 €".
"""
import json, random, re, sys
from datetime import date, timedelta
from html import escape
from pathlib import Path

AQUI = Path(__file__).parent
MES = "enero febrero marzo abril mayo junio julio agosto septiembre octubre noviembre diciembre".split()
INICIO = date(2026, 12, 28)   # lunes de la primera semana
incluida = lambda p: re.match(r"Suscripción|Gratis|Plan", p[1])
compra = lambda p: p[1].startswith("Compra")


def categoria(f):   # 0 en streaming, 1 en alquiler, 2 solo en compra, 3 no disponible
    if any(incluida(p) for p in f["p"]): return 0
    if any(not compra(p) for p in f["p"]): return 1
    return 2 if f["p"] else 3


def validar(pelis):
    assert [f["r"] for f in pelis] == list(range(1, 51)), "faltan películas o están desordenadas"
    for f in pelis:
        for p in f["p"]:
            assert len(p) == 3 and all(isinstance(x, str) and x for x in p), (f["t"], p)
            assert re.match(r"Suscripción|Gratis|Plan|Desde \d+,\d\d €$|Alquiler|Compra", p[1]), (f["t"], "modalidad rara", p[1])
            assert re.match(r"https?://[\w.-]+/", p[2]), (f["t"], "enlace malo", p[2])
            assert "justwatch" not in p[2], (f["t"], "pon el enlace de la plataforma, no el de JustWatch")


def agenda(pelis, previa, hoy):
    """Una película por semana, sin repetir hasta completar las 50: primero streaming, luego alquiler,
    compra y, al final, las no disponibles. Lo ya propuesto, con la semana en curso, no cambia."""
    cat = {f["r"]: categoria(f) for f in pelis}
    semana = max(0, (hoy - INICIO).days // 7)
    orden = previa[:semana + 1]
    antes = {r: i for i, r in reversed(list(enumerate(previa))) if i > semana}
    while len(orden) < semana + 60:
        vuelta = len(orden) // 50
        faltan = [r for r in range(1, 51) if r not in orden[vuelta * 50:]]
        azar = list(range(1, 51)); random.Random(2027 + vuelta).shuffle(azar)
        faltan.sort(key=lambda r: (cat[r], antes.get(r, 999) if vuelta == semana // 50 else 0, azar.index(r)))
        if orden and len(faltan) > 1 and faltan[0] == orden[-1]: faltan[0], faltan[1] = faltan[1], faltan[0]
        orden += faltan
    return orden


def para_widget(f):   # [texto si no hay botón, botones]
    alq = [p for p in f["p"] if not incluida(p) and not compra(p)]
    sus = [p for p in f["p"] if re.match(r"Suscripción|Gratis", p[1])] or [p for p in f["p"] if incluida(p)]
    elegidas = [(p[0] + (" en Prime Video" if "canal en Prime" in p[1] else ""), p[2]) for p in sus][:2]
    if not sus and f["p"]:
        elegidas = [(("Alquilar en " if alq else "Comprar en ") + p[0], p[2]) for p in (alq or f["p"]) if p[2].startswith("https:")][:1]
    elegidas = [list(x) for x in elegidas if x[1].startswith("https:")]
    texto = "" if elegidas else "Mira dónde verla" if f["p"] else "Solo en cines" if f["c"].startswith("Solo en cines") else "Sin plataforma aún"
    return [texto, elegidas]


def main():
    datos = json.loads((AQUI / "disponibilidad.json").read_text("utf-8"))
    pelis = datos["peliculas"]; validar(pelis)
    if "--comprobar" in sys.argv: return print("Datos correctos")
    hoy = date.fromisoformat(sys.argv[1]); largo = f"{hoy.day} de {MES[hoy.month - 1]} de {hoy.year}"
    sin = {int(x) for x in sys.argv[3].split(",")} if "--sin-revisar" in sys.argv else set()
    datos["revisado"] = hoy.isoformat()
    for f in pelis:
        if f["r"] not in sin: f["v"] = re.sub(r"^(Según JustWatch, ).*", rf"\g<1>{largo}.", f["v"])
    sem = AQUI / "semana.json"
    orden = agenda(pelis, json.loads(sem.read_text("utf-8"))["orden"] if sem.exists() else [14], hoy)

    s = (AQUI / "index.html").read_text("utf-8")
    def cambia(patron, nuevo, texto):
        texto, n = re.subn(patron, lambda m: nuevo(m) if callable(nuevo) else nuevo, texto, flags=re.S)
        assert n == 1, (patron, n); return texto
    enlaces = lambda l: "".join(f'<a class="b" href="{escape(u)}" target="_blank" rel="noopener">{escape(n)}<small>{escape(m)}</small></a>' for n, m, u in l)
    for f in pelis:
        r = f["r"]; princ = [p for p in f["p"] if incluida(p)] or f["p"]; resto = [p for p in f["p"] if p not in princ]
        a = s.index(f'<section class="film" id="p-{r}"'); b = s.index("</section>", a); ficha = s[a:b]
        dentro = enlaces(princ) or f'<span class="none">{escape(f["c"] or "Aún sin plataforma en España")}</span>'
        ficha = cambia(r'(</p>)<div class="of">.*?</div>(<div class="more" id="d-\d+">)(?:<div class="of">.*?</div>)?',
                       lambda m: f'{m[1]}<div class="of">{dentro}</div>{m[2]}' + (f'<div class="of">{enlaces(resto)}</div>' if resto else ""), ficha)
        jw = "https://www.justwatch.com/es/pelicula/" + f["j"] if f["j"] else None
        ficha = cambia(r'<p class="v">[^<]*<a href="([^"]*)"', lambda m: f'<p class="v">{escape(f["v"])} {escape(f["k"] + " " if f["k"] else "")}<a href="{escape(jw or "") or m[1]}"', ficha)
        s = s[:a] + ficha + s[b:]
        def fila(m):
            d = json.loads(m[2]); d.update(p=f["p"], c=f["c"], v=f["v"], j=f["j"], k=f["k"]); return m[1] + json.dumps(d, ensure_ascii=False)
        s = cambia(rf'(?m)^((?:const F=\[)?)(\{{"r": {r},[^\n]*?\}})(?=,?$|\];)', fila, s)
    s = cambia(r"Plataformas revisadas el [^.]*\.", f"Plataformas revisadas el {largo}.", s)
    s = cambia(r"const ORDEN=\[[\d,]*\];", "const ORDEN=[" + ",".join(map(str, orden)) + "];", s)
    (AQUI / "index.html").write_text(s, "utf-8")
    (AQUI / "disponibilidad.json").write_text('{\n"revisado": "' + datos["revisado"] + '",\n"peliculas": [\n' + ",\n".join(json.dumps(f, ensure_ascii=False) for f in pelis) + "\n]\n}\n", "utf-8")
    sem.write_text(json.dumps({"inicio": INICIO.isoformat(), "orden": orden, "pelis": [para_widget(f) for f in pelis]}, ensure_ascii=False, separators=(",", ":")) + "\n", "utf-8")
    w = max(0, (hoy - INICIO).days // 7); nom = {f["r"]: f["t"] for f in pelis}
    print("Próximas semanas:"); [print(" ", INICIO + timedelta(7 * i), nom[orden[i]], "·", ["streaming", "alquiler", "compra", "no disponible"][categoria(pelis[orden[i] - 1])]) for i in range(w, w + 5)]


main()
