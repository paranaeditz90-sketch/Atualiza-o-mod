#!/usr/bin/env python3
"""Os ícones das telas (src/rp/textures/ui/froggydude/): a cara dele, tirada da skin do mod Java, com o sangue de cada nível de gore e o
humor de cada nível de IA. Rode depois de mudar um desenho: python3 tools/icones.py (precisa do Pillow; o build só copia os prontos).

O jogo mostra o ícone em 32x32 pontos da interface, do lado do botão. Cada um sai em dois jeitos: o normal e o `_sim`, com a moldura
verde e o visto, pro nível que está valendo.
"""
import shutil
from pathlib import Path

from PIL import Image

RAIZ = Path(__file__).resolve().parents[2]
ENT = RAIZ / 'froggydude-mod/src/main/resources/assets/froggydude/textures'
SAI = Path(__file__).resolve().parents[1] / 'src/rp/textures/ui/froggydude'
V, VC, VE, PR, BR, AZ = (98, 148, 92), (70, 110, 66), (44, 74, 44), (8, 8, 10), (255, 255, 255), (214, 40, 30)
SANGUE = {'a': (168, 22, 18), 'b': (128, 12, 12), 'c': (84, 6, 8)}


def cara(boca=False):
    s = Image.open(ENT / f'entity/froggydude_normal_0{"_open" if boca else ""}.png').convert('RGBA')
    c = s.crop((8, 8, 16, 16))
    c.alpha_composite(s.crop((40, 8, 48, 16)))
    return c.convert('RGB')


def pinta(c, mapa, cores):
    for y, linha in enumerate(mapa.split()):
        for x, k in enumerate(linha):
            if k in cores:
                c.putpixel((x, y), cores[k])
    return c


def ladrilho(c, sim, pinga=()):
    """A cara (8x8, cada ponto com 3) dentro da moldura; `pinga` = colunas onde o sangue escorre pra fora dela."""
    f = Image.new('RGB', (32, 32), PR)
    luz, sombra = ((96, 224, 72), (34, 132, 22)) if sim else ((150, 150, 150), (86, 86, 86))
    f.paste(luz, (1, 1, 31, 31))
    f.paste(sombra, (3, 3, 31, 31))
    f.paste(PR, (3, 3, 29, 29))
    f.paste(c.resize((24, 24), Image.NEAREST) if c.size == (8, 8) else c, (4, 4))
    for x, fim in pinga:
        f.paste(SANGUE['b'], (4 + x * 3, 27, 7 + x * 3, fim))
        f.paste(SANGUE['a'], (4 + x * 3, 27, 5 + x * 3, fim))
    if sim:  # o visto, no canto
        f.paste(PR, (18, 18, 32, 32))
        f.paste((34, 132, 22), (19, 19, 31, 31))
        for x, y in ((21, 25), (22, 26), (23, 27), (24, 26), (25, 25), (26, 24), (27, 23), (28, 22)):
            f.paste(BR, (x, y - 1, x + 1, y + 2))
    return f


def desenho(linhas, cores, fundo):
    c = Image.new('RGB', (24, 24), fundo)
    for y, linha in enumerate(linhas.split()):
        for x, k in enumerate(linha):
            if k in cores:
                c.paste(cores[k], (x * 2, y * 2, x * 2 + 2, y * 2 + 2))
    return c


def bandeira(nome):
    b, c = Image.open(ENT / f'gui/{nome}.png').convert('RGB'), Image.new('RGB', (24, 24), (24, 26, 30))
    alto = round(24 * b.height / b.width)
    c.paste(b.resize((24, alto), Image.BOX), (0, (24 - alto) // 2))
    return c


def todos():
    g = lambda m, boca=False: pinta(cara(boca), m, SANGUE)
    yield 'gore_off', cara(), ()
    yield 'gore_light', g('........ ........ ......b. .b...... ........ ........ ........ ..b..a..'), ()
    yield 'gore_medium', g('........ .....b.. .b...... .b...... ........ ........ .abaabb. ..bb.ab.'), ()
    yield 'gore_heavy', g('.b...... .bb..ab. bab..b.. babb.bab c......b b......c babaabba abbcbbab'), ((2, 30), (5, 29))
    # o extremo: a boca aberta, tudo vermelho menos os olhos e os dentes
    yield 'gore_extreme', g('..cbba.. ..abbc.. abbcabba c......b b......c a......a b......b a......a', True), ((1, 31), (3, 30), (4, 32), (6, 31))

    olho = {'p': PR, 'v': V, 'e': VE, 'r': AZ, 'w': BR, 'c': VC, 'k': (30, 40, 28)}
    i = lambda m, boca=False: pinta(cara(boca), m, olho)
    yield 'ia_min', i('........ ........ ........ ........ cccvvccc kkkvvkkk ........ ........'), ()  # de olho fechado
    yield 'ia_medio', cara(), ()
    yield 'ia_alto', i('........ ........ ........ kk....kk ..k..k.. ........ .kkkkkk. ........'), ()
    yield 'ia_extra', i('kk....kk ..ekke.. ........ ........ ........ ........ ........ ........', True), ()
    yield 'ia_max', i('kkrvvrkk .rekker. ........ ........ ........ ........ ........ ........', True), ()
    # Real: só os olhos no escuro
    yield 'ia_real', pinta(Image.new('RGB', (8, 8), (6, 8, 7)), '........ ........ ........ .o....o. wr....rw .r....r. ........ ..o..o..', {**olho, 'o': (16, 24, 16)}), ()

    yield 'lingua_pt', bandeira('flag_br'), ()
    yield 'lingua_en', bandeira('flag_us'), ()
    yield 'lingua_auto', desenho('............ ....gggg.... ..aaggggaa.. ..aagggaaa.. .ggaaagaaaa. .gggaaaaaga. .gggaaaaggg. .agaaaaaggg. ..aaaggaag.. ..aaaggaaa.. ....agaa.... ............',
                                 {'a': (52, 112, 196), 'g': (72, 164, 66)}, (24, 26, 30)), ()
    claro = {'x': (240, 240, 240), 'v': (96, 224, 72)}
    yield 'pronto', desenho('............ ............ ..........v. .........vv. ........vv.. .v.....vv... .vv...vv.... ..vv.vv..... ...vvv...... ....v....... ............ ............', claro, (24, 26, 30)), ()
    yield 'voltar', desenho('............ ............ ....x....... ...xx....... ..xxxxxxxx.. .xxxxxxxxxx. ..xxxxxxxxx. ...xx....xx. ....x....xx. .......xxx.. ............ ............', claro, (24, 26, 30)), ()


def main():
    shutil.rmtree(SAI, ignore_errors=True)
    SAI.mkdir(parents=True)
    for nome, c, pinga in todos():
        for sim in (False, True):
            if sim and nome in ('pronto', 'voltar'):
                continue
            # 4x maior sem borrar: o celular mostra maior que 32 e o filtro do jogo não embaça a borda
            ladrilho(c, sim, pinga).resize((128, 128), Image.NEAREST).save(SAI / f'{nome}{"_sim" if sim else ""}.png', optimize=True)
    print(len(list(SAI.iterdir())), 'ícones,', sum(p.stat().st_size for p in SAI.iterdir()), 'bytes')


if __name__ == '__main__':
    main()
