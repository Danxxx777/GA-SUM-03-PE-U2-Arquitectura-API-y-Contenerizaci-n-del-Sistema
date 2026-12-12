"""Valida una campaña B3 y genera sus resultados LaTeX a partir de los CSV originales."""

import argparse
import csv
import hashlib
import math
from collections import Counter
from pathlib import Path
from statistics import mean


ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / 'data'
METRICAS = (('Latencia media', 'ms'), ('p95', 'ms'), ('Solicitudes por segundo', 'sol/s'),
            ('Errores', r'\%'))


def leer_csv(ruta):
    with ruta.open(encoding='utf-8', newline='') as archivo:
        return list(csv.DictReader(archivo))


def resumen(campana):
    corridas = leer_csv(campana / 'corridas.csv')
    claves = {(str(n), str(r)) for n in (1, 3) for r in range(1, 4)}
    if len(corridas) != len(claves) or {(r['replicas'], r['repeticion']) for r in corridas} != claves:
        raise ValueError('La campaña debe contener tres corridas para 1 y tres para 3 réplicas.')

    resultados = []
    for corrida in sorted(corridas, key=lambda r: (r['replicas'], r['repeticion'])):
        replicas, repeticion = (int(corrida[k]) for k in ('replicas', 'repeticion'))
        esperados = set(corrida['backends_esperados'].split())
        nombre = f'{replicas}r-r{repeticion}.csv'
        if corrida['archivo'] != nombre or len(esperados) != replicas:
            raise ValueError(f'La corrida {nombre} tiene una configuración inconsistente.')
        filas = leer_csv(campana / nombre)
        duracion = float(corrida['duracion_s'])
        hasta_listas = float(corrida['hasta_listas_s'])
        total = int(corrida['total'])
        if (int(corrida['clientes']) != 20 or total < 500 or len(filas) != total
                or {int(f['solicitud']) for f in filas} != set(range(1, total + 1))
                or not math.isfinite(duracion) or duracion <= 0
                or not math.isfinite(hasta_listas) or hasta_listas <= 0):
            raise ValueError(f'La corrida {nombre} está incompleta o tiene valores inválidos.')

        exitos = [f for f in filas if f['http'] == '200' and not f['error']]
        destinos = Counter(f['backend'] for f in exitos)
        if set(destinos) != esperados:
            raise ValueError(f'No se confirma el reparto esperado en {nombre}.')
        latencias = sorted(float(f['latencia_ms']) for f in exitos)
        if any(not math.isfinite(ms) or ms < 0 for ms in latencias):
            raise ValueError(f'Latencias inválidas en {nombre}.')
        p95 = latencias[math.ceil(0.95 * len(latencias)) - 1]
        errores = 100 * (total - len(exitos)) / total
        resultados.append((replicas, repeticion, mean(latencias), p95, total / duracion,
                           errores, hasta_listas, len(exitos)))
    return resultados


def numero(valor):
    return f'{valor:.2f}'.replace('.', ',')


def render(resultados):
    lineas = [r'\begin{center}\small', r'\begin{tabular}{|r|r|r|r|r|r|r|}', r'\hline',
              r'Réplicas & R & Media (ms) & p95 (ms) & Sol/s & Error (\%) & Listas (s) \\ \hline']
    for replicas, repeticion, *valores, _ in resultados:
        lineas.append(' & '.join([str(replicas), str(repeticion), *map(numero, valores)]) + r' \\ \hline')
    lineas += [r'\end{tabular}\par\smallskip', r'Tabla B3. Resultados por corrida.', r'\end{center}',
               r'\noindent Latencia sobre HTTP 200. El p95 usa rango más cercano. El rendimiento incluye',
               r'todas las solicitudes. El tiempo hasta listas incluye Compose y la verificación por',
               r'el balanceador; en el escenario de una réplica representa volver a una y revalidarla.\par',
               r'\begin{center}\small\textbf{Figura B3. Media de tres corridas por condición}\end{center}']
    for indice, (metrica, unidad) in enumerate(METRICAS, start=2):
        medias = {n: mean(r[indice] for r in resultados if r[0] == n) for n in (1, 3)}
        tope = max(medias.values()) or 1
        lineas.append(r'\textbf{' + metrica + ' (' + unidad + r')}\par')
        for replicas, valor in medias.items():
            ancho = 45 * valor / tope
            lineas.append(r'\noindent\makebox[23mm][l]{' + str(replicas) + r' réplica(s)}'
                          + rf'\rule{{{ancho:.2f}mm}}{{1.5mm}}\enspace {numero(valor)}\par')
        lineas.append(r'\smallskip')
    return '\n'.join(lineas) + '\n'


def registrar_hashes(campana):
    manifiesto = DATA / 'SHA256SUMS'
    original = manifiesto.read_bytes()
    registrados = {}
    for linea in original.decode('ascii').splitlines():
        if linea.strip():
            digest, ruta = linea.split(maxsplit=1)
            registrados[ruta] = digest

    entradas = []
    for archivo in sorted(campana.glob('*.csv')):
        digest = hashlib.sha256(archivo.read_bytes()).hexdigest()
        ruta = archivo.relative_to(DATA).as_posix()
        if ruta in registrados:
            if registrados[ruta] != digest:
                raise ValueError(f'Cambió un CSV que ya tenía SHA-256 registrado: {ruta}.')
        else:
            entradas.append(f'{digest}  {ruta}\n')
    if entradas:
        with manifiesto.open('ab') as archivo:
            if original and not original.endswith(b'\n'):
                archivo.write(b'\n')
            archivo.write(''.join(entradas).encode('ascii'))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('campana', type=Path, help='Directorio de campaña dentro de data/b3')
    parser.add_argument('--registrar-hashes', action='store_true', help='Añade nuevos SHA-256 a data/SHA256SUMS')
    args = parser.parse_args()
    campana = args.campana.resolve()
    if campana.parent != (DATA / 'b3').resolve():
        parser.error('Selecciona un directorio de campaña dentro de data/b3.')
    try:
        resultados = resumen(campana)
        if args.registrar_hashes:
            registrar_hashes(campana)
        figura = ROOT / 'docs' / 'figuras' / 'b3-resultados.tex'
        figura.write_text(render(resultados), encoding='utf-8')
    except (OSError, KeyError, ValueError) as exc:
        parser.exit(1, f'No se pudo analizar B3: {exc}\n')
    print(figura.relative_to(ROOT))
    for fila in resultados:
        replicas, repeticion, latencia, p95, rendimiento, errores, listas, exitos = fila
        print(f'{replicas} réplica(s), R{repeticion}: {numero(latencia)} ms media | {numero(p95)} ms p95 | '
              f'{numero(rendimiento)} sol/s | {numero(errores)} % errores | {exitos} HTTP 200 | '
              f'{numero(listas)} s hasta listas')


if __name__ == '__main__':
    main()
