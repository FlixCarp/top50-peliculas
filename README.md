# Top 50 Sensacine

Web instalable con las 50 mejores películas de 2026 según SensaCine y dónde verlas en España.
Propone una película a la semana (cambia cada lunes), la misma que el widget de Android.

## Revisar la disponibilidad

1. Edita `disponibilidad.json`: plataformas (`p`), aviso si no está en ninguna (`c`), nota (`k`) y fuente (`v`).
   Usa siempre el enlace de la plataforma, nunca el de seguimiento de JustWatch.
2. `python3 actualizar.py --comprobar` valida los datos.
3. `python3 actualizar.py AAAA-MM-DD [--sin-revisar 5,9]` regenera las fichas de `index.html`, la agenda semanal
   y `semana.json`, que es lo que lee el widget.
4. Sube `disponibilidad.json`, `index.html` y `semana.json` a `main`.

La agenda propone las 50 sin repetir: primero las que están en streaming, luego alquiler, compra y, al final,
las no disponibles. Las semanas pasadas y la actual no cambian nunca. No edites a mano lo que genera el script.
