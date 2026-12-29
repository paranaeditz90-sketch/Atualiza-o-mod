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
CONTAS = {'sin': lambda x: math.sin(math.radians(x)), 'cos': lambda x: math.cos(math.radians(x)),
          'atan2': lambda y, x: math.degrees(math.atan2(y, x)), 'asin': lambda x: math.degrees(math.asin(x))}


def conta(x, torto):
    return x if not isinstance(x, str) else eval(re.sub(r'math\.', '', x.replace('q.target_y_rotation', f'({torto})')), {}, CONTAS)


def valor(dela, osso, canal, t, torto, senao):
    q = dela.get(osso, {}).get(canal)
    if q is None:
        return senao
    num = lambda v: [conta(x, torto) for x in v]  # noqa: E731
    if isinstance(q, list):
        return num(q)
    return g.canal({k: {'pre': num(v['pre']), 'post': num(v['post'])} if isinstance(v, dict) else num(v) for k, v in q.items()}, t / 20)


# cena: (o que ele faz, a pose dela, em que tick da tabela a cena começa, os pedaços, onde ele está, o tick que diz como o pedaço fica)
rasgo = {1: (g.RIP_AT, g.RIP_SOLTA, 'leftArm')}
CENAS = {
    'golpe final': ('finisher', 'vitima_final', 0, g.HELD, g.ONDE_SAPO, lambda t: t),
    'final sem o esquerdo': ('finisher_r', 'vitima_final_r', g.SEM_ESQUERDO, {k: v for k, v in g.HELD.items() if k > 1}, g.ONDE_SAPO, lambda t: t),
    'só a cabeça': ('finisher_h', 'vitima_final_h', g.SO_CABECA, {3: g.HELD[3]}, g.ONDE_SAPO, lambda t: t),
    'arranca, quem olha': ('arm_rip', 'vitima_braco', 0, rasgo, -g.RIP_LONGE, lambda t: g.RIP_L),
    'arranca, a vítima': ('arm_rip', 'vitima_braco_eu', 0, rasgo, -g.RIP_LONGE, lambda t: g.RIP_L),
}
ruim = 0
for cena, (faz, pose, de, pedacos, onde, como) in CENAS.items():
    dele, dela = A['animation.froggydude.' + faz], A['animation.froggydude.' + pose]['bones']
    for torto in (0, 35, -50):
        for qual, (sai, some, nome) in pedacos.items():
            erros, t = [], sai + 0.01
            while t < some - 0.02:
                m = g.mul(g.R('y', torto), g.S(g.GENTE / 16))
                for o in ('root', 'waist', 'body', nome):
                    v = lambda c, senao: valor(dela, o, c, t - de, torto, senao)  # noqa: B023, E731
                    m = g.mul(m, g.osso(g.PIVO[o], g.PIVO.get(g.PAI.get(o)), v('rotation', (0, 0, 0)), v('position', (0, 0, 0)), v('scale', (1, 1, 1))))
                c = g.na_boca(g.cabeca_do_sapo(dele, PIV, t - de, onde), PIV['head'], como(t), qual)
                erros.append(max(math.dist([sum(m[i][k] * w[k] for k in range(4)) for i in range(3)], [sum(c[i][k] * w[k] for k in range(4)) for i in range(3)])
                                 for w in ((4, 0, 0, 1), (0, -10, 0, 1), (0, 0, 4, 1), (0, 0, 0, 1))))
                t += 0.37
            print(f'{cena:22s} corpo torto {torto:4d}: {nome:8s} erro médio {sum(erros) / len(erros):.4f}, pior {max(erros):.4f} (blocos)')
            ruim = max(ruim, max(erros))
sys.exit(ruim > 0.05)
