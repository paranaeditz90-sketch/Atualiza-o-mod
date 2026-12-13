"""(Become HIM... 0.7.0/0.7.1) Os ícones da roda: um "print" do movimento de cada ação, tirado da animação de verdade.

O corpo é o do mod (lm.geo.json, a skin no mapa de jogador, base + camada de fora), posado com a animação
(lm.animation.json, depois do make_anims.py) no instante que mais mostra o que a ação faz, e desenhado de um ângulo
escolhido pra cada uma. A conta dos ossos é a do rig.py do mod da IA (medida no jogo). A skin dos ícones é a do
FroggyDude (froggydude_normal_0.png do mod da IA): é o ícone fixo, usado quando não dá pra ler a skin de quem joga.

(0.7.1) Junto sai o "mapa" de cada ícone (textures/gui/wheel_map/ID.png): a mesma foto 3x maior, em três quadros
[camada de dentro | camada de fora | extras], onde cada pixel diz de qual pixel da skin vem (vermelho = coluna,
verde = linha, azul = luz, 200 = 100%). O jogo junta o mapa com a skin do jogador (client/LmWheelIcons.java) e a
roda mostra o movimento com a skin dele.

Uso (da pasta do repositório):
    python3 becomehim-mod/tools/fotos_roda.py            # grava os PNG em textures/gui/wheel/
    python3 becomehim-mod/tools/fotos_roda.py --folha F  # e uma folha com todos, pra conferir
    python3 becomehim-mod/tools/fotos_roda.py --tempos ANIM t1 t2 ... --folha F   # pra escolher o instante
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
REPO = os.path.dirname(ROOT)
sys.path.insert(0, os.path.join(REPO, 'froggydude-mod', 'tools', 'anim'))
import rig  # noqa: E402

RES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'becomehim')
GEO = os.path.join(RES, 'geo', 'lm.geo.json')
ANIM = os.path.join(RES, 'animations', 'lm.animation.json')
SKIN = os.path.join(REPO, 'froggydude-mod', 'src', 'main', 'resources', 'assets', 'froggydude', 'textures', 'entity',
                    'froggydude_normal_0.png')
OUT = os.path.join(RES, 'textures', 'gui', 'wheel')
OUT_MAP = os.path.join(RES, 'textures', 'gui', 'wheel_map')
SIZE = 96          # o PNG final
SS = 4             # desenha 4x maior e reduz (borda lisa)
MAP_SS = 3         # o mapa da skin (wheel_map/): 3x maior; o jogo tira a média de cada 3x3

# id do ícone: (animação, segundo, ângulo da câmera em graus (0 = de frente, 90 = do lado direito dele),
#               altura do olho da câmera (blocos), extra)
SHOTS = {
    # os jeitos (anel de dentro); o "Humano" do meio fica escrito (é o jogador, não ele)
    'gallop': ('run', 0.12, 70, 1.0, {}),
    'stand': ('walk', 0.25, 30, 1.1, {}),
    'frenzy': ('contort', 2.2, 40, 1.1, {}),
    # gestos
    'neck_crack': ('rage_crack', 0.3, 20, 1.2, {}),
    'rage': ('rage_idle', 0.0, 25, 1.1, {}),
    'tired': ('tired', 0.5, 50, 1.1, {}),
    'howl': ('intro', 3.4, 60, 1.0, {}),
    'glitch': ('rage2', 1.1, 20, 1.1, {}),
    'sky_rage': ('sky_tip', 3.95, 80, 1.3, {}),
    'backflip': ('backflip', 0.45, 90, 1.0, {}),
    # golpes
    'arm_rip': ('arm_rip', 1.1, 70, 1.1, {}),
    'head_grab': ('head_grab', 2.6, 70, 1.3, {}),
    'steal': ('tongue_grab', 0.3, 70, 1.1, {'tongue': 9}),
    'whip': ('tongue_whip', 0.3, 70, 1.1, {'tongue': 14}),
    'pull': ('tongue_grab', 0.55, 70, 1.1, {'tongue': 6}),
    'ceiling': ('ceiling_hang', 0.0, 60, 1.0, {'ceiling': True}),
}

TONGUE = (205, 74, 96)


def load_anims():
    with open(ANIM) as f:
        return json.load(f)['animations']


def _value(frames, t):
    keys = sorted(frames, key=float)
    times = [float(k) for k in keys]
    if t <= times[0]:
        return list(frames[keys[0]])
    for i in range(1, len(times)):
        if t <= times[i] + 1e-9:
            a, b = frames[keys[i - 1]], frames[keys[i]]
            span = times[i] - times[i - 1]
            k = 1.0 if span <= 1e-9 else (t - times[i - 1]) / span
            return [x + (y - x) * k for x, y in zip(a, b)]
    return list(frames[keys[-1]])


def sample(anim, t):
    """A pose da animação no segundo t: {osso: {canal: [x, y, z]}}."""
    pose = {}
    for bone, chans in anim.get('bones', {}).items():
        for ch, frames in chans.items():
            if isinstance(frames, dict) and frames:
                pose.setdefault(bone, {})[ch] = _value(frames, t)
            elif isinstance(frames, list):
                pose.setdefault(bone, {})[ch] = list(frames)
    return pose


def frames(p):
    """rig.frames, com a rotação do osso "body" (filho da cintura) quando a animação mexe nele."""
    fr = rig.frames(p)
    br = p.get('body', {}).get('rotation')
    if br and any(abs(v) > 1e-6 for v in br):
        rb = rig.rot(*br)
        R_w, o_w = fr['body']
        for b in ('body', 'head', 'right_arm', 'left_arm'):
            R, o = fr[b]
            fr[b] = (R_w @ rb @ R_w.T @ R, o_w + R_w @ rb @ R_w.T @ (o - o_w))
    return fr


# geo: cada cubo (osso, mínimo, tamanho, uv, inflar) e o pivô do osso, pra pôr o cubo no referencial do rig.py
def load_cubes():
    with open(GEO) as f:
        geo = json.load(f)['minecraft:geometry'][0]
    out = []
    for b in geo['bones']:
        piv = b.get('pivot', [0, 0, 0])
        for c in b.get('cubes', []):
            out.append((b['name'], piv, c['origin'], c['size'], c['uv'], c.get('inflate', 0.0)))
    return out


def _local(piv, x, y, z):
    """Ponto do geo (x+ = lado esquerdo dele, y cima, z+ = pra trás) relativo ao pivô, nos eixos do rig (f, y, s)."""
    return np.array([-(z - piv[2]), y - piv[1], -(x - piv[0])], dtype=float)


def faces_of(cube):
    """As 6 faces do cubo, cada uma: (4 cantos no geo em ordem (u0v0, u1v0, u1v1, u0v1), retângulo na skin)."""
    _, piv, o, s, uv, inf = cube
    x0, y0, z0 = o[0] - inf, o[1] - inf, o[2] - inf
    x1, y1, z1 = o[0] + s[0] + inf, o[1] + s[1] + inf, o[2] + s[2] + inf
    w, h, d = s
    u, v = uv
    # o mapa de caixa da skin: [lado direito][frente][lado esquerdo][costas] na fileira de baixo; em cima o topo e o fundo.
    # u cresce dando a volta na caixa; v cresce pra baixo. Frente = z-, lado direito dele = x-.
    return [
        # frente (z0): u do x0 pro x1
        (((x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)), (u + d, v + d, w, h)),
        # lado direito dele (x0): u do z1 pro z0
        (((x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)), (u, v + d, d, h)),
        # lado esquerdo (x1): u do z0 pro z1
        (((x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)), (u + d + w, v + d, d, h)),
        # costas (z1): u do x1 pro x0
        (((x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)), (u + 2 * d + w, v + d, w, h)),
        # topo (y1): u do x0 pro x1, v de trás pra frente
        (((x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)), (u + d, v, w, d)),
        # fundo (y0): u do x0 pro x1, v da frente pra trás
        (((x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)), (u + d + w, v, w, d)),
    ]


class Camera:
    """Em blocos, no referencial do rig (f = frente dele, y = cima, s = direita dele), olhando pro meio do corpo."""

    def __init__(self, az, eye, target, dist, size):
        a = math.radians(az)
        self.pos = target + np.array([dist * math.cos(a), eye - target[1], dist * math.sin(a)])
        fwd = target - self.pos
        self.fwd = fwd / np.linalg.norm(fwd)
        right = np.cross(self.fwd, [0, 1, 0])
        self.right = right / np.linalg.norm(right)
        self.up = np.cross(self.right, self.fwd)
        self.size = size
        self.f = size * 1.0

    def project(self, p):
        v = p - self.pos
        z = v @ self.fwd
        return np.array([self.f * (v @ self.right) / z, -self.f * (v @ self.up) / z]), z


def shade_of(n):
    # luz do jogo: em cima claro, embaixo escuro, os lados no meio
    return 0.78 + 0.22 * max(0.0, n[1]) + 0.12 * abs(n[0]) - 0.18 * abs(n[2]) - 0.2 * max(0.0, -n[1])


def render(pose, az, eye, skin, cubes, size=SIZE, tongue=0.0, fill=0.86, ceiling=False, mapa=False):
    """Desenha o corpo posado; devolve RGBA (fundo transparente) já enquadrado e reduzido.

    Com mapa=True, em vez da foto devolve o "mapa" que o jogo usa pra pôr a skin de quem joga no ícone (ver
    map_panels): MAP_SS vezes maior, sem reduzir e sem contorno (o jogo reduz e contorna)."""
    fr = frames(pose)
    big = size * (MAP_SS if mapa else SS)
    tex = np.array(skin)
    # pontos do corpo no mundo (blocos) pra enquadrar
    polys = []
    pts_all = []
    for cube in cubes:
        bone = cube[0]
        if bone not in fr:
            continue
        R, o = fr[bone]
        piv = cube[1]
        _, _, co, cs, _, _ = cube
        mid = (o + R @ _local(piv, co[0] + cs[0] / 2, co[1] + cs[1] / 2, co[2] + cs[2] / 2)) * rig.PX
        for corners, (tu, tv, tw, th) in faces_of(cube):
            P = [(o + R @ _local(piv, *c)) * rig.PX for c in corners]
            pts_all.extend(P)
            n = np.cross(P[1] - P[0], P[3] - P[0])
            ln = np.linalg.norm(n)
            if ln < 1e-9:
                continue
            n = n / ln
            if n @ (sum(P) / 4 - mid) < 0:   # a normal pra fora do cubo
                n = -n
            # cada texel vira um quadradinho
            iw, ih = int(round(tw)), int(round(th))
            for j in range(ih):
                for i in range(iw):
                    px = tex[int(tv) + j, int(tu) + i]
                    if mapa:
                        px = (int(tu) + i, int(tv) + j, 0, 255)   # no mapa: qual pixel da skin vai ali
                    elif px[3] < 16:
                        continue
                    a0, a1 = i / iw, (i + 1) / iw
                    b0, b1 = j / ih, (j + 1) / ih
                    q = []
                    for (aa, bb) in ((a0, b0), (a1, b0), (a1, b1), (a0, b1)):
                        top = P[0] + (P[1] - P[0]) * aa
                        bot = P[3] + (P[2] - P[3]) * aa
                        q.append(top + (bot - top) * bb)
                    polys.append((q, n, px[:3], cube[5] > 0))
    if tongue > 0 and 'head' in fr:
        R, o = fr['head']
        mouth = (o + R @ np.array([4.6, 2.2, 0.0])) * rig.PX
        dirv = R @ np.array([1.0, -0.15, 0.0])
        end = mouth + dirv / np.linalg.norm(dirv) * tongue * rig.PX
        pts_all.extend([mouth, end])
    pts_all = np.array(pts_all)
    target = (pts_all.min(0) + pts_all.max(0)) / 2
    radius = np.linalg.norm(pts_all.max(0) - pts_all.min(0)) / 2
    cam = Camera(az, target[1] + (eye - 1.0) * radius * 1.4, target, radius * 4.0, big)
    # enquadra: projeta tudo e escala pra caber
    proj = np.array([cam.project(p)[0] for p in pts_all])
    lo, hi = proj.min(0), proj.max(0)
    scale = big * fill / max(hi[0] - lo[0], hi[1] - lo[1])
    off = np.array([big / 2, big / 2]) - (lo + hi) / 2 * scale
    img = Image.new('RGBA', (big, big), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if ceiling:
        # o teto em cima (de onde ele fica pendurado): uma fileira de pedra
        h = int(big * 0.1)
        block = h
        for i in range(0, big, block):
            shade = 118 if (i // block) % 2 else 104
            d.rectangle([i, 0, i + block - 1, h], fill=(shade, shade, shade + 4, 255), outline=(70, 70, 74, 255))
    items = []
    for q, n, col, outer in polys:
        c = sum(q) / 4
        if n @ (cam.pos - c) <= 0:
            continue
        pp = [cam.project(p) for p in q]
        z = sum(x[1] for x in pp) / 4 - (0.002 if outer else 0.0)
        s = shade_of(n)
        if mapa:
            # vermelho = u, verde = v, azul = a luz (x200), e se é a camada de fora
            items.append((z, [tuple(x[0] * scale + off) for x in pp], (int(col[0]), int(col[1]),
                                                                       int(min(255, round(s * 200)))), outer))
            continue
        items.append((z, [tuple(x[0] * scale + off) for x in pp], tuple(int(min(255, ch * s)) for ch in col)))
    if tongue > 0:
        a = cam.project(mouth)
        b = cam.project(end)
        items.append((min(a[1], b[1]) - 0.5, ('line', tuple(a[0] * scale + off), tuple(b[0] * scale + off)), TONGUE))
    if mapa:
        return map_panels(img, items, big)
    for _, pts, col in sorted(items, key=lambda it: -it[0]):
        if pts[0] == 'line':
            d.line([pts[1], pts[2]], fill=col + (255,), width=max(2, int(big * 0.035)))
            r = big * 0.03
            d.ellipse([pts[2][0] - r, pts[2][1] - r, pts[2][0] + r, pts[2][1] + r], fill=col + (255,))
        else:
            d.polygon(pts, fill=col + (255,), outline=col + (255,))
    small = img.resize((size, size), Image.LANCZOS)
    return outline(small)


def map_panels(extras, items, big):
    """Três quadros lado a lado, do tamanho big: [corpo de dentro | camada de fora | extras].

    Corpo de dentro: em cada ponto, o pixel da skin (R = u, G = v, 0 a 63) e a luz (B / 200) da face de dentro mais
    perto. Camada de fora: o mesmo, só onde a camada de fora (chapéu, jaqueta, mangas, calça) é o que está na frente
    de tudo; se a skin de quem joga não tem pixel ali, o jogo usa o de dentro. Extras: o que não é skin (a língua, o
    teto), em cor de verdade, só onde está na frente do corpo."""
    inner = Image.new('RGBA', (big, big), (0, 0, 0, 0))
    outer = Image.new('RGBA', (big, big), (0, 0, 0, 0))
    di, do, de = ImageDraw.Draw(inner), ImageDraw.Draw(outer), ImageDraw.Draw(extras)
    clear = (0, 0, 0, 0)
    for it in sorted(items, key=lambda it: -it[0]):
        pts, col = it[1], it[2]
        if pts[0] == 'line':
            w = max(2, int(big * 0.035))
            r = big * 0.03
            for dd, c in ((de, col + (255,)), (do, clear), (di, clear)):
                dd.line([pts[1], pts[2]], fill=c, width=w)
                dd.ellipse([pts[2][0] - r, pts[2][1] - r, pts[2][0] + r, pts[2][1] + r], fill=c)
            continue
        is_outer = it[3]
        c = col + (255,)
        de.polygon(pts, fill=clear, outline=clear)
        if is_outer:
            do.polygon(pts, fill=c, outline=c)
        else:
            di.polygon(pts, fill=c, outline=c)
            do.polygon(pts, fill=clear, outline=clear)
    out = Image.new('RGBA', (big * 3, big), (0, 0, 0, 0))
    out.paste(inner, (0, 0))
    out.paste(outer, (big, 0))
    out.paste(extras, (big * 2, 0))
    return out


def outline(img):
    """Contorno escuro de 1 px em volta (o ícone se destaca em cima do gomo)."""
    a = img.split()[3]
    grow = a.filter(ImageFilter.MaxFilter(3))
    edge = Image.new('RGBA', img.size, (8, 10, 8, 0))
    edge.putalpha(grow.point(lambda v: 230 if v > 40 else 0))
    edge.alpha_composite(img)
    return edge


def sheet(imgs, labels, cols=6, bg=(40, 22, 26)):
    w = imgs[0].size[0]
    rows = (len(imgs) + cols - 1) // cols
    out = Image.new('RGB', (cols * (w + 8) + 8, rows * (w + 22) + 8), (18, 18, 18))
    d = ImageDraw.Draw(out)
    for k, (im, lab) in enumerate(zip(imgs, labels)):
        x, y = 8 + (k % cols) * (w + 8), 8 + (k // cols) * (w + 22)
        d.rectangle([x, y, x + w, y + w], fill=bg)
        out.paste(im, (x, y), im)
        d.text((x + 2, y + w + 3), lab, fill=(240, 230, 180))
    return out


def main(argv):
    anims = load_anims()
    skin = Image.open(SKIN).convert('RGBA')
    cubes = load_cubes()
    folha = None
    if '--folha' in argv:
        folha = argv[argv.index('--folha') + 1]
    if '--tempos' in argv:
        i = argv.index('--tempos')
        name = argv[i + 1]
        az = float(argv[i + 2])
        ts = []
        for t in argv[i + 3:]:
            if t.startswith('--'):
                break
            ts.append(float(t))
        imgs = [render(sample(anims[name], t), az, 1.1, skin, cubes, size=160) for t in ts]
        sheet(imgs, [f'{name} {t:.2f}' for t in ts]).save(folha)
        print(folha)
        return
    os.makedirs(OUT, exist_ok=True)
    imgs, labels = [], []
    for key, (name, t, az, eye, extra) in SHOTS.items():
        im = render(sample(anims[name], t), az, eye, skin, cubes, tongue=extra.get('tongue', 0),
                    ceiling=extra.get('ceiling', False))
        im.save(os.path.join(OUT, key + '.png'))
        mp = render(sample(anims[name], t), az, eye, skin, cubes, tongue=extra.get('tongue', 0),
                    ceiling=extra.get('ceiling', False), mapa=True)
        os.makedirs(OUT_MAP, exist_ok=True)
        mp.save(os.path.join(OUT_MAP, key + '.png'), optimize=True)
        imgs.append(im)
        labels.append(key)
    print('ok:', OUT, len(imgs), 'ícones')
    if folha:
        big = [im.resize((SIZE * 2, SIZE * 2), Image.NEAREST) for im in imgs]
        sheet(big, labels).save(folha)
        print(folha)


if __name__ == '__main__':
    main(sys.argv[1:])
