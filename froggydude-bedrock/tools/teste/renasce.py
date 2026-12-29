#!/usr/bin/env python3
"""renasce.py [log]: confere, tick a tick, o que a cena "renasce" gravou: nenhum pedaço atravessa o chão, nenhum pulo de um tick pro
outro, todos param antes da primeira puxada, e no fim cada um está na junta certa (a pose deitada do modelo inteiro)."""
import collections, json, math, re, sys
sys.path.insert(0, __file__.rsplit('/', 2)[0])
PX = 1.05 / 16
P = json.loads(re.search(r'PECAS = (.*);', open(__file__.rsplit('/', 3)[0] + '/build/bp/scripts/gerado.js').read()).group(1))


def gira(q, v):
    x, y, z, w = q
    t = [2 * (y * v[2] - z * v[1]), 2 * (z * v[0] - x * v[2]), 2 * (x * v[1] - y * v[0])]
    return [v[0] + w * t[0] + y * t[2] - z * t[1], v[1] + w * t[1] + z * t[0] - x * t[2], v[2] + w * t[2] + x * t[1] - y * t[0]]


def mundo(q):  # do espaço do osso pro mundo (o contrário de Renasce.manda)
    return (-q[2], -q[3], q[0], q[1])


cenas = collections.defaultdict(list)
for l in open(sys.argv[1] if len(sys.argv) > 1 else '/tmp/froggy-renasce.log'):
    if '[R] ' in l:
        d = json.loads(l.split('[R] ', 1)[1]); cenas[d['n']].append(d)
for nome, q in cenas.items():
    q = [f for f in q if len(f['p']) == 6]
    if not q:
        continue
    fundo, pulo, giro, parou = 9.0, (0, 0, 0), (0, 0, 0), [0] * 6
    for a, b in zip([None] + q, q):
        for i, p in enumerate(b['p']):
            r, h = mundo(p[3:]), [v * PX for v in P[i]['h']]
            for c in range(8):
                if i:  # a cabeça fica de cara enfiada 2 px no chão, como no Java (o modelo inteiro deita assim)
                    fundo = min(fundo, p[1] + gira(r, [h[k] * (1 if c >> k & 1 else -1) for k in range(3)])[1])
            if a:
                d = math.dist(p[:3], a['p'][i][:3]); g = math.degrees(2 * math.acos(min(1, abs(sum(x * y for x, y in zip(p[3:], a['p'][i][3:]))))))
                pulo, giro = max(pulo, (round(d, 3), i, b['t'])), max(giro, (round(g, 1), i, b['t']))
                if d > 0.002 and i and b['t'] < 160:
                    parou[i] = b['t']
    fim = q[-1]; yaw = math.radians(fim['s'][3]); o, s = fim['o'], fim['s']; erro = 0
    for i, p in enumerate(fim['p']):
        x, y, z = (v * PX for v in P[i]['c'])  # deitado de bruços: a altura vira "pra frente", a frente vira pra baixo
        frente, lado = (-math.sin(yaw), math.cos(yaw)), (math.cos(yaw), math.sin(yaw))
        certo = [s[0] + frente[0] * y - lado[0] * x, s[1] + 2 * PX + z, s[2] + frente[1] * y - lado[1] * x]
        if i:  # (a cabeça ainda está voltando da última mira)
            erro = max(erro, math.dist(certo, [o[k] + p[k] for k in range(3)]))
    corda = [f for f in q if f['c'] and f['c'][8] > 0]
    print(f"{nome}: {len(q)} ticks; canto mais fundo {fundo:.3f}; maior passo {pulo}; maior giro {giro}; pararam até o tick {max(parou)}; "
          f"erro na junta no fim {erro:.4f}; língua fora em {len(corda)} ticks, volta máxima {max((abs(f['c'][4]) for f in corda), default=0):.0f} graus")
