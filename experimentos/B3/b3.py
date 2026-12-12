"""Ejecuta las seis corridas de B3 contra el SSDC local."""

import argparse
import csv
import getpass
import http.client
import json
import os
import platform
import re
import subprocess
import time
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from pathlib import Path
from threading import Barrier


ROOT = Path(__file__).resolve().parents[2]
COMPOSE = ('docker', 'compose', '-f', 'docker-compose.yml', '-f', 'docker-compose.b3.yml')
CLIENTES = 20
SOLICITUDES = 500
CAMPANA = re.compile(r'[a-z0-9][a-z0-9_-]{0,47}')
PETICION = ('solicitud', 'latencia_ms', 'http', 'error', 'backend')
CORRIDA = ('replicas', 'repeticion', 'inicio', 'archivo', 'clientes', 'total',
           'duracion_s', 'hasta_listas_s', 'backends_esperados')


def ahora():
    return datetime.now().astimezone().isoformat(timespec='milliseconds')


def comando(*args, mostrar=False):
    return subprocess.run(args, cwd=ROOT, check=True, text=True,
                          stdout=None if mostrar else subprocess.PIPE).stdout


def solicitar(metodo, ruta, headers, cuerpo=None):
    conexion = http.client.HTTPConnection('127.0.0.1', 8000, timeout=5)
    try:
        conexion.request(metodo, ruta, body=cuerpo, headers=headers)
        respuesta = conexion.getresponse()
        return respuesta.status, respuesta.getheader('X-B3-Backend', ''), respuesta.read()
    finally:
        conexion.close()


def login(usuario, clave):
    cuerpo = json.dumps({'usuario': usuario, 'clave': clave}).encode('utf-8')
    estado, _, respuesta = solicitar('POST', '/api/v1/auth/login',
                                     {'Content-Type': 'application/json'}, cuerpo)
    if estado != 200:
        raise ValueError(f'El login de la cuenta de prueba devolvió HTTP {estado}.')
    return {'Authorization': 'Bearer ' + json.loads(respuesta)['accessToken']}


def backends_activos(replicas):
    ids = comando(*COMPOSE, 'ps', '-q', 'postulaciones').split()
    if len(ids) != replicas:
        raise ValueError(f'Se esperaban {replicas} contenedores de postulaciones y hay {len(ids)}.')
    ips = comando('docker', 'inspect', '--format',
                  '{{(index .NetworkSettings.Networks "pe-red").IPAddress}}', *ids).split()
    if len(set(ips)) != replicas:
        raise ValueError('No se pudieron identificar todas las réplicas en pe-red.')
    return {f'{ip}:8004' for ip in ips}


def esperar_trafico(ruta, headers, esperados):
    limite = time.monotonic() + 30
    vistos = set()
    while time.monotonic() < limite:
        estado, backend, _ = solicitar('GET', ruta, headers)
        if estado in {401, 403, 404, 429}:
            raise ValueError(f'La comprobación previa devolvió HTTP {estado}.')
        if estado == 200:
            if backend in esperados:
                vistos.add(backend)
            else:
                vistos.clear()
            if vistos == esperados:
                return
        time.sleep(0.2)
    raise ValueError(f'No se confirmó tráfico hacia todas las réplicas. Observadas: {sorted(vistos)}.')


def medir(ruta, headers):
    barrera = Barrier(CLIENTES + 1)

    def cliente(numero):
        filas = []
        barrera.wait()
        for solicitud in range(numero, SOLICITUDES + 1, CLIENTES):
            inicio = time.perf_counter()
            try:
                estado, backend, _ = solicitar('GET', ruta, headers)
                error = ''
            except (OSError, http.client.HTTPException) as exc:
                estado, backend, error = '', '', type(exc).__name__
            filas.append((solicitud, f'{(time.perf_counter() - inicio) * 1000:.3f}',
                          estado, error, backend))
        return filas

    with ThreadPoolExecutor(max_workers=CLIENTES) as pool:
        futuros = [pool.submit(cliente, n) for n in range(1, CLIENTES + 1)]
        instante = ahora()
        inicio = time.perf_counter()
        barrera.wait()
        filas = [fila for futuro in futuros for fila in futuro.result()]
        duracion = time.perf_counter() - inicio
    return instante, duracion, sorted(filas)


def ejecutar(args, salida):
    ruta = f'/api/v1/postulaciones/{args.id}'
    usuario = os.environ.get('B3_USUARIO') or input('Usuario POSTULANTE de prueba: ')
    clave = os.environ.get('B3_CLAVE') or getpass.getpass('Clave de prueba: ')
    entorno = {
        'campana': args.campana, 'github': 'khrizzcoronel', 'usuario_sistema': getpass.getuser(),
        'equipo': platform.node(), 'inicio': ahora(), 'sistema': platform.platform(),
        'procesador': os.environ.get('PROCESSOR_IDENTIFIER') or platform.processor(),
        'cpu_logicas': os.cpu_count(), 'ram_gib': args.ram_gib, 'python': platform.python_version(),
        'docker': comando('docker', 'version', '--format', '{{.Server.Version}}').strip(),
        'compose': comando('docker', 'compose', 'version', '--short').strip(),
        'commit_base': comando('git', 'rev-parse', 'HEAD').strip(), 'postulacion_id': args.id,
    }
    salida.mkdir(parents=True, exist_ok=False)
    (salida / 'entorno.json').write_text(json.dumps(entorno, ensure_ascii=False, indent=2) + '\n',
                                         encoding='utf-8')
    print(f"B3 {args.campana} | GitHub {entorno['github']} | usuario {entorno['usuario_sistema']}"
          f" | equipo {entorno['equipo']} | {entorno['inicio']}", flush=True)

    with (salida / 'corridas.csv').open('x', encoding='utf-8', newline='') as indice:
        corridas = csv.writer(indice)
        corridas.writerow(CORRIDA)
        for repeticion in range(1, 4):
            for replicas in (1, 3):
                headers = login(usuario, clave)
                etiqueta = f'{args.campana}-{replicas}r-r{repeticion}'
                print(f'{ahora()} | {etiqueta} | escalando a {replicas} réplica(s)', flush=True)
                inicio_escala = time.perf_counter()
                comando(*COMPOSE, 'up', '-d', '--no-build', '--wait', '--wait-timeout', '180',
                        '--scale', f'postulaciones={replicas}', 'gateway', mostrar=True)
                esperados = backends_activos(replicas)
                esperar_trafico(ruta, headers | {'X-B3-Corrida': etiqueta + '-previa'}, esperados)
                hasta_listas = time.perf_counter() - inicio_escala
                instante, duracion, filas = medir(ruta, headers | {'X-B3-Corrida': etiqueta})
                archivo = f'{replicas}r-r{repeticion}.csv'
                with (salida / archivo).open('x', encoding='utf-8', newline='') as datos:
                    escritor = csv.writer(datos)
                    escritor.writerow(PETICION)
                    escritor.writerows(filas)

                backends = Counter(fila[4] for fila in filas if fila[2] == 200)
                print(f'{ahora()} | {etiqueta} | {len(filas)} solicitudes | {duracion:.3f} s | '
                      f'{len(filas) - backends.total()} errores | destinos 200: {dict(backends)}', flush=True)
                if set(backends) != esperados or backends_activos(replicas) != esperados:
                    raise ValueError(f'Participación de réplicas sin verificar. Evidencia parcial: {salida}.')
                corridas.writerow((replicas, repeticion, instante, archivo, CLIENTES, SOLICITUDES,
                                   f'{duracion:.6f}', f'{hasta_listas:.6f}', ' '.join(sorted(esperados))))
                indice.flush()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--id', type=int, required=True, help='ID de una postulación de prueba existente')
    parser.add_argument('--campana', required=True, help='Nombre único para data/b3')
    parser.add_argument('--ram-gib', required=True, type=float, help='Memoria RAM del equipo en GiB')
    args = parser.parse_args()
    if args.id < 1 or not 0 < args.ram_gib < float('inf') or not CAMPANA.fullmatch(args.campana):
        parser.error('Usa un ID positivo, RAM positiva y una campaña de hasta 48 caracteres a-z, 0-9, _ o -.')
    salida = ROOT / 'data' / 'b3' / args.campana
    if salida.exists():
        parser.error('La campaña ya existe. Usa otro nombre para conservar los datos originales.')
    try:
        ejecutar(args, salida)
    except (OSError, KeyError, ValueError, http.client.HTTPException, subprocess.CalledProcessError) as exc:
        parser.exit(1, f'B3 se detuvo: {exc}\n')
    print(f'Campaña completa: {salida.relative_to(ROOT)}')


if __name__ == '__main__':
    main()
