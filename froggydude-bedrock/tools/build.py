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

AQUI = Path(__file__).resolve().parent.parent
JAVA = AQUI.parent / 'froggydude-mod'
ASSETS = JAVA / 'src/main/resources/assets/froggydude'
VOZ = JAVA / 'voz-privada/resourcepacks/froggydude_voz/assets/froggydude'
SRC, OUT = AQUI / 'src', AQUI / 'build'
VERSAO = json.loads((SRC / 'versao.json').read_text())
NUM = VERSAO['versao']
API = '2.6.0'            # @minecraft/server: a primeira com tudo que o cérebro usa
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
MIRA = {'bite', 'tongue_whip', 'tongue_grab', 'tongue_capture', 'tongue_throw'}


def animacoes():
    fonte = json.loads((ASSETS / 'animations/froggydude.animation.json').read_text())['animations']
    lacos, saida = lacos_do_java(), {}
    for nome, a in fonte.items():
        d = json.loads(json.dumps(a))
        d['loop'] = lacos.get(nome, d['loop'])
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
        saida[f'animation.froggydude.{nome}'] = d
    # o olhar por cima da pose (FroggydudeModel.setCustomAnimations)
    saida['animation.froggydude.olhar'] = {'loop': True, 'bones': {'head': {'rotation': [
        'math.clamp(q.target_x_rotation,-30,35)', 'math.clamp(q.target_y_rotation,-25,25)', 0]}}}
    saida['animation.froggydude.mirar'] = {'loop': True, 'bones': {'head': {'rotation': ['math.clamp(q.target_x_rotation,-50,35)', 0, 0]}}}
    # quem ele pegou, no corpo do jogador: deitado de costas com os pés pra ele, e pendurado na língua se debatendo
    saida['animation.froggydude.vitima_deitada'] = {'loop': True, 'animation_length': 0.5, 'bones': {
        'root': {'rotation': [-90, 0, 0], 'position': [0, 2, -26]},
        'leftArm': {'rotation': ['-10+math.sin(q.anim_time*720)*14', 0, -38]}, 'rightArm': {'rotation': ['-10-math.sin(q.anim_time*720)*14', 0, 38]},
        'leftLeg': {'rotation': ['math.sin(q.anim_time*720+90)*10', 0, -7]}, 'rightLeg': {'rotation': ['-math.sin(q.anim_time*720+90)*10', 0, 7]}}}
    saida['animation.froggydude.vitima_erguida'] = {'loop': True, 'animation_length': 1.0, 'bones': {
        'leftArm': {'rotation': ['-120+math.sin(q.anim_time*1080)*25', 0, -20]}, 'rightArm': {'rotation': ['-120-math.sin(q.anim_time*1080)*25', 0, 20]},
        'leftLeg': {'rotation': ['math.sin(q.anim_time*1080)*32', 0, 0]}, 'rightLeg': {'rotation': ['-math.sin(q.anim_time*1080)*32', 0, 0]}}}
    saida['animation.froggydude.vitima_solta'] = {'loop': False, 'animation_length': 0.05, 'bones': {}}
    return {'format_version': '1.8.0', 'animations': saida}, list(fonte)


def controlador(nomes):
    """Um estado por animação; o número vem do cérebro. Mistura de 3 ticks entre uma e outra (MAIN_BLEND)."""
    corpo = [n for n in nomes if not n.endswith('_ext') and n != 'tongue_hidden']
    estados = {}
    for i, n in enumerate(corpo):
        anims = [n]
        if n in EM_PE:
            anims.append('olhar')
        if n in MIRA:
            anims.append('mirar')
        anims.append(n + '_ext' if n + '_ext' in nomes else 'tongue_hidden')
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
    # a fita (FroggydudeRenderer): 1 px de comprimento, esticada pelo osso; afina, arredonda na ponta e cai no meio
    import math
    N, W0, W1, ESP, Y, SAG, Z = 12, 2.6, 2.0, 0.25, 26.0, 0.7, -4.0
    def larg(f):
        w = W0 + (W1 - W0) * f
        return w * math.sqrt(max(0, 1 - ((f - 0.88) / 0.12) ** 2)) if f > 0.88 else w
    cubos = []
    for i in range(N):
        a, b = i / N, (i + 1) / N
        w = max(0.35, (larg(a) + larg(b)) / 2)
        y = Y - SAG * math.sin((a + b) / 2 * math.pi)
        face = {'uv': [8 - w, 16 * a], 'uv_size': [2 * w, 16 / N]}
        cubos.append({'origin': [round(-w, 4), round(y - ESP, 4), round(Z - b, 5)], 'size': [round(2 * w, 4), 2 * ESP, round(1 / N, 5)],
                      'uv': {k: face for k in ('up', 'down', 'north', 'south', 'east', 'west')}})
    next(b for b in lingua['bones'] if b['name'] == 'tongue')['cubes'] = cubos
    return {'format_version': '1.12.0', 'minecraft:geometry': [corpo]}, {'format_version': '1.12.0', 'minecraft:geometry': [lingua]}


# ------------------------------------------------------------------ sons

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


# ------------------------------------------------------------------ montagem

def main():
    shutil.rmtree(OUT, ignore_errors=True)
    bp, rp = OUT / 'bp', OUT / 'rp'
    shutil.copytree(SRC / 'bp', bp)
    shutil.copytree(SRC / 'rp', rp)

    anim, nomes = animacoes()
    contr, corpo = controlador(nomes)
    grava(rp / 'animations/froggydude.animation.json', anim)
    grava(rp / 'animation_controllers/froggydude.animation_controllers.json', contr)
    m, l = modelos()
    grava(rp / 'models/entity/froggydude.geo.json', m)
    grava(rp / 'models/entity/froggydude_lingua.geo.json', l)

    # skins: tipo (normal, queimado, comeu, arrebentado) x sangue (0-3) x boca aberta
    tex, peles = {}, rp / 'textures/entity/froggydude'
    peles.mkdir(parents=True)
    for v, tipo in enumerate(('normal', 'burned', 'fed', 'smashed')):
        for g in range(4):
            for boca in (0, 1):
                nome = f'froggydude_{tipo}_{g}' + ('_open' if boca else '')
                shutil.copyfile(ASSETS / f'textures/entity/{nome}.png', peles / (nome + '.png'))
                tex[f's{v * 8 + g * 2 + boca}'] = f'textures/entity/froggydude/{nome}'
    shutil.copyfile(ASSETS / 'textures/entity/tongue.png', rp / 'textures/entity/froggydude/lingua.png')
    (rp / 'textures/particle').mkdir(parents=True, exist_ok=True)
    for a, b in (('particle/blood_0', 'froggydude_sangue'), ('particle/dust_puff_0', 'froggydude_poeira'), ('misc/blood_pool', 'froggydude_poca')):
        shutil.copyfile(ASSETS / f'textures/{a}.png', rp / f'textures/particle/{b}.png')

    grava(rp / 'render_controllers/froggydude.render_controllers.json', {'format_version': '1.8.0', 'render_controllers': {
        'controller.render.froggydude': {'arrays': {'textures': {'Array.skins': [f'Texture.s{i}' for i in range(32)]}},
                                         'geometry': 'Geometry.default', 'materials': [{'*': 'Material.default'}],
                                         'textures': ["Array.skins[q.property('froggydude:skin')]"]},
        'controller.render.froggydude_lingua': {'geometry': 'Geometry.lingua', 'materials': [{'*': 'Material.default'}],
                                                'textures': ['Texture.lingua']}}})
    grava(rp / 'entity/froggydude.entity.json', {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
        'identifier': 'froggydude:froggydude', 'materials': {'default': 'entity_alphatest'},
        'textures': {'default': tex['s0'], **tex, 'lingua': 'textures/entity/froggydude/lingua'},
        'geometry': {'default': 'geometry.froggydude', 'lingua': 'geometry.froggydude.lingua'},
        'scripts': {'scale': str(ESCALA), 'animate': ['corpo']},
        'animations': {'corpo': 'controller.animation.froggydude.corpo', 'olhar': 'animation.froggydude.olhar',
                       'mirar': 'animation.froggydude.mirar', **{n: f'animation.froggydude.{n}' for n in nomes}},
        'particle_effects': {'poeira': 'froggydude:poeira'}, 'sound_effects': {'galope': 'mob.horse.gallop'},
        'render_controllers': ['controller.render.froggydude', {'controller.render.froggydude_lingua': "q.property('froggydude:lingua')>0.1"}],
        'spawn_egg': {'base_color': '#3f8f3a', 'overlay_color': '#1c1c1c'}}}})

    # o gancho da língua: existe pro servidor (carrega quem foi pego), e ninguém vê
    grava(rp / 'models/entity/froggydude_gancho.geo.json', {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {
        'identifier': 'geometry.froggydude.gancho', 'texture_width': 16, 'texture_height': 16}, 'bones': [{'name': 'root', 'pivot': [0, 0, 0]}]}]})
    grava(rp / 'entity/gancho.entity.json', {'format_version': '1.10.0', 'minecraft:client_entity': {'description': {
        'identifier': 'froggydude:gancho', 'materials': {'default': 'entity_alphatest'}, 'textures': {'default': 'textures/entity/froggydude/lingua'},
        'geometry': {'default': 'geometry.froggydude.gancho'}, 'render_controllers': ['controller.render.default']}}})

    defs, misto = sons(rp)
    grava(bp / 'scripts/gerado.js', '// GERADO por tools/build.py (não editar)\n'
          f'export const VERSAO = "{".".join(map(str, NUM))}";\n'
          f'export const ANIM = {json.dumps({n: i for i, n in enumerate(corpo)})};\n'
          f'export const FALAS = {json.dumps(falas())};\n'
          f'export const SONS = {json.dumps({k: v["max_distance"] for k, v in defs.items()})};\n'
          f'export const MISTO = {json.dumps(misto)};\n')
    grava(bp / 'manifest.json', {'format_version': 2, 'header': {'name': 'pack.name', 'description': 'pack.description', 'uuid': UUID['bp'],
          'version': NUM, 'min_engine_version': MOTOR}, 'modules': [{'type': 'data', 'uuid': UUID['dados'], 'version': NUM},
          {'type': 'script', 'language': 'javascript', 'entry': 'scripts/main.js', 'uuid': UUID['script'], 'version': NUM}],
          'dependencies': [{'uuid': UUID['rp'], 'version': NUM}, {'module_name': '@minecraft/server', 'version': API}],
          'metadata': {'authors': ['LMzolaOFC'], 'license': 'All Rights Reserved'}})
    grava(rp / 'manifest.json', {'format_version': 2, 'header': {'name': 'pack.name', 'description': 'pack.description', 'uuid': UUID['rp'],
          'version': NUM, 'min_engine_version': MOTOR, 'pack_scope': 'world'}, 'modules': [{'type': 'resources', 'uuid': UUID['recursos'], 'version': NUM}],
          'metadata': {'authors': ['LMzolaOFC'], 'license': 'All Rights Reserved'}})
    for p in (bp, rp):
        for lang in ('en_US', 'pt_BR', 'pt_PT'):
            t = SRC / 'textos' / (('pt_BR' if lang == 'pt_PT' else lang) + '.lang')
            grava(p / f'texts/{lang}.lang', t.read_text(encoding='utf-8'))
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
