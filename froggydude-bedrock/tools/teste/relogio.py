#!/usr/bin/env python3
"""Em cada tick de cada golpe: a pose que o Java desenha x a que o Bedrock desenha (graus e pixels, osso por osso)."""
import json
from pathlib import Path
A = Path(__file__).resolve().parents[2]
J = json.loads((A.parent / 'froggydude-mod/src/main/resources/assets/froggydude/animations/froggydude.animation.json').read_text())['animations']
B = json.loads((A / 'build/rp/animations/froggydude.animation.json').read_text())['animations']


def em(q, t):
    v = sorted((float(k), x) for k, x in q.items())
    ini, fim = (lambda x: x['post'] if isinstance(x, dict) else x), (lambda x: x['pre'] if isinstance(x, dict) else x)
    # dois quadros no mesmo instante no arquivo do Java: antes vale o 1º, depois o 2º
    if t <= v[0][0]:
        return ini(v[0][1])
    for (a, x), (b, y) in zip(v, v[1:]):
        if a <= t < b:
            k = (t - a) / (b - a)
            return [m + (n - m) * k for m, n in zip(ini(x), fim(y))]
    return ini(v[-1][1])


def difere(n, tj, tb):
    pior = (0, '')
    for osso, ch in J[n]['bones'].items():
        for c, q in ch.items():
            x, y = em(q, tj), em(B['animation.froggydude.' + n]['bones'][osso][c], tb)
            for m, k in zip(x, y):
                d = abs(m - k)
                if c == 'rotation':
                    d = min(d % 360, 360 - d % 360)
                pior = max(pior, (d, f'{osso}.{c}'))
    return pior


ruim = 0
for n, a in J.items():
    if n.endswith('_ext') or n == 'tongue_hidden':
        continue
    L, Lb = a['animation_length'], B['animation.froggydude.' + n]['animation_length']
    pior, onde = (0, ''), 0
    volta = B['animation.froggydude.' + n]['loop'] is True
    for idade in range(3, 140 if volta else int(L * 20) + 8):  # antes do 3 as duas ainda misturam com a pose anterior
        s = idade / 20
        if n == 'smash':
            tj, tb = ((idade - 5) * 2 + 5) % 10 / 20, (s * 2) % Lb
        elif n in ('pin_hold', 'feed_mob'):
            tj, tb = ((idade - 3) % 7) / 20, s % Lb
        elif n in ('finisher', 'finisher_r', 'head_grab'):
            tj, tb = min(s, L), min(s, Lb)  # no relógio da cena, sem esperar a mistura
        elif volta:
            continue  # andar, correr, parado: não têm hora marcada
        else:
            tj, tb = min(s - 0.15, L), min(s, Lb)
        d = difere(n, tj, tb)
        if d[0] > pior[0]:
            pior, onde = d, idade
    if pior[0] > 0.6:
        ruim += 1
        print(f'{n}: {pior[0]:.1f} em {pior[1]} no tick {onde}')
print('poses fora do relógio do Java:', ruim)
