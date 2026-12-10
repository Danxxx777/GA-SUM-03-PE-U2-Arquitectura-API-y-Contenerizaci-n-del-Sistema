import csv
from collections import defaultdict
from decimal import Decimal
from pathlib import Path
from statistics import mean


ROOT = Path(__file__).resolve().parents[1]
METRICS = {
    'image_size': ('Tamaño', 'MB', Decimal(1_000_000)),
    'build_no_cache': ('Construcción sin caché', 's', Decimal(1)),
    'build_cached_change': ('Reconstrucción con caché', 's', Decimal(1)),
    'startup_healthy': ('Arranque hasta saludable', 's', Decimal(1)),
}
VARIANTS = {'multi': 'Multietapa', 'single': 'Una etapa'}


def read_measurements(path):
    groups = defaultdict(dict)
    with path.open(encoding='utf-8-sig', newline='') as stream:
        for row in csv.DictReader(stream):
            if row['status'] != 'ok':
                continue
            key = row['metric'], row['variant']
            repetition = int(row['repetition'])
            if repetition in groups[key]:
                raise ValueError(f'Repetición duplicada: {key}, {repetition}')
            groups[key][repetition] = Decimal(row['value'])
    expected = {(metric, variant) for metric in METRICS for variant in VARIANTS}
    if set(groups) != expected or any(set(rows) != {1, 2, 3} for rows in groups.values()):
        raise ValueError('Se requieren tres repeticiones válidas por variante y métrica.')
    return groups


def render(groups):
    def number(value):
        return f'{value:.2f}'.replace('.', ',')

    lines = [r'\begin{center}', r'\small', r'\begin{tabular}{|l|l|r|r|r|r|}', r'\hline',
             r'Métrica & Variante & R1 & R2 & R3 & Media \\ \hline']
    panels = []
    for metric, (label, unit, divisor) in METRICS.items():
        averages = {}
        for variant, name in VARIANTS.items():
            values = [groups[metric, variant][i] / divisor for i in (1, 2, 3)]
            averages[name] = mean(values)
            cells = [f'{label} ({unit})', name, *(number(v) for v in values), number(averages[name])]
            lines.append(' & '.join(cells) + r' \\ \hline')
        panels.append(r'\textbf{' + f'{label} ({unit})' + r'}\par')
        for name, average in averages.items():
            width = 45 * average / max(averages.values())
            panels.append(r'\noindent\makebox[22mm][l]{' + name + r'}\rule{' +
                          f'{width:.2f}' + r'mm}{1.5mm}\enspace ' + number(average) + r'\par')
        panels.append(r'\smallskip')
    lines += [r'\end{tabular}', r'\par\smallskip Tabla B1. Mediciones por repetición.',
              r'\end{center}', r'\begin{center}\small',
              r'\textbf{Figura B1. Media de tres corridas por variante}', r'\end{center}',
              r'\noindent Cada panel tiene su propia escala, desde cero hasta la mayor media de esa métrica.\par',
              r'\smallskip', *panels]
    return '\n'.join(lines) + '\n'


if __name__ == '__main__':
    measurements = read_measurements(ROOT / 'data/b1.csv')
    output = ROOT / 'docs/figuras/b1-resultados.tex'
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text(render(measurements), encoding='utf-8')
    print(output.relative_to(ROOT))
