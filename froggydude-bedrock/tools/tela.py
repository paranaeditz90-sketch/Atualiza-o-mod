"""O sangue na tela (client/gore/ScreenBlood do Java) no Bedrock.

Script não desenha na tela do jogo. Quem desenha é o ui/hud_screen.json daqui: 16 lugares pra respingo, cada um escorrendo em 4 passos e
sumindo em 2, e o vermelho por igual em 10 forças. Quais aparecem, o src/bp/scripts/tela.js diz num título feito só de códigos de cor
("§a§3" = o lugar a no passo 3): se o desenho falhar, sobra um título vazio, que ninguém vê.
"""
import random
import struct
import zlib

MARCA = '§r§o§r'                    # todo título nosso começa com isto
# letra (sem k, l, o, r, u e v), centro na tela (0 a 1), tamanho (parte da altura da tela), qual respingo e quantos quartos de volta.
# Como no Java: 85% nas bordas, o meio livre pra ver quem está na frente, e quem cai no meio é menor.
LUGARES = [
    ('a', 0.07, 0.17, 0.30, 0, 0), ('b', 0.93, 0.20, 0.28, 1, 1), ('c', 0.17, 0.56, 0.24, 2, 2), ('d', 0.85, 0.52, 0.31, 3, 0),
    ('e', 0.03, 0.42, 0.20, 4, 3), ('f', 0.97, 0.66, 0.19, 5, 2), ('g', 0.23, 0.10, 0.18, 1, 3), ('h', 0.77, 0.09, 0.21, 0, 2),
    ('i', 0.11, 0.72, 0.17, 3, 1), ('j', 0.90, 0.38, 0.16, 2, 3), ('m', 0.20, 0.33, 0.15, 5, 0), ('n', 0.79, 0.29, 0.17, 4, 1),
    ('p', 0.04, 0.62, 0.27, 1, 2), ('q', 0.72, 0.68, 0.18, 0, 1), ('s', 0.38, 0.12, 0.13, 2, 0), ('t', 0.60, 0.22, 0.11, 3, 2)]
LADO, ALTO = 64, 112                 # px de cada desenho: o respingo é o quadrado de cima, embaixo ele escorre
PASSOS, FORCAS = 4, {1: 0.65, 2: 0.65, 3: 0.65, 4: 0.65, 5: 0.40, 6: 0.18}
VERMELHOS = 10
BORDA, PULSOS, PULSO = (320, 180), 10, 0x90 / 255   # a adrenalina (client/EscapeClient): as bordas pulsando de vermelho


def le_png(b):
    """(linhas de pixels RGBA) de um PNG RGBA de 8 bits."""
    assert b[24:29] == b'\x08\x06\0\0\0', 'só RGBA de 8 bits'
    w, h = struct.unpack('>II', b[16:24])
    i, d = 8, b''
    while i < len(b):
        n, t = struct.unpack('>I4s', b[i:i + 8])
        d += b[i + 8:i + 8 + n] if t == b'IDAT' else b''
        i += n + 12
    cru, r, ant = zlib.decompress(d), [], bytearray(w * 4)
    for y in range(h):
        f, l = cru[y * (w * 4 + 1)], bytearray(cru[y * (w * 4 + 1) + 1:(y + 1) * (w * 4 + 1)])
        for x in range(w * 4):
            a, c, e = l[x - 4] if x > 3 else 0, ant[x], ant[x - 4] if x > 3 else 0
            p = a + c - e
            q = min((abs(p - a), 0, a), (abs(p - c), 1, c), (abs(p - e), 2, e))[2]
            l[x] = (l[x] + (0, a, c, (a + c) // 2, q)[f]) & 255
        r.append([tuple(l[x:x + 4]) for x in range(0, w * 4, 4)])
        ant = l
    return r


def gira(m, n):
    for _ in range(n):
        m = [list(l) for l in zip(*m[::-1])]
    return m


def respingos(splats, png):
    """Os desenhos: {nome: bytes}. splats = os 6 blood_splat do Java, já lidos."""
    saida = {}
    for letra, _, _, tam, qual, volta in LUGARES:
        sorte = random.Random(letra)
        s, k = splats[qual], len(splats[qual]) // LADO
        m = gira([[s[y * k][x * k] for x in range(LADO)] for y in range(LADO)], volta)
        tom = 1.5 * (0.85 + sorte.random() * 0.3)
        cor = [min(1, c / 255 * tom) for c in (0x8E, 0x0A, 0x0A)]
        # os filetes: onde, largura e até onde escorrem (em partes do respingo)
        filetes = [(0.25 + sorte.random() * 0.5, 0.02 + sorte.random() * 0.025, 0.2 + sorte.random() * 0.5) for _ in range(sorte.choice((1, 1, 2, 2, 2)))]
        for passo in range(1, PASSOS + 1):
            t = [[(0, 0, 0, 0)] * LADO for _ in range(ALTO)]
            for y in range(LADO):
                for x in range(LADO):
                    p = m[y][x]
                    if p[3]:
                        t[y][x] = (*(round(p[c] * cor[c]) for c in range(3)), p[3])
            escuro = (*(round(c * 160) for c in cor), 230)
            for onde, larg, ate in filetes:
                n = round(ate * (passo - 1) / (PASSOS - 1) * LADO)
                if not n:
                    continue
                x0, w = round(onde * LADO), max(1, round(larg * LADO))
                for y in range(LADO // 2, LADO // 2 + n):
                    for x in range(x0, x0 + w):
                        t[y][x] = escuro
                for y in range(LADO // 2 + n, min(ALTO, LADO // 2 + n + 2)):  # a gota na ponta
                    for x in range(x0 - 1, x0 + w + 1):
                        t[y][x] = escuro
            saida[f'respingo_{letra}_{passo}'] = png(t)
    saida['vermelho'] = png([[(145, 10, 10, 255)] * 4 for _ in range(4)])
    w, h = BORDA
    faixa = h // 6
    saida['borda'] = png([[(0xB0, 0, 0, round(255 * max(0, 1 - min(x, y, w - 1 - x, h - 1 - y) / faixa))) for x in range(w)] for y in range(h)])
    return saida


def ve(codigo):
    """Aparece só enquanto o título tiver este código."""
    return [{'binding_name': '#hud_title_text_string', 'binding_type': 'global'},
            {'binding_type': 'view', 'source_property_name': f"(not ((#hud_title_text_string - '{codigo}') = #hud_title_text_string))", 'target_property_name': '#visible'}]


def hud():
    em = 'textures/ui/froggydude/'
    lugares = []
    for letra, x, y, tam, *_ in LUGARES:
        alto = tam * ALTO / LADO
        lugares.append({f'lugar_{letra}': {
            'type': 'panel', 'anchor_from': 'top_left', 'anchor_to': 'top_middle', 'size': [f'{100 * LADO / ALTO:.2f}%y', f'{alto * 100:.2f}%'],
            'offset': [f'{x * 100:g}%', f'{(y - tam / 2) * 100:.2f}%'], 'bindings': ve('§' + letra),
            'controls': [{f'passo_{n}': {'type': 'image', 'texture': f'{em}respingo_{letra}_{min(n, PASSOS)}', 'alpha': a, 'bindings': ve(f'§{letra}§{n}')}} for n, a in FORCAS.items()]}})
    vermelho = {'vermelho': {'type': 'panel', 'size': ['130%', '130%'], 'bindings': ve('§v'), 'controls': [
        {f'forca_{n}': {'type': 'image', 'texture': em + 'vermelho', 'alpha': round((n + 1) / VERMELHOS * 0.92, 3), 'bindings': ve(f'§v§{n}')}} for n in range(VERMELHOS)]}}
    # (letra u: o número é a força da batida)
    borda = {'borda': {'type': 'panel', 'size': ['100%', '100%'], 'bindings': ve('§u'), 'controls': [
        {f'batida_{n}': {'type': 'image', 'texture': em + 'borda', 'bilinear': True, 'alpha': round((n + 1) / PULSOS * PULSO, 3), 'bindings': ve(f'§u§{n}')}} for n in range(PULSOS)]}}
    return {'namespace': 'hud',
            'froggydude_tela': {'type': 'panel', 'size': ['100%', '100%'], 'layer': 0, 'bindings': ve(MARCA), 'controls': [vermelho, borda, *lugares]},
            'root_panel': {'modifications': [{'array_name': 'controls', 'operation': 'insert_front', 'value': [{'froggydude_tela@hud.froggydude_tela': {}}]}]}}


def pro_script():
    """O que o tela.js precisa saber: a marca e, de cada lugar, a letra, de que lado fica e o tamanho."""
    return {'marca': MARCA, 'vermelhos': VERMELHOS, 'pulsos': PULSOS, 'lugares': [[l, x, tam] for l, x, _, tam, *_ in LUGARES]}
