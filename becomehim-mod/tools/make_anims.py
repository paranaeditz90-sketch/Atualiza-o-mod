"""Gera as animações do BecomeHim a partir das do Froggydude.

O corpo do jogador usa o mesmo rig e as mesmas animações do FroggyDude (já acertadas
com os vídeos). Os pulos do mod principal começam agachando (o Froggy prepara o pulo
antes de sair do chão); o jogador sai do chão na hora que aperta o pulo, então aqui
vão cópias cortadas que já começam no ar.

Uso (da pasta do repositório):
    python3 becomehim-mod/tools/make_anims.py
"""
import json
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, '..', 'froggydude-mod', 'src', 'main', 'resources', 'assets', 'froggydude',
                   'animations', 'froggydude.animation.json')
DST = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'becomehim', 'animations', 'lm.animation.json')
# Guardadas daqui (o mod da IA mudou a dele e aqui a velha continua servindo):
# - smash_bite: as mordidas montado em cima da vítima (LmAnims.BITES) = o feed_mob do Froggydude até a 0.7.16
#   (0,6 s, tocado a 2,5x). O feed_mob novo (a flexão de 0,35 s) deita comprido a partir dos pés e mordia
#   o ar depois da cabeça da vítima.
FROZEN = {
    'smash_bite': os.path.join(ROOT, 'tools', 'frozen', 'smash_bite.json'),
    # (Become HIM...) as do BecomeLM 0.3.9, testadas no jogo: o sky_drop do mod da IA ganhou a ameaça e a agachada
    # no começo (4,45 s) e o corte do sky_air (0,38 s) passou a pegar a ameaça em vez do voo
    # (0.7.0) o sky_air e o sky_drop congelados saíram: o pulo do céu agora é a decolagem do emote do mod da IA
    # (sky_drop 0.7.96), cortada no 0,4 s em que ele sai do chão (SKY_DECOLA)
    'finisher': os.path.join(ROOT, 'tools', 'frozen', 'finisher.json'),
    'finisher_r': os.path.join(ROOT, 'tools', 'frozen', 'finisher_r.json'),
}

# (0.7.1) o preparo do pulo alto (LM, print do sky_drop aos 0,70 s): segurando o agachar parado no Em pé, toca o
# começo do pulo e trava nessa pose até apertar pular. 0,7 s = os 14 ticks da carga (LmClientEvents.CHARGE).
SKY_PREP = 0.7

# nova animação: (original, segundo em que começa)
CUTS = {
    'leap_air': ('jump_pin', 0.2),     # o bote, já esticado no ar
    'high_air': ('high_jump', 0.25),   # o pulo alto
    # (0.7.1) o pulo super alto continua de onde o preparo (sky_prep) travou, sem voltar a pose
    'sky_air': ('sky_drop', SKY_PREP),  # o pulo super alto (cai em cima): já no ar, os braços jogados pra trás
}


# animações novas, feitas à mão (o Froggydude não tem)
def _k(pairs):
    return {str(t): v for t, v in pairs}


EXTRA = {
    # a queda do céu (10v1 0:13.4-16.1): ajoelhado em cima da vítima de costas, um golpe a cada
    # 0,25 s com os DOIS punhos juntos (LM: "no original ele bate com as duas mãos ao mesmo
    # tempo"), e o tronco inteiro mergulha até a cara dela a cada golpe. É também a marreta em pé.
    # (v0.3.5) a marreta medida no VS Grox MANHUNT 2:27-2:33 (60 qps, de lado e da vítima; LM aprovou a réplica):
    # 4 pancadas por segundo; os dois braços sobem juntos retos acima da cabeça (cabeça um tico pra trás), descem
    # abertos com o tronco tombando ~76 graus e a cabeça mergulhando até a da vítima; sobe logo depois do impacto,
    # segura um tico lá em cima e desce rápido (~0,07 s). Impacto aos 0,10 s de cada golpe de 0,25 s: é onde o
    # relógio do golpe (LmActsClient.smashAnimTicks) prende a animação, junto com a pancada do servidor.
    # (0.7.0) o sky_smash saiu daqui: é a marreta do emote (o "smash" do mod da IA 0.7.98), remontada no main()

}


# morder e segurar na boca (no lugar da língua: o personagem do LM é um cachorro). A pose de
# segurar abaixa a frente até a boca ficar rente ao chão (~1 bloco na frente, ~0,35 de altura),
# onde fica a cabeça de quem está deitado sendo arrastado.
def _hold(**over):
    pose = {
        'root': {'position': [0, -3, 0]},
        'waist': {'rotation': [105, 0, 0]},
        'head': {'rotation': [-75, 0, 0]},
        'right_arm': {'rotation': [-155, 0, 8]},
        'left_arm': {'rotation': [-155, 0, -8]},
        'right_leg': {'rotation': [-35, 0, 6]},
        'left_leg': {'rotation': [-35, 0, -6]},
        'right_shin': {'rotation': [70, 0, 0]},
        'left_shin': {'rotation': [70, 0, 0]},
    }
    for bone, chans in over.items():
        pose.setdefault(bone, {}).update(chans)
    return pose


def _anim(length, loop, keys):
    """keys: [(tempo, pose)] -> canais por osso (todos os ossos em todas as poses)."""
    bones = {}
    for t, pose in keys:
        for bone, chans in pose.items():
            for ch, v in chans.items():
                bones.setdefault(bone, {}).setdefault(ch, {})[str(t)] = v
    return {'loop': loop, 'animation_length': length, 'bones': bones}


EXTRA.update({
    'grab_start': _anim(0.3, 'hold_on_last_frame', [
        (0.0, _hold(root={'position': [0, -1, 0]}, waist={'rotation': [80, 0, 0]}, head={'rotation': [-60, 0, 0]},
                    right_arm={'rotation': [-120, 0, 8]}, left_arm={'rotation': [-120, 0, -8]},
                    right_leg={'rotation': [-20, 0, 6]}, left_leg={'rotation': [-20, 0, -6]},
                    right_shin={'rotation': [40, 0, 0]}, left_shin={'rotation': [40, 0, 0]})),
        (0.1, _hold(root={'position': [0, -3.5, 0]}, waist={'rotation': [112, 0, 0]}, head={'rotation': [-60, 0, 0]},
                    right_arm={'rotation': [-165, 0, 8]}, left_arm={'rotation': [-165, 0, -8]})),
        (0.2, _hold(waist={'rotation': [100, 0, 0]}, head={'rotation': [-80, 0, 0]})),
        (0.3, _hold()),
    ]),
    'grab_hold': _anim(1.0, True, [
        (0.0, _hold()),
        (0.5, _hold(waist={'rotation': [108, 0, 0]}, head={'rotation': [-78, 0, 0]})),
        (1.0, _hold()),
    ]),
    'grab_walk': _anim(0.5, True, [
        (0.0, _hold(right_arm={'rotation': [-170, 0, 8]}, left_arm={'rotation': [-140, 0, -8]},
                    right_leg={'rotation': [-20, 0, 6]}, left_leg={'rotation': [-50, 0, -6]},
                    waist={'rotation': [105, 4, 0]})),
        (0.125, _hold(root={'position': [0, -2.6, 0]})),
        (0.25, _hold(right_arm={'rotation': [-140, 0, 8]}, left_arm={'rotation': [-170, 0, -8]},
                     right_leg={'rotation': [-50, 0, 6]}, left_leg={'rotation': [-20, 0, -6]},
                     waist={'rotation': [105, -4, 0]})),
        (0.375, _hold(root={'position': [0, -2.6, 0]})),
        (0.5, _hold(right_arm={'rotation': [-170, 0, 8]}, left_arm={'rotation': [-140, 0, -8]},
                    right_leg={'rotation': [-20, 0, 6]}, left_leg={'rotation': [-50, 0, -6]},
                    waist={'rotation': [105, 4, 0]})),
    ]),
    # a sacudida: a cabeça vai e volta a cada 0,2 s (uma mordida forte por ida e volta)
    'grab_shake': _anim(0.2, True, [
        (0.0, _hold(right_arm={'rotation': [-150, 0, 10]}, left_arm={'rotation': [-150, 0, -10]})),
        (0.05, _hold(head={'rotation': [-75, 32, 0]}, waist={'rotation': [105, 12, 6]},
                     right_arm={'rotation': [-150, 0, 10]}, left_arm={'rotation': [-150, 0, -10]})),
        (0.1, _hold(right_arm={'rotation': [-150, 0, 10]}, left_arm={'rotation': [-150, 0, -10]})),
        (0.15, _hold(head={'rotation': [-75, -32, 0]}, waist={'rotation': [105, -12, -6]},
                     right_arm={'rotation': [-150, 0, 10]}, left_arm={'rotation': [-150, 0, -10]})),
        (0.2, _hold(right_arm={'rotation': [-150, 0, 10]}, left_arm={'rotation': [-150, 0, -10]})),
    ]),
    # arremesso: a cabeça chicoteia pra cima e pra frente e solta; volta pra de quatro
    'grab_throw': _anim(0.45, 'hold_on_last_frame', [
        (0.0, _hold()),
        (0.1, _hold(root={'position': [0, -2.5, 0]}, waist={'rotation': [70, 0, 0]}, head={'rotation': [-10, 0, 0]},
                    right_arm={'rotation': [-120, 0, 10]}, left_arm={'rotation': [-120, 0, -10]})),
        (0.22, _hold(root={'position': [0, -1, 0]}, waist={'rotation': [40, 0, 0]}, head={'rotation': [10, 0, 0]},
                     right_arm={'rotation': [-70, 0, 10]}, left_arm={'rotation': [-70, 0, -10]},
                     right_leg={'rotation': [-15, 0, 6]}, left_leg={'rotation': [-15, 0, -6]},
                     right_shin={'rotation': [25, 0, 0]}, left_shin={'rotation': [25, 0, 0]})),
        (0.45, _hold(root={'position': [0, -0.5, 0]}, waist={'rotation': [90, 0, 0]}, head={'rotation': [-66, 0, 0]},
                     right_arm={'rotation': [-90, 0, 4]}, left_arm={'rotation': [-88, 0, -4]},
                     right_leg={'rotation': [0, 0, 4]}, left_leg={'rotation': [4, 0, -4]},
                     right_shin={'rotation': [0, 0, 0]}, left_shin={'rotation': [0, 0, 0]})),
    ]),
})


# no monte de pedaços (10v1 0:21.8, How many days 0:44 e 1:20, DONT MESS 1:03, VS Every 14:06):
# deitado de bruços em cima dos cacos, os braços abertos por cima do monte, e a cabeça
# esfregando na carne - inclina ~30 graus pra um lado e pro outro, afunda, e de vez em quando
# levanta e olha em volta (o peito sobe e os braços empurram). Ele não come: só fica em cima.
def _prone(**over):
    pose = {
        'root': {'rotation': [90, 0, 0], 'position': [0, 5, 0]},
        'waist': {'rotation': [0, 0, 0]},
        'head': {'rotation': [-25, 0, 0]},
        'right_arm': {'rotation': [-30, 0, 75]},
        'left_arm': {'rotation': [-30, 0, -75]},
        'right_leg': {'rotation': [0, 0, 8]},
        'left_leg': {'rotation': [0, 0, -8]},
        'right_shin': {'rotation': [10, 0, 0]},
        'left_shin': {'rotation': [10, 0, 0]},
    }
    for bone, chans in over.items():
        pose.setdefault(bone, {}).update(chans)
    return pose


def _stand():
    return {
        'root': {'rotation': [0, 0, 0], 'position': [0, 0, 0]},
        'waist': {'rotation': [0, 0, 0]},
        'head': {'rotation': [0, 0, 0]},
        'right_arm': {'rotation': [0, 0, 0]},
        'left_arm': {'rotation': [0, 0, 0]},
        'right_leg': {'rotation': [0, 0, 0]},
        'left_leg': {'rotation': [0, 0, 0]},
        'right_shin': {'rotation': [0, 0, 0]},
        'left_shin': {'rotation': [0, 0, 0]},
    }


# comendo no monte em "flexão" (v0.3.4): a MESMA flexão do mod da IA (feed_mob, medida quadro a quadro no Taste
# Testing e no monte do golem; réplica aprovada pelo LM em 02/11 com os braços retos "||"): a prancha inteira gira
# nos pés, os braços são pilares parados com a mão plantada nos cacos e o corpo desce entre eles ("|-|"), uma
# mordida a cada 0,35 s. Antes era a esfinge com a cabeça tombando; o LM pediu mão plantada nos dois mods.
# O pile_lie é copiado do feed_mob em main(); aqui só a pose de cima, pro deitar e o levantar emendarem nela.
def _flex_top():
    with open(SRC) as f:
        fm = json.load(f)['animations']['feed_mob']['bones']
    return {bone: {ch: list(kf.get('0.0', next(iter(kf.values())))) for ch, kf in chans.items()}
            for bone, chans in fm.items()}


_FLEX_TOP = _flex_top()


EXTRA.update({
    # se joga no monte: sem pose em pé no começo (o controlador já mistura de onde ele estiver;
    # de 4 ele ficava em pé um instante antes de cair)
    'pile_drop': _anim(0.28, 'hold_on_last_frame', [
        (0.0, _prone(root={'rotation': [40, 0, 0], 'position': [0, 2, 0]}, head={'rotation': [-10, 0, 0]},
                     right_arm={'rotation': [-120, 0, 30]}, left_arm={'rotation': [-120, 0, -30]},
                     right_leg={'rotation': [0, 0, 4]}, left_leg={'rotation': [0, 0, -4]},
                     right_shin={'rotation': [0, 0, 0]}, left_shin={'rotation': [0, 0, 0]})),
        (0.13, _prone(root={'rotation': [92, 0, 0], 'position': [0, 5, 0]}, waist={'rotation': [-20, 0, 0]},
                      head={'rotation': [-30, 0, 0]},
                      right_arm={'rotation': [-50, 0, 62]}, left_arm={'rotation': [-50, 0, -62]})),
        (0.28, _FLEX_TOP),
    ]),
    'pile_rise': _anim(0.5, 'hold_on_last_frame', [
        (0.0, _FLEX_TOP),
        (0.15, _prone(root={'rotation': [70, 0, 0], 'position': [0, 5, 0]}, head={'rotation': [-30, 0, 0]},
                      right_arm={'rotation': [-90, 0, 12]}, left_arm={'rotation': [-90, 0, -12]})),
        (0.3, _prone(root={'rotation': [30, 0, 0], 'position': [0, 3, 0]}, waist={'rotation': [30, 0, 0]},
                     head={'rotation': [-20, 0, 0]},
                     right_arm={'rotation': [-60, 0, 8]}, left_arm={'rotation': [-60, 0, -8]},
                     right_leg={'rotation': [-40, 0, 8]}, left_leg={'rotation': [-40, 0, -8]},
                     right_shin={'rotation': [60, 0, 0]}, left_shin={'rotation': [60, 0, 0]})),
        (0.5, _stand()),
    ]),
})


# a finalização (LmFinish): ajoelhado em cima da vítima de costas, nas coxas dela, virado pra
# cabeça (a mesma base do sky_smash). Monta, cava a barriga com as patas alternando feito
# cachorro, enfia as mãos e abre pros lados, come (mergulha a cara, rasga sacudindo, puxa a tripa
# até a boca e mastiga: 3 vezes) e no fim levanta a cara e encara a câmera, respirando pesado.
def _kneel(**over):
    pose = {
        'root': {'rotation': [0, 0, 0], 'position': [0, -4, 0]},
        'waist': {'rotation': [25, 0, 0]},
        'head': {'rotation': [22, 0, 0]},
        'right_arm': {'rotation': [-55, 0, 10]},
        'left_arm': {'rotation': [-55, 0, -10]},
        'right_leg': {'rotation': [-5, 0, 18]},
        'left_leg': {'rotation': [-5, 0, -18]},
        'right_shin': {'rotation': [95, 0, 0]},
        'left_shin': {'rotation': [95, 0, 0]},
    }
    for bone, chans in over.items():
        pose.setdefault(bone, {}).update(chans)
    return pose


# cavando: o braço vai lá na frente (-125), afunda (-95), puxa de volta raspando pra baixo do
# peito (-45) e sobe de novo; o outro faz o mesmo meio ciclo depois
_REACH, _IN, _DRAG, _LIFT_ARM = -125, -95, -45, -100


def _dig(t, right, left, twist):
    return _kneel(root={'position': [0, -4.4 if t in (0.1, 0.3) else -4, 0]},
                  waist={'rotation': [55, twist, 0]}, head={'rotation': [12, -twist, 0]},
                  right_arm={'rotation': [right, 0, 14]}, left_arm={'rotation': [left, 0, -14]})


_FEED_HOLD = dict(right_arm={'rotation': [-70, 0, 35]}, left_arm={'rotation': [-70, 0, -35]})

EXTRA.update({
    'fin_mount': _anim(0.4, 'hold_on_last_frame', [
        (0.0, _kneel(root={'position': [0, -1, 0]}, waist={'rotation': [50, 0, 0]}, head={'rotation': [10, 0, 0]},
                     right_arm={'rotation': [-110, 0, 14]}, left_arm={'rotation': [-110, 0, -14]},
                     right_shin={'rotation': [60, 0, 0]}, left_shin={'rotation': [60, 0, 0]})),
        (0.2, _kneel(root={'position': [0, -4.6, 0]}, waist={'rotation': [35, 0, 0]},
                     right_arm={'rotation': [-80, 0, 12]}, left_arm={'rotation': [-80, 0, -12]})),
        (0.4, _kneel()),
    ]),
    'fin_dig': _anim(0.4, True, [
        (0.0, _dig(0.0, _REACH, _DRAG, 6)),
        (0.1, _dig(0.1, _IN, _LIFT_ARM, 3)),
        (0.2, _dig(0.2, _DRAG, _REACH, -6)),
        (0.3, _dig(0.3, _LIFT_ARM, _IN, -3)),
        (0.4, _dig(0.4, _REACH, _DRAG, 6)),
    ]),
    # as duas mãos afundam e puxam pros lados (o estalo das costelas é no tranco, 0,45 s)
    'fin_open': _anim(0.9, 'hold_on_last_frame', [
        (0.0, _kneel(waist={'rotation': [58, 0, 0]}, head={'rotation': [10, 0, 0]},
                     right_arm={'rotation': [-70, 0, 6]}, left_arm={'rotation': [-70, 0, -6]})),
        (0.25, _kneel(waist={'rotation': [62, 0, 0]}, head={'rotation': [14, 0, 0]},
                      right_arm={'rotation': [-55, 0, 10]}, left_arm={'rotation': [-55, 0, -10]})),
        (0.45, _kneel(waist={'rotation': [40, 0, 0]}, head={'rotation': [-5, 0, 0]},
                      right_arm={'rotation': [-75, 0, 58]}, left_arm={'rotation': [-75, 0, -58]})),
        (0.6, _kneel(waist={'rotation': [44, 0, 0]}, head={'rotation': [18, 0, 0]},
                     right_arm={'rotation': [-70, 0, 50]}, left_arm={'rotation': [-70, 0, -50]})),
        (0.9, _kneel(waist={'rotation': [45, 0, 0]}, head={'rotation': [24, 0, 0]}, **_FEED_HOLD)),
    ]),
    # 1,8 s (36 ticks, LmFinish.FEED_CYCLE): mergulha, rasga sacudindo, puxa a tripa até a boca, mastiga
    'fin_feed': _anim(1.8, True, [
        (0.0, _kneel(waist={'rotation': [45, 0, 0]}, head={'rotation': [24, 0, 0]}, **_FEED_HOLD)),
        (0.3, _kneel(root={'position': [0, -4.8, 0]}, waist={'rotation': [86, 0, 0]}, head={'rotation': [2, 0, 0]},
                     **_FEED_HOLD)),
        (0.45, _kneel(root={'position': [0, -4.8, 0]}, waist={'rotation': [84, 8, 4]}, head={'rotation': [0, 25, 0]},
                      **_FEED_HOLD)),
        (0.55, _kneel(root={'position': [0, -4.8, 0]}, waist={'rotation': [84, -8, -4]}, head={'rotation': [0, -25, 0]},
                      **_FEED_HOLD)),
        (0.65, _kneel(root={'position': [0, -4.8, 0]}, waist={'rotation': [84, 8, 4]}, head={'rotation': [0, 25, 0]},
                      **_FEED_HOLD)),
        (0.75, _kneel(root={'position': [0, -4.8, 0]}, waist={'rotation': [84, -6, -3]}, head={'rotation': [0, -18, 0]},
                      **_FEED_HOLD)),
        (1.0, _kneel(waist={'rotation': [28, 0, 0]}, head={'rotation': [-38, 0, 0]},
                     right_arm={'rotation': [-150, 0, 18]}, left_arm={'rotation': [-75, 0, -30]})),
        (1.2, _kneel(waist={'rotation': [24, 0, 0]}, head={'rotation': [-12, 0, 0]},
                     right_arm={'rotation': [-120, 0, 15]}, left_arm={'rotation': [-70, 0, -30]})),
        (1.32, _kneel(waist={'rotation': [24, 0, 0]}, head={'rotation': [-2, 0, 0]},
                      right_arm={'rotation': [-115, 0, 15]}, left_arm={'rotation': [-70, 0, -30]})),
        (1.44, _kneel(waist={'rotation': [24, 0, 0]}, head={'rotation': [-14, 0, 0]},
                      right_arm={'rotation': [-115, 0, 15]}, left_arm={'rotation': [-70, 0, -30]})),
        (1.56, _kneel(waist={'rotation': [24, 0, 0]}, head={'rotation': [-2, 0, 0]},
                      right_arm={'rotation': [-110, 0, 15]}, left_arm={'rotation': [-70, 0, -30]})),
        (1.8, _kneel(waist={'rotation': [45, 0, 0]}, head={'rotation': [24, 0, 0]}, **_FEED_HOLD)),
    ]),
    # encara a câmera (que está na frente da cara dele), os ombros subindo e descendo, a cabeça tombando
    'fin_stare': _anim(2.0, True, [
        (0.0, _kneel(waist={'rotation': [6, 0, 0]}, head={'rotation': [-6, 0, 8]},
                     right_arm={'rotation': [-22, 0, 12]}, left_arm={'rotation': [-22, 0, -12]})),
        (0.5, _kneel(root={'position': [0, -3.6, 0]}, waist={'rotation': [2, 0, 0]}, head={'rotation': [-9, 0, 12]},
                     right_arm={'rotation': [-18, 0, 14]}, left_arm={'rotation': [-18, 0, -14]})),
        (1.0, _kneel(waist={'rotation': [8, 0, 0]}, head={'rotation': [-5, 0, 6]},
                     right_arm={'rotation': [-24, 0, 12]}, left_arm={'rotation': [-24, 0, -12]})),
        (1.5, _kneel(root={'position': [0, -3.6, 0]}, waist={'rotation': [2, 0, 0]}, head={'rotation': [-9, 0, 14]},
                     right_arm={'rotation': [-18, 0, 14]}, left_arm={'rotation': [-18, 0, -14]})),
        (2.0, _kneel(waist={'rotation': [6, 0, 0]}, head={'rotation': [-6, 0, 8]},
                     right_arm={'rotation': [-22, 0, 12]}, left_arm={'rotation': [-22, 0, -12]})),
    ]),
})


# o mortal saindo do monte (How many days 0:47, 10v1 0:26.2, em 60 qps): os braços sobem na
# frente pro impulso, o corpo vai esticado (a volta pra trás é o desenho que gira, em volta da
# cintura), as pernas encolhem um pouco no meio e no fim os braços abrem retos pros lados - o
# "tcharam", que segura com o peito pra fora e o queixo pra cima
_TADA = dict(waist={'rotation': [-6, 0, 0]}, head={'rotation': [-10, 0, 0]},
             right_arm={'rotation': [0, 0, 88]}, left_arm={'rotation': [0, 0, -88]},
             right_leg={'rotation': [0, 0, 7]}, left_leg={'rotation': [0, 0, -7]})

EXTRA.update({
    'flip': _anim(0.45, 'hold_on_last_frame', [
        (0.0, _stand() | {'right_arm': {'rotation': [-120, 0, 10]}, 'left_arm': {'rotation': [-120, 0, -10]},
                          'waist': {'rotation': [10, 0, 0]}, 'head': {'rotation': [-15, 0, 0]}}),
        (0.12, _stand() | {'right_arm': {'rotation': [-170, 0, 12]}, 'left_arm': {'rotation': [-170, 0, -12]},
                           'waist': {'rotation': [-8, 0, 0]}, 'head': {'rotation': [-25, 0, 0]},
                           'right_leg': {'rotation': [-25, 0, 4]}, 'left_leg': {'rotation': [-25, 0, -4]},
                           'right_shin': {'rotation': [35, 0, 0]}, 'left_shin': {'rotation': [35, 0, 0]}}),
        (0.25, _stand() | {'right_arm': {'rotation': [-150, 0, 30]}, 'left_arm': {'rotation': [-150, 0, -30]},
                           'waist': {'rotation': [-5, 0, 0]}, 'head': {'rotation': [-20, 0, 0]},
                           'right_leg': {'rotation': [-15, 0, 4]}, 'left_leg': {'rotation': [-15, 0, -4]},
                           'right_shin': {'rotation': [20, 0, 0]}, 'left_shin': {'rotation': [20, 0, 0]}}),
        (0.45, _stand() | {'right_arm': {'rotation': [-20, 0, 70]}, 'left_arm': {'rotation': [-20, 0, -70]},
                           'waist': {'rotation': [-4, 0, 0]}, 'head': {'rotation': [-8, 0, 0]}}),
    ]),
    'tada': _anim(0.7, True, [
        (0.0, _stand() | _TADA),
        (0.35, _stand() | _TADA | {'waist': {'rotation': [-9, 0, 0]}, 'head': {'rotation': [-13, 0, 0]},
                                   'right_arm': {'rotation': [0, 0, 92]}, 'left_arm': {'rotation': [0, 0, -92]}}),
        (0.7, _stand() | _TADA),
    ]),
})


# (v0.3.7, LM 03/11) parado no galope (e segurando o agachar pra carregar o pulo): no mod da IA virou agachado de sapo
# (0.7.20), mas o LM quer o DELE "reto ||": as pernas retas e em pé embaixo do quadril, o tronco quase deitado (80°) e
# os braços quase em pé (12° pra frente) com as mãos no chão. Perna reta em pé deixa o quadril alto demais pra mão
# alcançar o chão, então o corpo desce ~3,6 px por cima das pernas (elas sobem pra dentro e o pé fica no chão), o mesmo
# jeito da agachada do pulo do céu. Respira: no meio o tronco vai a 83°. Valores tirados do pose()/rig do mod da IA
# (froggydude-mod/tools/anim/build_anims.py), com a mão e o pé a 0,5 px do chão.
_RETO_80 = {
    'root': {'position': [0.0, -2.72, 0.0], 'rotation': [0.0, 0.0, 0.0]},
    'waist': {'rotation': [80.0, 0.0, 0.0]},
    'head': {'rotation': [-70.0, 0.0, 0.0]},
    'right_arm': {'rotation': [-92.0, 0.0, 4.0]},
    'left_arm': {'rotation': [-92.0, 0.0, -4.0]},
    'right_leg': {'rotation': [0.0, 0.0, 5.0], 'position': [0.0, 3.62, 0.0]},
    'left_leg': {'rotation': [0.0, 0.0, -5.0], 'position': [0.0, 3.62, 0.0]},
}
_RETO_83 = {
    'root': {'position': [0.0, -2.21, 0.0], 'rotation': [0.0, 0.0, 0.0]},
    'waist': {'rotation': [83.0, 0.0, 0.0]},
    'head': {'rotation': [-73.0, 0.0, 0.0]},
    'right_arm': {'rotation': [-95.0, 0.0, 4.0]},
    'left_arm': {'rotation': [-95.0, 0.0, -4.0]},
    'right_leg': {'rotation': [0.0, 0.0, 5.0], 'position': [0.0, 3.11, 0.0]},
    'left_leg': {'rotation': [0.0, 0.0, -5.0], 'position': [0.0, 3.11, 0.0]},
}
EXTRA['crouch_idle'] = _anim(1.2, True, [(0.0, _RETO_80), (0.6, _RETO_83), (1.2, _RETO_80)])


def value_at(frames, t):
    keys = sorted(frames, key=float)
    times = [float(k) for k in keys]
    if t <= times[0]:
        return list(frames[keys[0]])
    for i in range(1, len(times)):
        if t <= times[i]:
            a, b = frames[keys[i - 1]], frames[keys[i]]
            k = (t - times[i - 1]) / (times[i] - times[i - 1])
            return [round(x + (y - x) * k, 3) for x, y in zip(a, b)]
    return list(frames[keys[-1]])


def cut(anim, start):
    out = json.loads(json.dumps(anim))
    out['animation_length'] = round(anim['animation_length'] - start, 3)
    for bone in out.get('bones', {}).values():
        for ch, frames in list(bone.items()):
            if not isinstance(frames, dict):
                continue
            new = {'0.0': value_at(frames, start)}
            for k, v in frames.items():
                if float(k) > start + 1e-6:
                    new[str(round(float(k) - start, 3))] = v
            bone[ch] = new
    return out


def segment(anim, start, end, loop):
    """(Become HIM...) Um pedaço [start, end] de uma animação do mod da IA, começando do zero."""
    out = cut(anim, start)
    length = round(end - start, 3)
    out['animation_length'] = length
    out['loop'] = True if loop else 'hold_on_last_frame'
    for bone in out.get('bones', {}).values():
        for ch, frames in list(bone.items()):
            if not isinstance(frames, dict):
                continue
            new = {k: v for k, v in frames.items() if float(k) < length - 1e-6}
            # o último quadro: o valor de verdade em "end" (no loop, igual ao primeiro, pra emendar liso)
            new[str(length)] = list(new['0.0']) if loop else value_at(frames, length)
            bone[ch] = new
    return out


# (Become HIM...) A língua do FroggyDude no jogador, cortada das réplicas que o LM aprovou (o tempo do mod da IA:
# a língua pega em 0,3 s, ergue até 1,0, segura balançando 1,3 s por volta, puxa de 2,9 a 3,3; o arremesso pega
# impulso de 3,6 a 3,8, chicoteia até 4,2 e desvira até 5,0). Segurar é o tempo que o jogador quiser: o "hold" é um
# loop de uma volta do balanço.
TONGUE_SEGMENTS = {
    'tongue_cap_start': ('tongue_capture', 0.0, 1.0, False),
    'tongue_cap_hold': ('tongue_capture', 1.0, 2.3, True),
    'tongue_cap_pull': ('tongue_capture', 2.9, 3.5, False),
    'tongue_throw_end': ('tongue_throw', 3.6, 5.4, False),
}
# andando com alguém pendurado: o tronco do segurar com as pernas do andar
WALK_LEGS = ('root', 'right_leg', 'left_leg', 'right_shin', 'left_shin')


# (0.7.0) A marreta do emote (o "smash" do mod da IA: 0,5 s, um golpe com o impacto aos 0,25 s, tocado em dobro) no
# tempo daqui: 2 golpes em 0,5 s com o impacto aos 0,10 e 0,35 s (o relógio do golpe, LmActsClient.smashAnimTicks,
# continua igual). Ajoelhado com as coxas deitadas pra trás (como no emote): o root fica nos -10 dele, o quadril rente ao chão.
SMASH_IMPACT_SRC = 0.25
SMASH_IMPACT = 0.10
SMASH_SINK = 0.0
SMASH_STEPS = 30


def emote_smash(src):
    out = {'loop': True, 'animation_length': 0.5, 'bones': {}}
    for bone, chans in src['bones'].items():
        for ch, frames in chans.items():
            if not isinstance(frames, dict):
                continue
            keys = {}
            for i in range(SMASH_STEPS * 2 + 1):
                t = round(i * 0.25 / SMASH_STEPS, 4)
                local = (t % 0.25) if i < SMASH_STEPS * 2 else 0.0
                s = ((local - SMASH_IMPACT) * 2 + SMASH_IMPACT_SRC) % 0.5
                v = value_at(frames, s)
                if bone == 'root' and ch == 'position':
                    v = [v[0], round(v[1] + SMASH_SINK, 3), v[2]]
                keys[str(t)] = v
            out['bones'].setdefault(bone, {})[ch] = keys
    return out


# (0.7.0) O mortal da roda: o mortal pra trás do emote (o "ragdoll_flip" do mod da IA, que começa deitado de bruços
# porque lá ele levanta do chão: de 0 a 0,254 s). Aqui começa no 0,254 s, já em pé no impulso, com 0,1 s pro corpo
# sair do parado até lá. Os tempos são deslocados à mão (não pelo cut()) pra não perder o quadro de duração zero do
# _sem_volta (o "-360" que vira "0" no mesmo instante, escrito com um zero a mais).
FLIP_FROM = 0.2542
FLIP_TAKEOFF = 0.1


def backflip(src):
    out = {'loop': 'hold_on_last_frame',
           'animation_length': round(src['animation_length'] - FLIP_FROM + FLIP_TAKEOFF, 3), 'bones': {}}
    for bone, chans in src['bones'].items():
        for ch, frames in chans.items():
            if not isinstance(frames, dict):
                continue
            new = {'0.0': [0, 0, 0] if bone == 'root' else value_at(frames, FLIP_FROM)}
            last = None
            for k in frames:                      # na ordem do arquivo (o GeckoLib lê assim)
                t = float(k)
                if t < FLIP_FROM - 1e-6:
                    continue
                nk = '%.4f' % (t - FLIP_FROM + FLIP_TAKEOFF)
                same = nk == last
                last = nk
                if same:
                    nk += '0'                     # o quadro de duração zero continua de duração zero
                new[nk] = frames[k]
            out['bones'].setdefault(bone, {})[ch] = new
    return out


# (0.7.1) o preparo do pulo: segurando o agachar ele fica parado agachado, as mãos no chão e as pernas pra trás, pronto
# pra saltar (o começo do pulo alto do mod da IA, congelado). O salto só sai quando pula (o sky_air / o pulo de sempre).
# (0.7.1) Agachado igual jogador (o pedido do LM: "agachar é agachar", não a flexão do FroggyDude). O jogo inclina o
# tronco 0,5 rad (~29°) pra frente e os braços acompanham quase junto (0,4 rad); aqui o tronco dobra no quadril
# (waist), a cabeça compensa pra olhar reto e o corpo desce um pouco. Parado ele faz o preparo do pulo (sky_prep); andando: o "walk" com a mesma
# inclinação somada ("sneak_walk").
SNEAK = {
    'root': {'position': [0.0, -1.5, 0.0]},
    'waist': {'rotation': [29.0, 0.0, 0.0]},
    'head': {'rotation': [-29.0, 0.0, 0.0]},
    'right_arm': {'rotation': [-6.0, 0.0, 3.0]},
    'left_arm': {'rotation': [-6.0, 0.0, -3.0]},
    'right_leg': {'rotation': [-8.0, 0.0, 0.0]},
    'left_leg': {'rotation': [-8.0, 0.0, 0.0]},
    'right_shin': {'rotation': [14.0, 0.0, 0.0]},
    'left_shin': {'rotation': [14.0, 0.0, 0.0]},
}


def sneak_walk(walk):
    """O andar com a inclinação do agachado somada (pernas e balanço do passo continuam os do walk)."""
    out = json.loads(json.dumps(walk))
    length = out['animation_length']
    for bone, chans in SNEAK.items():
        for ch, v in chans.items():
            if bone.endswith('_leg') and ch == 'rotation':
                v = [0.0, 0.0, 0.0]  # a perna é a do passo
            frames = out['bones'].setdefault(bone, {}).get(ch)
            if not isinstance(frames, dict):
                frames = {'0.0': [0.0, 0.0, 0.0], str(length): [0.0, 0.0, 0.0]}
            out['bones'][bone][ch] = {k: [round(x + y, 3) for x, y in zip(fv, v)] for k, fv in frames.items()}
    out['loop'] = True
    return out


def main():
    with open(SRC) as f:
        data = json.load(f)
    anims = data['animations']
    for name, (orig, start) in CUTS.items():
        anims[name] = cut(anims[orig], start)
    anims.update(json.loads(json.dumps(EXTRA)))
    anims['sky_smash'] = emote_smash(anims['smash'])
    anims['backflip'] = backflip(anims['ragdoll_flip'])
    anims['sky_prep'] = segment(anims['sky_drop'], 0.0, SKY_PREP, False)
    anims['sneak_walk'] = sneak_walk(anims['walk'])
    for name, path in FROZEN.items():
        with open(path) as f:
            anims[name] = json.load(f)
    # no monte: a flexão nova do mod da IA (0,35 s por mergulho; o ritmo pela fome é o LmPileRhythm)
    anims['pile_lie'] = json.loads(json.dumps(anims['feed_mob']))
    for name, (orig, a, b, loop) in TONGUE_SEGMENTS.items():
        anims[name] = segment(anims[orig], a, b, loop)
    hold = json.loads(json.dumps(anims['tongue_cap_hold']))
    walk = anims['walk']
    for bone, chans in hold['bones'].items():
        # o tronco parado na pose do segurar (o balanço tem outro tempo que o passo e quebrava a volta)
        for ch, frames in chans.items():
            if isinstance(frames, dict):
                chans[ch] = {'0.0': frames['0.0'], str(walk['animation_length']): frames['0.0']}
    for bone in WALK_LEGS:
        hold['bones'].pop(bone, None)
        if bone in walk['bones']:
            hold['bones'][bone] = json.loads(json.dumps(walk['bones'][bone]))
    hold['animation_length'] = walk['animation_length']
    hold['loop'] = True
    anims['tongue_cap_walk'] = hold
    with open(DST, 'w') as f:
        json.dump(data, f, separators=(',', ':'))
    print('ok:', DST, len(anims), 'animações')


if __name__ == '__main__':
    main()
