"""A língua do FroggyDude no Bedrock, com as contas do Java.

- chicote e puxão (FroggydudeRenderer.drawTongue): a fita presa na cabeça, rosa claro na boca e escura na ponta;
- captura (CaptureRender.draw): a fita curva da boca até o peito de quem ele ergue, e a volta em pentágono em quem foi pego.
"""
import math
import struct
import zlib

ESCALA = 1.05
PX = 16 / ESCALA                     # px do modelo por bloco
N = 16                               # pedaços da fita da captura
# CaptureRender: a fita e a volta
W, Y_TOP, PENT_R, PENT_K, PENT_ROT = 0.6194587, 1.4148702, 0.7164630, 0.5573914, 47.11531
PENT_DX, PENT_DZ, DROP, T_IN, T_AZ, T_EL = 0.0640340, -0.1076111, 0.4191442, 0.4045326, 22.513153, 42.777445
T_DN, T_DY, THICK = -0.1138125, 0.1538815, 1 / 32
HW_MOUTH, HT_MID, HT_BASE, BASE_LEN, C1, C2 = 0.17, 1 / 32, 0.10, 0.25, 0.3, 0.35
TONS = [(180, 48, 42), (222, 60, 50), (246, 96, 84)]
ROSA = (226, 84, 108)                # o ponto (58,5; 17) da skin, de onde o Java tira a cor do chicote


def png(pixels):
    h, w = len(pixels), len(pixels[0])
    cru = b''.join(b'\0' + b''.join(bytes(p if len(p) == 4 else (*p, 255)) for p in l) for l in pixels)
    parte = lambda t, d: struct.pack('>I', len(d)) + t + d + struct.pack('>I', zlib.crc32(t + d))
    return b'\x89PNG\r\n\x1a\n' + parte(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + parte(b'IDAT', zlib.compress(cru, 9)) + parte(b'IEND', b'')


def textura():
    """16x16: linhas 0-11 = o chicote (cima, baixo, beirada); 12 = a fita vista de cima; 13 = de baixo; 14 = as beiradas."""
    m = [[TONS[0]] * 16 for _ in range(16)]
    for i in range(12):
        f = (i + 0.5) / 12
        s, g = 1 - 0.25 * f, 1 - 0.5 * f
        for x, e in enumerate((1, 0.82, 0.7)):
            m[i][x] = (round(ROSA[0] * s * e), round(ROSA[1] * g * e), round(ROSA[2] * g * e))
    m[12][:4] = [TONS[1], TONS[2], TONS[2], TONS[1]]
    m[13][:4] = [TONS[0]] * 4
    m[14][:4] = [TONS[0]] * 4
    return png(m)


def faces(linha, col=None):
    if col is None:                  # a fita da captura: 25/50/25 na largura
        return {'up': {'uv': [0, 12], 'uv_size': [4, 1]}, 'down': {'uv': [0, 13], 'uv_size': [4, 1]},
                **{k: {'uv': [0, 14], 'uv_size': [1, 1]} for k in ('north', 'south', 'east', 'west')}}
    return {k: {'uv': [c + 0.25, linha + 0.25], 'uv_size': [0.5, 0.5]} for k, c in
            (('up', 0), ('down', 1), ('north', 2), ('south', 2), ('east', 2), ('west', 2))}


def chicote():
    """1 px de comprimento, esticado pelo osso: afina, arredonda na ponta e cai no meio."""
    S, W0, W1, ESP, Y, SAG, Z = 12, 2.6, 2.0, 0.25, 26.0, 0.7, -4.0

    def larg(f):
        w = W0 + (W1 - W0) * f
        return w * math.sqrt(max(0, 1 - ((f - 0.88) / 0.12) ** 2)) if f > 0.88 else w
    r = []
    for i in range(S):
        a, b = i / S, (i + 1) / S
        w, y = max(0.35, (larg(a) + larg(b)) / 2), Y - SAG * math.sin((a + b) / 2 * math.pi)
        r.append({'origin': [round(-w, 4), round(y - ESP, 4), round(Z - b, 5)], 'size': [round(2 * w, 4), 2 * ESP, round(1 / S, 5)], 'uv': faces(i, 0)})
    return r


# ---------------------------------------------------------------- a fita da captura

def _pent():
    rz, rx = PENT_R, PENT_R * PENT_K
    return [(PENT_DX - rx * math.cos(math.radians(PENT_ROT - 72 * k)), PENT_DZ + rz * math.sin(math.radians(PENT_ROT - 72 * k))) for k in range(5)]


def _normal(a, b):
    dx, dz = b[0] - a[0], b[1] - a[1]
    l = math.hypot(dx, dz)
    nx, nz = dz / l, -dx / l
    s = 1 if nx * ((a[0] + b[0]) / 2 - PENT_DX) + nz * ((a[1] + b[1]) / 2 - PENT_DZ) >= 0 else -1
    return nx * s, nz * s


def _corpo(x, z):
    """Do corpo de quem está preso (meio de lado, 22,5 graus) pros eixos do sapo: (pra frente dele, pro lado direito dele)."""
    c, s = math.cos(math.radians(-T_AZ)), math.sin(math.radians(-T_AZ))
    return x * c + z * s, -x * s + z * c


def ponta():
    """Onde a língua entra na volta (a partir dos pés de quem está preso) e o rumo em que ela chega."""
    v0, v1 = _pent()[:2]
    ex, ez = v1[0] - v0[0], v1[1] - v0[1]
    le, n = math.hypot(ex, ez), _normal(v0, v1)
    k = min(abs(T_IN), le) / le
    f, l = _corpo(v0[0] + ex * k + n[0] * T_DN, v0[1] + ez * k + n[1] * T_DN)
    ta, te = math.radians(T_AZ), math.radians(T_EL)
    uf, ul = _corpo(-math.cos(te) * math.cos(ta), math.cos(te) * math.sin(ta))
    return (f, Y_TOP - W / 2 - DROP + T_DY, l), (uf, -math.sin(te), ul)


# a boca (blocos, nos eixos do sapo): o pescoço e a boca girando com a cabeça
PESCOCO = (0.03, 24 / PX)


def variaveis():
    """scripts.pre_animation: o caminho do Java (TongueCapture.capturePath) e os 4 pontos da curva, em blocos."""
    (ef, ey, el), (uf, uy, ul) = ponta()
    p = lambda n: f"q.property('froggydude:{n}')"
    return [
        "v.t=q.property('froggydude:fita')>0?(v.t??6)+q.delta_time*20:6;",
        "v.k=v.t<20?1-math.pow(1-(v.t-6)/14,2.2):1;",
        "v.b=v.t>20&&v.t<=58?math.sin((v.t-20)*360/26):0;",
        "v.j=v.t>58?math.pow(math.min(1,(v.t-58)/8),2):0;",
        f"v.df={p('longe')}+(2.4-{p('longe')})*v.k+0.05*v.b-1.5*v.j;",
        f"v.dy={p('base')}+{p('sobe')}*v.k+0.1*v.b;v.dy=v.dy+(0.4-v.dy)*v.j;",
        # a cabeça olha pro peito dela, até 50 graus pra cima
        "v.a=math.clamp(math.atan2(v.dy+1.17-1.7,math.max(0.3,v.df)),-35,50);",
        f"v.mf={PESCOCO[0]}+(math.cos(v.a)*4-math.sin(v.a)*2)/{PX:.4f};v.my={PESCOCO[1]:.4f}+(math.sin(v.a)*4+math.cos(v.a)*2)/{PX:.4f};",
        f"v.ef=v.df+{ef:.4f};v.ey=v.dy+{ey:.4f};v.el={el:.4f};",
        "v.d=math.sqrt((v.ef-v.mf)*(v.ef-v.mf)+(v.ey-v.my)*(v.ey-v.my)+v.el*v.el);",
        f"v.pf=v.mf+{C1}*v.d;v.py=v.my+{C1 * 0.12:.4f}*v.d;",
        f"v.qf=v.ef+{C2 * uf:.4f}*v.d;v.qy=v.ey+{C2 * uy:.4f}*v.d;v.ql=v.el+{C2 * ul:.4f}*v.d;",
    ]


def _bez(t):
    a = 1 - t
    return a ** 3, 3 * a * a * t, 3 * a * t * t, t ** 3


def _soma(c, nomes):
    return '+'.join(f'{k:.5f}*v.{n}' for k, n in zip(c, nomes) if n and abs(k) > 1e-6) or '0'


def fita_geo(corpo):
    """N pedaços de 1 px de comprimento, cada um no seu osso (a animação põe no lugar, gira e estica)."""
    ossos = [{'name': 'raiz', 'pivot': [0, 0, 0]}]
    for k in range(N):
        tm = (k + 0.5) / N
        hw = (HW_MOUTH + (W / 2 - HW_MOUTH) * tm) * PX
        ht = (HT_MID + (HT_BASE - HT_MID) * max(0, 1 - tm / BASE_LEN)) * PX
        ossos.append({'name': f'f{k}', 'parent': 'raiz', 'pivot': [0, 0, 0], 'cubes': [
            {'origin': [round(-hw, 4), round(-ht, 4), -1.03], 'size': [round(2 * hw, 4), round(2 * ht, 4), 1.06], 'uv': faces(12)}]})
    return {'description': {**corpo['description'], 'identifier': 'geometry.froggydude.fita', 'texture_width': 16, 'texture_height': 16, 'visible_bounds_width': 24, 'visible_bounds_height': 12}, 'bones': ossos}


def fita_anim():
    ossos = {}
    for k in range(N):
        a, b = _bez(k / N), _bez((k + 1) / N)
        d = [y - x for x, y in zip(a, b)]
        f, y, l = ('mf', 'pf', 'qf', 'ef'), ('my', 'py', 'qy', 'ey'), ('', '', 'ql', 'el')
        df, dy, dl = f'({_soma(d, f)})', f'({_soma(d, y)})', f'({_soma(d, l)})'
        # nos eixos do arquivo: pra frente = -z; o lado direito dele = -x
        ossos[f'f{k}'] = {'position': [f'-({_soma(a, l)})*{PX:.4f}', f'({_soma(a, y)})*{PX:.4f}', f'-({_soma(a, f)})*{PX:.4f}'],
                          'rotation': [f'-math.atan2({dy},{df})', f'math.atan2({dl},{df})', 0],
                          'scale': [1, 1, f'math.max(0.01,math.sqrt({df}*{df}+{dy}*{dy}+{dl}*{dl})*{PX:.4f})']}
    return {'loop': True, 'bones': ossos}


def volta_geo():
    """A volta em pentágono no peito (no gancho, que está nos pés de quem foi pego e olha pro sapo)."""
    v, yc, ossos = _pent(), Y_TOP - W / 2, [{'name': 'raiz', 'pivot': [0, 0, 0]}]
    for j in range(5):
        a, b = _corpo(*v[j]), _corpo(*v[(j + 1) % 5])
        ya, yb = yc, yc - (DROP if j == 4 else 0)
        dx, dy, dz = b[0] - a[0], yb - ya, b[1] - a[1]
        l = math.sqrt(dx * dx + dy * dy + dz * dz)
        # o gancho olha PRO sapo: "pra longe dele" é pra trás do gancho (+z) e a direita do sapo é a esquerda do gancho (+x)
        p = [round(a[1] * 16, 4), round(ya * 16, 4), round(a[0] * 16, 4)]
        faixas = ((0, 0.25, 0), (0.25, 0.5, 1), (0.75, 0.25, 0))  # na altura: beirada, meio, beirada (um tom mais escuras)
        ossos.append({'name': f'v{j}', 'parent': 'raiz', 'pivot': p, 'rotation': [round(-math.degrees(math.atan2(dy, math.hypot(dx, dz))), 3), round(math.degrees(math.atan2(-dz, -dx)), 3), 0], 'cubes': [
            {'origin': [round(p[0] - THICK * 16, 4), round(p[1] + (de - 0.5) * W * 16, 4), round(p[2] - l * 16, 4)], 'size': [round(2 * THICK * 16, 4), round(alt * W * 16, 4), round(l * 16, 4)],
             'uv': {k: {'uv': [0.25, 12.25 if tom else 13.25], 'uv_size': [0.5, 0.5]} for k in ('up', 'down', 'north', 'south', 'east', 'west')}} for de, alt, tom in faixas]})
    return {'description': {'identifier': 'geometry.froggydude.volta', 'texture_width': 16, 'texture_height': 16, 'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]}, 'bones': ossos}
