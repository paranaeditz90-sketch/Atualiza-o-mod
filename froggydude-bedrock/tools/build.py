#!/usr/bin/env python3
"""Monta o FroggyDude pro Minecraft Bedrock (.mcaddon) a partir dos arquivos do mod Java.

O corpo, as animações e as skins vêm de ../froggydude-mod (a fonte é uma só: mudou lá, roda isto de novo). O cérebro
(src/bp/scripts) é escrito pro Bedrock, com os mesmos tempos e danos. A voz NÃO vai pro Git: vem de
../froggydude-mod/voz-privada, igual no Java; sem a pasta, o pacote sai sem a voz.

    python3 tools/build.py            # monta build/bp, build/rp e build/FroggyDude-Bedrock-<versão>.mcaddon
"""
import json
import re
import shutil
import sys
import zipfile
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import fita  # noqa: E402
import golpe_final  # noqa: E402
import isca  # noqa: E402
import pecas  # noqa: E402
import tela  # noqa: E402

AQUI = Path(__file__).resolve().parent.parent
JAVA = AQUI.parent / 'froggydude-mod'
ASSETS = JAVA / 'src/main/resources/assets/froggydude'
VOZ = JAVA / 'voz-privada/resourcepacks/froggydude_voz/assets/froggydude'
SRC, OUT = AQUI / 'src', AQUI / 'build'
VERSAO = json.loads((SRC / 'versao.json').read_text())
NUM = VERSAO['versao']
API = '2.6.0'            # @minecraft/server: a primeira com tudo que o cérebro usa
TELAS = '2.0.0'          # @minecraft/server-ui: as telas de configuração
MOTOR = [1, 26, 10]      # o Minecraft que traz essa API
ESCALA = 1.05            # FroggydudeEntity.MODEL_SCALE
UUID = {
    'bp': '6d0f2a5e-3b1c-4c2b-9f0a-51f0c4b7a101', 'dados': '6d0f2a5e-3b1c-4c2b-9f0a-51f0c4b7a102',
    'script': '6d0f2a5e-3b1c-4c2b-9f0a-51f0c4b7a103', 'rp': '6d0f2a5e-3b1c-4c2b-9f0a-51f0c4b7a104',
    'recursos': '6d0f2a5e-3b1c-4c2b-9f0a-51f0c4b7a105',
}


def grava(p, dado):
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(dado if isinstance(dado, str) else json.dumps(dado, ensure_ascii=False, separators=(',', ':')), encoding='utf-8')


# ------------------------------------------------------------------ animações

def lacos_do_java():
    """O laço de cada animação é o que o código Java pede (RawAnimation), não o do arquivo."""
    txt = (JAVA / 'src/main/java/com/froggydude/entity/FroggydudeEntity.java').read_text(encoding='utf-8')
    r = {}
    for modo, nome in re.findall(r'RawAnimation\.begin\(\)\s*\.(thenLoop|thenPlayAndHold|then)\("([a-z_0-9]+)"', txt):
        r[nome] = True if modo == 'thenLoop' else 'hold_on_last_frame'
    return r


# o relógio das que acompanham a velocidade de verdade (FroggydudeEntity.mainAnimSpeed; ground_speed em blocos/s)
RITMO = {
    'walk': 'math.clamp(q.ground_speed*0.625,0.5,1.6)',
    'run': 'math.clamp(0.3+q.ground_speed*0.0475,0.45,1.3)',
    'run_frenzy': 'math.clamp(0.5+q.ground_speed*0.04,0.5,1.4)',
    'smash': '2.0',  # 1 soco a cada 5 ticks (o ciclo tem 10)
    'pin_hold': "q.property('froggydude:ritmo')",
    'feed_mob': "q.property('froggydude:ritmo')",
}
EM_PE = {'idle', 'walk'}
# as cores que ficam na boca dele depois de comer (BloodType do Java), na ordem de NA_BOCA (src/bp/scripts/sangue.js):
# sangue, zumbi, creeper e aranha, enderman, ferro e osso, blaze, slime; cada uma em 3 forças
BOCAS = (0x8E0A0A, 0x4B1A0C, 0x4E8A1E, 0x6B1C92, 0xD9D9D0, 0xEFAE2E, 0x7CC45A)
TOCOS = {'finisher': 'tocos', 'finisher_r': 'tocos_r', 'finisher_h': 'tocos_h', 'arm_rip': 'tocos_braco'}  # com os tocos de carne à mostra
MIRA = {'bite', 'tongue_whip', 'tongue_grab', 'tongue_capture', 'tongue_throw'}


def instantes(quadros):
    """Dois quadros no mesmo instante ("1.3" e "1.30") = um salto (o mortal fecha os 360 graus e zera): no Bedrock é pre/post."""
    r = {}
    for t, v in quadros.items():
        igual = next((k for k in r if float(k) == float(t)), None)
        if igual is None:
            r[t] = v
        else:
            r[igual] = {'pre': r[igual], 'post': v}
    return r


# (0.1.1) o relógio do Java: o GeckoLib mistura 3 ticks com a pose de antes e só então a animação começa a contar. Os golpes
# de uma vez só seguram o 1º quadro 0,15 s; as voltas da marreta e da flexão começam no ponto da volta em que o Java está
# (FroggydudeEntity.smashAnimTicks e pushupAnimTicks). Assim o punho, a mordida e a língua caem no mesmo tick do dano.
MISTURA = 0.15
COMECA = {'smash': 0.25, 'pin_hold': 0.20, 'feed_mob': 0.20}
# estas no Java andam no relógio da cena, sem esperar a mistura (PacedAnimationController.externalClock). Até o 0.1.8 o golpe final
# esperava, e o corpo dele ia 3 ticks atrás do som e do sangue
NA_HORA = {'finisher', 'finisher_r', 'head_grab'}


def seg(t):
    return f'{t:.5f}'.rstrip('0').rstrip('.') or '0'


def atrasa(d):
    """Segura o primeiro quadro pelos 3 ticks da mistura."""
    d['animation_length'] = round(d['animation_length'] + MISTURA, 5)
    for canais in d['bones'].values():
        for c, q in canais.items():
            if isinstance(q, dict):
                v = list(q.items())
                canais[c] = {'0.0': v[0][1], **{seg(float(t) + MISTURA): x for t, x in v}}


def gira(d, de):
    """A volta passa a começar no instante "de" (a mesma volta, só o começo muda)."""
    fim = d['animation_length']
    for canais in d['bones'].values():
        for c, q in canais.items():
            if not isinstance(q, dict):
                continue
            v = sorted((float(t), x) for t, x in q.items())
            if len(v) < 2:
                continue
            def em(t):
                for (a, x), (b, y) in zip(v, v[1:]):
                    if a <= t <= b:
                        k = 0 if b == a else (t - a) / (b - a)
                        return [round(m + (n - m) * k, 4) for m, n in zip(x, y)]
                return v[-1][1]
            novo = {0.0: em(de), **{round((t - de) % fim, 5): x for t, x in v if 0 < t < fim and abs(t - de) > 1e-6}, fim: em(de)}
            canais[c] = {seg(t): novo[t] for t in sorted(novo)}


def animacoes(pivos):
    fonte = json.loads((ASSETS / 'animations/froggydude.animation.json').read_text())['animations']
    lacos, saida = lacos_do_java(), {}
    for nome, a in fonte.items():
        d = json.loads(json.dumps(a))
        d['loop'] = lacos.get(nome, d['loop'])
        for canais in d['bones'].values():
            for c, q in canais.items():
                if isinstance(q, dict):
                    canais[c] = instantes(q)
        if nome in COMECA:
            gira(d, COMECA[nome])
        elif d['loop'] is not True and not nome.endswith('_ext') and nome not in NA_HORA:  # (a língua no Java não tem mistura)
            atrasa(d)
        if nome in RITMO:
            d['anim_time_update'] = f'q.anim_time+q.delta_time*{RITMO[nome]}'
        if nome.endswith('_ext'):
            # 100 na animação = a língua inteira: vira o comprimento de verdade, que o cérebro manda (em blocos)
            for t, v in d['bones']['tongue']['scale'].items():
                d['bones']['tongue']['scale'][t] = [v[0], v[1], f"math.max(0.001,{v[2] / 100:g}*q.property('froggydude:lingua')*{16 / ESCALA:.4f})"]
        if nome in ('run', 'run_frenzy'):
            # as patadas (strideEffects): poeira a cada meia passada, barulho nas de trás
            n = round(d['animation_length'] / (0.25 if nome == 'run' else 0.3))
            passo = d['animation_length'] / n
            d['particle_effects'] = {f'{i * passo / 2:.3f}': {'effect': 'poeira'} for i in range(2 * n)}
            d['sound_effects'] = {f'{i * passo:.3f}': {'effect': 'galope'} for i in range(n)}
        if nome == 'weapon_eat':
            d['bones']['carne'] = isca.encolhe()
        saida[f'animation.froggydude.{nome}'] = d
    # o olhar por cima da pose (FroggydudeModel.setCustomAnimations)
    saida['animation.froggydude.olhar'] = {'loop': True, 'bones': {'head': {'rotation': [
        'math.clamp(q.target_x_rotation,-30,35)', 'math.clamp(q.target_y_rotation,-25,25)', 0]}}}
    saida['animation.froggydude.mirar'] = {'loop': True, 'bones': {'head': {'rotation': ['math.clamp(q.target_x_rotation,-30,35)', 0, 0]}}}
    saida['animation.froggydude.mirar_alto'] = {'loop': True, 'bones': {'head': {'rotation': ['math.clamp(q.target_x_rotation,-50,35)', 0, 0]}}}
    # nadando ele deita e aponta pra onde vai, até 50 graus (FroggydudeRenderer.applyRotations), girando a 0,9 bloco do chão
    tomba = '(90+(q.ground_speed>0.6?math.clamp(math.atan2(-q.vertical_speed,q.ground_speed),-50,50):0))'
    alto = 0.9 * 16 / ESCALA
    saida['animation.froggydude.nadar'] = {'loop': True, 'bones': {'root': {
        'rotation': [tomba, 0, 0], 'position': [0, f'{alto:.3f}*(1-math.cos({tomba}))', f'{alto:.3f}*math.sin({tomba})']}}}
    # quem ele pegou, no corpo do jogador: deitado de costas com os pés pra ele, e pendurado na língua se debatendo
    saida['animation.froggydude.vitima_deitada'] = {'loop': True, 'animation_length': 0.5, 'override_previous_animation': True, 'bones': {
        'head': {'rotation': [0, 0, 0]},
        # o corpo acompanha a cabeça, que é virada pra ele
        'root': dict(zip(('rotation', 'position'), golpe_final.vira_junto((-90, 0, 0), (0, 2, -26)))),
        'leftArm': {'rotation': ['-10+math.sin(q.anim_time*720)*14', 0, -38]}, 'rightArm': {'rotation': ['-10-math.sin(q.anim_time*720)*14', 0, 38]},
        'leftLeg': {'rotation': ['math.sin(q.anim_time*720+90)*10', 0, -7]}, 'rightLeg': {'rotation': ['-math.sin(q.anim_time*720+90)*10', 0, 7]}}}
    # o mesmo, pra tela de quem está deitado: sem tamanho e embaixo do chão. (Era "q.is_local_player?0:1" na de cima, mas em 3ª pessoa
    # o jogo responde 0 e a cabeça dela ficava na frente da câmera: vídeo do LM, 29/12)
    saida['animation.froggydude.vitima_sumida'] = {'loop': True, 'animation_length': 0.5, 'override_previous_animation': True, 'bones': {
        'root': {'position': [0, -80, 0], 'scale': 0}}}
    # erguida: os braços presos embaixo da volta e as pernas penduradas, como no Java (lá ela não se mexe enquanto está presa)
    saida['animation.froggydude.vitima_erguida'] = {'loop': True, 'animation_length': 1.0, 'override_previous_animation': True, 'bones': {
        'leftArm': {'rotation': [0, 0, 0]}, 'rightArm': {'rotation': [0, 0, 0]}, 'leftLeg': {'rotation': [0, 0, 0]}, 'rightLeg': {'rotation': [0, 0, 0]}}}
    # (0.1.1) com 'bones' vazio o Bedrock recusa o ARQUIVO INTEIRO: nenhuma animação tocava (tools/teste/leitor.sh pega isso)
    saida['animation.froggydude.vitima_solta'] = {'loop': False, 'animation_length': 0.05, 'bones': {'root': {'rotation': [0, 0, 0]}}}
    saida['animation.froggydude.fita'] = fita.fita_anim()  # a língua curva que ergue
    # o golpe final: a vítima perdendo os braços e a cabeça (que vão parar na boca dele) e os tocos
    saida['animation.froggydude.vitima_final'], saida['animation.froggydude.tocos'], saida['animation.froggydude.vitima_inteira'] = golpe_final.anima(saida['animation.froggydude.finisher'], pivos)
    # a mesma cena pra quem a língua já tinha deixado sem o braço esquerdo
    saida['animation.froggydude.vitima_final_r'], saida['animation.froggydude.tocos_r'], saida['animation.froggydude.vitima_inteira_r'] = golpe_final.anima(saida['animation.froggydude.finisher_r'], pivos, golpe_final.SEM_ESQUERDO)
    # a cutscene da cabeça: ela com a cabeça na boca dele e, se não se soltou, a mesma cena só da cabeça (Finisher.HEAD_ONLY)
    saida['animation.froggydude.finisher_h'] = golpe_final.corta(saida['animation.froggydude.finisher'], golpe_final.SO_CABECA)
    saida['animation.froggydude.vitima_final_h'], saida['animation.froggydude.tocos_h'], saida['animation.froggydude.vitima_inteira_h'] = golpe_final.anima(saida['animation.froggydude.finisher_h'], pivos, golpe_final.SO_CABECA, True)
    saida['animation.froggydude.vitima_cabeca'] = golpe_final.presa_na_boca()
    # arrancando o braço: quem olha, a própria vítima, e o toco na ponta; e o braço que ele come
    saida['animation.froggydude.vitima_braco'], saida['animation.froggydude.vitima_braco_eu'], saida['animation.froggydude.tocos_braco'] = golpe_final.arranca(saida['animation.froggydude.arm_rip'], pivos)
    saida['animation.froggydude.braco'] = golpe_final.anima_braco()
    # sem o braço esquerdo, até morrer (scripts/braco.js)
    saida['animation.froggydude.sem_braco'] = {'loop': True, 'animation_length': 1.0, 'bones': {'leftArm': {'scale': 0}, 'leftItem': {'scale': 0}}}
    saida.update(pecas.animacoes())  # o renascer: os pedaços e a língua enrolada
    return {'format_version': '1.8.0', 'animations': saida}, list(fonte) + ['finisher_h']


def controlador(nomes):
    """Um estado por animação; o número vem do cérebro. Mistura de 3 ticks entre uma e outra (MAIN_BLEND)."""
    corpo = [n for n in nomes if not n.endswith('_ext') and n != 'tongue_hidden']
    estados = {}
    for i, n in enumerate(corpo):
        anims = [n]
        if n in EM_PE:
            anims.append('olhar')
        if n in MIRA:
            anims.append('mirar_alto' if n in ('tongue_capture', 'tongue_throw') else 'mirar')
        anims.append(n + '_ext' if n + '_ext' in nomes else 'tongue_hidden')
        if n == 'swim':
            anims.append('nadar')
        if n in TOCOS:
            anims.append(TOCOS[n])
        estados[n] = {'animations': anims, 'blend_transition': 0.15, 'blend_via_shortest_path': True,
                      'transitions': [{m: f"q.property('froggydude:anim')=={j}"} for j, m in enumerate(corpo) if j != i]}
    return {'format_version': '1.10.0', 'animation_controllers': {
        'controller.animation.froggydude.corpo': {'initial_state': 'idle', 'states': estados}}}, corpo


# ------------------------------------------------------------------ modelo

def modelos():
    g = json.loads((ASSETS / 'geo/froggydude.geo.json').read_text())
    corpo = g['minecraft:geometry'][0]
    corpo['description'].update(visible_bounds_width=8, visible_bounds_height=6)
    lingua = json.loads(json.dumps(corpo))
    lingua['description'].update(identifier='geometry.froggydude.lingua', texture_width=16, texture_height=16,
                                 visible_bounds_width=24)
    for b in lingua['bones']:
        b.pop('cubes', None)
    next(b for b in lingua['bones'] if b['name'] == 'tongue')['cubes'] = fita.chicote()
    return {'format_version': '1.12.0', 'minecraft:geometry': [corpo]}, {'format_version': '1.12.0', 'minecraft:geometry': [lingua]}


# ------------------------------------------------------------------ sons

# estes acompanham a pessoa (ClientboundSoundEntityPacket nela): correndo, não ficam pra trás
NA_CABECA = {'froggydude.sky_prophecy', 'froggydude.sky_scream'}

def sons(rp):
    """Os sons da voz com os mesmos nomes do Java; 'max_distance' = o alcance de lá (volume acima de 1 = mais longe)."""
    defs, misto = {}, {}
    if not (VOZ / 'sounds.json').is_file():
        print('AVISO: sem froggydude-mod/voz-privada: o pacote sai SEM a voz do FroggyDude')
        return defs, misto
    fonte = json.loads((VOZ / 'sounds.json').read_text())
    usados = set()
    for nome, d in fonte.items():
        lista, longe, jogo = [], 16, 0
        for s in d['sounds']:
            s = {'name': s} if isinstance(s, str) else s
            ns, _, caminho = s['name'].rpartition(':')
            if ns != 'froggydude' or not caminho.startswith('voz/'):
                jogo += s.get('weight', 1)
                continue  # os do Minecraft o cérebro toca pelo nome do Bedrock
            arq = VOZ / 'sounds' / (caminho + '.ogg')
            if not arq.is_file():
                sys.exit(f'{nome}: falta {arq}')
            usados.add(caminho)
            longe = max(longe, s.get('attenuation_distance', 16) * max(1, s.get('volume', 1)))
            lista.append({'name': f'sounds/froggydude/{caminho}', 'volume': min(1.0, s.get('volume', 1)), 'weight': s.get('weight', 1),
                          **({'stream': True} if s.get('stream') else {}), 'load_on_low_memory': True})
        if not lista:
            continue
        fala = nome.startswith('froggydude.voice.')
        if jogo:  # mistura com som do Minecraft (a mordida): a voz vai à parte, com a chance dela
            misto[nome] = round(sum(x['weight'] for x in lista) / (jogo + sum(x['weight'] for x in lista)), 3)
            nome += '.voz'
        if nome in NA_CABECA:
            for x in lista:
                x['is3D'] = False
        defs[nome] = {'category': 'hostile', 'min_distance': 3.0, 'max_distance': float(max(longe, 40 if fala else longe)), 'sounds': lista}
    for c in usados:
        dst = rp / 'sounds/froggydude' / (c + '.ogg')
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(VOZ / 'sounds' / (c + '.ogg'), dst)
    grava(rp / 'sounds/sound_definitions.json', {'format_version': '1.20.20', 'sound_definitions': defs})
    return defs, misto


def falas():
    """As falas em ordem e a duração de cada uma, direto do VoiceLine/VoiceSituation do Java."""
    pasta = JAVA / 'src/main/java/com/froggydude/entity/voice'
    linhas = {a: (b, int(c)) for a, b, c in re.findall(r'^\s+([A-Z_0-9]+)\("([a-z_0-9]+)", (\d+)\)', (pasta / 'VoiceLine.java').read_text(encoding='utf-8'), re.M)}
    sit = {}
    for nome, ini, lista in re.findall(r'^\s+([A-Z_]+)\((\d+), ([A-Z_0-9, ]+)\)', (pasta / 'VoiceSituation.java').read_text(encoding='utf-8'), re.M):
        sit[nome] = {'volta': int(ini), 'falas': [linhas[x.strip()] for x in lista.split(',')]}
    return sit


# ------------------------------------------------------------------ textos

def textos():
    """
    Cada .lang leva os textos do idioma dele e mais as duas cópias fixas (froggydude.pt.* e froggydude.en.*): é o que deixa cada
    jogador escolher o idioma do mod sem trocar o do Minecraft (scripts/ajustes.js).
    """
    le = {n: [x.split('=', 1) for x in (SRC / f'textos/{f}.lang').read_text(encoding='utf-8').splitlines() if '=' in x] for n, f in (('pt', 'pt_BR'), ('en', 'en_US'))}
    chaves = {n: [k for k, _ in v] for n, v in le.items()}
    if chaves['pt'] != chaves['en']:
        sys.exit(f"textos diferentes: {set(chaves['pt']) ^ set(chaves['en']) or 'a ordem'}")
    # (LM 29/12) o V na lista de pacotes: o jogo guarda todas as versões instaladas, e sem ele todas apareciam iguais
    def numero(t):
        return t.replace('{V}', f'V{NUM[-1]}').replace('{VERSAO}', '.'.join(map(str, NUM)))
    fixo = [f"froggydude.{n}.{k[len('froggydude.'):]}={numero(v)}" for n in ('pt', 'en') for k, v in le[n] if k.startswith('froggydude.')]
    return {lang: '\n'.join([f'{k}={numero(v)}' for k, v in le[n]] + fixo) + '\n' for lang, n in (('en_US', 'en'), ('pt_BR', 'pt'), ('pt_PT', 'pt'))}


# ------------------------------------------------------------------ montagem

def main():
    shutil.rmtree(OUT, ignore_errors=True)
    bp, rp = OUT / 'bp', OUT / 'rp'
    shutil.copytree(SRC / 'bp', bp)
    shutil.copytree(SRC / 'rp', rp)

    m, l = modelos()
    anim, nomes = animacoes({b['name']: tuple(b['pivot']) for b in m['minecraft:geometry'][0]['bones']})
    contr, corpo = controlador(nomes)
    grava(rp / 'animations/froggydude.animation.json', anim)
    grava(rp / 'animation_controllers/froggydude.animation_controllers.json', contr)
    grava(rp / 'models/entity/froggydude.geo.json', m)
    grava(rp / 'models/entity/froggydude_lingua.geo.json', l)
    grava(rp / 'models/entity/froggydude_tocos.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [golpe_final.tocos_geo()]})
    grava(rp / 'models/entity/froggydude_braco.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [golpe_final.braco_geo(m['minecraft:geometry'][0]), golpe_final.toco_geo()]})
    grava(rp / 'models/entity/froggydude_carne.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [isca.geo(m['minecraft:geometry'][0]), isca.NADA]})
    grava(rp / 'models/entity/froggydude_pecas.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': pecas.geometrias(m['minecraft:geometry'][0])})
    grava(rp / 'models/entity/froggydude_fita.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [fita.fita_geo(m['minecraft:geometry'][0]), fita.volta_geo()]})

    # skins: tipo (normal, queimado, comeu, arrebentado) x sangue (0-3) x boca aberta
    tex, peles = {}, rp / 'textures/entity/froggydude'
    peles.mkdir(parents=True)
    for v, tipo in enumerate(('normal', 'burned', 'fed', 'smashed')):
        for g in range(4):
            for boca in (0, 1):
                nome = f'froggydude_{tipo}_{g}' + ('_open' if boca else '')
                shutil.copyfile(ASSETS / f'textures/entity/{nome}.png', peles / (nome + '.png'))
                tex[f's{v * 8 + g * 2 + boca}'] = f'textures/entity/froggydude/{nome}'
    (peles / 'lingua.png').write_bytes(fita.textura())
    shutil.copyfile(ASSETS / 'textures/entity/arm_stump.png', peles / 'toco.png')
    (peles / 'braco.png').write_bytes(golpe_final.braco_png(fita.png))
    mancha = tela.le_png((ASSETS / 'textures/entity/froggydude_mouth_stain.png').read_bytes())
    for i, cor in enumerate(BOCAS):
        for j, forca in enumerate((0.17, 0.5, 0.9)):
            rgb = [((cor >> k) & 255) / 255 * 0.9 for k in (16, 8, 0)]  # molhado: um pouco mais escuro que a cor pura (MouthStainLayer)
            (peles / f'boca_{i * 3 + j}.png').write_bytes(fita.png([[(*(round(p[k] * rgb[k]) for k in range(3)), round(p[3] * (0.35 + 0.65 * forca))) for p in l] for l in mancha]))
            tex[f'b{i * 3 + j}'] = f'textures/entity/froggydude/boca_{i * 3 + j}'
    # o sangue na tela
    for nome, b in tela.respingos([tela.le_png((ASSETS / f'textures/gui/blood_splat_{i}.png').read_bytes()) for i in range(6)], fita.png).items():
        (rp / f'textures/ui/froggydude/{nome}.png').write_bytes(b)
    grava(rp / 'ui/hud_screen.json', tela.hud())
    # o triângulo do alerta (textures/gui/alert.png), como uma letra: \ue... no texto em cima da barra de itens
    alerta, vazio = tela.le_png((ASSETS / 'textures/gui/alert.png').read_bytes()), (0, 0, 0, 0)
    (rp / 'font').mkdir()
    (rp / 'font/glyph_EC.png').write_bytes(fita.png([[*(alerta[y] if y < len(alerta) else [vazio] * len(alerta)), *[vazio] * (256 - len(alerta))] for y in range(256)]))
    (rp / 'textures/items').mkdir(parents=True, exist_ok=True)
    shutil.copyfile(ASSETS / 'textures/entity/arm_stump.png', rp / 'textures/items/froggydude_toco.png')
    # o toco no ombro: um item preso na mão esquerda de quem perdeu o braço, desenhado no corpo (em 1ª pessoa não aparece)
    grava(rp / 'attachables/toco.json', {'format_version': '1.10.0', 'minecraft:attachable': {'description': {
        'identifier': 'froggydude:toco', 'materials': {'default': 'entity_alphatest'}, 'textures': {'default': 'textures/entity/froggydude/toco'},
        'geometry': {'default': 'geometry.froggydude.toco_item'}, 'render_controllers': [{'controller.render.default': '!c.is_first_person'}]}}})
    grava(rp / 'textures/item_texture.json', {'resource_pack_name': 'froggydude', 'texture_name': 'atlas.items',
                                              'texture_data': {'froggydude_toco': {'textures': ['textures/items/froggydude_toco']}}})
    (rp / 'textures/particle').mkdir(parents=True, exist_ok=True)
    for a, b in (('particle/blood_0', 'froggydude_sangue'), ('particle/dust_puff_0', 'froggydude_poeira'), ('misc/blood_pool', 'froggydude_poca')):
        shutil.copyfile(ASSETS / f'textures/{a}.png', rp / f'textures/particle/{b}.png')

    grava(rp / 'render_controllers/froggydude.render_controllers.json', {'format_version': '1.8.0', 'render_controllers': {
        'controller.render.froggydude': {'arrays': {'textures': {'Array.skins': [f'Texture.s{i}' for i in range(32)]}},
                                         'geometry': 'Geometry.default', 'materials': [{'*': 'Material.default'}],
                                         'textures': ["Array.skins[q.property('froggydude:skin')]"]},
        # a boca suja: o mesmo corpo de novo, só com a mancha
        'controller.render.froggydude_boca': {'arrays': {'textures': {'Array.bocas': [f'Texture.b{i}' for i in range(len(BOCAS) * 3)]}},
                                              'geometry': 'Geometry.default', 'materials': [{'*': 'Material.mancha'}],
                                              'textures': ["Array.bocas[q.property('froggydude:boca')-1]"]},
        'controller.render.froggydude_lingua': {'geometry': 'Geometry.lingua', 'materials': [{'*': 'Material.default'}],
                                                'textures': ['Texture.lingua']},
        'controller.render.froggydude_tocos': {'geometry': 'Geometry.tocos', 'materials': [{'*': 'Material.default'}], 'textures': ['Texture.toco']},
        'controller.render.froggydude_braco': {'geometry': 'Geometry.braco', 'materials': [{'*': 'Material.default'}], 'textures': ['Texture.braco']},
        'controller.render.froggydude_fita': {'geometry': 'Geometry.fita', 'materials': [{'*': 'Material.default'}], 'textures': ['Texture.lingua']},
        # a carne na boca enquanto ele come a isca
        'controller.render.froggydude_carne': {'arrays': {'textures': {'Array.carnes': [f'Texture.c{i}' for i in range(len(isca.CARNES))]}},
                                               'geometry': 'Geometry.carne', 'materials': [{'*': 'Material.default'}],
                                               'textures': ["Array.carnes[q.property('froggydude:carne')-1]"]},
        **pecas.controles()}})
    grava(rp / 'entity/froggydude.entity.json', {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
        'identifier': 'froggydude:froggydude', 'materials': {'default': 'entity_alphatest', 'mancha': 'entity_alphablend'},
        'textures': {'default': tex['s0'], **tex, **{f'c{i}': f'textures/items/{d}' for i, (_, d) in enumerate(isca.CARNES)}, 'lingua': 'textures/entity/froggydude/lingua', 'toco': 'textures/entity/froggydude/toco', 'braco': 'textures/entity/froggydude/braco'},
        'geometry': {'default': 'geometry.froggydude', 'tocos': 'geometry.froggydude.tocos', 'braco': 'geometry.froggydude.braco', 'carne': 'geometry.froggydude.carne', 'lingua': 'geometry.froggydude.lingua', 'fita': 'geometry.froggydude.fita'},
        'scripts': {'scale': str(ESCALA), 'pre_animation': fita.variaveis(), 'animate': ['corpo', {'fita': "q.property('froggydude:fita')>0"}, {'braco': "q.property('froggydude:braco')>0"}]},
        'animations': {'corpo': 'controller.animation.froggydude.corpo', 'olhar': 'animation.froggydude.olhar',
                       'mirar': 'animation.froggydude.mirar', 'mirar_alto': 'animation.froggydude.mirar_alto', 'fita': 'animation.froggydude.fita', 'nadar': 'animation.froggydude.nadar', 'tocos': 'animation.froggydude.tocos', 'tocos_r': 'animation.froggydude.tocos_r', 'tocos_braco': 'animation.froggydude.tocos_braco', 'tocos_h': 'animation.froggydude.tocos_h', 'braco': 'animation.froggydude.braco', **{n: f'animation.froggydude.{n}' for n in nomes}},
        'particle_effects': {'poeira': 'froggydude:poeira'}, 'sound_effects': {'galope': 'mob.horse.gallop'},
        # renascendo, quem aparece são os pedaços; quem desligou o gore continua vendo ele inteiro, deitado
        'render_controllers': [{'controller.render.froggydude': "q.property('froggydude:pecas')<1||(q.property('froggydude:pecas')<2&&q.property('froggydude:gore')<1)"},
                               {'controller.render.froggydude_boca': "q.property('froggydude:boca')>0&&q.property('froggydude:pecas')<1&&q.property('froggydude:gore')>0"},
                               {'controller.render.froggydude_lingua': "q.property('froggydude:lingua')>0.1&&q.property('froggydude:fita')<1"},
                               {'controller.render.froggydude_fita': "q.property('froggydude:fita')>0"},
                               {'controller.render.froggydude_braco': "q.property('froggydude:braco')>0&&q.property('froggydude:gore')>0"},
                               {'controller.render.froggydude_carne': "q.property('froggydude:carne')>0"},
                               {'controller.render.froggydude_tocos': '(' + '||'.join(f"q.property('froggydude:anim')=={corpo.index(n)}" for n in TOCOS) + ")&&q.property('froggydude:gore')>0"}],
        'spawn_egg': {'base_color': '#3f8f3a', 'overlay_color': '#1c1c1c'}}}})

    # o gancho da língua: carrega quem foi pego e mostra a volta no peito. Quem está preso, em 1ª pessoa, não vê a volta
    # (no Java também: colada na câmera ela tapava metade da tela)
    grava(rp / 'entity/gancho.entity.json', {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
        'identifier': 'froggydude:gancho', 'materials': {'default': 'entity_alphatest'}, 'textures': {'default': 'textures/entity/froggydude/lingua'},
        'geometry': {'default': 'geometry.froggydude.volta'}, 'render_controllers': [{'controller.render.default': 'q.distance_from_camera>2.0'}]}}})

    servidor, cliente = isca.guia()
    grava(bp / 'entities/isca.json', servidor)
    grava(rp / 'entity/isca.entity.json', cliente)
    for n, e in pecas.clientes(tex).items():
        grava(rp / f'entity/{n}.entity.json', e)
    for n, e in pecas.entidades().items():
        grava(bp / f'entities/{n}.json', e)

    defs, misto = sons(rp)
    grava(bp / 'scripts/gerado.js', '// GERADO por tools/build.py (não editar)\n'
          f'export const VERSAO = "{".".join(map(str, NUM))}";\n'
          f'export const ANIM = {json.dumps({n: i for i, n in enumerate(corpo)})};\n'
          f'export const FALAS = {json.dumps(falas())};\n'
          f'export const SONS = {json.dumps({k: v["max_distance"] for k, v in defs.items()})};\n'
          f'export const MISTO = {json.dumps(misto)};\n'
          f'export const TELA = {json.dumps(tela.pro_script(), ensure_ascii=False)};\n'
          f'export const CARNES = {json.dumps(["minecraft:" + n for n, _ in isca.CARNES])};\n'
          # os pedaços do renascer: centro e meia-caixa, em px do modelo (o x espelhado, como no Java)
          f'export const PECAS = {json.dumps(pecas.medidas(m["minecraft:geometry"][0]))};\n'
          # o corpo mole: as juntas, a caixa do tronco e o centro de cada parte desenhada
          f'export const MOLE = {json.dumps(pecas.juntas(m["minecraft:geometry"][0]))};\n')
    grava(bp / 'manifest.json', {'format_version': 2, 'header': {'name': f'FroggyDude: In Your World (Bedrock) V{NUM[-1]}', 'description': 'pack.description', 'uuid': UUID['bp'],
          'version': NUM, 'min_engine_version': MOTOR}, 'modules': [{'type': 'data', 'uuid': UUID['dados'], 'version': NUM},
          {'type': 'script', 'language': 'javascript', 'entry': 'scripts/main.js', 'uuid': UUID['script'], 'version': NUM}],
          'dependencies': [{'uuid': UUID['rp'], 'version': NUM}, {'module_name': '@minecraft/server', 'version': API}, {'module_name': '@minecraft/server-ui', 'version': TELAS}],
          'metadata': {'authors': ['LMzolaOFC'], 'license': 'All Rights Reserved'}})
    grava(rp / 'manifest.json', {'format_version': 2, 'header': {'name': f'FroggyDude: In Your World (Bedrock) V{NUM[-1]}', 'description': 'pack.description', 'uuid': UUID['rp'],
          'version': NUM, 'min_engine_version': MOTOR, 'pack_scope': 'world'}, 'modules': [{'type': 'resources', 'uuid': UUID['recursos'], 'version': NUM}],
          'metadata': {'authors': ['LMzolaOFC'], 'license': 'All Rights Reserved'}})
    for p in (bp, rp):
        for lang, t in textos().items():
            grava(p / f'texts/{lang}.lang', t)
        shutil.copyfile(SRC / 'pack_icon.png', p / 'pack_icon.png')
        grava(p / 'texts/languages.json', ['en_US', 'pt_BR', 'pt_PT'])

    alvo = OUT / f'FroggyDude-Bedrock-{".".join(map(str, NUM))}.mcaddon'
    with zipfile.ZipFile(alvo, 'w', zipfile.ZIP_DEFLATED) as z:
        for pasta, nome in ((bp, 'FroggyDude BP'), (rp, 'FroggyDude RP')):
            for f in sorted(pasta.rglob('*')):
                if f.is_file():
                    z.write(f, f'{nome}/{f.relative_to(pasta)}')
    print(f'{alvo.name}: {alvo.stat().st_size / 1e6:.1f} MB, {len(nomes)} animações, {len(tex)} skins, {len(defs)} sons')


if __name__ == '__main__':
    main()
