"""Analisis de B2: resiliencia de ms-postulaciones.

Lee los CSV originales de data/ (no los modifica) y escribe docs/figuras/b2-resultados.tex con las tablas
y las barras del informe. Uso, desde la raiz del repositorio:  python analysis/b2.py
"""
import csv
from decimal import Decimal
from pathlib import Path
from statistics import mean

ROOT = Path(__file__).resolve().parents[1]
REPETICIONES = 5


def leer(nombre):
    with (ROOT / 'data' / nombre).open(encoding='utf-8-sig', newline='') as flujo:
        filas = list(csv.DictReader(flujo))
    if [int(f['repeticion']) for f in filas] != list(range(1, REPETICIONES + 1)):
        raise ValueError(f'{nombre}: se requieren las repeticiones 1 a {REPETICIONES}.')
    return filas


def num(valor, decimales=1):
    return f'{Decimal(valor):.{decimales}f}'.replace('.', ',')


def resumen(valores):
    valores = [Decimal(v) for v in valores]
    return mean(valores), min(valores), max(valores)


def circuito(fila):
    # Lo que dice el cuerpo de la respuesta del GET por el gateway con la base caida
    return 'abierto' if 'circuito' in fila['get_db_caida_cuerpo'].lower() else 'cerrado'


def escenario1(filas):
    L = [r'\begin{center}', r'\small', r'\begin{tabular}{|r|r|r|r|r|l|r|r|l|}', r'\hline',
         r'R & \texttt{/health} & GET gw & GET dir. & POST & Circuito & $t_{health}$ (s) & $t_{gw}$ (s) & Datos \\ \hline']
    for f in filas:
        L.append(' & '.join([f['repeticion'], f['health_db_caida_http'], f['get_db_caida_http'],
                             f['get_directo_db_caida_http'], f['post_db_caida_http'], circuito(f),
                             num(f['segundos_hasta_health_200']), num(f['segundos_hasta_get_gateway_200']),
                             f['dato_persiste']]) + r' \\ \hline')
    medias = [resumen([f['segundos_hasta_health_200'] for f in filas]),
              resumen([f['segundos_hasta_get_gateway_200'] for f in filas])]
    L += [r'\end{tabular}',
          r'\par\smallskip Tabla B2-1. Escenario 1, base de datos detenida. Los códigos son HTTP. Circuito: estado que indica el mensaje del GET por el gateway. '
          r'$t_{health}$: segundos desde \texttt{docker start} hasta que \texttt{/health} vuelve a 200. '
          r'$t_{gw}$: segundos hasta que el GET por el gateway vuelve a 200.',
          r'\end{center}']
    return L, medias


def escenario2(filas):
    L = [r'\begin{center}', r'\small', r'\begin{tabular}{|r|r|r|r|r|r|l|}', r'\hline',
         r'R & Running (s) & \texttt{/health} 200 (s) & Healthy (s) & GET gw 200 (s) & Reinicios & Datos \\ \hline']
    for f in filas:
        L.append(' & '.join([f['repeticion'], num(f['segundos_hasta_running']),
                             num(f['segundos_hasta_health_200']), num(f['segundos_hasta_docker_healthy']),
                             num(f['segundos_hasta_get_gateway_200']),
                             f"{f['reinicios_antes']}$\\to${f['reinicios_despues']}", f['dato_persiste']]) + r' \\ \hline')
    columnas = ['segundos_hasta_running', 'segundos_hasta_health_200', 'segundos_hasta_docker_healthy',
                'segundos_hasta_get_gateway_200']
    medias = {c: resumen([f[c] for f in filas]) for c in columnas}
    L += [r'\end{tabular}',
          r'\par\smallskip Tabla B2-2. Escenario 2, fin del proceso principal desde dentro del contenedor '
          r'(\texttt{docker exec ... kill 1}). Tiempos desde la orden de fallo.',
          r'\end{center}']
    return L, medias


def control(filas):
    reinicios = sum(1 for f in filas if f['reinicio_automatico'] == 'si')
    persisten = sum(1 for f in filas if f['dato_persiste'] == 'si')
    return [r'\begin{center}\small',
            rf'\textbf{{Control con \texttt{{docker kill}}:}} reinicio automático en {reinicios} de {len(filas)} '
            rf'repeticiones (límite de 60 s); los datos persistieron en {persisten} de {len(filas)}.',
            r'\end{center}']


def barras(titulo, items):
    # items: lista de (nombre, (media, minimo, maximo)); cada panel va de cero a la mayor media
    tope = max(m for _, (m, _, _) in items)
    L = [r'\textbf{' + titulo + r'}\par']
    for nombre, (m, lo, hi) in items:
        ancho = 38 * float(m / tope)
        L.append(r'\noindent\makebox[42mm][l]{' + nombre + r'}\rule{' + f'{ancho:.2f}' + r'mm}{1.5mm}\enspace '
                 + num(m) + f' (rango {num(lo)} a {num(hi)})' + r'\par')
    L.append(r'\smallskip')
    return L


def render():
    f1 = leer('b2-escenario1-db-detenida.csv')
    f2 = leer('b2-escenario2-proceso-terminado.csv')
    fc = leer('b2-escenario2-docker-kill.csv')
    t1, m1 = escenario1(f1)
    t2, m2 = escenario2(f2)
    L = t1 + t2 + control(fc)
    L += [r'\begin{center}\small', r'\textbf{Figura B2. Media de cinco repeticiones y rango}', r'\end{center}',
          r'\noindent Cada panel va desde cero hasta la mayor media de ese panel.\par', r'\smallskip']
    L += barras('Escenario 1 (s desde el arranque de la base)',
                [('\\texttt{/health} 200', m1[0]), ('GET por gateway 200', m1[1])])
    L += barras('Escenario 2 (s desde el fallo del proceso)',
                [('Contenedor running', m2['segundos_hasta_running']),
                 ('\\texttt{/health} 200', m2['segundos_hasta_health_200']),
                 ('Docker healthy', m2['segundos_hasta_docker_healthy']),
                 ('GET por gateway 200', m2['segundos_hasta_get_gateway_200'])])
    return '\n'.join(L) + '\n'


if __name__ == '__main__':
    salida = ROOT / 'docs' / 'figuras' / 'b2-resultados.tex'
    salida.parent.mkdir(parents=True, exist_ok=True)
    salida.write_text(render(), encoding='utf-8')
    print(salida.relative_to(ROOT))
