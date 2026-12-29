"""O golpe final (a decapitação) no Bedrock: a tabela, a vítima se debatendo e os pedaços na boca dele.

No Java o cliente desenha o braço e a cabeça arrancados, com a skin da vítima, dentro da boca do FroggyDude
(FroggydudeRenderer.drawFinisherPart). No Bedrock nenhuma entidade pode usar a skin de um jogador. Saída: o pedaço na boca é o
PRÓPRIO osso do corpo dela, levado até lá. Os dois ficam parados e as duas animações são conhecidas, então dá pra calcular
quadro a quadro onde a boca está e que giro/posição/tamanho o osso precisa ter.

Fontes no Java: entity/Finisher (tempos e lugares), client/cutscene/VictimRender.Thrash (a vítima se debatendo),
client/cutscene/Stumps (os tocos), client/FroggydudeRenderer.drawFinisherPart (o pedaço na boca).

As contas usam o mesmo referencial do visualizador (tools/ver/cena.js): x do modelo espelhado, frente em -z, em pixels.
"""
import math

# ---- entity/Finisher.java (ticks)
BITE_L, RIP_L, CUT_1, GONE_L = 20, 32, 66, 64
RIP_R, GONE_R = 92, 120
BITE_H, RIP_H, SWALLOW, END = 163, 169, 228, 232
GULPS = {1: ((37, 46), (50, 60)), 2: ((94, 102), (110, 118)), 3: ((215, 219), (222, SWALLOW))}
STEPS = {1: (0, 0.5, 1), 2: (0, 0.5, 1), 3: (0, 0.45, 1)}
BOCA = (0.0, 26.0, -4.5)           # FroggydudeRenderer.MOUTH_Y / MOUTH_Z
SAPO, GENTE = 1.05, 0.9375         # o tamanho de cada modelo
ONDE_SAPO = -0.2                   # Finisher.froggySpot: ele em pé por cima do quadril dela
PIVO = {'root': (0, 0, 0), 'waist': (0, 12, 0), 'body': (0, 24, 0), 'head': (0, 24, 0), 'leftArm': (5, 22, 0), 'rightArm': (-5, 22, 0)}
PAI = {'waist': 'root', 'body': 'waist', 'head': 'body', 'leftArm': 'body', 'rightArm': 'body'}


# ---- matrizes 4x4 (listas de linhas)
def mul(*ms):
    r = ms[0]
    for m in ms[1:]:
        r = [[sum(r[i][k] * m[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
    return r


def T(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def S(x, y=None, z=None):
    return [[x, 0, 0, 0], [0, x if y is None else y, 0, 0], [0, 0, x if z is None else z, 0], [0, 0, 0, 1]]


def R(eixo, graus):
    c, s = math.cos(math.radians(graus)), math.sin(math.radians(graus))
    return {'x': [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]],
            'y': [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]],
            'z': [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]}[eixo]


def inv(m):
    """Inversa de uma transformação afim."""
    a = [linha[:3] for linha in m[:3]]
    cof = [[a[(j + 1) % 3][(i + 1) % 3] * a[(j + 2) % 3][(i + 2) % 3] - a[(j + 1) % 3][(i + 2) % 3] * a[(j + 2) % 3][(i + 1) % 3]
            for j in range(3)] for i in range(3)]
    d = sum(a[0][k] * cof[k][0] for k in range(3))
    b = [[cof[i][j] / d for j in range(3)] for i in range(3)]
    t = [-sum(b[i][k] * m[k][3] for k in range(3)) for i in range(3)]
    return [b[0] + [t[0]], b[1] + [t[1]], b[2] + [t[2]], [0, 0, 0, 1]]


def osso(pivo, pai, rot=(0, 0, 0), pos=(0, 0, 0), tam=(1, 1, 1)):
    """A matriz de um osso do Bedrock dentro do pai (a mesma conta do Boneco.pose do visualizador)."""
    q = pai or (0, 0, 0)
    return mul(T(-(pivo[0] - q[0]) - pos[0], pivo[1] - q[1] + pos[1], pivo[2] - q[2] + pos[2]),
               R('z', rot[2]), R('y', -rot[1]), R('x', -rot[0]), S(*tam))


def desmonta(m, pivo, pai, antes):
    """O contrário de osso(): (giro, posição, tamanho) que dão a matriz m. "antes" = o giro do quadro anterior (sem dar a volta)."""
    tam = [math.sqrt(sum(m[i][j] ** 2 for i in range(3))) for j in range(3)]
    r = [[m[i][j] / tam[j] for j in range(3)] for i in range(3)]
    for a, b in ((0, 1), (0, 2), (1, 2)):  # tem que ser giro x tamanho, sem entortar
        assert abs(sum(r[i][a] * r[i][b] for i in range(3))) < 1e-6
    b = math.degrees(math.asin(max(-1.0, min(1.0, -r[2][0]))))
    a = math.degrees(math.atan2(r[2][1], r[2][2]))
    c = math.degrees(math.atan2(r[1][0], r[0][0]))
    # a mesma pose tem duas escritas; fica a mais perto da de antes
    opcoes = []
    for x, y, z in ((a, b, c), (a + 180, 180 - b, c + 180)):
        e = [-x, -y, z]
        opcoes.append([v + 360 * round((w - v) / 360) for v, w in zip(e, antes)])
    rot = min(opcoes, key=lambda e: sum((v - w) ** 2 for v, w in zip(e, antes)))
    q = pai or (0, 0, 0)
    pos = [-(m[0][3] + (pivo[0] - q[0])), m[1][3] - (pivo[1] - q[1]), m[2][3] - (pivo[2] - q[2])]
    return rot, pos, tam


def canal(q, t):
    """O valor de um canal (números ou quadros com pre/post) no instante t, em segundos."""
    if isinstance(q, list):
        return q
    v = sorted((float(k), x) for k, x in q.items())
    pre = lambda x: x['pre'] if isinstance(x, dict) else x    # noqa: E731
    pos = lambda x: x['post'] if isinstance(x, dict) else x   # noqa: E731
    if t <= v[0][0]:
        return pos(v[0][1])
    for (a, x), (b, y) in zip(v, v[1:]):
        if t < b:
            k = (t - a) / (b - a)
            return [m + (n - m) * k for m, n in zip(pos(x), pre(y))]
    return pos(v[-1][1])


# ---------------------------------------------------------------- a vítima se debatendo (VictimRender.Thrash)

HZ = math.pi * 2 / 20


def balanco(f):
    s = math.sin(f)
    return math.copysign(abs(s) ** 0.6, s)


def debate(t):
    """No tick t: giro e queixo da cabeça, rolar, escorregar, pular e o balanço das pernas."""
    forca = max(0.0, 0.5 * (1 - (t - RIP_H) / 50)) if t >= RIP_H else 0.9 if t < BITE_L else 1.0
    f = min(t, BITE_L) * 2.4 * HZ + min(max(t - BITE_L, 0), CUT_1 - BITE_L) * 3.2 * HZ + max(t - CUT_1, 0) * 2.75 * HZ
    forca *= 1 + 0.12 * math.sin(t * 0.21)
    cab = 0.3 if t >= BITE_H else 1.0
    return {'giro': forca * cab * 45 * balanco(f), 'queixo': forca * cab * 10 * balanco(f + 1.2), 'rola': forca * 6 * balanco(f - 0.6),
            'lado': forca * 0.035 * balanco(f - 0.3), 'pulo': forca * 0.03 * abs(math.cos(f)), 'f': f, 'pernas': forca * 0.2}


def comido(t, qual):
    r = 0.0
    for i, (a, b) in enumerate(GULPS[qual]):
        if t >= a:
            k = min(1.0, max(0.0, (t - a) / (b - a)))
            r = STEPS[qual][i] + (STEPS[qual][i + 1] - STEPS[qual][i]) * k
    return r


# ---------------------------------------------------------------- as transformações, com a vítima em (0,0,0) e a cabeça pra +z

def raiz(t):
    """Giro e posição do osso raiz dela: deitada de costas, a cabeça pra longe dele, pés em A - 0,9H."""
    d, px = debate(t), 16 / GENTE
    # o lado esquerdo dela é -x aqui; rolar é em volta do próprio comprimento (z)
    m = mul(T(-d['lado'] * px, (0.14 + d['pulo']) * px, 0), R('z', d['rola']), T(0, 0, -0.9 * px), R('x', 90))
    rot, pos, _ = desmonta(m, PIVO['root'], None, (-90, 0, 0))
    return rot, pos


def cabeca_do_sapo(anim, pivos, t, onde=ONDE_SAPO):
    """Onde está o osso da cabeça dele (em blocos), pela animação já convertida pro Bedrock."""
    m = mul(T(0, 0, onde), R('y', 180), S(SAPO / 16))
    antes = None
    for n in ('root', 'waist', 'body', 'head'):
        c = anim['bones'].get(n, {})
        rot = canal(c['rotation'], t / 20) if 'rotation' in c else (0, 0, 0)
        pos = canal(c['position'], t / 20) if 'position' in c else (0, 0, 0)
        m = mul(m, osso(pivos[n], antes, rot, pos))
        antes = pivos[n]
    return m


def na_boca(cab, pivo_cab, t, qual):
    """drawFinisherPart: a matriz (px do pedaço, em volta do pivô dele -> blocos)."""
    f = S(-1, -1, 1)
    m = mul(cab, T(*[a - b for a, b in zip(BOCA, pivo_cab)]), S(1 / SAPO))
    e = comido(t, qual)
    k = max(0.02, 1 - e)
    if qual == 3:
        amp = 0.25 if t < RIP_H + 12 else 0.4 if t >= GULPS[3][0][0] else 1.0
        w, lado = t * math.pi / 2, 0.25 + 0.75 * k
        r = mul(R('x', 90 + math.sin(w + 1) * 12 * amp), R('y', 180 + math.sin(w + 0.6) * 25 * amp))
        if e > 0:
            r = mul(r, T(0, 3 * e, 0), S(lado, k, lado))
        r = mul(r, T(0, 1.5, 0))
    else:
        cx = 1.0 if qual == 1 else -1.0
        r = mul(R('z', 90 if qual == 1 else -90), R('x', 8), S(0.9 + 0.1 * k, k, 0.9 + 0.1 * k), T(-cx, -4, 0))
    return mul(m, f, r, f)


def erro(m, rot, pos, tam, pivo, pai):
    """Quanto (px) a pose dos quadros foge da certa, medido nas pontas de uma caixa do tamanho do pedaço."""
    q = osso(pivo, pai, rot, pos, tam)
    pior = 0.0
    for v in ((4, 0, 0, 1), (0, -10, 0, 1), (0, 0, 4, 1), (0, 0, 0, 1)):
        pior = max(pior, math.dist([sum(q[i][k] * v[k] for k in range(4)) for i in range(3)], [sum(m[i][k] * v[k] for k in range(4)) for i in range(3)]))
    return pior


def amacia(certo, de, ate, pivo, pai, passo=0.5, folga=0.35):
    """Quadros de um trecho: a cada meio tick e, onde a linha reta entre dois giros passa longe da pose certa, no meio também."""
    saida, antes, t = {}, (0, 0, 0), float(de)
    saida[t] = desmonta(certo(t), pivo, pai, antes)

    def liga(a, b, fundo):
        saida[b] = desmonta(certo(b), pivo, pai, saida[a][0])
        m = (a + b) / 2
        meio = [[(x + y) / 2 for x, y in zip(p, q)] for p, q in zip(saida[a], saida[b])]
        if fundo < 6 and erro(certo(m), *meio, pivo, pai) > folga:
            del saida[b]
            liga(a, m, fundo + 1)
            liga(m, b, fundo + 1)
    while t < ate - 1e-6:
        liga(t, min(ate, t + passo), 0)
        t += passo
    return dict(sorted(saida.items()))


def n3(v):
    return [round(x, 3) + 0.0 for x in v]


def chave(t):
    return f'{t / 20:.5f}'.rstrip('0').rstrip('.') or '0'


def vira_junto(rot, pos):
    """
    O corpo do jogador atrasa atrás da cabeça (até 50 graus) e a cabeça é o que o cérebro vira exato: soma o giro dela por fora.
    rot = (-90, 0, rolar). Girar o conjunto não é só somar no Y, porque o jogo aplica Z, Y, X nessa ordem: é a conta desfeita.
    """
    y = 'q.target_y_rotation'
    x, a, z = n3(pos)
    assert abs(rot[0] + 90) < 1e-6 and abs(rot[1]) < 1e-6
    sr, cr = f'{math.sin(math.radians(rot[2])):.4f}', f'{math.cos(math.radians(rot[2])):.4f}'
    return ([f'-90+math.atan2({sr}*math.sin({y}),math.cos({y}))', f'math.asin({cr}*math.sin({y}))', f'math.atan2({sr},{cr}*math.cos({y}))'],
            [f'{x:g}*math.cos({y})+({z:g})*math.sin({y})', a, f'{z:g}*math.cos({y})-({x:g})*math.sin({y})'])


HELD = {1: (RIP_L, GONE_L, 'leftArm'), 2: (RIP_R, GONE_R, 'rightArm'), 3: (RIP_H, SWALLOW, 'head')}


SEM_ESQUERDO = 60                  # Finisher.SKIP: a língua já tinha arrancado o braço esquerdo, a cena começa no direito


def anima(finisher, pivos, de=0, so_cabeca=False):
    """As três animações: a da vítima (no corpo do jogador), a dos tocos (na segunda geometria do sapo) e a da vítima pra quem
    desligou o gore (se debate igual, mas nada sai dela). `de` = em que tick da tabela a cena começa. `so_cabeca` = os braços ficam."""
    chave = lambda t: f'{(t - de) / 20:.5f}'.rstrip('0').rstrip('.') or '0'  # noqa: E731
    rr, rp, cab, pd, pe, bd, be = {}, {}, {}, {}, {}, {}, {}
    casa = {}
    for t in range(de, END + 1):
        d, k = debate(t), chave(t)
        rot, pos = raiz(t)
        casa[t] = (rot, pos)
        rr[k], rp[k] = vira_junto(rot, pos)
        cab[k] = n3((d['queixo'], d['giro'], 0))
        # o balanço de andar do modelo (HumanoidModel.setupAnim), no compasso dela
        g = math.degrees(d['pernas'])
        pd[k], pe[k] = n3((math.cos(d['f']) * 1.4 * g, 0, 0)), n3((-math.cos(d['f']) * 1.4 * g, 0, 0))
        bd[k], be[k] = n3((-math.cos(d['f']) * g, 0, 2.9)), n3((math.cos(d['f']) * g, 0, -2.9))
    ossos = {'root': {'rotation': rr, 'position': rp}, 'head': {'rotation': cab}, 'leftArm': {'rotation': be}, 'rightArm': {'rotation': bd},
             'leftLeg': {'rotation': pe}, 'rightLeg': {'rotation': pd}}
    inteira = {n: dict(c) for n, c in ossos.items()}
    tocos = {'toco_corpo': {'rotation': {}, 'position': {}}}
    do_sapo = inv(mul(T(0, 0, ONDE_SAPO), R('y', 180), S(SAPO / 16)))

    def corpo(t):  # a raiz como o jogo vai ver: em linha reta entre um tick e outro
        a, b = casa[int(t)], casa[min(END, int(t) + 1)]
        k = t - int(t)
        rot, pos = ([x + (y - x) * k for x, y in zip(a[i], b[i])] for i in (0, 1))
        return mul(S(GENTE / 16), osso(PIVO['root'], None, rot, pos))

    for t in range(de, END + 1):
        m = mul(do_sapo, corpo(t))
        rot, pos, _ = desmonta(m, (0, 0, 0), None, (-90, 180, 0) if t == de else ultimo)
        ultimo = rot
        tocos['toco_corpo']['rotation'][chave(t)], tocos['toco_corpo']['position'][chave(t)] = n3(rot), n3(pos)
    for qual, (sai, some, nome) in HELD.items():
        o = ossos[nome]
        if so_cabeca and qual != 3:
            tocos[f'toco_{nome}'] = tocos['toco_ombro_' + ('e' if qual == 1 else 'd')] = {'scale': [0, 0, 0]}
            continue
        if sai < de:  # já não tinha: nem o braço, nem o pedaço na boca dele, e o toco aparece desde o começo
            o['scale'] = ossos.setdefault('leftItem', {})['scale'] = [0, 0, 0]
            tocos[f'toco_{nome}'], tocos['toco_ombro_e'] = {'scale': [0, 0, 0]}, {'scale': [1, 1, 1]}
            continue
        r = {k: v for k, v in o['rotation'].items() if float(k) < (sai - de) / 20}
        p, s = {'0': [0, 0, 0]}, {'0': [1, 1, 1]}
        tr, tp, ts = {}, {}, {'0': [0, 0, 0]}
        def certo(t):
            alvo = na_boca(cabeca_do_sapo(finisher, pivos, t - de), pivos['head'], t, qual)
            tronco = mul(corpo(t), osso(PIVO['waist'], PIVO['root']), osso(PIVO['body'], PIVO['waist']))
            return mul(inv(tronco), alvo), mul(do_sapo, alvo)
        x, y = amacia(lambda t: certo(t)[0], sai, some, PIVO[nome], PIVO['body']), amacia(lambda t: certo(t)[1], sai, some, PIVO[nome], None)
        solto = canal(o['rotation'], (sai - de) / 20)
        for t, (rot, pos, tam) in x.items():
            r[chave(t)], p[chave(t)], s[chave(t)] = n3(rot), n3(pos), n3(tam)
        for t, (rot, pos, tam) in y.items():
            tr[chave(t)], tp[chave(t)], ts[chave(t)] = n3(rot), n3(pos), n3(tam)
        k = chave(sai)  # arrancou: o osso salta do ombro pra boca
        r[k], p[k], s[k] = {'pre': n3(solto), 'post': r[k]}, {'pre': [0, 0, 0], 'post': p[k]}, {'pre': [1, 1, 1], 'post': s[k]}
        ts[k] = {'pre': [0, 0, 0], 'post': ts[k]}
        fim = chave(some)
        s[fim], ts[fim] = {'pre': s[fim], 'post': [0, 0, 0]}, {'pre': ts[fim], 'post': [0, 0, 0]}
        ossos[nome] = {'rotation': r, 'position': p, 'scale': s}
        tocos[f'toco_{nome}'] = {'rotation': tr, 'position': tp, 'scale': ts}
        # o que ela segurava some com o braço
        if nome != 'head':
            ossos[nome.replace('Arm', 'Item')] = {'scale': {'0': [1, 1, 1], chave(sai): {'pre': [1, 1, 1], 'post': [0, 0, 0]}}}
        # e o toco no corpo aparece
        tocos[f'toco_{ {1: "ombro_e", 2: "ombro_d", 3: "pescoco"}[qual]}'] = {'scale': {'0': [0, 0, 0], chave(sai): {'pre': [0, 0, 0], 'post': [1, 1, 1]}}}
    base = {'loop': 'hold_on_last_frame', 'animation_length': (END - de) / 20}
    return {**base, 'override_previous_animation': True, 'bones': ossos}, {**base, 'bones': tocos}, {**base, 'override_previous_animation': True, 'bones': inteira}


SO_CABECA = 158 - 16               # Finisher.HEAD_FROM (BEND_H - 16): a cutscene da cabeça falhou, a cena começa quando ele abaixa pra ela


def corta(a, de):
    """A mesma animação começando no tick `de`."""
    s = de / 20
    return {**a, 'animation_length': round(a['animation_length'] - s, 5), 'bones': {o: {
        c: {'0': n3(canal(q, s)), **{f'{float(t) - s:.5f}'.rstrip('0').rstrip('.'): v for t, v in q.items() if float(t) > s + 1e-6}} if isinstance(q, dict) else q
        for c, q in ch.items()} for o, ch in a['bones'].items()}}


# ---------------------------------------------------------------- com a cabeça presa na boca dele (HeadGrab, VictimRender.Thrash.grab)

CRAVA, JANELA, LADO, SOBE = 17.0, 84, 1.8, 10.0


def sacode(t):
    """Pra que lado a boca dele está, de -1 a 1 (HeadGrab.shake): os picos são os quadros da animação dele."""
    if t <= CRAVA:
        return 0.0
    u = (t - CRAVA) / LADO - 0.5
    if u < 0:
        return (t - CRAVA) / (LADO * 0.5)
    k = math.floor(u)
    return (1 if k % 2 == 0 else -1) * (1 - 2 * (u - k))


def torto_junto(m, pos):
    """O mesmo que vira_junto, pra um giro qualquer m (3x3): Ry(giro da cabeça) x m, nos três ângulos do osso."""
    y = 'q.target_y_rotation'
    f = lambda a, b: f'({a:.4f}*math.cos({y}){-b:+.4f}*math.sin({y}))'  # noqa: E731  (o giro do jogo é o contrário do das matrizes daqui)
    g = lambda a, b: f'({b:.4f}*math.cos({y}){a:+.4f}*math.sin({y}))'  # noqa: E731
    x, a, z = n3(pos)
    return ([f'-math.atan2({g(m[0][1], m[2][1])},{g(m[0][2], m[2][2])})', f'math.asin({g(m[0][0], m[2][0])})',
             f'math.atan2({m[1][0]:.4f},{f(m[0][0], m[2][0])})'],
            [f'{x:g}*math.cos({y})+({z:g})*math.sin({y})', a, f'{z:g}*math.cos({y})-({x:g})*math.sin({y})'])


def presa_na_boca():
    """Deitada embaixo dele, se debatendo; dos 17 ticks em diante os dentes dele estão na cabeça dela: tomba, torce e sobe junto."""
    px, o = 16 / GENTE, {n: {} for n in ('rr', 'rp', 'cab', 'pd', 'pe', 'bd', 'be')}
    tempos = sorted({float(t) for t in range(JANELA + 30)} | {round(CRAVA + LADO * (k + 0.5), 3) for k in range(60) if CRAVA + LADO * (k + 0.5) < JANELA + 29})
    for t in tempos:
        d, k = debate(t), chave(t)
        s, entra = sacode(t), min(1.0, max(0.0, (t - CRAVA) / 3))
        alto = 0.0 if t <= CRAVA else 0.5 - 0.5 * math.cos(2 * math.pi * (t - CRAVA) / SOBE)
        vai = lambda a, b: a + (b - a) * entra  # noqa: E731
        giro, queixo, tomba = vai(d['giro'], 18 * s), vai(d['queixo'], 12 + 16 * alto), 36 * s * entra
        m = mul(T(-(d['lado'] + 0.05 * s * entra) * px, (0.14 + d['pulo']) * px, 0), R('z', d['rola'] + 8 * s * entra), T(0, 0, -0.9 * px),
                R('x', -(4 + 11 * alto) * entra), R('x', 90))
        o['rr'][k], o['rp'][k] = torto_junto(m, desmonta(m, PIVO['root'], None, (-90, 0, 0))[1])
        o['cab'][k] = n3((queixo, giro, tomba))
        g = math.degrees(d['pernas'])
        o['pd'][k], o['pe'][k] = n3((math.cos(d['f']) * 1.4 * g, 0, 0)), n3((-math.cos(d['f']) * 1.4 * g, 0, 0))
        o['bd'][k], o['be'][k] = n3((-math.cos(d['f']) * g, 0, 2.9)), n3((math.cos(d['f']) * g, 0, -2.9))
    return {'loop': 'hold_on_last_frame', 'animation_length': (JANELA + 29) / 20, 'override_previous_animation': True, 'bones': {
        'root': {'rotation': o['rr'], 'position': o['rp']}, 'head': {'rotation': o['cab']}, 'leftArm': {'rotation': o['be']}, 'rightArm': {'rotation': o['bd']},
        'leftLeg': {'rotation': o['pe']}, 'rightLeg': {'rotation': o['pd']}}}


# ---------------------------------------------------------------- arrancando o braço (FroggyCombatGoal.runArmRip)

RIP_AT, RIP_SOLTA, RIP_LONGE = 22, 32, 1.5
DEITADA = ((-90, 0, 0), (0, 2, -26))  # a vitima_deitada do build.py: de costas, os pés pra ele


def arranca(arm_rip, pivos):
    """
    Ele crava no ombro e arranca: do tick 22 ao 32 (quando larga) o braço DELA, com a skin dela, atravessado na boca dele; depois quem
    aparece é o braço de sangue (braco_geo), que ele come longe dela. Três animações: a de quem olha, a da própria vítima (a mesma, com
    o corpo embaixo do chão: ela não se vê) e a do toco na ponta do braço, no sapo.
    """
    def pose(fundo):
        rot, pos = DEITADA[0], (DEITADA[1][0], DEITADA[1][1] - fundo, DEITADA[1][2])
        rr, rp = vira_junto(rot, pos)
        tronco = mul(S(GENTE / 16), osso(PIVO['root'], None, rot, pos), osso(PIVO['waist'], PIVO['root']), osso(PIVO['body'], PIVO['waist']))
        bate = lambda t, lado: n3((-10 + lado * math.sin(math.radians(t / 20 * 720)) * 14, 0, -38 * lado))  # noqa: E731
        anda = lambda t, lado: n3((lado * math.sin(math.radians(t / 20 * 720 + 90)) * 10, 0, -7 * lado))  # noqa: E731
        ticks = range(RIP_SOLTA + 9)
        o = {'root': {'rotation': rr, 'position': rp}, 'head': {'rotation': [0, 0, 0]},
             'rightArm': {'rotation': {chave(t): bate(t, -1) for t in ticks}},
             'leftLeg': {'rotation': {chave(t): anda(t, 1) for t in ticks}}, 'rightLeg': {'rotation': {chave(t): anda(t, -1) for t in ticks}}}
        r, p, s = {chave(t): bate(t, 1) for t in range(RIP_AT)}, {'0': [0, 0, 0]}, {'0': [1, 1, 1]}
        alvo = lambda t: na_boca(cabeca_do_sapo(arm_rip, pivos, t, -RIP_LONGE), pivos['head'], RIP_L, 1)  # noqa: E731
        for t, (rot, pos, tam) in amacia(lambda t: mul(inv(tronco), alvo(t)), RIP_AT, RIP_SOLTA + 8, PIVO['leftArm'], PIVO['body']).items():
            r[chave(t)], p[chave(t)], s[chave(t)] = n3(rot), n3(pos), n3(tam)
        k = chave(RIP_AT)
        r[k], p[k], s[k] = {'pre': bate(RIP_AT, 1), 'post': r[k]}, {'pre': [0, 0, 0], 'post': p[k]}, {'pre': [1, 1, 1], 'post': s[k]}
        o['leftArm'] = {'rotation': r, 'position': p, 'scale': s}
        o['leftItem'] = {'scale': {'0': [1, 1, 1], k: {'pre': [1, 1, 1], 'post': [0, 0, 0]}}}
        return {'loop': 'hold_on_last_frame', 'animation_length': (RIP_SOLTA + 8) / 20, 'override_previous_animation': True, 'bones': o}, alvo
    dela, alvo = pose(0)
    do_sapo = inv(mul(T(0, 0, -RIP_LONGE), R('y', 180), S(SAPO / 16)))
    r, p, s, k = {}, {}, {'0': [0, 0, 0]}, chave(RIP_AT)
    for t, (rot, pos, tam) in amacia(lambda t: mul(do_sapo, alvo(t)), RIP_AT, RIP_SOLTA, PIVO['leftArm'], None).items():
        r[chave(t)], p[chave(t)], s[chave(t)] = n3(rot), n3(pos), n3(tam)
    s[k] = {'pre': [0, 0, 0], 'post': s[k]}
    fim = chave(RIP_SOLTA)
    s[fim] = {'pre': s[fim], 'post': [0, 0, 0]}
    fora = {f'toco_{n}': {'scale': [0, 0, 0]} for n in ('ombro_e', 'ombro_d', 'pescoco', 'rightArm', 'head')}
    return dela, pose(80)[0], {'loop': 'hold_on_last_frame', 'animation_length': (RIP_SOLTA + 8) / 20,
                               'bones': {**fora, 'toco_leftArm': {'rotation': r, 'position': p, 'scale': s}}}


def braco_geo(corpo):
    """
    O braço que ele come (FroggydudeRenderer.drawHeldArm), atravessado na boca. Nenhum bicho do Bedrock pode usar a skin de um jogador:
    este é um braço genérico, encharcado de sangue. 12 fatias de 1 px, do ombro à mão, cada uma com a carne nas pontas: comido, somem
    as da mão e o resto volta pro meio da boca (anima_braco).
    """
    ossos = [{k: v for k, v in b.items() if k != 'cubes'} for b in corpo['bones'] if b['name'] in ('root', 'waist', 'body', 'head')]
    x, y, z = BOCA
    ossos.append({'name': 'braco', 'parent': 'head', 'pivot': [x, y, z]})
    lado = lambda c, i: {'uv': [i, c * 4], 'uv_size': [1, 4]}  # noqa: E731
    carne = {'uv': [12, 0], 'uv_size': [4, 4]}
    for i in range(12):
        ossos.append({'name': f'fatia{i}', 'parent': 'braco', 'pivot': [6 - i, y, z], 'cubes': [{
            'origin': [5 - i, y - 2, z - 2], 'size': [1, 4, 4],
            'uv': {'north': lado(0, i), 'up': lado(1, i), 'south': lado(2, i), 'down': lado(3, i), 'east': dict(carne), 'west': dict(carne)}}]})
    return {'description': {'identifier': 'geometry.froggydude.braco', 'texture_width': 16, 'texture_height': 16,
                            'visible_bounds_width': 8, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1, 0]}, 'bones': ossos}


def anima_braco():
    q = "q.property('froggydude:braco')"
    return {'loop': True, 'bones': {'braco': {'position': [f'-6*(1-{q})', 0, 0]},
                                    **{f'fatia{i}': {'scale': [f'math.clamp({q}*12-{i},0,1)', f'{q}*12>{i}?1:0', f'{q}*12>{i}?1:0']} for i in range(12)}}}


def braco_png(png):
    """16x16: as 4 faces do braço (12 px do ombro à mão, 4 de largura cada) e, à direita, a carne com o osso no meio."""
    PELE, SANGUE, ESCURO, CARNE, OSSO = (190, 128, 100), (150, 16, 14), (104, 8, 10), (128, 14, 14), (222, 208, 184)
    # s = sangue, e = sangue escuro, . = pele suja, da ponta do ombro (esquerda) pros dedos (direita)
    faces = ['eesseses.s.. esssss.ss... eesess.s.s.. eseess.ss..s', 'eeseesss.... eessss.ss.s. esesesss.... eesess.s..s.',
             'eseses.ss... eesess.s.... esssesss.s.. eeess.s.ss..', 'eesesess.s.. esess.ss.... eesses.s..s. eeses.ss....']
    m = [[CARNE] * 16 for _ in range(16)]
    for f, linhas in enumerate(faces):
        for y, linha in enumerate(linhas.split()):
            for x, c in enumerate(linha):
                suja = tuple(round(a * 0.78 + b * 0.22) for a, b in zip(PELE, SANGUE))
                m[f * 4 + y][x] = SANGUE if c == 's' else ESCURO if c == 'e' else suja
    for y in (1, 2):
        for x in (13, 14):
            m[y][x] = OSSO
    return png(m)


def toco_geo():
    """O toco no ombro de quem está sem o braço (Stumps.leftShoulder): um item preso na mão esquerda. O osso "body" gruda no do jogador."""
    return {'description': {'identifier': 'geometry.froggydude.toco_item', 'texture_width': 16, 'texture_height': 16,
                            'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]},
            'bones': [{'name': 'body', 'pivot': [0, 24, 0], 'cubes': tocos_geo()['bones'][1]['cubes']}]}


def tocos_geo():
    """Os tocos de carne com osso (Stumps): no corpo dela e na ponta de cada pedaço. A figura inteira em cada lado da caixa."""
    def caixa(x0, x1, y0, y1, z0, z1, pivo=(0, 24, 0)):  # em px do modelo do Java (y pra baixo) -> Bedrock
        lado = {'uv': [0, 0], 'uv_size': [16, 16]}
        return {'origin': [round(pivo[0] + x0, 3), round(pivo[1] - y1, 3), z0], 'size': [round(x1 - x0, 3), round(y1 - y0, 3), round(z1 - z0, 3)],
                'uv': {f: dict(lado) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}
    e, d, c = PIVO['leftArm'], PIVO['rightArm'], PIVO['head']
    return {'description': {'identifier': 'geometry.froggydude.tocos', 'texture_width': 16, 'texture_height': 16,
                            'visible_bounds_width': 8, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1, 0]}, 'bones': [
        {'name': 'toco_corpo', 'pivot': [0, 0, 0]},
        {'name': 'toco_ombro_e', 'parent': 'toco_corpo', 'pivot': [5, 22, 0], 'cubes': [caixa(4, 7.6, -0.2, 3, -1.8, 1.8)]},
        {'name': 'toco_ombro_d', 'parent': 'toco_corpo', 'pivot': [-5, 22, 0], 'cubes': [caixa(-7.6, -4, -0.2, 3, -1.8, 1.8)]},
        {'name': 'toco_pescoco', 'parent': 'toco_corpo', 'pivot': [0, 24, 0], 'cubes': [caixa(-2.6, 2.6, -1.2, 0.4, -1.9, 1.9)]},
        {'name': 'toco_leftArm', 'pivot': list(e), 'cubes': [caixa(1 - 2.3, 1 + 2.3, -2.6, -1.4, -2.3, 2.3, e)]},
        {'name': 'toco_rightArm', 'pivot': list(d), 'cubes': [caixa(-1 - 2.3, -1 + 2.3, -2.6, -1.4, -2.3, 2.3, d)]},
        {'name': 'toco_head', 'pivot': list(c), 'cubes': [caixa(-3.3, 3.3, -0.9, 0.5, -3.3, 3.3, c)]}]}
