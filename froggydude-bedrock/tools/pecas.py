"""O renascer com a língua no Bedrock: os seis pedaços do corpo e a língua que enrola na cabeça (client/pieces/ReviveScene.java).

Quem faz a física é o servidor (src/bp/scripts/renasce.js), 20 vezes por segundo, como no Java. Cada pedaço é uma entidade
parada no lugar da cabeça; onde ele está e pra onde está virado vão em propriedades, e aqui o cliente anda de um tick pro outro
em linha reta (o partialTick do Java), sem depender de como o jogo alisa entidade teleportada.

Os eixos: a entidade fica com giro 0, então +x do mundo = +x do arquivo e +z do mundo = -z do arquivo.
"""
import json
import math

import fita

PX = fita.PX                       # px do modelo por bloco
R_VOLTA = 0.34 * fita.ESCALA       # ReviveScene.R_WRAP: o raio da volta na cabeça
N = 24                             # gomos da língua
# ReviveScene.PartId: os ossos de cada pedaço e os que são outro pedaço
PARTES = [('cabeca', ['head'], []), ('tronco', ['body'], ['head', 'right_arm', 'left_arm']), ('braco_d', ['right_arm'], []),
          ('braco_e', ['left_arm'], []), ('perna_d', ['right_leg'], []), ('perna_e', ['left_leg'], [])]
# o corpo mole (RagdollScene.Part) dobra o joelho: usa o tronco, a cabeça e os braços daqui de cima e estas quatro no lugar das pernas
PERNAS = [('coxa_d', ['right_leg'], ['right_shin']), ('canela_d', ['right_shin'], []), ('coxa_e', ['left_leg'], ['left_shin']), ('canela_e', ['left_shin'], [])]
TODAS = PARTES + PERNAS


def _cubos(ossos, nome, fora):
    r = list(next(b for b in ossos if b['name'] == nome).get('cubes', []))
    for b in ossos:
        if b.get('parent') == nome and b['name'] not in fora:
            r += _cubos(ossos, b['name'], fora)
    return r


def medidas(corpo, partes=PARTES):
    """Centro e meia-caixa de cada pedaço em px, no espaço do Java (o x do arquivo espelhado): FroggydudeRenderer.measureParts."""
    r = []
    for _, ossos, fora in partes:
        lo, hi = [1e9] * 3, [-1e9] * 3
        for c in (c for o in ossos for c in _cubos(corpo['bones'], o, fora)):
            i = c.get('inflate', 0)
            for k in range(3):
                lo[k], hi[k] = min(lo[k], c['origin'][k] - i), max(hi[k], c['origin'][k] + c['size'][k] + i)
        meio, meia = [(a + b) / 2 for a, b in zip(lo, hi)], [(b - a) / 2 for a, b in zip(lo, hi)]
        r.append({'c': [round(-meio[0], 4) + 0.0, round(meio[1], 4), round(meio[2], 4)], 'h': [round(x, 4) for x in meia]})
    return r


def juntas(corpo):
    """As 16 juntas do corpo mole na pose de descanso e a caixa do tronco, em px no espaço do Java (RagdollScene.geometry)."""
    osso = {b['name']: b for b in corpo['bones']}
    def caixa(n):
        c = next(c for c in osso[n]['cubes'] if not c.get('inflate'))
        return [-c['origin'][0] - c['size'][0], c['origin'][1], c['origin'][2], -c['origin'][0], c['origin'][1] + c['size'][1], c['origin'][2] + c['size'][2]]
    piv = lambda n: [-osso[n]['pivot'][0] + 0.0, *osso[n]['pivot'][1:]]  # noqa: E731
    b, h = caixa('body'), caixa('head')
    cx, cy, cz = ((b[k] + b[k + 3]) / 2 for k in range(3))
    dy, pesc = (b[4] - b[1]) / 4, piv('head')
    r = [piv('right_leg'), piv('left_leg'), piv('right_arm'), piv('left_arm'), pesc, [cx, cy + dy, cz - 1], [cx, cy - dy, cz - 1], [cx, cy + dy, cz + 1],
         [cx, cy - dy, cz + 1], [pesc[0], (h[1] + h[4]) / 2, (h[2] + h[5]) / 2]]
    r += [[piv(n)[0], caixa(n)[1], piv(n)[2]] for n in ('right_arm', 'left_arm')] + [piv('right_shin'), piv('left_shin')]
    r += [[piv(n)[0], caixa(n)[1], piv(n)[2]] for n in ('right_shin', 'left_shin')]
    return {'juntas': r, 'tronco': b, 'centros': [m['c'] for m in medidas(corpo, TODAS)]}


def geometrias(corpo):
    """Um modelo por pedaço, com o centro dele na origem (é em volta do centro que a física gira)."""
    saida = []
    for (nome, ossos, fora), m in zip(TODAS, medidas(corpo, TODAS)):
        centro = (-m['c'][0], m['c'][1], m['c'][2])
        cubos = []
        for c in (c for o in ossos for c in _cubos(corpo['bones'], o, fora)):
            d = json.loads(json.dumps(c))
            d['origin'] = [round(a - b, 4) + 0.0 for a, b in zip(c['origin'], centro)]
            cubos.append(d)
        saida.append({'description': {**corpo['description'], 'identifier': f'geometry.froggydude.peca_{nome}', 'visible_bounds_width': 24,
                                      'visible_bounds_height': 24, 'visible_bounds_offset': [0, 0, 0]},
                      'bones': [{'name': 'peca', 'pivot': [0, 0, 0], 'cubes': cubos}]})
    # a língua: gomos de 1 px de comprimento que a animação põe no lugar e estica; um mais escuro a cada três (no Java, 1 em 5 de 5 cm)
    gomos = [{'name': 'raiz', 'pivot': [0, 0, 0]}]
    for k in range(N):
        w = 0.05 * PX * (1.25 if k == N - 1 else 1)
        tom = {'uv': [0.25, 13.25 if k % 3 == 2 else 12.25], 'uv_size': [0.5, 0.5]}
        gomos.append({'name': f'c{k}', 'parent': 'raiz', 'pivot': [0, 0, 0], 'cubes': [
            {'origin': [round(-w, 4), round(-w, 4), -1.06], 'size': [round(2 * w, 4), round(2 * w, 4), 1.12],
             'uv': {f: dict(tom) for f in ('north', 'south', 'east', 'west', 'up', 'down')}}]})
    saida.append({'description': {'identifier': 'geometry.froggydude.corda', 'texture_width': 16, 'texture_height': 16, 'visible_bounds_width': 24,
                                  'visible_bounds_height': 24, 'visible_bounds_offset': [0, 0, 0]}, 'bones': gomos})
    return saida


# ---------------------------------------------------------------- as contas do cliente

def _anda(props):
    """De um tick do servidor pro outro em linha reta: na troca (vez) guarda onde estava e vai até o valor novo em 1/20 s."""
    p = lambda n: f"q.property('froggydude:{n}')"  # noqa: E731
    return ([f"v.troca={p('vez')}!=v.vez;", 'v.nova=v.vez<0;', f"v.vez={p('vez')};"]
            + [f"v.{n}0=v.troca?(v.nova?{p(n)}:v.{n}):v.{n}0;" for n in props]
            + ['v.u=v.troca?(v.nova?1:0):math.min(1,v.u+q.delta_time*20);']
            + [f"v.{n}=v.{n}0+({p(n)}-v.{n}0)*v.u;" for n in props])


def _zera(props):
    return ['v.vez=-1;', 'v.u=1;'] + [f'v.{n}=0;v.{n}0=0;' for n in props]


PECA = ['x', 'y', 'z', 'qx', 'qy', 'qz', 'qw']
CORDA = ['ex', 'ey', 'ez', 'th', 'sp', 'gx', 'gy', 'gz', 'fr', 'wv', 'lf']


def peca_pre():
    return _anda(PECA) + ['v.q2=math.max(0.0001,v.qx*v.qx+v.qy*v.qy+v.qz*v.qz+v.qw*v.qw);']


def peca_anim():
    """O giro (quatérnio, já no espaço do osso) vira os três ângulos na ordem que o Bedrock aplica (golpe_final.desmonta)."""
    return {'loop': True, 'bones': {'peca': {
        'position': [f'v.x*{PX:.4f}', f'v.y*{PX:.4f}', f'-v.z*{PX:.4f}'],
        'rotation': ['-math.atan2(2*(v.qy*v.qz+v.qw*v.qx),v.qw*v.qw+v.qz*v.qz-v.qx*v.qx-v.qy*v.qy)',
                     'math.asin(math.clamp(2*(v.qx*v.qz-v.qw*v.qy)/v.q2,-1,1))',
                     'math.atan2(2*(v.qx*v.qy+v.qw*v.qz),v.qw*v.qw+v.qx*v.qx-v.qy*v.qy-v.qz*v.qz)']}}}


def corda_pre():
    """
    ReviveScene.rope + cut: da boca (e) até a volta na cabeça, um arco de "sp" graus nela e reto até a junta (g). "fr" = quanto dela já
    saiu, "wv" a onda de lado, "lf" o arco pra cima. Tudo a partir do lugar da cabeça.
    """
    r = _anda(CORDA) + [
        f'v.fx={R_VOLTA:.4f}*math.cos(v.th);v.fz={R_VOLTA:.4f}*math.sin(v.th);',
        f'v.tx={R_VOLTA:.4f}*math.cos(v.th+v.sp);v.tz={R_VOLTA:.4f}*math.sin(v.th+v.sp);',
        'v.l0=math.max(0.001,math.sqrt((v.fx-v.ex)*(v.fx-v.ex)+(v.fz-v.ez)*(v.fz-v.ez)));',
        f'v.la={R_VOLTA * math.pi / 180:.6f}*math.abs(v.sp);',
        'v.lp=math.max(0.001,math.sqrt((v.gx-v.tx)*(v.gx-v.tx)+(v.gz-v.tz)*(v.gz-v.tz)));',
        'v.lt=math.max(0.001,math.sqrt(v.lp*v.lp+(v.gy-v.ey)*(v.gy-v.ey)));',
        'v.l1=v.l0+v.la;v.len=(v.l1+v.lt)*math.clamp(v.fr,0,1);v.si=v.sp<0?-1:1;',
    ]
    for k in range(N + 1):
        f = k / N
        onda = f'v.wv*{f:.5f}*math.sin({f * 540:.3f}-v.len*515.662)' if k else '0'
        r.append(f'v.s=v.len*{f:.5f};v.m=v.s<v.l0?0:(v.s<v.l1?1:2);v.k=v.m<1?v.s/v.l0:math.min(1,(v.s-v.l1)/v.lt);'
                 'v.a=v.m==1?v.th+v.si*(v.s-v.l0)/' + f'{R_VOLTA * math.pi / 180:.6f}:0;v.w={onda};'
                 # de lado: perpendicular (no chão) ao pedaço da língua em que o ponto está
                 'v.nx=v.m<1?(v.ez-v.fz)/v.l0:(v.m<2?-v.si*math.cos(v.a):(v.tz-v.gz)/v.lp);'
                 'v.nz=v.m<1?(v.fx-v.ex)/v.l0:(v.m<2?-v.si*math.sin(v.a):(v.gx-v.tx)/v.lp);'
                 f'v.x{k}=(v.m<1?v.ex+(v.fx-v.ex)*v.k:(v.m<2?{R_VOLTA:.4f}*math.cos(v.a):v.tx+(v.gx-v.tx)*v.k))+v.nx*v.w;'
                 f'v.y{k}=(v.m<2?v.ey:v.ey+(v.gy-v.ey)*v.k)+v.lf*{math.sin(math.pi * f):.5f};'
                 f'v.z{k}=(v.m<1?v.ez+(v.fz-v.ez)*v.k:(v.m<2?{R_VOLTA:.4f}*math.sin(v.a):v.tz+(v.gz-v.tz)*v.k))+v.nz*v.w;')
    return r


def corda_anim():
    ossos = {}
    for k in range(N):
        dx, dy, dz = (f'(v.{e}{k + 1}-v.{e}{k})' for e in 'xyz')
        ossos[f'c{k}'] = {'position': [f'v.x{k}*{PX:.4f}', f'v.y{k}*{PX:.4f}', f'-v.z{k}*{PX:.4f}'],
                          'rotation': [f'-math.atan2({dy},math.sqrt({dx}*{dx}+{dz}*{dz}))', f'math.atan2(-{dx},{dz})', 0],
                          'scale': [1, 1, f'math.max(0.001,math.sqrt({dx}*{dx}+{dy}*{dy}+{dz}*{dz})*{PX:.4f})']}
    return {'loop': True, 'bones': ossos}


# ---------------------------------------------------------------- os arquivos

def animacoes():
    return {'animation.froggydude.peca': peca_anim(), 'animation.froggydude.corda': corda_anim()}


def controles():
    lista = [f'Geometry.{n}' for n, _, _ in TODAS]
    return {'controller.render.froggydude_peca': {
                'arrays': {'textures': {'Array.skins': [f'Texture.s{i}' for i in range(32)]}, 'geometries': {'Array.partes': lista}},
                'geometry': "Array.partes[q.property('froggydude:parte')]", 'materials': [{'*': 'Material.default'}],
                'textures': ["Array.skins[q.property('froggydude:skin')]"]}}


def clientes(tex):
    """As duas entidades no cliente. Com o gore desligado (só pra quem escolheu) nada disso aparece: ele fica deitado inteiro."""
    ve = "q.property('froggydude:gore')>0"
    base = {'materials': {'default': 'entity_alphatest'}}
    peca = {**base, 'identifier': 'froggydude:pedaco', 'textures': {'default': tex['s0'], **tex},
            'geometry': {'default': 'geometry.froggydude.peca_cabeca', **{n: f'geometry.froggydude.peca_{n}' for n, _, _ in TODAS}},
            'scripts': {'scale': str(fita.ESCALA), 'initialize': _zera(PECA), 'pre_animation': peca_pre(), 'animate': ['peca']},
            'animations': {'peca': 'animation.froggydude.peca'}, 'render_controllers': [{'controller.render.froggydude_peca': ve}]}
    corda = {**base, 'identifier': 'froggydude:corda', 'textures': {'default': 'textures/entity/froggydude/lingua'},
             'geometry': {'default': 'geometry.froggydude.corda'},
             'scripts': {'scale': str(fita.ESCALA), 'initialize': _zera(CORDA), 'pre_animation': corda_pre(), 'animate': ['corda']},
             'animations': {'corda': 'animation.froggydude.corda'},
             'render_controllers': [{'controller.render.default': f"{ve}&&q.property('froggydude:fr')>0.01"}]}
    return {n: {'format_version': '1.10.0', 'minecraft:client_entity': {'description': d}} for n, d in (('pedaco', peca), ('corda', corda))}


def entidades():
    """No servidor as duas são um nada parado: sem peso, sem corpo, nada machuca."""
    num = lambda a, b, d=0.0: {'type': 'float', 'range': [float(a), float(b)], 'default': float(d), 'client_sync': True}  # noqa: E731
    int_ = lambda a, b, d=0: {'type': 'int', 'range': [a, b], 'default': d, 'client_sync': True}  # noqa: E731
    comum = {'vez': int_(0, 7), 'gore': int_(0, 1, 1)}
    props = {'pedaco': {**comum, 'parte': int_(0, 9), 'skin': int_(0, 31), **{n: num(-24, 24) for n in 'xyz'}, **{n: num(-1, 1, n == 'qw') for n in ('qx', 'qy', 'qz', 'qw')}},
             'corda': {**comum, **{n: num(-24, 24) for n in ('ex', 'ey', 'ez', 'gx', 'gy', 'gz')}, 'th': num(-1080, 1080), 'sp': num(-360, 360),
                       'fr': num(0, 1), 'wv': num(0, 1), 'lf': num(0, 1)}}
    return {n: {'format_version': '1.21.100', 'minecraft:entity': {
        'description': {'identifier': f'froggydude:{n}', 'is_spawnable': False, 'is_summonable': True, 'properties': {f'froggydude:{k}': v for k, v in ps.items()}},
        'components': {
            'minecraft:type_family': {'family': ['inanimate', 'froggydude_cena']}, 'minecraft:health': {'value': 1, 'max': 1},
            'minecraft:collision_box': {'width': 0.02, 'height': 0.02}, 'minecraft:physics': {'has_gravity': False, 'has_collision': False},
            'minecraft:pushable': {'is_pushable': False, 'is_pushable_by_piston': False},
            'minecraft:damage_sensor': {'triggers': [{'cause': 'all', 'deals_damage': 'no'}]}, 'minecraft:fire_immune': {},
            'minecraft:breathable': {'breathes_water': True, 'breathes_air': True, 'breathes_solids': True, 'breathes_lava': True},
            'minecraft:conditional_bandwidth_optimization': {'default_values': {'max_optimized_distance': 80, 'max_dropped_ticks': 0, 'use_motion_prediction_hints': False}}}}}
        for n, ps in props.items()}
