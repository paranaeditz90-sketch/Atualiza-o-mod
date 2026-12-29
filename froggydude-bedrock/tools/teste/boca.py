#!/usr/bin/env python3
"""O pedaço está mesmo na boca dele? Refaz o caminho do jogo (quadros do pacote pronto -> ossos -> mundo) e mede a distância até
onde o Java desenha o braço e a cabeça arrancados, com o corpo do jogador alinhado com a cabeça e torto."""
import json
import math
import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(RAIZ / 'tools'))
import golpe_final as g  # noqa: E402

A = json.loads((RAIZ / 'build/rp/animations/froggydude.animation.json').read_text())['animations']
OSSOS = json.loads((RAIZ / 'build/rp/models/entity/froggydude.geo.json').read_text())['minecraft:geometry'][0]['bones']
PIV = {b['name']: tuple(b['pivot']) for b in OSSOS}
DELE, DELA = A['animation.froggydude.finisher'], A['animation.froggydude.vitima_final']['bones']
CONTAS = {'sin': lambda x: math.sin(math.radians(x)), 'cos': lambda x: math.cos(math.radians(x)),
          'atan2': lambda y, x: math.degrees(math.atan2(y, x)), 'asin': lambda x: math.degrees(math.asin(x))}


def conta(x, torto):
    return x if not isinstance(x, str) else eval(re.sub(r'math\.', '', x.replace('q.target_y_rotation', f'({torto})')), {}, CONTAS)


def valor(osso, canal, t, torto, senao):
    q = DELA.get(osso, {}).get(canal)
    if q is None:
        return senao
    num = lambda v: [conta(x, torto) for x in v]  # noqa: E731
    return g.canal({k: {'pre': num(v['pre']), 'post': num(v['post'])} if isinstance(v, dict) else num(v) for k, v in q.items()}, t / 20)


ruim = 0
for torto in (0, 35, -50):
    for qual, (sai, some, nome) in g.HELD.items():
        erros, t = [], sai + 0.01
        while t < some - 0.02:
            m = g.mul(g.R('y', torto), g.S(g.GENTE / 16))
            for o in ('root', 'waist', 'body', nome):
                m = g.mul(m, g.osso(g.PIVO[o], g.PIVO.get(g.PAI.get(o)), valor(o, 'rotation', t, torto, (0, 0, 0)), valor(o, 'position', t, torto, (0, 0, 0)), valor(o, 'scale', t, torto, (1, 1, 1))))
            c = g.na_boca(g.cabeca_do_sapo(DELE, PIV, t), PIV['head'], t, qual)
            erros.append(max(math.dist([sum(m[i][k] * w[k] for k in range(4)) for i in range(3)], [sum(c[i][k] * w[k] for k in range(4)) for i in range(3)])
                             for w in ((4, 0, 0, 1), (0, -10, 0, 1), (0, 0, 4, 1), (0, 0, 0, 1))))
            t += 0.37
        print(f'corpo torto {torto:4d}: {nome:8s} erro médio {sum(erros) / len(erros):.4f}, pior {max(erros):.4f} (blocos)')
        ruim = max(ruim, max(erros))
sys.exit(ruim > 0.05)
