#!/usr/bin/env python3
"""Gera as animações de locomoção/bote do Froggydude.

Uso:
    python tools/anim/build_anims.py              # atualiza froggydude.animation.json
    python tools/anim/build_anims.py --debug      # também gera poses congeladas (dbg_*) pra teste

As outras animações do arquivo (idle, walk, tired, bite, a língua esticando...)
ficam como estão; este script só reescreve as que estão definidas aqui.

Convenções (medidas no jogo, com o modelo de lado):
    waist X+  inclina o tronco pra frente (pivô no quadril)
    head  X+  olha pra baixo
    arm   X-  levanta o braço pra frente
    leg   X+  joga a perna pra trás
    root  X+  tomba o corpo todo pra frente (pivô nos pés); position Y- abaixa

Referência: luta contra o Parallax (FULL MOVIE 15:38 e o TikTok "Finally, a
worthy opponent"). A "corrida" dele é uma sequência de saltos de sapo:
agacha rente ao chão -> impulso -> voa quase na horizontal (pernas esticadas
pra trás, braços pra frente e pra baixo) -> cai nas mãos -> junta as pernas.
"""
import copy
import math
import json
import os
import sys

import numpy as np

import rig

HERE = os.path.dirname(os.path.abspath(__file__))
ANIM_DIR = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "froggydude", "animations")
MAIN = os.path.join(ANIM_DIR, "froggydude.animation.json")
DEBUG = os.path.join(ANIM_DIR, "froggydude_debug.animation.json")

BONES = ("root", "waist", "head", "right_arm", "left_arm", "right_leg", "left_leg", "right_shin", "left_shin")


def pose(root_y=0.0, root_x=0.0, waist=0.0, head=0.0, arms=0.0, legs=0.0,
         arm_l=None, leg_l=None, head_z=0.0, waist_z=0.0, arm_spread=0.0, leg_spread=0.0,
         root_px=0.0, head_y=0.0, waist_y=0.0, arm_ry=0.0, arm_ly=None, spread_l=None,
         arm_py=0.0, arm_lpy=0.0, leg_spread_l=None, head_pos=None, knee=None, knee_l=None,
         leg_pos=None):
    """Uma pose completa. arms/legs valem pros dois lados, a não ser que
    arm_l/leg_l digam outra coisa pro esquerdo. spread abre os membros pros lados
    (spread_l pro braço esquerdo, se for diferente). arm_ry gira o braço no
    próprio eixo (Y). arm_py/arm_lpy sobem o OMBRO (px; o braço inteiro sobe,
    como um ombro deslocado - a pose torta da fase 2). knee/knee_l dobram o
    joelho (X+ joga a canela pra trás); sem eles a canela fica reta e o
    osso nem entra na animação. leg_pos (x, y, z) ANDA as duas pernas, sem girar
    (px, eixos do json: x+ = pro lado esquerdo dele, espelhado na esquerda;
    y+ = sobe, entra no corpo; z+ = pra trás) - a agachada "||" do pulo do céu."""
    al = arms if arm_l is None else arm_l
    ll = legs if leg_l is None else leg_l
    aly = arm_ry if arm_ly is None else arm_ly
    sl = arm_spread if spread_l is None else spread_l
    lsl = leg_spread if leg_spread_l is None else leg_spread_l
    p = {
        "root": {"position": [root_px, root_y, 0], "rotation": [root_x, 0, 0]},
        "waist": {"rotation": [waist, waist_y, waist_z]},
        "head": {"rotation": [head, head_y, head_z]},
        "right_arm": {"rotation": [arms, arm_ry, arm_spread]},
        "left_arm": {"rotation": [al, -aly, -sl]},
        "right_leg": {"rotation": [legs, 0, leg_spread]},
        "left_leg": {"rotation": [ll, 0, -lsl]},
    }
    if arm_py or arm_lpy:
        p["right_arm"]["position"] = [0, arm_py, 0]
        p["left_arm"]["position"] = [0, arm_lpy, 0]
    if head_pos:
        p["head"]["position"] = list(head_pos)  # pescoço deslocado (px, eixos do json)
    if knee is not None or knee_l is not None:
        k = knee or 0.0
        p["right_shin"] = {"rotation": [k, 0, 0]}
        p["left_shin"] = {"rotation": [k if knee_l is None else knee_l, 0, 0]}
    if leg_pos:
        x, y, z = leg_pos
        p["right_leg"]["position"] = [x, y, z]
        p["left_leg"]["position"] = [-x, y, z]
    return p


def lift(p, slack=1.0):
    """Rede de segurança (v0.3.4): se mão ou pé afunda mais que `slack` px no
    chão, sobe o corpo inteiro o quanto afundou (as pernas não dobram)."""
    fr = rig.frames(p)
    low = rig.lowest(fr)
    m = min(low[b] for b in ("right_arm", "left_arm", "right_leg", "left_leg"))
    if m >= -slack:
        return p
    p = copy.deepcopy(p)
    p["root"]["position"][1] = round(p["root"]["position"][1] + (-slack - m), 2)
    return p


def blend(p1, p2, a):
    """Pose no meio do caminho entre duas (o GeckoLib interpola linear, canal por canal)."""
    out = {}
    for bone, chans in p1.items():
        out[bone] = {}
        for ch, v in chans.items():
            w = p2.get(bone, {}).get(ch, v)
            out[bone][ch] = [v[i] + (w[i] - v[i]) * a for i in range(3)]
    return out


def sinks(p, slack=1.5):
    low = rig.lowest(rig.frames(p))
    return min(low[b] for b in ("right_arm", "left_arm", "right_leg", "left_leg")) < -slack


def animation(length, keys, loop, ground=True):
    """keys: lista de (tempo, pose). Gera o formato do GeckoLib/Bedrock.
    ground=False pra animações fora do chão (escalando a parede)."""
    if ground:
        keys = [(t, lift(p)) for t, p in keys]
        # na transição entre dois quadros (quadril subindo, perna voltando) o pé
        # ainda pode afundar: põe um quadro no meio, levantado
        fixed = [keys[0]]
        for (t0, p0), (t1, p1) in zip(keys, keys[1:]):
            for a in (0.33, 0.5, 0.67):
                mid = blend(p0, p1, a)
                if sinks(mid):
                    fixed.append((round(t0 + (t1 - t0) * 0.5, 4), lift(blend(p0, p1, 0.5))))
                    break
            fixed.append((t1, p1))
        keys = fixed
    # canal que só aparece em alguns quadros (posição do ombro): zero nos outros,
    # senão o GeckoLib segura o valor do quadro vizinho
    extra = {(b, ch) for _, p in keys for b, chans in p.items() for ch in chans}
    for _, p in keys:
        for b, ch in extra:
            p.setdefault(b, {}).setdefault(ch, [0, 0, 0])
    bones = {}
    for t, p in keys:
        for bone, channels in p.items():
            for ch, v in channels.items():
                bones.setdefault(bone, {}).setdefault(ch, {})[f"{t:.4g}" if t else "0.0"] = [round(x, 2) for x in v]
    return {"loop": loop, "animation_length": length, "bones": bones}


# ------------------------------------------------------------------ poses base

def leg_back(root_y, slack=1.0):
    """Menor ângulo (pra trás) que a perna reta precisa pra o pé não afundar no
    chão com o quadril abaixado root_y px (as pernas não dobram: abaixar o
    quadril com a perna em pé enterra o pé - os "pranchões" dos prints)."""
    import math
    hip = 12.0 + root_y
    for deg in range(0, 91):
        r = math.radians(deg)
        if 12.0 * math.cos(r) + 2.25 * math.sin(r) <= hip + slack:
            return float(deg)
    return 90.0


# agachado de sapo, rente ao chão (ref. 0,6 s e 0,8 s): tronco quase deitado,
# mãos no chão na frente, pernas dobradas pra trás, cabeça olhando à frente
CROUCH = dict(root_y=-7, waist=56, head=-52, arms=-62, legs=leg_back(-7), arm_spread=6, leg_spread=16)


def crouch(**over):
    p = dict(CROUCH)
    p.update(over)
    return pose(**p)


ANIMS = {}

# Galope de 4 (v0.3.4) - RACING A CHEETAH, close de 5,25-6,6 s a 60 quadros por
# segundo (scratchpad/REFS_v034.md). Uma passada a cada 15 quadros (0,25 s), sem
# variar. NÃO é o trote de cachorro de antes: é um "cavalinho de pau" -
#   empina (tronco quase em pé, cabeça lá no alto, em pé nas pernas)
#   -> mergulha pra frente esticando os braços na horizontal (voando, todo esticado)
#   -> as mãos batem no chão e as pernas CHUTAM pra cima, acima das costas
#   -> as pernas descem e vêm pra frente por baixo da barriga (reunido, cabeça baixa,
#      a poeira sobe das patas de trás) -> empina de novo.
# Medido nesse vídeo (câmera parada na linha de chegada, escala pelos postes da
# cerca): ~15 blocos/s, passada de ~3,8 blocos. O jogo toca a animação mais devagar
# ou mais rápido junto com a velocidade real (mainAnimSpeed).
# Colunas: fração da passada, cintura, ângulo do braço direito e esquerdo no MUNDO
# (0 = pra baixo, + = pra frente), perna direita e esquerda (+ = pra trás), olhar
# (+ = cara pra baixo), quem encosta no chão, quanto o corpo sobe no ar (px), giro lateral.
GALLOP = [
    (0 / 15, 58, -4, 2, -38, -32, -6, "both", 0.0, 2),      # saindo da reunião: compacto, cabeça subindo
    (1 / 15, 24, 18, 24, 2, 8, -4, "feet", 0.0, 0),          # EMPINA: quase em pé, cabeça no alto
    (2 / 15, 45, 48, 54, 14, 20, 4, "feet", 0.0, -1),        # mergulha, braços indo pra frente
    (3 / 15, 66, 74, 80, 34, 40, 8, "feet", 0.0, -2),        # pernas ainda empurrando o chão
    (4 / 15, 84, 96, 100, 56, 60, 10, "air", 2.0, -2),       # voando
    (5 / 15, 90, 102, 106, 70, 74, 12, "air", 3.0, -1),      # TODO ESTICADO
    (6 / 15, 95, 62, 70, 96, 92, 16, "hands", 0.0, 0),       # as mãos pousam
    (7 / 15, 100, 26, 32, 124, 116, 24, "hands", 0.0, 1),    # mãos plantadas, pernas chutam pro alto
    (8 / 15, 102, 10, 14, 118, 108, 28, "hands", 0.0, 2),
    (9 / 15, 104, 0, 4, 82, 48, 30, "hands", 0.0, 2),        # pernas descendo (uma na frente)
    (10 / 15, 106, -12, -8, 28, 10, 32, "both", 0.0, 1),
    (11 / 15, 110, -20, -16, -30, -20, 34, "both", 0.0, 0),  # REÚNE: cabeça lá embaixo, quadril alto
    (12 / 15, 112, -22, -18, -34, -24, 36, "both", 0.0, -1), # (poeira)
    (13 / 15, 106, -18, -14, -36, -28, 30, "both", 0.0, -1),
    (14 / 15, 82, -12, -6, -38, -30, 10, "both", 0.0, 1),    # começa a subir, ainda compacto
]


def gallop_pose(w, th_r, th_l, l_r, l_l, look, contact, air, wz):
    p = pose(waist=w, head=-w + look, arms=-(w + th_r), arm_l=-(w + th_l), legs=l_r, leg_l=l_l,
             arm_spread=4, leg_spread=5, waist_z=wz)
    # altura do corpo: quem está no chão encosta (0,5 px), quem está no ar sobe
    low = rig.lowest(rig.frames(p))
    limbs = {"feet": ("right_leg", "left_leg"), "hands": ("right_arm", "left_arm"),
             "both": ("right_leg", "left_leg", "right_arm", "left_arm"),
             "air": ("right_leg", "left_leg", "right_arm", "left_arm")}[contact]
    lowest = min(low[b] for b in limbs)
    p["root"]["position"][1] = round(0.5 + air - lowest, 2)
    return p


def gallop(table, length):
    keys = [(round(f * length, 4), gallop_pose(*row)) for f, *row in table]
    keys.append((length, keys[0][1]))
    return animation(length, keys, True)


ANIMS["run"] = gallop(GALLOP, 0.25)


# Fase 2, ataque feroz (v0.3.4) - short "Throwing hands with AJTHEBOLD" (versão
# longa 8b375ecc, 11,6-12,4 s, quadro a quadro; scratchpad/REFS_v034.md): depois de
# se contorcer ele NÃO vai de quatro - dispara EM PÉ, de um jeito desesperado,
# gritando: o tronco quase em pé (nos quadros de perto ele fica comprido, inteiro -
# uns 15-20° pra frente, não mais), rolando de um lado pro outro a cada passo, a
# cabeça tombada uns 20-30° pro ombro esquerdo dele (os dois vídeos), balançando, o braço DIREITO aberto pro lado se
# debatendo (a mão na altura do quadril, pra fora), o esquerdo colado no corpo
# bombeando, passadas largas e MUITO rápido (atravessa ~15 blocos em menos de 1 s).
# 0,3 s por ciclo (dois passos) na velocidade 1.
# Colunas: fração, perna direita/esquerda (+ = trás), braço direito (X, abertura),
# braço esquerdo (X), cintura, giro lateral da cintura, tombo da cabeça, contato, ar (px).
SPRINT = [
    (0.00, -50, 40, 18, 34, -44, 16, -8, 26, "feet", 0.0),     # pisa com a direita, braço direito pra trás e aberto
    (0.12, -10, 10, 4, 40, -14, 20, -2, 16, "air", 1.0),       # passando, empurra
    (0.25, 30, -30, -20, 36, 16, 14, 4, 6, "air", 2.0),       # no ar
    (0.50, 40, -50, -28, 30, 30, 16, 8, 22, "feet", 0.0),      # pisa com a esquerda, braço direito pra frente
    (0.62, 10, -10, -10, 42, 8, 20, 2, 30, "air", 1.0),        # o braço direito se debatendo lá fora
    (0.75, -30, 30, 12, 36, -20, 14, -4, 18, "air", 2.0),
]


def sprint_pose(lr, ll, ar, spread_r, al, w, wz, hz, contact, air):
    p = pose(waist=w, head=-w + 6, head_z=hz, head_y=-wz * 1.5, arms=ar, arm_l=al,
             arm_spread=spread_r, spread_l=8, legs=lr, leg_l=ll, leg_spread=5, waist_z=wz)
    low = rig.lowest(rig.frames(p))
    feet = min(low["right_leg"], low["left_leg"])
    p["root"]["position"][1] = round(0.5 + air - feet, 2)
    return p


def sprint(table, length):
    keys = [(round(f * length, 4), sprint_pose(*row)) for f, *row in table]
    keys.append((length, keys[0][1]))
    return animation(length, keys, True)


ANIMS["run_frenzy"] = sprint(SPRINT, 0.3)

# Parado no meio da fase 2 (esperando o próximo bote): em pé, curvado, ofegando,
# cabeça tombada, um braço meio erguido - não fica de quatro nem em pé normal.
FRENZY_STAND = dict(root_y=-0.5, waist=20, head=-12, head_z=22, arms=-20, arm_spread=34, arm_l=-8,
                    spread_l=8, legs=6, leg_l=-4, leg_spread=9)
ANIMS["frenzy_idle"] = animation(0.8, [
    (0.00, pose(**FRENZY_STAND)),
    (0.25, pose(**{**FRENZY_STAND, "waist": 26, "head": -16, "head_z": 28, "arms": -28})),   # puxa o ar
    (0.50, pose(**{**FRENZY_STAND, "waist": 18, "head": -10, "head_z": 18, "arms": -16})),
    (0.62, pose(**{**FRENZY_STAND, "head_z": 34, "head_y": 12})),                          # tranco
    (0.80, pose(**FRENZY_STAND)),
], True)


# Correndo de 4 na parede (v0.7.14) - Grox (RABIES) 3:29,5-3:31, quadro a quadro: a
# câmera fica no alto do pilar olhando pra baixo e ele vem galopando pela parede acima
# como se ela fosse o chão - o MESMO galope (empina, estica, mãos, chuta, reúne), com as
# patas na parede, as costas pra fora e a cabeça pra cima; na empinada o tronco sai da
# parede. Antes ele subia em pé, feito gente na escada (o LM: "animação bugada").
# É o galope girado 90 graus (root X -90: a frente vira cima e o "chão" vira a parede).
# O root se mexe no espaço do bicho (o GeckoLib move antes de girar): a altura do galope
# (quem está no ar sobe) vira distância da parede, e o plano das patas fica na parede,
# a meia caixa (0,3 bloco) na frente dele. Z negativo = pra frente (a cara do modelo).
WALL_PX = 0.3 * 16 / 1.05   # meia largura da caixa, em px do modelo (escala 1,05)
WALL_UP = 4.0               # sobe um pouco: as patas de trás não passam do pé da caixa


def wall_gallop(table, length):
    keys = []
    for f, *row in table:
        p = gallop_pose(*row)
        lift_px = p["root"]["position"][1]
        p["root"]["rotation"] = [p["root"]["rotation"][0] - 90.0, 0, 0]
        p["root"]["position"] = [0, WALL_UP, -round(WALL_PX - lift_px, 2)]
        keys.append((round(f * length, 4), p))
    keys.append((length, keys[0][1]))
    return animation(length, keys, True, ground=False)


ANIMS["climb"] = wall_gallop(GALLOP, 0.25)

# Parado de 4 (no meio da caçada; no BecomeLM, parado no galope). v0.7.20 (LM 03/11: "repara na perna, tá tipo /"
# -> "joelho dobrado, como um sapo"): agachado de SAPO - a coxa pra frente e o joelho dobrado (a canela volta), o
# quadril baixo, o tronco a ~60° com a cabeça olhando pra frente e os braços quase em pé com as MÃOS NO CHÃO na frente,
# respirando. Antes (v0.7.14) era a pose de onde o galope sai, com as pernas RETAS inclinadas embaixo da barriga (o "/"
# que o LM marcou) e as mãos ~3 px no ar. E antes disso a "mesa", que o LM barrou no comer.


def frog_idle(w, leg=-82, knee=150, look=10):
    """Sapo parado: acha o braço (quase em pé, 0-40° pra frente no mundo) que põe a mão no chão junto com o pé."""
    best = None
    for phi in range(0, 41):
        a = -(w + phi)
        p = pose(waist=w, head=-w + look, arms=a, arm_l=a, legs=leg, leg_l=leg + 3, knee=knee, knee_l=knee - 3,
                 arm_spread=4, leg_spread=8)
        low = rig.lowest(rig.frames(p))
        feet = min(low["right_leg"], low["left_leg"])
        hands = min(low["right_arm"], low["left_arm"])
        if best is None or abs(hands - feet) < best[0]:
            best = (abs(hands - feet), p, min(feet, hands))
    _, p, lowest = best
    p["root"]["position"][1] = round(p["root"]["position"][1] + 0.5 - lowest, 2)
    return p


ANIMS["crouch_idle"] = animation(1.2, [
    (0.00, frog_idle(60)),
    (0.60, frog_idle(63, look=12)),
    (1.20, frog_idle(60)),
], True)

# (v0.7.40) A RAIVA depois das balas (vídeos do LM de 16/11: v4 e Screenrecorder 19-19-22, 9,6 s; LM: "os braços dele
# em '()' e estralar do pescoço quando ele tá COM MUITA RAIVA após o jogador tentar matar ele com balas. Ele avança
# rápido e para só para o jogador recuar"; depois: "olhando assim parece que é bug... O do vídeo fica bem mais
# intencional"): o tronco quase DEITADO pra frente (~76°), a cabeça erguida de frente pra pessoa (a boca escancarada é
# a skin de grito, do servidor), os ombros altos e os braços descendo RETOS dos dois lados da cabeça até as mãos no chão,
# um pouco abertos ("()" visto de frente: um braço de cada lado do rosto). Pernas de sapo atrás. Respira pesado (o
# tronco e os ombros sobem e descem). "rage_crack": o estalo do pescoço (a cabeça tomba de lado num tranco e volta).
# A 1ª versão abria os braços 36° pros lados ("/\") e parecia defeito.
RAGE_SPREAD = 16.0


def rage_crouch(w=76, spread=RAGE_SPREAD, look=6, py=1.5, head_z=0.0):
    """O "()": acha o braço que põe a mão no chão junto com o pé (pode ir pra frente ou pra trás da vertical)."""
    best = None
    for phi in range(-30, 60):
        a = -(w + phi)
        p = pose(waist=w, head=-w + look, head_z=head_z, arms=a, arm_l=a, legs=-82, leg_l=-79, knee=150,
                 knee_l=147, arm_spread=spread, leg_spread=14, arm_py=py, arm_lpy=py)
        low = rig.lowest(rig.frames(p))
        feet = min(low["right_leg"], low["left_leg"])
        hands = min(low["right_arm"], low["left_arm"])
        if best is None or abs(hands - feet) < best[0]:
            best = (abs(hands - feet), p, min(feet, hands))
    _, p, lowest = best
    p["root"]["position"][1] = round(p["root"]["position"][1] + 0.5 - lowest, 2)
    return p


ANIMS["rage_idle"] = animation(0.9, [
    (0.00, rage_crouch(76)),
    (0.30, rage_crouch(72, look=10, py=2.6)),      # puxa o ar: o tronco e os ombros sobem
    (0.45, rage_crouch(73, look=9, py=2.3)),
    (0.90, rage_crouch(76)),
], True)
ANIMS["rage_crack"] = animation(0.6, [
    (0.00, rage_crouch(76)),
    (0.07, rage_crouch(76, head_z=44.0, look=2)),  # o tranco: a cabeça tomba de lado
    (0.20, rage_crouch(76, head_z=40.0, look=2)),
    (0.45, rage_crouch(76, head_z=6.0)),
    (0.60, rage_crouch(76)),
], "hold_on_last_frame")

# (v0.7.62) A raiva do céu (entity.SkyRage; vídeo do LM "MediaFire 13:44", 25-30 s e 38,6-39,1 s).
# Subindo: de BARRIGA PRA CIMA, o corpo deitado no ar como se uma força puxasse ele pelo peito, os braços e as pernas
# caindo pra baixo com o peso e a cabeça virada pro céu (LM 24/11, com print: "a cabeça olha para o céu, enquanto braços
# e pernas ficam a favor da gravidade"; escolheu a prévia "rx-90 l90 h-60" do tools/anim/preview.py). Mole: os membros e
# a cabeça balançam devagar, cada um no seu tempo. Erguido 12 px pra as pernas penduradas não entrarem no chão no começo.
def sky_limp(arm_r=90.0, arm_l=90.0, leg_r=90.0, leg_l=90.0, head=0.0, head_z=0.0, sway=0.0, knee=0.0, knee_l=0.0):
    # LM 24/11 (2ª): "Os braços e pernas ficam a favor da gravidade, para baixo. O tronco e cabeça, que olha para cima,
    # ficam retos deitados": tronco e cabeça numa linha só, deitados (a cara pro céu), sem balançar; só os braços e as
    # pernas pendurados retos pra baixo, balançando um pouquinho.
    return pose(root_x=-90.0 + sway, root_y=12.0, arms=arm_r, arm_l=arm_l, arm_spread=4, legs=leg_r, leg_l=leg_l,
                knee=knee, knee_l=knee_l, leg_spread=3, head=head, head_z=head_z)



# Antes de subir, o tombo (LM 24/11, dois vídeos de referência do original: "a animação dele reto, e depois deixando o
# corpo 'cair' pra trás"): ele fica RETO, parado, braços colados no corpo (~2 s, como no vídeo), e cai de costas feito
# tábua, girando nos pés, acelerando como coisa que cai (ângulo ~ t²); os braços e as pernas ficam junto do corpo no
# começo e só no fim despencam pra baixo com o peso, a cabeça fica reta com o tronco. Um repique pequeno no fim (passa de 90°
# e volta) e termina exatamente na primeira pose do "sky_rise" (o cliente troca pra ela sem salto).
SKY_TIP_STAND = 2.8   # s reto (o vídeo da profecia: ~2,8 s de pé desde o começo da voz)
SKY_TIP_FALL = 0.9    # s caindo
SKY_TIP_END = round(SKY_TIP_STAND + SKY_TIP_FALL + 0.35, 4)


def _sky_tip_keys():
    keys = [(0.0, pose()), (SKY_TIP_STAND, pose())]
    end = sky_limp()
    for f in (0.35, 0.55, 0.72, 0.86, 1.0):
        a = f * f  # cai acelerando
        rx = -90.0 * a
        g = max(0.0, (a - 0.35) / 0.65) ** 1.5  # os membros só soltam depois da metade
        keys.append((round(SKY_TIP_STAND + SKY_TIP_FALL * f, 4),
                     pose(root_x=rx, root_y=12.0 * a, arms=90.0 * g, arm_l=90.0 * g, arm_spread=4 * g,
                          legs=90.0 * g, leg_l=90.0 * g, leg_spread=3 * g,
                          head=0.0)))
    t1 = SKY_TIP_STAND + SKY_TIP_FALL
    # o repique: o tronco passa um pouco, os membros balançam com o tranco
    keys.append((round(t1 + 0.15, 4), sky_limp(sway=-4.0, arm_r=102.0, arm_l=100.0, leg_r=98.0, leg_l=100.0)))
    keys.append((SKY_TIP_END, end))
    return keys


ANIMS["sky_tip"] = animation(SKY_TIP_END, _sky_tip_keys(), "hold_on_last_frame", ground=False)

ANIMS["sky_rise"] = animation(2.4, [
    (0.00, sky_limp()),
    (0.80, sky_limp(arm_r=95.0, arm_l=86.0, leg_r=87.0, leg_l=93.0)),
    (1.60, sky_limp(arm_r=86.0, arm_l=95.0, leg_r=93.0, leg_l=87.0)),
    (2.40, sky_limp()),
], True, ground=False)

# Mergulhando: em pé, os braços abertos em cruz (a silhueta "+" no céu do vídeo), as pernas um pouco abertas, a cabeça
# olhando um tico pra baixo (pra quem ele vai acertar); os braços tremem com o vento.
def sky_cross(spread=86.0, arms=-4.0, head=14.0):
    return pose(waist=-4, head=head, arms=arms, arm_spread=spread, legs=-6, leg_l=6, leg_spread=12)


ANIMS["sky_dive"] = animation(0.3, [
    (0.00, sky_cross()),
    (0.15, sky_cross(spread=94.0, arms=6.0, head=10.0)),
    (0.30, sky_cross()),
], True, ground=False)

# Bote baixo que derruba: salta rente ao chão com os braços pra frente pra
# agarrar e cai montado na vítima. Impulso no tick 4, impacto no ~15.
# Cabeça olhando pro rosto da vítima (deitada a ~2 blocos): o rosto dele aponta
# uns 23 graus pra baixo, então quem está preso vê a CARA dele, não o topo da coroa.
# (v0.3.4) Medido com tools/anim/check_poses.py: a pose antiga (quadril 9 px abaixo e
# pernas a 48 graus) enterrava as pernas meio bloco no chão - os "pranchões" com a
# perna dentro da terra. Agora o quadril desce 6 px e as pernas vão bem pra trás
# (74 graus): os pés encostam no chão, as mãos seguram a vítima (a 1,5 bloco) e a
# cabeça fica a meio bloco do olho dela.
PIN_POSE = dict(root_y=-6, waist=65, head=-30, arms=-105, legs=74, arm_spread=12, leg_spread=16)
ANIMS["jump_pin"] = animation(1.0, [
    (0.00, crouch()),
    (0.12, crouch(root_y=-8, waist=80, head=-72, arms=-92, legs=leg_back(-8))),
    (0.20, pose(root_y=-2, waist=50, head=-40, arms=-145, legs=72, arm_spread=8)),
    (0.45, pose(root_y=0, waist=78, head=-66, arms=-165, legs=86, arm_spread=10)),   # voando, braços pra agarrar
    (0.68, pose(root_y=0, waist=92, head=-56, arms=-150, legs=96, arm_spread=12)),
    (0.76, pose(root_y=-6, waist=82, head=-36, arms=-128, legs=leg_back(-6), arm_spread=14, leg_spread=12)),  # impacto
    (1.00, pose(**PIN_POSE)),
], "hold_on_last_frame")

# (v0.7.41) A cutscene da cabeça (entity.HeadGrab). Refeita igual ao vídeo 5 do LM (Grox, 6,2-8,6 s; e o vídeo 3,
# 0,7-2,6 s): LM 17/11, "o froggydude pula em cima do player, derruba o jogador e olha levemente e morde a cabeça e
# começa a sacudir rapidamente com leve blur pra tentar arrancar a cabeça". Medido: pousa e fica ~0,7 s parado por cima
# olhando (a cabeça mexe pouco), crava a boca na cabeça da vítima e chacoalha como cachorro rasgando pano (LM),
# a cabeça dela junto, pra direita e pra esquerda, um lado a cada 0,09 s, as mãos prendendo o peito dela.
# Sem laço: o relógio é o do servidor (HeadGrab.GLANCE/BITE/SIDE, FroggydudeRenderer), pra a cabeça da vítima
# (VictimRender) ir junto com a dele. 4,2 s (HeadGrab.WINDOW); depois disso ou vem o golpe final ou ele já voou.
HG_GLANCE, HG_BITE, HG_SIDE, HG_END = 0.65, 0.85, 0.09, 4.2
# (vídeo 3, 1,10-1,85 s) além da sacudida pros lados, a cabeça do Grox sobe e desce presa na boca, ~2 vezes por segundo
# (HeadGrab.LIFT): a cabeça dele puxa pra cima junto (o corpo dele continua parado)
HG_LIFT = 0.5


def hg_lift(t):
    return 0.5 - 0.5 * math.cos(2 * math.pi * max(0.0, t - HG_BITE) / HG_LIFT)
# montado por cima (o fim do jump_pin), a boca a 1 bloco na frente e a 0,6 de altura: a cabeça de quem está deitado.
# (LM 17/11: "os braços dele ficam em '()', o corpo do jogador fica entre o meio dos braços curvados de forma
# apertada" - parecia outro jeito de comer) Os braços retos e paralelos, as mãos plantadas no chão dos dois lados da
# CABEÇA dela (rig: 0,85 bloco na frente, 0,33 pro lado), como a mão dele do lado da cabeça do Grox no vídeo 5 (6,3 s)
HG_MOUNT = dict(PIN_POSE, arms=-87, arm_spread=0)
# cravado: o tronco desce, a cara virada pra baixo em cima da cabeça dela (boca a ~1,0 bloco, 0,6 de altura; rig)
HG_BITE_POSE = dict(root_y=-4, waist=72, head=-12, arms=-91, legs=leg_back(-4), arm_spread=0, leg_spread=18)


def hg_shake(k, n, t=None):
    # k-ésimo lado da sacudida (de n). LM 17/11: "Como um cachorro tenta rasgar um pano? Ele fica sacodindo pra direita
    # e esquerda rapidamente, e a cabeça, que tá na boca do froggydude, vai junto porque tá preso entre os dentes".
    # (LM: "o corpo fica parado, só a cabeça fica sacodindo na tentativa de arrancar a cabeça") Só a cabeça: vira pro
    # lado (head_y) torcendo (head_z ao contrário) e a boca varre ~0,25 bloco pra cada lado (rig: s=+1 = pra direita
    # dele, que é a esquerda de quem está embaixo). O tronco, os braços e as pernas não mexem. A cabeça de quem está
    # embaixo tomba pro mesmo lado (VictimRender, HeadGrab.shake). Com o tempo a cabeça puxa um pouco mais pra cima.
    s = 1 if k % 2 == 0 else -1
    pull = min(1.0, k / max(1.0, n * 0.6))
    lift = hg_lift(t) if t is not None else 0.0
    return pose(**dict(HG_BITE_POSE, head=-12 - 5 * pull - 14 * lift, head_y=46 * s, head_z=-24 * s))


_hg = [
    (0.00, pose(**HG_MOUNT)),
    # olha levemente: a cabeça sobe um pouco e tomba, encarando a cara dela
    (0.22, pose(**dict(HG_MOUNT, head=-38, head_z=10, head_y=8))),
    (0.45, pose(**dict(HG_MOUNT, head=-37, head_z=13, head_y=11))),
    # puxa a cabeça pra trás, a boca escancarada (o bote da mordida); as mãos continuam no chão
    (0.65, pose(**dict(HG_MOUNT, waist=58, head=-48, head_z=4, head_y=3, arms=-80))),
    (HG_BITE, pose(**HG_BITE_POSE)),
]
_n = int((HG_END - HG_BITE - HG_SIDE / 2) / HG_SIDE) + 1
for _k in range(_n):
    _t = round(HG_BITE + HG_SIDE / 2 + _k * HG_SIDE, 3)
    _hg.append((_t, hg_shake(_k, _n, _t)))
ANIMS["head_grab"] = animation(HG_END, [k for k in _hg if k[0] <= HG_END], "hold_on_last_frame")

# Salto alto (ref 2,7-3,2 s): junta, explode pra cima esticado, encolhe no
# topo e mergulha com os braços na vítima. Impulso no tick 6, impacto no ~22.
ANIMS["high_jump"] = animation(1.6, [
    (0.00, crouch()),
    (0.20, pose(root_y=-8, waist=58, head=-44, arms=-40, legs=leg_back(-8), arm_spread=8, leg_spread=10)),   # junta
    (0.30, pose(root_y=0, waist=12, head=-14, arms=-172, legs=8, arm_spread=6)),                   # explode
    (0.55, pose(root_y=0, waist=4, head=-6, arms=-176, legs=2, arm_spread=8)),                     # esticado subindo
    (0.75, pose(root_y=0, waist=34, head=-30, arms=-128, legs=-46, leg_l=-38, arm_spread=12)),     # encolhe no topo
    (0.95, pose(root_y=0, waist=72, head=-52, arms=-168, legs=34, arm_spread=12)),                 # mergulho
    (1.10, pose(root_y=-7, waist=82, head=-34, arms=-130, legs=leg_back(-7), arm_spread=14, leg_spread=12)), # impacto
    (1.35, pose(root_y=-7, waist=66, head=-14, arms=-100, legs=leg_back(-7), arm_spread=16, leg_spread=16)),
    (1.60, pose(**PIN_POSE)),
], "hold_on_last_frame")

# Comendo em "flexão" (v0.7.17; estudo de 02/11, viking 08-flexao-estudo rodada 6). Medido quadro a quadro nas
# duas referências que o LM aprovou (Taste Testing perto da lava, 30 qps; o monte do golem no Grox, 60 qps) e
# conferido por cima do vídeo com a câmera encaixada ("TA PERFEITO", só os braços retos "||"):
#  - a PRANCHA inteira (pernas + tronco) gira nos PÉS: em cima ~75° de bruços, na mordida +9,5° (o ombro desce
#    quase o mesmo que a cabeça); o pé fica, sem levantar a bunda (o "\" mais deitado);
#  - os braços são PILARES parados no mundo, retos "||" (em pé, sem abrir): a mão fica plantada e quem desliza é
#    o tronco - embaixo o topo do braço sobra acima das costas e a cabeça desce entre eles ("|-|");
#  - a cabeça vai junto com o ombro, fica quase de pé no mundo e mergulha um tico;
#  - ritmo: em cima 13% do ciclo, desce 29% (rápido), embaixo 17%, sobe 41% (devagar).
# Um ciclo = uma mordida = PUSHUP_TICKS (7 ticks, 0,35 s; lava 0,364, warden 0,33). O Java acelera pela
# fome/raiva (feastRate 0,8-1,4: ~0,44 a 0,25 s; o golem foi 0,246) e a mordida do servidor anda na mesma fase.
# SEM lift() no ciclo: era ele que subia o corpo quando a mão descia junto e apagava a descida da prancha.
FLEX = dict(root=74.66, plank=9.46, waist=-13.43, head_top=-59.21, head_bot=-58.17, dive_f=-1.13, dive_y=-0.54,
            hold_top=0.13, down=0.29, hold_bot=0.17, lift=2.26)
PUSHUP_LEN = 0.35  # = FroggydudeEntity.PUSHUP_TICKS / 20


def _ease(a, b, k):
    k = max(0.0, min(1.0, k))
    k = k * k * (3 - 2 * k)
    return a + (b - a) * k


def flexao_k(ph):
    """Fase 0..1 do ciclo -> 0 (em cima) .. 1 (embaixo, mordendo)."""
    a, d, b = FLEX["hold_top"], FLEX["down"], FLEX["hold_bot"]
    if ph < a:
        return 0.0
    if ph < a + d:
        return _ease(0, 1, (ph - a) / d)
    if ph < a + d + b:
        return 1.0
    return _ease(1, 0, (ph - a - d - b) / (1 - a - d - b))


def flexao_pose(k):
    """Pose da flexão em k (0 = em cima, 1 = embaixo), com os braços parados no mundo."""
    def base(kk):
        rx = FLEX["root"] + FLEX["plank"] * kk
        return dict(root_y=FLEX["lift"], root_x=rx, waist=FLEX["waist"], legs=0, leg_spread=3,
                    head=_ease(FLEX["head_top"], FLEX["head_bot"], kk),
                    arms=-(rx + FLEX["waist"]), arm_spread=0)          # braço reto: em pé no mundo, sem abrir
    top = rig.frames(pose(**base(0.0)))
    p = pose(**base(k))
    Rw, ow = rig.frames(p)["body"]
    for arm, sx in (("right_arm", 5.0), ("left_arm", -5.0)):
        loc = Rw.T @ (top[arm][1] - ow) - np.array([0, 10.0, sx])     # ombro no lugar da pose de cima (f, y, s)
        p[arm]["position"] = [round(-loc[2], 3), round(loc[1], 3), round(-loc[0], 3)]   # json: x = −lado, z = −frente
    if k > 0:
        p["head"]["position"] = [0.0, round(FLEX["dive_y"] * k, 3), round(-FLEX["dive_f"] * k, 3)]
    return p


def flexao_loop(n=14):
    """Um ciclo (uma mordida) em n quadros + o fecho do loop."""
    keys = [(round(PUSHUP_LEN * i / n, 4), flexao_pose(flexao_k(i / n))) for i in range(n)]
    return keys + [(PUSHUP_LEN, flexao_pose(0.0))]


ANIMS["pin_hold"] = animation(PUSHUP_LEN, flexao_loop(), True, ground=False)

# Esmagamento (vs AJ, 0:57-1:01, visto de quem está no chão): na frente da
# vítima, os dois braços juntos lá no alto, e desce tudo de uma vez - tronco
# e punhos - na cara dela. Dois socos por segundo; impacto aos 0,25 s de cada
# volta de 0,5 s.
# (v0.3.4) O impacto antigo (tronco a 78 graus, cabeça olhando pra baixo, vítima a
# 1,15 bloco) enfiava a CABEÇA dele no olho da vítima (a tela verde/vermelha a cada
# soco) e os punhos batiam no chão 0,8 bloco antes dela. Agora (check_poses.py,
# vítima a 1,5 bloco): no impacto os punhos param a ~0,45 bloco da câmera, a cabeça
# fica a meio bloco, levantada, olhando pra ela, e os pés não afundam.
# (v0.5.2, vs AJTHEBOLD 2:06, print do LM) DE JOELHOS: os dois joelhos no chão,
# coxas em pé e canelas deitadas pra trás; o tronco quase reto ergue os punhos
# acima da cabeça e desce inclinando só uns 30 graus, braços esticados pra
# frente e pra baixo. A cabeça fica alta (longe da câmera), então a vítima chega
# mais perto: 1,1 bloco (SMASH_DISTANCE), e os punhos param a ~0,4 bloco do olho dela.
# (v0.7.21, vídeo do LM de 03/11 visto pela vítima, 8,25 s em cima e 10,1 s na pancada; LM: "as mãos deveriam bater
# no chão, que no caso é o jogador", "os braços ainda tão levemente abertos pra fora", "usa grade pra medir")
# Encaixado no vídeo pelos pontos e tamanhos medidos na grade (mãos, punhos, cabeça, ombros) mais a silhueta, com a
# câmera da vítima parada (olho a 0,4, 31° pra cima, ele a 1,5 bloco = SMASH_DISTANCE):
# - EM CIMA: os braços pra cima e um pouco pra frente, um de cada lado da cabeça, as mãos no alto da tela;
# - PANCADA: tronco ~50°, a cabeça dobrada (o topo dela enche o alto da tela) e os braços FECHADOS descendo reto: os
#   punhos param a ~0,4 bloco do olho, nos cantos de baixo da tela (só pela perspectiva, sem abrir o braço).
# O ritmo é o mesmo (0,5 s, impacto aos 0,25 s); a nossa cabeça é maior que a do vídeo, então em cima ela chega
# quase na altura das mãos.
KNEEL = dict(root_y=-4, legs=0, knee=90, leg_spread=8, arm_spread=4)
SMASH_UP = {**KNEEL, "waist": 14, "head": -15, "arms": -154, "arm_spread": 9, "arm_ry": 10}
SMASH_HIT = {**KNEEL, "waist": 50, "head": 49, "arms": -79, "arm_spread": 3, "arm_ry": 4}
ANIMS["smash"] = animation(0.5, [
    (0.00, pose(**SMASH_UP)),
    (0.14, pose(**{**SMASH_UP, "waist": 8, "head": -20, "arms": -170})),       # arma o golpe
    (0.20, pose(**{**KNEEL, "waist": 32, "head": 20, "arms": -115, "arm_spread": 6, "arm_ry": 7})),   # descendo
    (0.25, pose(**SMASH_HIT)),                                                 # IMPACTO
    (0.31, pose(**{**SMASH_HIT, "waist": 52, "head": 50, "arms": -76})),
    (0.40, pose(**{**KNEEL, "waist": 30, "head": 15, "arms": -120, "arm_spread": 6, "arm_ry": 7})),   # sobe de novo
    (0.50, pose(**SMASH_UP)),
], True)

# Nado (v0.7.22, LM 03/11; How many days 1:52,95-1:53,57 medido a 60 qps com grade; "as pernas vão pra cima e pra
# baixo ao mesmo tempo, como se fosse um dardo", "ele impulsiona mais", "as mãos ficam retas na altura da cabeça"):
# pernas JUNTAS e retas batendo (golfinho) e o corpo gangorrando no quadril junto (alfa: cintura e pernas giram juntas;
# beta: as pernas batem a mais). Desliza reto de cabeça pra cima, as pernas sobem rápido (0,08 s) enquanto ele deita,
# seguram e descem de uma vez (o impulso). Braços esticados à frente, na altura da cabeça. Ciclo 0,62 s.
# Pose do corpo EM PÉ: o deitar e a inclinação pra onde ele nada vêm do FroggydudeRenderer.
def _swim(alfa, beta, knee=0):
    return pose(waist=alfa, head=-65 - 0.8 * alfa, arms=-172, arm_spread=8, legs=alfa + beta, knee=knee, leg_spread=2)


ANIMS["swim"] = animation(0.62, [
    (0.00, _swim(-20, 6)),            # fim do deslize, as pernas começam a subir (1:52,95)
    (0.08, _swim(6, 40, 14)),         # pernas sobem rápido, ele deitando (1:53,03)
    (0.14, _swim(18, 24, 12)),        # deitado, pernas em cima (1:53,10)
    (0.26, _swim(16, 20, 10)),        # segura (1:53,21)
    (0.36, _swim(-18, -2)),           # a batida pra baixo: a cabeça sobe, o impulso (1:53,31)
    (0.48, _swim(-22, 0)),            # deslizando reto (1:53,43)
    (0.62, _swim(-20, 6)),
], True)

# Pulo altíssimo (v0.7.19, LM 02/11): réplica do VS AJTHEBOLD (FroggyDude VS Every Opponent 29:48,20-48,67 de frente e
# 29:51,40-51,74 visto de baixo) medida por SOBREPOSIÇÃO: o rig desenhado por cima do quadro do original e os ângulos
# ajustados até a silhueta cobrir a dele (ameaça 77-79%, queda 77-89%, agachada e decolagem 51-73%).
#   ameaça (0,05-0,26 s): ergue os braços PELOS LADOS até um V em cima da cabeça, cabeça pra trás no grito;
#   agachada (0,29-0,39 s): os braços caem, o direito vai pra frente antes do esquerdo; o corpo desce com as pernas
#     RETAS e em pé ("||", não "\"), um pouco pra frente (sobem pra dentro do corpo, o pé fica no chão); em 0,357 os
#     dois braços retos na altura do ombro, abertos ~54°;
#   decola no 0,40 (impulso do servidor no tick 8) AINDA agachado: os braços caem até o corpo e ele sobe "lápis", de
#     cabeça baixa, até 80% da altura (v0.7.35, LM 16/11); perto do topo abre o braço de ZUMBI levemente pra cima,
#     aberto em "\ /" (giro Y: com o braço pra frente o Z só torceria ele no próprio eixo); caindo, a perna direita vai
#     pra frente (o pisão; a esquerda fica reta) e a cabeça balança de leve pros lados. Vai até 1 s depois do pouso no
#     plano (o arco muda com a distância e o chão) e segura.
#   (v0.7.35, LM 16/11: "O froggydude pula alto o suficiente para sair do campo de visão do jogador rapidamente, o
#     jogador precisa olhar bem pra cima pra ver onde ele tá. (E a animação tá boa)") a altura é a do original: em
#     29:48,65-48,75 ele sobe 5,5 blocos em 0,1 s e cai em cima do AJ em 29:51,75 (3,1 s no ar). Na física do jogo isso é
#     sair a 2,8 blocos/tick (FroggyCombatGoal.SKY_VY): topo de ~35 blocos aos 1,35 s, pouso aos 3,05 s. Os tempos das
#     chaves no ar saem dessa conta; as poses são as aprovadas.
# O BecomeLM corta daqui a partir de 0,38 s (sky_air, becomelm-mod/tools/make_anims.py).
SKY_V = 150          # o V da ameaça
SKY_GRITO = -25      # cabeça pra trás no grito
SKY_ZUMBI = -113     # braço de zumbi na queda: 23° acima do horizontal
SKY_ABRE = 19        # abertura do V do zumbi (giro Y)
SKY_PERNA = -50      # perna direita pra frente na queda; a esquerda fica reta (+4)
SKY_BALANCO = 10     # a cabeça balança de leve pros lados só caindo
SKY_CICLO = 0.6      # uma ida e volta da cabeça (s)
SKY_VY = 2.8         # FroggyCombatGoal.SKY_VY (blocos/tick na saída)
SKY_DECOLA = 0.4     # o pulo no tempo da animação: FroggyCombatGoal.SKY_LAUNCH (11 ticks) menos a mistura (MAIN_BLEND = 3)


def _sky_voo(v0=SKY_VY):
    """A altura tick a tick (física do jogo pra um mob no ar: y += vy; vy = (vy - 0,08) x 0,98) até voltar ao chão."""
    y, vy, ys = 0.0, v0, [0.0]
    while True:
        y += vy
        vy = (vy - 0.08) * 0.98
        ys.append(y)
        if vy < 0 and y <= 0:
            return ys


_VOO = _sky_voo()
_TOPO = max(_VOO)


def _sky_sobe(frac):
    """Quando (s, no tempo da animação) ele passa de frac da altura, subindo."""
    return SKY_DECOLA + next(i for i, y in enumerate(_VOO) if y >= frac * _TOPO) / 20


SKY_LAPIS = _sky_sobe(0.8)                                       # sobe "lápis" até 80% da altura
SKY_ABRE_V = _sky_sobe(0.98)                                     # abre o V perto do topo
SKY_CAI = SKY_DECOLA + _VOO.index(_TOPO) / 20 + 0.05             # começou a cair: a perna do pisão
SKY_FIM = round(SKY_DECOLA + (len(_VOO) - 1) / 20 + 1.0, 2)      # 1 s depois do pouso no plano


def _sky_zumbi(arms=SKY_ZUMBI, ry=SKY_ABRE, perna=0.0, perna_l=0.0, **kw):
    return pose(arms=arms, arm_ry=ry, legs=perna, leg_l=perna_l, leg_spread=3, **kw)


def _sky_agacha(fwd, desce, **kw):
    """Pernas retas e em pé, fwd px pra frente; o corpo desce `desce` px e as pernas sobem o mesmo tanto."""
    return pose(root_y=-desce, leg_pos=(0, desce, -fwd), **kw)


_SKY = [
    (0.000, pose(arm_spread=8, leg_spread=3)),
    (0.050, pose(arm_spread=33, leg_spread=3, head=-9)),
    (0.082, pose(arm_spread=76, leg_spread=3, head=-17, waist=6)),
    (0.124, pose(arm_spread=129, leg_spread=3, head=SKY_GRITO, waist=8)),
    (0.167, pose(arm_spread=145, leg_spread=3, head=SKY_GRITO, waist=8)),
    (0.209, pose(arm_spread=SKY_V, leg_spread=3, head=SKY_GRITO, waist=8)),
    (0.262, pose(arm_spread=SKY_V - 2, leg_spread=3, head=-20, waist=8)),
    (0.294, _sky_agacha(1.5, 1.5, arm_spread=80, leg_spread=3, head=-5)),                          # os braços caem
    (0.315, _sky_agacha(3.0, 2.2, arm_spread=65, spread_l=40, arms=-5, arm_l=-20, leg_spread=3, head=-10, waist=8)),
    (0.336, _sky_agacha(3.0, 4.5, arm_spread=65, spread_l=42, arms=-40, arm_l=-15, arm_ry=15, arm_ly=0,
                        leg_spread=4, head=-10, waist=16)),
    (0.347, _sky_agacha(3.0, 4.5, arm_spread=70, spread_l=45, arms=-75, arm_l=-15, arm_ry=25, arm_ly=0,
                        leg_spread=4, head=-9, waist=19)),
    (0.357, _sky_agacha(3.0, 5.0, arms=-142, arm_ry=54, leg_spread=4, head=25, waist=44)),        # braços no ombro
    (0.368, _sky_agacha(3.0, 5.0, arms=-142, arm_ry=54, leg_spread=4, head=25, waist=44)),
    (0.379, _sky_agacha(3.0, 5.0, arm_spread=8, arms=-118, arm_ry=39, leg_spread=3, head=25, waist=21)),
    (0.389, _sky_agacha(1.5, 2.5, arm_spread=8, arms=-118, arm_ry=39, leg_spread=3, head=20, waist=21)),
    # (v0.7.35, LM 16/11 marcando o original 29:48,65: "Essa é a última posição antes de ele pular inclusive, e ele
    # continua até atingir uma certa altura") decola AINDA na pose da agachada: os braços abertos vão caindo até ficarem
    # rentes ao corpo (48,65-48,72) e ele sobe assim, "lápis" de cabeça baixa, até 80% da altura (~28 de ~35 blocos);
    # perto do topo abre o V da queda (réplica aprovada: scratchpad pulo2026/replica_subida.py)
    (0.400, pose(arms=-40, arm_ry=20, arm_spread=62, leg_spread=3, head=22, waist=14)),           # DECOLA agachado
    (0.425, pose(arms=-20, arm_ry=10, arm_spread=45, leg_spread=2, head=22, waist=8)),            # os braços caem
    (0.470, pose(arms=-8, arm_spread=18, leg_spread=2, head=20, waist=3)),                         # rentes ao corpo
    (SKY_LAPIS, pose(arms=-8, arm_spread=16, leg_spread=2, head=16, waist=3)),                     # sobe "lápis"
    (SKY_ABRE_V, _sky_zumbi(arms=-112, ry=20, waist=4, head=0, perna=-30, perna_l=2)),            # abre o V no topo
    (SKY_CAI, _sky_zumbi(perna=SKY_PERNA, perna_l=4, waist=6, head=0)),                             # caindo
]
_t, _k = SKY_CAI + SKY_CICLO / 4, 0
while _t < SKY_FIM - 1e-6:   # a cabeça balança de leve pros lados até o fim
    _SKY.append((round(_t, 3), _sky_zumbi(perna=SKY_PERNA, perna_l=4, waist=6, head=0,
                                          head_z=SKY_BALANCO if _k % 2 == 0 else -SKY_BALANCO)))
    _t += SKY_CICLO / 2
    _k += 1
_SKY.append((SKY_FIM, _sky_zumbi(perna=SKY_PERNA, perna_l=4, waist=6, head=0)))
ANIMS["sky_drop"] = animation(SKY_FIM, _SKY, "hold_on_last_frame")

# A raiva 2 (v0.7.47, vídeos do LM 23/11 14:33, "rage 2"; entity.FroggydudeEntity RAGE2): extremamente louco, ele TROCA
# DE POSE a cada quadro, sem transição nenhuma (33 trocas em ~1,8 s no vídeo 9ed81736, 5,1-6,9 s; o ccc41279 começa mais
# devagar), e para na pose final da raiva, o "()" (rage_crouch), parado 25 s. As poses são as do vídeo, quadro a quadro
# (o número é o quadro único da folha de análise), de frente pra quem olha.
_R2 = {
    "normal": pose(arm_spread=6, leg_spread=2),                                                           # 2
    "T": pose(arm_spread=80, leg_spread=3),                                                               # 4
    "curva_lado": pose(waist=85, waist_z=25, head=10, arms=-20, arm_spread=10, root_y=-4, legs=-40, knee=60,
                       leg_spread=8),                                                                     # 5
    "Y": pose(arms=-170, arm_spread=50, leg_spread=4),                                                    # 6, 18, 25
    "tomba": pose(waist_z=-35, head_z=-20, arms=-10, arm_spread=15, leg_spread=4, leg_spread_l=40),         # 7, 19, 27
    "torce_braco": pose(waist=50, waist_z=-30, head=20, head_z=-25, arms=-30, arm_l=-90, spread_l=70, arm_spread=10,
                        leg_spread=6),                                                                    # 8
    "T_agacha": pose(arm_spread=75, root_y=-3, legs=-35, knee=50, leg_l=0, leg_spread=4),                 # 9
    "vira": pose(waist_y=25, waist_z=-15, head_z=-20, arms=-20, arm_spread=8, root_y=-2, legs=-25, knee=40,
                 leg_spread=6),                                                                           # 11
    "de_ponta_cabeca": pose(root_x=180, root_y=30, arm_spread=10, leg_spread=4),                          # 12
    "cocoras": pose(root_y=-6, legs=-80, knee=150, waist=10, head=-5, arms=-10, arm_spread=12, leg_spread=10),  # 13
    "reverencia": pose(waist=80, head=15, arms=-80, arm_spread=8, leg_spread=3),                          # 14
    "bracos_tortos": pose(arms=-120, arm_spread=60, arm_l=-60, spread_l=70, waist_z=-8, leg_spread=2),    # 15
    "chute": pose(waist_z=-10, arms=-5, arm_spread=8, leg_spread=2, leg_spread_l=45),                     # 16
    "curva_funda": pose(waist=95, head=20, root_y=-5, legs=-40, knee=70, arms=-90, arm_spread=10, leg_spread=8),  # 17, 20
    "agacha_bracos": pose(waist=20, head=10, root_y=-3, legs=-35, knee=60, arms=-15, arm_spread=22, leg_spread=8),  # 21, 29
    "no_ar": pose(root_y=14, arms=-180, arm_spread=4, leg_spread=2),                                      # 22
    "frente_lado": pose(waist=70, waist_z=35, head=10, root_y=-3, legs=-30, knee=50, arms=-60, arm_spread=12,
                        leg_spread=8),                                                                    # 23, 32
    "curva_torta": pose(waist=95, waist_z=-25, head=20, root_y=-5, legs=-40, knee=70, arms=-90, arm_spread=10,
                        leg_spread=8),                                                                    # 24
    "meia_torcida": pose(waist=40, waist_y=-20, head=15, arms=-35, arm_spread=12, root_y=-2, legs=-20, knee=35,
                         leg_spread=6),                                                                   # 28, 33
    "T_um_pe": pose(arm_spread=80, leg_l=-90, knee_l=110, knee=0, leg_spread=3),                          # 30
    "em_pe_torto": pose(waist=12, head=12, waist_y=12, arms=-8, arm_spread=16, leg_spread=5),             # 31
    "dobra_lado": pose(waist_z=-40, waist=20, head_z=-30, arms=-150, arm_spread=20, arm_l=-10, spread_l=15,
                       leg_spread=6),                                                                     # 34
}
# a ordem do vídeo (quadros 2-34; o 3 repete o 2)
_R2_ORDEM = ["normal", "T", "curva_lado", "Y", "tomba", "torce_braco", "T_agacha", "Y", "vira", "de_ponta_cabeca",
             "cocoras", "reverencia", "bracos_tortos", "chute", "curva_funda", "Y", "tomba", "curva_funda",
             "agacha_bracos", "no_ar", "frente_lado", "curva_torta", "Y", "Y", "tomba", "meia_torcida",
             "agacha_bracos", "T_um_pe", "em_pe_torto", "frente_lado", "meia_torcida", "dobra_lado"]
RAGE2_GLITCH = 1.6     # FroggydudeEntity.RAGE2_GLITCH (32 ticks) = a duração do som (LM 23/11: "cerca de 1,7s";
                       # "veja se suas animações batem com a mesma duração do áudio")

# (v0.7.48) A pose em que ele trava (LM 23/11: "ele para nessa mesma pose que temos no artefato"): a contort_nova da
# Bancada de Animações aos 2,65 s (tick 53), copiada osso por osso do json da bancada (ela não existe no mod: era a
# contorção nova só pra comparar). Cabeça caída pro lado, ombro direito deslocado pra cima, pernas tortas.
RAGE2_FINAL = {
    "root": {"position": [0.5, -0.24, 0], "rotation": [8.96, 0, 0]},
    "waist": {"rotation": [-7.47, -21.06, 0]},
    "head": {"rotation": [-81.78, 17.78, 58.87], "position": [0.81, -1.44, -1.24]},
    "right_arm": {"rotation": [22.66, 39.5, 22.75], "position": [0, 4.5, 0]},
    "left_arm": {"rotation": [13.34, 0, 1.47], "position": [0, -5.73, 0]},
    "right_leg": {"rotation": [24.33, 0, 11.93]},
    "left_leg": {"rotation": [-40.3, 0, -12.75]},
}


# (v0.7.49, LM 23/11: "essa parte precisa ser extremamente detalhada, porque ele troca muito rápido mesmo") as poses
# agora são MEDIDAS quadro a quadro no vídeo 9ed81736 (5,697-6,892 s, os 30 quadros da gravação, um por pose): câmera
# calibrada no quadro dele parado, cada pose ajustada osso por osso até o desenho do modelo cobrir o quadro (pele verde,
# terno/sangue e coroa separados por cor), partindo das poses de cima. Os números ficam em rage2_poses.json (só os
# ângulos; o vídeo e os quadros ficam fora do repo). As trocas duram o som dele se contorcendo (ModSounds RAGE2, 1,6 s).
_R2_MEDIDAS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "rage2_poses.json")


def _rage2_keys():
    """Uma pose medida por quadro do vídeo, entrando de uma vez (o mesmo valor até 1 ms antes da troca), espalhadas
    igualmente nos RAGE2_GLITCH s; e trava na RAGE2_FINAL."""
    with open(_R2_MEDIDAS) as fh:
        medidas = json.load(fh)["poses"]
    n = len(medidas)
    dt = RAGE2_GLITCH / n
    keys = []
    for i, m in enumerate(medidas):
        t0, t1 = round(i * dt, 4), round((i + 1) * dt, 4)
        keys.append((t0, copy.deepcopy(m["pose"])))
        keys.append((round(t1 - 0.001, 4), copy.deepcopy(m["pose"])))
    keys.append((RAGE2_GLITCH, copy.deepcopy(RAGE2_FINAL)))   # e trava nela
    return keys


ANIMS["rage2"] = animation(RAGE2_GLITCH, _rage2_keys(), "hold_on_last_frame")

# A entrada (v0.7.44/45, vídeo do LM 23/11; entity.FroggydudeEntity INTRO e client.cutscene.IntroCamera): ele surge
# parado na pose de antes de pular (LM: "Tem no nosso mod essa mesma animação de começar a pular, mas não pula, ele
# uiva em seguida") - é a agachada do pulo do céu aos 0,336 s (sky_drop: braço direito aberto pra frente e pro lado, o
# esquerdo mais baixo, as pernas "||" encolhidas), com a cabeça um pouco torta como no quadro do vídeo; respira de leve
# até o corte (2,5 s = INTRO_HOWL) e uiva pro céu: fica de pé, o corpo pra trás, a cabeça bem pra cima tremendo.
INTRO_HOWL_T = 2.5     # FroggydudeEntity.INTRO_HOWL (50 ticks)
INTRO_END_T = 4.2      # FroggydudeEntity.INTRO_END (84 ticks)


def _intro_pose(k=0.0):
    """A pose de antes de pular do vídeo; k de 0 a 1 = a respiração (inclina um tico mais)."""
    # (LM 23/11: "as pernas encostam na barriga ... em posição reta '||' para fora, os braços em '/ \\' ... abertos + para
    # trás, cabeça olhando levemente para o chão, o ombro dele aparece") medida com o rigfit (skill video-motion-analysis)
    # no quadro do vídeo a 1,4 s, partindo da profundidade descrita pelo LM: só o que se vê de frente foi ajustado
    # (resíduo máximo 0,9°). A agachada "||" do pulo do céu (2,5 px), o corpo 40° pra frente (a cabeça cobre o peito,
    # aparece o topo dela e o ombro), o braço direito 35° PRA TRÁS e aberto 25° (LM: "esse braço precisa arrumar", depois "É para trás man, não para frente" - a 37° caído ele passava do quadril; no vídeo a mão termina na altura do quadril com a ponta à mostra; rigfit refeito com ele 35° pra trás, resíduo 0,16°), o esquerdo bem pra trás e aberto 18° (o rigfit deu 8°, mas aí ele sumia atrás do corpo; no vídeo ele
    # aparece com 63% do comprimento do direito), corpo e cabeça um pouco tortos
    # (LM: "as pernas ... realmente reto, como se tivesse 'deslocado' para frente, perto da barriga, em posição igual a
    # '||'"; escolheu a de 6 px e pediu "BEM leve mexida para trás") as pernas andam 5 px pra frente e 3 px pra dentro:
    # saem retas de baixo da barriga, não do quadril lá atrás
    # (LM: "ficou levemente torto ... tem como deixar ele mais centralizado?") sem o corpo torto pro lado e as pernas
    # abertas iguais (o rigfit tinha copiado 5° de corpo e pernas 2,5/5,5 do vídeo); só a cabeça um pouco torta
    return _sky_agacha(5.0, 3.0 + 0.4 * k, waist=40 + 2 * k, head=-12 - k, head_z=4,
                       arms=-5 - k, arm_spread=25, arm_l=10 - k, spread_l=18, leg_spread=4)


def _intro_howl(head=-62.0, head_z=0.0):
    return pose(waist=-10, head=head, head_z=head_z, arms=10, arm_spread=12, leg_spread=3)


ANIMS["intro"] = animation(INTRO_END_T, [
    (0.0, _intro_pose()),
    (1.25, _intro_pose(1.0)),
    (INTRO_HOWL_T, _intro_pose()),
    (INTRO_HOWL_T + 0.25, _intro_howl()),
    (3.0, _intro_howl(-58, 4)),
    (3.25, _intro_howl(-64, -4)),
    (3.5, _intro_howl(-60, 4)),
    (3.75, _intro_howl(-63, -3)),
    (3.9, _intro_howl()),
    (INTRO_END_T, pose()),
], "hold_on_last_frame")

# Renascer com a língua (v0.7.35; réplica v3 aprovada pelo LM em 16/11; entity.Revive e client.pieces.ReviveScene):
#   revive_lie: deitado de bruços - a raiz tomba 90° pra frente e sobe 2 px (o peito encosta no chão, o rosto fica 2 px
#     enterrado). É a mesma pose das juntas dos pedaços: quando o último encaixa, o modelo inteiro assume sem pulo.
#   revive_flip: a flexão (os braços vão pra baixo dos ombros, o corpo gira 24° na ponta do sapato, a cabeça olha pra
#     frente), o MORTAL pra trás (450° = 1 volta + ficar em pé; mais rápido no meio; pernas encolhidas, braços sobem e
#     abraçam) e cai EM PÉ no mesmo lugar dos pés, dobrando os joelhos; depois o estalo do pescoço.
#   revive_shake (LM 16/11, sem espaço em cima: "Ele só levanta com a flexão, sabe? Sem mortal. Porém, ele sacode a
#     cabeça várias vezes de raiva (como no vídeo dele comendo a zebra)"): a flexão, levanta e sacode; depois o estalo.
REV_T = 1 / 20
REV_FLIP = 35 * REV_T          # Revive.FLIP
REV_SHAKE = 62 * REV_T         # Revive.SHAKE
REV_CRACK = 18 * REV_T         # Revive.CRACK_AFTER
REV_END = 34 * REV_T           # Revive.END_AFTER
REV_PUSH, REV_AIR, REV_LAND = 0.5, 0.8, 0.45
REV_G = 20.0 * 16              # px/s²
REV_COM = (0.0, 14.0, 0.0)     # o meio do corpo (px)
REV_TOE = (0.0, 0.0, -2.0)     # a ponta do sapato: ele gira aí na flexão


def _sm(k):
    k = max(0.0, min(1.0, k))
    return k * k * (3 - 2 * k)


def _rf(a, p):
    """Tomba a graus pra frente em volta do x (o "cima" vai pra frente, que é -z no modelo)."""
    r = math.radians(a)
    x, y, z = p
    return (x, y * math.cos(r) + z * math.sin(r), -y * math.sin(r) + z * math.cos(r))


def _toe(a):
    """A raiz pra ponta do sapato ficar parada no chão (na origem) com o corpo tombado a."""
    t = _rf(a, REV_TOE)
    return (0.0, -t[1], -t[2])


def _rev(a, pos, **kw):
    p = pose(**kw)
    p["root"]["rotation"] = [round(a, 3), 0, 0]
    p["root"]["position"] = [0, round(pos[1], 4), round(pos[2], 4)]
    return p


def _push(t):
    a_in = _sm(t / 0.22)
    b = max(0.0, min(1.0, (t - 0.18) / (REV_PUSH - 0.18)))
    beta = 24.0 * b * b
    a = 90.0 - beta
    return _rev(a, _toe(a), arms=-(85.0 * a_in - beta), head=-25.0 * _sm(b))


def _crack(t0, base):
    """O estalo do pescoço: a cabeça tomba de lado e volta (0,5 s)."""
    out = []
    for j in (0.0, 0.2, 0.5, 0.8, 1.0):
        p = copy.deepcopy(base)
        p["head"]["rotation"][2] = round(32.0 * math.sin(math.pi * j), 3)
        out.append((round(t0 + 0.5 * j, 4), p))
    return out


ANIMS["revive_lie"] = animation(1.0, [(0.0, _rev(90.0, (0, 2.0, 0))), (1.0, _rev(90.0, (0, 2.0, 0)))], True,
                                ground=False)

_RF = [(round(t, 4), _push(t)) for t in np.arange(0.0, REV_PUSH + 1e-6, 0.05)]
_aL = 90.0 - 24.0
_pL = _toe(_aL)
_cL = tuple(_pL[i] + _rf(_aL, REV_COM)[i] for i in range(3))
_cE = (0.0, REV_COM[1], 0.0)                               # cai com o meio do corpo em cima dos pés
_vy = (_cE[1] - _cL[1] + REV_G * REV_AIR ** 2 / 2) / REV_AIR
_ARMK = [(0.0, -(85.0 - 24.0)), (0.15, -170.0), (0.35, -78.0), (0.7, -78.0), (0.9, -20.0), (1.0, -8.0)]
for _i in range(1, 17):
    _tau = REV_AIR * _i / 16
    _k = _tau / REV_AIR
    _a = 90.0 - (24.0 + 426.0 * (_k - 0.55 / (2 * math.pi) * math.sin(2 * math.pi * _k)))
    _c = (0.0, _cL[1] + _vy * _tau - REV_G * _tau ** 2 / 2, _cL[2] + (_cE[2] - _cL[2]) * _k)
    _r = _rf(_a, REV_COM)
    _pos = (0.0, _c[1] - _r[1], _c[2] - _r[2])
    _kt = math.sin(math.pi * max(0.0, min(1.0, (_k - 0.06) / 0.8))) ** 0.7
    _arm = _ARMK[-1][1]
    for (_k0, _a0), (_k1, _a1) in zip(_ARMK, _ARMK[1:]):
        if _k0 <= _k <= _k1:
            _arm = _a0 + (_a1 - _a0) * _sm((_k - _k0) / (_k1 - _k0))
            break
    _RF.append((round(REV_PUSH + _tau, 4), _rev(_a, _pos, arms=_arm, waist=22.0 * _kt, legs=-115.0 * _kt,
                                                 knee=125.0 * _kt, head=-25.0 * (1 - _sm(_k / 0.3)) + 15.0 * _kt)))


def _land(ks):
    p = pose(head=-10.0 * ks, waist=25.0 * ks, arms=-35.0 * ks, legs=-45.0 * ks, knee=85.0 * ks)
    low = rig.lowest(rig.frames(p))
    feet = min(low["right_leg"], low["left_leg"])
    p["root"]["rotation"] = [-360.0, 0, 0]
    p["root"]["position"] = [0, round(-feet, 4), 0]
    return p


for _i in range(1, 10):
    _tau = REV_LAND * _i / 9
    _ks = _sm(_tau / 0.09) * (1 - _sm((_tau - 0.12) / (REV_LAND - 0.12)))
    _RF.append((round(REV_PUSH + REV_AIR + _tau, 4), _land(_ks)))
_stand = _land(0.0)
_RF.append((round(REV_FLIP + REV_CRACK, 4), copy.deepcopy(_stand)))
_RF += _crack(REV_FLIP + REV_CRACK, _stand)[1:]
_RF.append((round(REV_FLIP + REV_END, 4), copy.deepcopy(_stand)))
ANIMS["revive_flip"] = animation(round(REV_FLIP + REV_END, 4), _RF, "hold_on_last_frame", ground=False)

# sem mortal: flexão, levanta girando na ponta do sapato (os joelhos dobram um tico no meio), sacode a cabeça de raiva
_RS = [(round(t, 4), _push(t)) for t in np.arange(0.0, REV_PUSH + 1e-6, 0.05)]
for _i in range(1, 10):
    _u = _i / 9
    _a = _aL * (1 - _sm(_u))
    _p = _rev(_a, _toe(_a), arms=-(85.0 - 24.0) * (1 - _sm(_u)), head=-25.0 * (1 - _sm(_u)),
              legs=-12.0 * math.sin(math.pi * _u), knee=24.0 * math.sin(math.pi * _u))
    _RS.append((round(REV_PUSH + 0.9 * _u, 4), _p))
_t = REV_PUSH + 0.9
_sh_end = REV_SHAKE - 0.2
_n = 0
while _t < _sh_end - 1e-6:
    _amp = 35.0 - 20.0 * (_t - (REV_PUSH + 0.9)) / (_sh_end - (REV_PUSH + 0.9))
    _p = pose(head=12.0, waist=12.0, arms=-10.0, arm_spread=12.0, head_y=_amp if _n % 2 == 0 else -_amp)
    _p["root"]["rotation"] = [-0.0, 0, 0]
    _RS.append((round(_t + 0.045, 4), _p))
    _t += 0.09
    _n += 1
_stand2 = _rev(0.0, (0, 0, 0))
_RS.append((round(REV_SHAKE, 4), copy.deepcopy(_stand2)))
_RS.append((round(REV_SHAKE + REV_CRACK, 4), copy.deepcopy(_stand2)))
_RS += _crack(REV_SHAKE + REV_CRACK, _stand2)[1:]
_RS.append((round(REV_SHAKE + REV_END, 4), copy.deepcopy(_stand2)))
ANIMS["revive_shake"] = animation(round(REV_SHAKE + REV_END, 4), _RS, "hold_on_last_frame", ground=False)

# (v0.7.40) O levantar do ragdoll do tiro (entity.Ragdoll, client.pieces.RagdollScene): o corpo mole vai pra pose de
# bruços (a mesma do revive_lie) e daí a flexão e o levantar do revive_shake, sem o sacudir (a raiva vem depois); no fim
# a raiz volta pro lugar dos pés (o levantar termina com ela 2 px pra trás, na ponta do sapato). 1,55 s = Ragdoll.GETUP.
RAG_UP = REV_PUSH + 0.9
_RG = [(t, copy.deepcopy(p)) for (t, p) in _RS if t <= RAG_UP + 1e-6]
_RG.append((round(RAG_UP + 0.15, 4), _rev(0.0, (0, 0, 0))))
ANIMS["ragdoll_getup"] = animation(round(RAG_UP + 0.15, 4), _RG, "hold_on_last_frame", ground=False)

# Arrancar o braço (vs AJ, 2:21, e o jeito de comer da "Eating a Zebra"):
# agachado por cima, agarra o ombro esquerdo da vítima com as duas mãos, CRAVA
# os dentes no ombro e sacode a cabeça como cachorro rasgando (0,45-0,95 s),
# puxa com os dentes e as mãos e ARRANCA num tranco (1,1 s = tick 22 do
# servidor). Sai com o braço atravessado na boca, sacudindo, sangue voando.
# (v0.3.4) mesma base do montado (pés no chão, vítima a 1,5 bloco)
RIP_BASE = dict(PIN_POSE)


def rip_p(**over):
    p = dict(RIP_BASE)
    p.update(over)
    return pose(**p)


def shake_p(side, **over):
    p = {"waist": 77, "head": -24, "head_y": 38 * side, "head_z": 14 * side, "waist_z": 5 * side,
         "arms": -126, "arm_spread": 2}
    p.update(over)
    return rip_p(**p)


def mouth_shake(side, amount=50):
    # em pé, o braço atravessado na boca: SACODE a cabeça pra rasgar ("Eating a Zebra",
    # 1,9-3,1 s: ~2,5 sacudidas por segundo, 45-60° pra cada lado, o tronco torcendo
    # junto, o queixo um pouco pra cima, os braços soltos)
    return pose(root_y=0, waist=4, waist_y=14 * side, head=-12, head_y=amount * side, head_z=16 * side,
                arms=-28, arm_l=-18, arm_spread=12, legs=4, leg_spread=8)


# comendo: em pé, o braço arrancado atravessado na boca (o renderer desenha ele preso
# na cabeça), as mãos soltas - igual à zebra, ele não segura com as mãos
EAT_HOLD = dict(root_y=0, waist=8, head=-6, arms=-24, arm_l=-14, arm_spread=10, legs=2, leg_spread=6)

ANIMS["arm_rip"] = animation(2.0, [
    (0.00, rip_p()),
    (0.20, rip_p(waist=74, head=-22, arms=-120, arm_spread=3)),                             # agarra o ombro
    (0.32, rip_p(waist=70, head=-36, arms=-114, arm_spread=2)),                             # abre a boca
    (0.42, rip_p(waist=80, head=-22, arms=-132, arm_spread=2)),                             # CRAVA os dentes
    (0.52, shake_p(1)),
    (0.62, shake_p(-1)),
    (0.72, shake_p(1)),
    (0.82, shake_p(-1)),
    (0.92, shake_p(1, waist=76)),
    (1.02, rip_p(root_y=-5, waist=56, head=-44, arms=-112, arm_spread=1, waist_z=-6)),      # puxa com tudo
    (1.10, pose(root_y=-0.5, waist=-14, head=-36, arms=-150, arm_l=-60, arm_spread=8, legs=20, leg_spread=12)),  # TRANCO
    (1.20, mouth_shake(1)),                                                                 # sacode (2,5 por s)
    (1.40, mouth_shake(-1)),
    (1.60, mouth_shake(1)),
    (1.80, mouth_shake(-1, 40)),
    (2.00, pose(**EAT_HOLD)),                                                               # segura na boca pra comer
], "hold_on_last_frame")


# Comer o braço ("Eating a Zebra"): 3 mordidas - abaixa a cabeça e crava, dá um tranco
# pra trás arrancando o pedaço e SACODE com ele na boca (4 sacudidas, ~2,5 por segundo)
# enquanto o sangue jorra da boca; descansa um instante e repete. Mordidas aos 0,30 s,
# 1,45 s e 2,60 s (= ticks 6, 29 e 52 do servidor, ver FroggyCombatGoal.EAT_BITES).
# Engole aos 4 s, olhando pra cima.
def eat_yank(side):
    return pose(**{**EAT_HOLD, "waist": -6, "head": -28, "head_y": 20 * side, "head_z": 10 * side})


eat_keys = [(0.0, pose(**EAT_HOLD))]
for k in range(3):
    t0 = 0.30 + k * 1.15
    side = 1 if k % 2 == 0 else -1
    eat_keys += [
        (round(t0, 3), pose(**{**EAT_HOLD, "waist": 22, "head": 22})),        # abaixa e crava
        (round(t0 + 0.12, 3), eat_yank(side)),                                # tranco pra trás
        (round(t0 + 0.30, 3), mouth_shake(-side)),
        (round(t0 + 0.50, 3), mouth_shake(side)),
        (round(t0 + 0.70, 3), mouth_shake(-side)),
        (round(t0 + 0.90, 3), mouth_shake(side, 40)),
        (round(t0 + 1.05, 3), pose(**EAT_HOLD)),
    ]
eat_keys += [
    (4.00, pose(root_y=0, waist=-8, head=-28, arms=-30, arm_l=-20, arm_spread=2, leg_spread=4)),     # engole
    (4.25, pose(root_y=0, waist=4, head=10, arms=-38, arm_l=-8, arm_spread=-16, leg_spread=4)),      # mão na barriga
    (4.50, pose(root_y=0, waist=4, head=12, arms=-30, arm_l=-6, arm_spread=-18, leg_spread=4)),
]
ANIMS["arm_eat"] = animation(4.5, eat_keys, "hold_on_last_frame")

# Contorção da fase 2 (v0.4.2) - ROTOSCOPIA do vídeo do LM (real60, 89,28-91,75 s, 60 fps).
# Cada pose de contort_fit.json foi ajustada contra o quadro do vídeo comparando a COR de
# cada pixel (cara, coroa, lágrima, mãos pesam 4x o terno), com o esqueleto (rig.py)
# conferido contra prints do jogo de verdade tirados com a mesma câmera. Uma pose a cada
# 3 quadros do vídeo (20 por segundo, uma por tick; o jogo interpola entre elas).
# Antes (v0.4.1) o ajuste era por "classe de cor", e pra ele a cara e o topo da cabeça
# eram o mesmo verde: a cabeça saía virada pra trás, mostrando o cocuruto, quando no vídeo
# ela afunda nos ombros e tomba de lado com a cara aparecendo.
# Tempo da animação = tempo do vídeo - 88,82 s. De 0 a 0,46 s o vídeo corta pra outra cena:
# aí ele só sai da pose em pé até a primeira pose ajustada. 2,95 s (59 ticks); depois
# "contort_hold" (a última pose, travado torto, em loop) e "roar" (o grito).
_FIT = json.load(open(os.path.join(HERE, "contort_fit.json"), encoding="utf-8"))
CROOK = dict(_FIT["frames"][-1]["pose"])


def crook(**over):
    p = dict(CROOK)
    p.update(over)
    return planted(pose(**p))


def planted(p):
    """Perna aberta encurta: baixa o corpo até o pé mais baixo encostar no chão (sem
    isso ele flutua 1-2 px com as pernas abertas)."""
    low = rig.lowest(rig.frames(p))
    m = min(low["right_leg"], low["left_leg"])
    if m <= 0.05:
        return p
    p = copy.deepcopy(p)
    p["root"]["position"][1] = round(p["root"]["position"][1] - m, 2)
    return p


def contort_p(**kw):
    return planted(pose(**kw))


ANIMS["contort"] = animation(_FIT["length"], [(0.00, pose())] + [
    (f["t"], contort_p(**f["pose"])) for f in _FIT["frames"]
], "hold_on_last_frame")

# Pose torta (short 6,27-7,2 s; horror mod 1,71-2,64 s): quase parado - só uns
# trancos da cabeça, o ombro e a mão tremendo. Os ossos continuam estalando (servidor).
ANIMS["contort_hold"] = animation(2.0, [
    (0.00, crook()),
    (0.45, crook(head=CROOK["head"] + 3, head_z=CROOK["head_z"] + 3, arm_spread=CROOK["arm_spread"] - 2)),
    (0.70, crook(head=CROOK["head"] - 4, head_z=CROOK["head_z"] - 5, waist_z=CROOK["waist_z"] + 6,
                 arm_py=CROOK.get("arm_py", 0) + 0.5)),
    (0.76, crook(head=CROOK["head"] + 9, head_z=CROOK["head_z"] + 8, head_y=CROOK["head_y"] + 10,
                 arm_spread=CROOK["arm_spread"] + 6, arms=CROOK["arms"] - 6)),                    # tranco
    (0.90, crook(head=CROOK["head"] - 2, head_z=CROOK["head_z"])),
    (1.35, crook(head=CROOK["head"] + 1, head_z=CROOK["head_z"] - 3, waist_z=CROOK["waist_z"] + 3,
                 arm_spread=CROOK["arm_spread"] + 1, arm_py=CROOK.get("arm_py", 0) - 0.5,
                 root_px=CROOK.get("root_px", 0) + 0.2)),
    (1.62, crook(head=CROOK["head"] - 3, head_z=CROOK["head_z"] + 2, head_y=CROOK["head_y"] + 4)),
    (1.68, crook(head=CROOK["head"] - 9, head_z=CROOK["head_z"] - 9, head_y=CROOK["head_y"] - 8,
                 arm_spread=CROOK["arm_spread"] + 8, arms=CROOK["arms"] - 8,
                 arm_py=CROOK.get("arm_py", 0) + 1)),                                              # tranco
    (1.82, crook(head=CROOK["head"] + 1, head_z=CROOK["head_z"])),
    (2.00, crook()),
], True)

# O GRITO: a cabeça joga pra trás num estalo, a boca escancara, os braços abrem
# e ele já se inclina pra frente disparando na corrida (0,5 s; grito no tick 4).
ANIMS["roar"] = animation(0.5, [
    (0.00, crook()),
    (0.10, pose(root_y=0, waist=-14, head=-40, arms=-50, arm_spread=60, legs=-4, leg_spread=10)),       # GRITO
    (0.25, pose(root_y=0, waist=6, head=-34, head_z=10, arms=-70, arm_spread=54, legs=-10, leg_l=8, leg_spread=8)),
    (0.38, pose(root_y=-1, waist=18, head=-18, head_z=16, arms=-10, arm_spread=50, arm_l=-30, legs=-30, leg_l=24,
                leg_spread=6)),                                                                          # inclina e arranca
    (0.50, sprint_pose(*SPRINT[0][1:])),
], "hold_on_last_frame")


# Vitória-régia (fim do vídeo do LM, 95,6-98,9 s): de folha em folha num salto de
# sapo rasante, um a cada 0,3 s (FroggyPadHopGoal: 5 ticks no ar + 1 em pé). O
# corpo inteiro deita no ar (pivô nos pés: root), braços esticados pra frente e
# pernas pra trás, como um mergulho raspando a água; as pernas descem pra pousar,
# ele bate na folha agachado, fica em pé um instante e já se joga de novo.
# t = 0 é o 1º tick no ar (o salto sai no fim do tick em pé, 0,25).
ANIMS["pad_hop"] = animation(0.3, [
    (0.00, pose(root_x=50, waist=12, head=-45, arms=-150, arm_spread=14, legs=24, leg_l=18, leg_spread=4)),   # saindo
    (0.05, pose(root_x=76, waist=6, head=-62, arms=-168, arm_spread=12, legs=8, leg_l=4, leg_spread=6)),       # deitado no ar
    (0.10, pose(root_x=78, waist=4, head=-64, arms=-164, arm_spread=16, legs=6, leg_l=10, leg_spread=6)),
    (0.15, pose(root_x=40, waist=8, head=-34, arms=-110, arm_spread=20, legs=-34, leg_l=-28, leg_spread=8)),   # pernas descendo
    (0.20, pose(root_y=-1.5, root_x=10, waist=30, head=-10, arms=-40, arm_spread=16, legs=-22, leg_l=20,
                leg_spread=6)),                                                                                # bate na folha agachado
    (0.25, pose(root_x=18, waist=8, head=-14, arms=-30, arm_spread=10, legs=26, leg_l=20, leg_spread=4)),      # em pé, já empurrando
    (0.30, pose(root_x=50, waist=12, head=-45, arms=-150, arm_spread=14, legs=24, leg_l=18, leg_spread=4)),
], True, ground=False)


# Língua: ele ergue os dois braços (garras pro alto), inclina o tronco pra
# frente e cospe a língua. Os tempos batem com tongue_*_ext (a língua sai em
# 0,25-0,4 s no chicote, 0,3-0,45 s na agarrada e 0,4-0,6 s na captura).
def tongue_p(waist, arms, spread, root_y=0.0, legs=0, leg_l=None):
    return pose(root_y=root_y, waist=waist, head=-waist * 0.5, arms=arms, arm_spread=spread,
                legs=legs, leg_l=leg_l, leg_spread=5)


# Língua (vídeo do LM, raposa 68,5-69,7 s e a câmera 54,3-54,9 s): já de BOCA ABERTA
# (FroggyCombatGoal abre no começo do ataque), ergue os dois braços em V em ~0,27 s,
# e só então a língua sai - num estalo (alcança em ~0,07 s), fica esticada e volta.
# A língua é uma fita chata (o renderer desenha); o osso "tongue" estica no eixo Z
# pelas animações *_ext abaixo (0 = recolhida, 100 = até o alvo).
ANIMS["tongue_whip"] = animation(0.7, [
    (0.00, pose()),
    (0.14, tongue_p(-4, -120, 18)),                                 # braços subindo
    (0.27, tongue_p(-6, -158, 28)),                                 # braços em V
    (0.36, tongue_p(20, -168, 32, root_y=-1)),                      # LÍNGUA (estalo)
    (0.50, tongue_p(22, -166, 32, root_y=-1)),
    (0.70, tongue_p(6, -60, 12)),
], "hold_on_last_frame")
ANIMS["tongue_grab"] = animation(0.8, [
    (0.00, pose()),
    (0.15, tongue_p(-4, -122, 18)),
    (0.30, tongue_p(-6, -160, 28)),                                 # braços em V
    (0.44, tongue_p(22, -170, 34, root_y=-1.5)),                    # LÍNGUA
    (0.65, tongue_p(14, -96, 14, root_y=-1.5, legs=-14, leg_l=14)),  # puxa
    (0.80, tongue_p(8, -70, 8)),
], "hold_on_last_frame")
# (v0.7.33) A CAPTURA (réplica v8 que o LM aprovou em 09/11; viking 11-lingua-captura.md): EM PÉ E RETO, pernas juntas,
# braços pendurados quase colados (Grox 12:55: não ergue braço, não inclina, não abre as pernas). Mira 0-0,2 s com a
# boca abrindo; o estalo 0,2-0,3 (um tranquinho da cabeça pra frente); a língua ERGUE a vítima 4 blocos (0,3-1,0) e
# ele segura lá em cima balançando de leve (1,0-2,9); puxa pra boca (2,9-3,45) e segue pra mordida/braço/derrubada.
# A cabeça OLHANDO pra cima (até -50°) vem do olhar do jogo (FroggydudeModel); aqui só o estalo, o balanço e o puxão.
CAP_STAND = dict(arms=0, arm_spread=5, legs=0, leg_spread=2)


def cap_p(head=0.0, waist=0.0, head_z=0.0, **over):
    return pose(head=head, waist=waist, head_z=head_z, **{**CAP_STAND, **over})


def cap_sway(t0, t1, waist=-3.0):
    """O balanço segurando lá em cima: 1,3 s por volta, cabeça ±2° pra frente e de lado (réplica)."""
    keys = []
    t = t0
    while t <= t1 + 1e-6:
        s = math.sin((t - t0) * 2 * math.pi / 1.3)
        keys.append((round(t, 3), cap_p(head=2 * s, head_z=2 * s, waist=waist)))
        t += 0.1
    return keys


ANIMS["tongue_capture"] = animation(3.5, [
    (0.00, cap_p()),
    (0.20, cap_p(head=-6)),                       # boca abrindo, mirando
    (0.25, cap_p(head=0, waist=2)),               # o ESTALO
    (0.30, cap_p(head=-6)),
    (0.65, cap_p(head=-2, waist=-2)),             # erguendo: o tronco vai um tico pra trás
    (1.00, cap_p(waist=-3)),
] + cap_sway(1.0, 2.9) + [
    (3.00, cap_p(waist=-3)),
    (3.15, cap_p(waist=-1.6)),                    # puxa pra boca (acelerando)
    (3.30, cap_p(waist=2.8)),
    (3.45, cap_p(waist=10)),
    (3.50, cap_p(waist=10)),
], "hold_on_last_frame")


# (v0.7.33) O ARREMESSO (réplica v3 aprovada pelo LM em 09/11; bem raro): pega (0,3), DERRUBA com um tranco e arrasta
# (0,3-0,9), ergue (0,9-1,6), segura (1,6-3,6), VIRA O TRONCO segurando (3,6-4,2: os braços abrem e descem um pouco, as
# pernas abrem pra firmar) e solta (4,2); depois volta a ficar de pé (4,2-5,0). O giro do corpo é do servidor e o da
# cintura do FroggydudeModel (o lado depende de pra onde ele joga).
def throw_keys():
    keys = [(0.00, cap_p()), (0.20, cap_p(head=-6)), (0.25, cap_p(head=0, waist=2)), (0.30, cap_p(head=-6))]
    for t in (0.36, 0.42, 0.51, 0.63, 0.75, 0.90):          # o tranco da derrubada: cabeça e tronco pra frente
        k = (t - 0.3) / 0.6
        yank = math.sin(math.pi * min(1.0, k / 0.35))
        keys.append((t, cap_p(head=6 * yank, waist=2 + 8 * yank)))
    keys += [(1.25, cap_p(waist=-1)), (1.60, cap_p(waist=-3))]
    keys += cap_sway(1.6, 3.6)
    for t in (3.75, 3.9, 4.05, 4.2):                         # vira o tronco segurando
        k = (t - 3.6) / 0.6
        keys.append((round(t, 3), cap_p(head=8 * k, waist=-3 - 4 * k, arm_spread=5 + 12 * k * k, arms=-15 * k * k,
                                       leg_spread=2 + 3 * k)))
    for t in (4.4, 4.6, 4.8, 5.0):                           # soltou: volta a ficar de pé
        k = (t - 4.2) / 0.8
        k = k * k * (3 - 2 * k)
        keys.append((round(t, 3), cap_p(head=8 * (1 - k), waist=-7 * (1 - k), arm_spread=17 - 12 * k,
                                       arms=-15 * (1 - k), leg_spread=5 - 3 * k)))
    keys.append((5.4, cap_p()))
    return keys


ANIMS["tongue_throw"] = animation(5.4, throw_keys(), "hold_on_last_frame")


def tongue_ext(length, out, full, hold, back):
    """Só o osso da língua: recolhida até `out`, esticada em `full` (o estalo), segura até
    `hold` e volta até `back`. O impacto do servidor (NOTES.md) cai depois de `full`."""
    z = lambda v: [1, 1, v]
    return {"loop": "hold_on_last_frame", "animation_length": length, "bones": {"tongue": {"scale": {
        "0.0": z(0.001), f"{out:.4g}": z(0.001), f"{full:.4g}": z(100), f"{hold:.4g}": z(100),
        f"{back:.4g}": z(0.001)}}}}


ANIMS["tongue_whip_ext"] = tongue_ext(0.7, 0.28, 0.35, 0.5, 0.68)
ANIMS["tongue_grab_ext"] = tongue_ext(0.8, 0.36, 0.44, 0.6, 0.8)
# (v0.7.33) a reta do osso só aparece no estalo; pegou, a fita da captura (CaptureRender) toma o lugar. Errou, volta.
ANIMS["tongue_capture_ext"] = tongue_ext(3.5, 0.2, 0.3, 0.45, 0.6)
ANIMS["tongue_throw_ext"] = tongue_ext(5.4, 0.2, 0.3, 0.45, 0.6)

# Devorando um mob (ref. "Eating a Zebra"): mergulha de cabeça na carcaça,
# morde, puxa a carne pra cima jogando sangue e sacode a cabeça como cachorro.
FEED_UP = dict(root_y=-2, waist=24, head=-10, arms=-60, arm_spread=10, legs=-10, leg_spread=12)
ANIMS["feed"] = animation(1.0, [
    (0.00, pose(**FEED_UP)),
    (0.22, pose(root_y=-4, waist=96, head=20, arms=-70, arm_spread=14, legs=-16, leg_spread=14)),     # mergulha
    (0.34, pose(root_y=-4.5, waist=100, head=34, arms=-66, arm_spread=14, legs=-16, leg_spread=14)),  # MORDE
    (0.52, pose(root_y=-1, waist=8, head=-34, arms=-50, arm_spread=16, legs=-6, leg_spread=12)),      # arranca pra cima
    (0.64, pose(root_y=-1, waist=12, head=-24, head_y=34, head_z=12, arms=-56, arm_spread=16, legs=-6, leg_spread=12)),
    (0.74, pose(root_y=-1, waist=12, head=-24, head_y=-34, head_z=-12, arms=-56, arm_spread=16, legs=-6, leg_spread=12)),
    (0.84, pose(root_y=-1, waist=14, head=-20, head_y=24, arms=-58, arm_spread=14, legs=-8, leg_spread=12)),
    (1.00, pose(**FEED_UP)),
], True)


# Comendo um mob caído (o "Taste testing": warden, golem, dragão...): a mesma
# flexão de quando come o jogador.
ANIMS["feed_mob"] = animation(PUSHUP_LEN, flexao_loop(), True, ground=False)

def sample(anim, t):
    out = {}
    for bone, chans in anim["bones"].items():
        out[bone] = {}
        for ch, kf in chans.items():
            ts = sorted(kf, key=float)
            tf = [float(x) for x in ts]
            vals = [kf[x] for x in ts]
            if t <= tf[0]:
                v = vals[0]
            elif t >= tf[-1]:
                v = vals[-1]
            else:
                for i in range(len(tf) - 1):
                    if tf[i] <= t <= tf[i + 1]:
                        a = (t - tf[i]) / (tf[i + 1] - tf[i])
                        v = [vals[i][j] + (vals[i + 1][j] - vals[i][j]) * a for j in range(3)]
                        break
            out[bone][ch] = v
    return out


# Golpe final (a cutscene, entity.Finisher): a matança da zebra quadro a quadro
# (vídeo do LM, 77,3-88,8 s). Ele em pé por cima do quadril da vítima deitada de
# costas (pés dos dois lados do corpo), virado pra cabeça dela. Tempos = ticks da
# tabela / 20. As poses de morder foram ajustadas com o esqueleto (rig.py) pra
# boca cair EM CIMA do ombro (0,68 bloco à frente, 0,37 pro lado, 0,27 de altura)
# e do pescoço (0,82 à frente): o braço esquerdo dela fica do lado DIREITO dele.
OVER = dict(root_y=0, waist=18, head=30, arms=-22, arm_l=-18, arm_spread=12, legs=0, leg_spread=16)
FIN_HOLD = dict(root_y=0, waist=8, head=-6, arms=-26, arm_l=-16, arm_spread=12, legs=2, leg_spread=16)


def bend(side, **over):
    # side +1 = ombro esquerdo dela (direita dele), -1 = o direito dela
    p = dict(root_y=-4, waist=100, head=15, waist_y=30 * side, arms=-75, legs=leg_back(-4),
             arm_spread=16, leg_spread=18)
    p.update(over)
    return pose(**p)


def neck_bite(**over):
    p = dict(root_y=-4, waist=105, head=0, arms=-70, legs=leg_back(-4), arm_spread=18, leg_spread=18)
    p.update(over)
    return pose(**p)


def tear(side, k, neck=False):
    # cravado, rasgando: a cabeça sacode pros lados como cachorro (o resto quase parado)
    w = 1 if k % 2 == 0 else -1
    if neck:
        return neck_bite(head=4, head_y=22 * w, head_z=10 * w, waist_z=4 * w)
    return bend(side, waist=102, head=18, head_y=20 * w, head_z=10 * w, waist_z=4 * w)


def yank():
    # o TRANCO: arranca pra cima e pra trás com tudo, o pedaço sai na boca
    return pose(root_y=-0.5, waist=-14, head=-36, arms=-60, arm_l=-42, arm_spread=10, legs=10, leg_spread=16)


def fin_shake(side, amount=50, body=5, lean=0.0):
    # em pé com o pedaço na boca sacudindo: quem sacode é a CABEÇA dele (o pedaço vai
    # junto); o tronco quase não mexe (LM: "é a cabeça que ele sacode, não o corpo")
    return pose(root_y=0, waist=4 - FIN_LEAN_W * lean, waist_y=body * side, head=-12 - FIN_LEAN_H * lean,
                head_y=amount * side, head_z=16 * side, arms=-30 + FIN_LEAN_A * lean, arm_l=-20 + FIN_LEAN_A * lean,
                arm_spread=12 + FIN_LEAN_S * lean, legs=4, leg_spread=16)


def bite_sequence(t_bend, t_bite, t_rip, side, neck=False, start=None):
    # start: a pose de onde ele sai pro bote (sem ela, em pé por cima: OVER/FIN_HOLD)
    keys = [(t_bend, start if start is not None else (pose(**OVER) if not neck else pose(**FIN_HOLD)))]
    target = (neck_bite if neck else (lambda **o: bend(side, **o)))
    keys.append((round(t_bend + (t_bite - t_bend) * 0.6, 3), target(head=-6 if not neck else -14)))  # abre a boca
    keys.append((t_bite, target()))                                                                  # CRAVA
    k = 0
    t = t_bite + 0.1
    while t < t_rip - 0.12:
        keys.append((round(t, 3), tear(side, k, neck)))
        k += 1
        t += 0.1
    keys.append((round(t_rip - 0.08, 3), target(root_y=-6, waist=80, head=-20)))                      # puxa
    keys.append((t_rip, yank()))
    return keys


def shaking(t0, t1, period=0.2, amount=50, body=5, lean=0.0):
    keys = []
    k = 0
    t = t0
    while t < t1 - 0.01:
        keys.append((round(t, 3), fin_shake(1 if k % 2 == 0 else -1, amount, body, lean)))
        k += 1
        t += period
    return keys


# Em pé comendo o pedaço (vídeo da zebra, 2,1-2,9 s e 4,7-5,8 s): ereto, braços
# soltos do lado, o pedaço ATRAVESSADO na boca (cachorro com osso)
EAT = dict(root_y=0, waist=2, head=0, arms=-12, arm_l=-8, arm_spread=10, legs=2, leg_spread=16)
# (v0.7.36, LM 16/11 comparando lado a lado com o "Eating a Zebra": "tronco com a cabeça indo levemente para trás";
# no print dos 6 s: "as costas e braço e cabeça não vão para trás"; e por fim: "depois de ele comer o 2 braço, aí sim
# ele começa a inclinar devagar e dar o bote final na cabeça da velocidade do original") os dois braços ele come em pé,
# como antes; depois que o 2º some (5,8 s do vídeo) ele vai indo pra trás DEVAGAR, cada vez mais, até ~7,7 s, e dali
# sai direto pro bote na cabeça da vítima (~0,15 s, 7,75-7,9 s). Inclinado: as costas ~22° (o tronco leva junto os
# braços e a cabeça), a cabeça mais ~14° com a boca virada pro céu e os braços soltos, caindo pra trás junto com o
# ombro (a mão vai uns 4 px pra trás) e um tico abertos. lean = 0 a 1 (quanto disso), somado ao que a pose já faz;
# head_lean troca a parte da cabeça (nas engolidas a cabeça já vai pro céu: lá só o tronco e os braços inclinariam).
FIN_LEAN_W, FIN_LEAN_H, FIN_LEAN_A, FIN_LEAN_S = 22, 14, 24, 6


def eat_p(lean=0.0, head_lean=None, **over):
    p = {**EAT, **over}
    if lean:
        p["waist"] = p.get("waist", 0) - FIN_LEAN_W * lean
        p["head"] = p.get("head", 0) - FIN_LEAN_H * (lean if head_lean is None else head_lean)
        p["arms"] = p.get("arms", 0) + FIN_LEAN_A * lean
        if p.get("arm_l") is not None:
            p["arm_l"] += FIN_LEAN_A * lean
        p["arm_spread"] = p.get("arm_spread", 0) + FIN_LEAN_S * lean
    return pose(**p)


def gulp(t0, t1, side, lean=0.0, lean_end=None):
    """Uma engolida (v0.4.5, vídeo da zebra quadro a quadro): joga a cabeça pra trás
    com a boca pro céu e virada pra um lado, dá um tranco curto lá em cima (o pedaço
    desce pela goela; Finisher.GULPS_*, o pedaço encolhe no mesmo intervalo) e volta.
    lean_end: a inclinação pra trás vai de lean até lean_end ao longo da engolida."""
    d = t1 - t0
    at = lambda f: round(t0 + d * f, 3)
    le = lambda f: lean + ((lean if lean_end is None else lean_end) - lean) * f
    return [(round(t0, 3), eat_p(le(0), head=8, head_z=4 * side)),
            (at(0.25), eat_p(le(0.25), 0, head=-44, head_y=14 * side, head_z=10 * side, waist=-6)),
            (at(0.5), eat_p(le(0.5), 0, head=-52, head_y=-4 * side, head_z=-6 * side, waist=-8)),
            (at(0.75), eat_p(le(0.75), 0, head=-42, head_y=10 * side, head_z=8 * side, waist=-6)),
            (round(t1, 3), eat_p(le(1), head=-16, waist=-3))]


def forward(side, lean=0.0):
    # entre uma engolida e outra: a cabeça vem pra frente e pra baixo, tombada (2,8 s)
    return eat_p(lean, head=12, head_y=6 * side, head_z=12 * side, waist=4)


# (v0.7.30) Comendo a arma roubada (FroggyDude VS Grox MANHUNT 1:24,0-1:25,1; LM: "ele sacode a cabeça
# rapidamente e vai engolindo a arma"). No vídeo: a arma atravessada na boca, a cabeça vira pra um lado e pro
# outro a cada ~0,1 s (é a CABEÇA que sacode, o corpo quase parado) e a arma vai encurtando até sumir em ~1,1 s;
# depois a boca aberta, vazia. No tempo do vídeo (LM: "igual do vídeo"): a sacudida de 0,15 a 1 s com o renderer
# encolhendo a arma junto, engole aos 1,05 s (tick 21 = FroggyStealGoal.SWALLOW) com a cabeça pra trás, 1,6 s ao todo.
ANIMS["weapon_eat"] = animation(1.6, (
    [(0.00, eat_p()),
     (0.08, eat_p(head=14, waist=6))]                                    # crava os dentes
    + shaking(0.15, 1.0, period=0.1, amount=30, body=4)                  # sacode rápido, ela entrando
    + gulp(1.02, 1.4, 1)                                                 # joga a cabeça pra trás e engole
    + [(1.60, eat_p())]), "hold_on_last_frame")


T = lambda ticks: round(ticks / 20.0, 3)
fin = [(0.00, pose(**OVER)),
       (0.35, pose(**{**OVER, "head": 36, "head_y": 10})),
       (T(14) - 0.05, pose(**OVER))]
fin += bite_sequence(T(14), T(20), T(32), 1)
# arrancou: um tranco curto rasgando e logo duas engolidas, a cabeça pra frente no meio;
# o braço some na boca no tick 64 (Finisher.GULPS_L/GONE_L)
fin += shaking(T(34), T(37), period=0.1, amount=40)
fin += gulp(T(37), T(46), 1)
fin += [(T(48), forward(-1))]
fin += gulp(T(50), T(60), -1)
fin += [(T(62), forward(1)), (T(64), eat_p()), (T(69), eat_p(head=4, waist=4))]
fin += bite_sequence(T(74), T(80), T(92), -1)
fin += gulp(T(94), T(102), -1)
fin += [(T(105), forward(1)), (T(108), forward(-1))]
fin += gulp(T(110), T(118), 1)
# sumiu (tick 120): aí sim, parado em pé, vai indo pra trás devagar, cada vez mais (5,9-7,7 s do vídeo), com um
# "mmmm" leve na cabeça; e do mais inclinado sai DIRETO pro bote na cabeça da vítima, rápido como no vídeo
# (7,75-7,9 s: ~0,15 s até lá embaixo)
LEANED = eat_p(head=-8, lean=1)
fin += [(T(120), eat_p(head=-4)), (T(126), eat_p(lean=0.2)), (T(134), eat_p(head=3, waist=2, lean=0.45)),
        (T(142), eat_p(head=-3, lean=0.65)), (T(150), eat_p(head=-4, lean=0.85)), (T(155), LEANED)]
fin += bite_sequence(T(158), T(163), T(169), 0, neck=True, start=LEANED)
# CLOSE (8,3-10,5 s): segura uns 0,5 s quase parado, só tremendo, e então chicoteia a
# cabeça pros lados MUITO rápido; o corpo dele não mexe
fin += [(T(171), fin_shake(1, 8, 0)), (T(175), fin_shake(-1, 10, 0)), (T(179), fin_shake(1, 8, 0))]
# (v0.7.37, LM 16/11: "deixar levemente mais rápido a 'sacodida' da cabeça dele") medido no "Eating a Zebra"
# (8,7-10,4 s): ~7 sacudidas por segundo; aqui eram ~4,7 (cada lado 0,1 s). Agora cada lado 0,07 s
fin += shaking(T(181), T(214), period=0.07, amount=70, body=0)
# engole a cabeça (10,55-11,2 s): pra trás, uma chicotada pro lado, pra trás de novo
# encolhendo até sumir (Finisher.GULPS_H/SWALLOW) e fica parado olhando pra câmera
fin += gulp(T(215), T(219), 1)
fin += [(T(220), fin_shake(1, 55, 0)), (T(221), fin_shake(1, 45, 0))]
fin += gulp(T(222), T(228), -1)
fin += [(T(229), eat_p(head=-6)), (T(232), eat_p())]
fin.sort(key=lambda k: k[0])
ANIMS["finisher"] = animation(T(232), fin, "hold_on_last_frame")

# sem o braço esquerdo (a língua já arrancou): a mesma coisa a partir do tick 60
ANIMS["finisher_r"] = animation(T(232) - 3.0,
                                [(0.0, sample(ANIMS["finisher"], 3.0))] +
                                [(round(t - 3.0, 3), p) for t, p in fin if t > 3.0 + 1e-6],
                                "hold_on_last_frame")

# ------------------------------------------------------------------ no canto do teto (v0.6)

# Esperando a presa grudado no canto do teto (o print do LM; Grox, "Minecraft but I
# have rabies" 0:58-1:23): o agachado de sapo de cabeça pra baixo - mãos e pés no
# teto, o corpo pendurado embaixo deles, a cabeça torta olhando pra baixo, pro quarto.
# É o CROUCH virado 180 graus no eixo da frente (rz): continua de frente pra onde ele
# olha, e o que era o chão (mãos e pés) vira o teto. A entidade fica com o topo da
# caixa encostado no teto (FroggyStakeoutGoal): o teto está a 1,95 bloco dos pés dela.
CEILING_PX = 1.95 / rig.PX


def ceiling_p(waist=80, head=-100, head_z=0.0, sag=0.0):
    # tronco mais deitado que o agachado (colado no teto), braços abertos pra frente
    # agarrando o teto, pernas abertas (conferido no rig: mãos e pés a ~1,95-2,03, a
    # cabeça pendurada até 0,86 - acima do olho de quem está embaixo, num quarto de 3)
    p = crouch(waist=waist, head=head, head_z=head_z, arms=-140, arm_spread=30, leg_spread=30)
    p["root"]["rotation"] = [0, 0, 180]
    # virado, y vira -y: o chão do agachado (y = 0) fica no teto (CEILING_PX)
    p["root"]["position"][1] = round(CEILING_PX - CROUCH["root_y"] - sag, 2)
    return p


# respira devagar (o peito desce e sobe) e a cabeça vai tombando de um lado pro outro
ANIMS["ceiling_hang"] = animation(3.2, [
    (0.0, ceiling_p(head_z=-14)),
    (0.8, ceiling_p(waist=84, head=-104, head_z=-4, sag=0.4)),
    (1.6, ceiling_p(head_z=12)),
    (2.4, ceiling_p(waist=84, head=-104, head_z=4, sag=0.4)),
    (3.2, ceiling_p(head_z=-14)),
], True, ground=False)

# O bote do canto do teto (LM: "pulando contra o jogador, empurrando ou derrubando"):
# se solta, rola de barriga pra baixo no ar e mergulha de cabeça, braços esticados
# pra agarrar (o voo do jump_pin, inclinado 30 graus pra baixo). Fica no último
# quadro até pousar (FroggyCombatGoal.ceilingDive).
_DIVE = pose(root_x=30, waist=78, head=-70, arms=-165, legs=80, arm_spread=12, leg_spread=8)
_flip = blend(ceiling_p(), _DIVE, 0.5)
ANIMS["ceiling_dive"] = animation(0.4, [
    (0.0, ceiling_p()),
    (0.1, _flip),
    (0.2, _DIVE),
    (0.4, pose(root_x=36, waist=86, head=-56, arms=-150, legs=86, arm_spread=16, leg_spread=10)),  # agarra
], "hold_on_last_frame", ground=False)

# ------------------------------------------------------------------ o boom do warden (v0.6.2)

# O boom joga ele longe (LM; Grox, cidade antiga): o tranco dobra ele pra trás, voa se
# debatendo (braços e pernas abertos, trocando), cai de costas espalhado, ergue a cabeça
# olhando o warden, senta e volta pro agachado de sapo - e aí corre o dobro. 1,7 s
# (FroggyState.FLUNG, 34 ticks); o voo de verdade dura uns 0,6-0,9 s.
ANIMS["flung"] = animation(1.7, [
    (0.00, pose(root_x=-10, waist=-35, head=-45, arms=-140, arm_spread=45, legs=-25, leg_spread=14)),   # o tranco
    (0.12, pose(root_x=-40, waist=-25, head=-30, arms=-175, arm_l=-120, arm_spread=60, legs=-55, leg_l=-20,
                leg_spread=22)),                                                                       # voando, se debatendo
    (0.28, pose(root_x=-60, waist=-10, head=-20, arms=-120, arm_l=-175, arm_spread=70, legs=-25, leg_l=-65,
                leg_spread=26)),
    (0.45, pose(root_x=-75, waist=0, head=-10, arms=-175, arm_spread=55, legs=-70, leg_l=-35, leg_spread=20)),
    (0.60, pose(root_x=-90, waist=0, head=20, arms=-15, arm_spread=50, legs=0, leg_spread=18)),         # cai de costas
    (0.95, pose(root_x=-90, waist=4, head=38, arms=-10, arm_spread=55, legs=-4, leg_spread=20)),        # ergue a cabeça
    (1.20, pose(root_x=-90, waist=95, head=-40, arms=25, arm_spread=20, legs=0, leg_spread=14)),        # senta
    (1.45, crouch(head=-40)),                                                                           # agacha
    (1.70, crouch()),
], "hold_on_last_frame")

# ------------------------------------------------------------------ amostragem (pra teste)

def static(p):
    return {"loop": True, "animation_length": 1.0,
            "bones": {b: {c: {"0.0": v, "1.0": v} for c, v in ch.items()} for b, ch in p.items()}}


# ------------------------------------------------------------------ adaptadas (v0.7.95)
# Animações adaptadas por Claude pro nosso esqueleto, já quadro a quadro (tools/anim/adaptadas/<nome>.json), usadas com
# autorização. Passam pela mesma rede de segurança do chão das nossas (mão/pé não afunda mais que 1 px).
ADAPT_DIR = os.path.join(HERE, "adaptadas")


def _adapt_keys(a):
    """Os quadros de uma adaptada como (tempo, pose); o root entra zerado se não vier (a rede do chão mexe nele)."""
    ts = sorted({float(t) for chans in a["bones"].values() for kf in chans.values() for t in kf})
    keys = []
    for t in ts:
        p = sample(a, t)
        root = p.setdefault("root", {})
        root.setdefault("position", [0.0, 0.0, 0.0])
        root.setdefault("rotation", [0.0, 0.0, 0.0])
        keys.append((round(t, 4), p))
    return keys


def adaptada(name, ground=True):
    a = json.load(open(os.path.join(ADAPT_DIR, name + ".json")))
    return animation(a["animation_length"], _adapt_keys(a), a["loop"], ground=ground)


# (v0.7.95, LM 29/11: "a mesma dele correr de 4") a corrida de quatro é a adaptada, no nosso ritmo de 0,25 s por
# passada (a velocidade da animação segue a do chão, mainAnimSpeed). O galope antigo (GALLOP) continua na escalada.
ANIMS["run"] = adaptada("run")


def adaptada_keys(name):
    """Os quadros de uma adaptada como (tempo, pose), pra emendar com poses nossas."""
    return _adapt_keys(json.load(open(os.path.join(ADAPT_DIR, name + ".json"))))


# (v0.7.96, LM 29/11: "ele pula quando já tá bem para trás os braços, ele fica até a uma altura bem alta e aí toca a
# nossa animação de cair") o pulo do céu: a decolagem é a do mesmo emote da corrida (os braços sobem pelos lados e são
# jogados pra trás, agachando), no ritmo do vídeo original: os braços chegam lá atrás aos 0,4 s, quando o servidor solta
# o pulo (SKY_DECOLA; o "raratatato" continua sincronizado). Sobe segurando essa pose até 80% da altura (SKY_LAPIS) e
# aí vem a nossa queda (o V de zumbi, o pisão, a cabeça balançando), como antes.
_DECOLA = adaptada_keys("sky_decola")
ANIMS["sky_drop"] = animation(SKY_FIM, _DECOLA + [(SKY_LAPIS, _DECOLA[-1][1])]
                              + [k for k in _SKY if k[0] >= SKY_ABRE_V - 1e-9], "hold_on_last_frame")

# (v0.7.97, LM 29/11: "Horror chase: É a famosa fase 2 que ele se contorce... Só precisa congelar a animação no timing
# (...) ele congela essa parte, daí sim toca a animação de correr da animação") a fase 2: a contorção do emote até a pose
# mais torta (as costas pra trás, 2,25 s; o estado CONTORTING segue com 59 ticks e o último quadro segura), congelada nela
# (contort_hold) até o grito, e a corrida do emote na disparada (run_frenzy, no nosso ritmo de 0,3 s por ciclo;
# mainAnimSpeed não mudou). A disparada da raiva 2 usa a mesma run_frenzy.
ANIMS["contort"] = adaptada("contort")
_TORTO = adaptada_keys("contort")[-1][1]
ANIMS["contort_hold"] = animation(2.0, [(0.0, _TORTO), (2.0, _TORTO)], True)
ANIMS["run_frenzy"] = adaptada("run_frenzy")

# (v0.7.98, LM 29/11: "Worshipping: É o 'martelar' os players (...) só precisa centralizar melhor e aumentar a
# velocidade para ficar igual a dos vídeos") a marreta é a do emote: sentado em cima dela, arqueia pra trás com os braços
# lá em cima e desce de uma vez, curvando até o chão. Um golpe por ciclo, girado meio ciclo pra pancada cair no meio
# (como a nossa, que o servidor e o "tai" esperam) e comprimido de 2 s pra 0,5 s (o mainAnimSpeed toca em dobro: um
# soco a cada 5 ticks, SMASH_EVERY). O punho desce a ~1,2 bloco dele (antes 0,8): cai em cima de quem está a 1,5.
ANIMS["smash"] = adaptada("smash")

# (v0.7.99, LM 29/11: "É a outra raiva, quando ele sobe no ar (...) só precisa arrumar quando o froggydude cai para
# trás flutuando, aí sim ele começa a subir e descer em 'ondas'") a raiva do céu com o emote: em pé, a cabeça e o tronco
# curvam pra frente (~1 s), aí ele arqueia pra trás subindo 1 bloco no ar até ficar deitado de barriga pra cima, as
# pernas penduradas e os braços caídos (sky_tip, 4 s: deita no mesmo ponto da voz de antes, quando o servidor começa a
# subir, SkyRage.STILL). Depois o loop do emote (sky_rise): deitado no ar, respirando devagar. O giro deitado do emote
# (90°/s, escrito em fórmula) ficou de fora: quem gira é o servidor, nas ~5,5 voltas da voz.
ANIMS["sky_tip"] = adaptada("sky_tip", ground=False)
ANIMS["sky_rise"] = adaptada("sky_rise", ground=False)


def _sem_volta(anim, bone="root"):
    """Um mortal termina com o osso a -360°, e na troca pra próxima animação o GeckoLib desgira a volta inteira (vai de
    -360 a 0 na mistura de 3 ticks: um giro relâmpago). Aqui, no instante em que a volta fecha, entra um quadro de
    duração zero (o mesmo tempo escrito de outro jeito: "1.05" e "1.050") que troca -360 por 0. O GeckoLib nunca toca
    quadro de duração zero (getCurrentKeyFrameLocation só para quando o total passa da idade) e lê os quadros na ordem
    do arquivo, sem juntar os repetidos (BakedAnimationsAdapter, 4.4.9): o salto nunca aparece e dali pra frente o osso
    fica em 0, que visto de fora é a mesma pose."""
    rot = anim["bones"][bone]["rotation"]
    out, turned = {}, False
    for k, v in rot.items():
        if turned:
            v = [round(v[0] + 360.0, 2), v[1], v[2]]
        out[k] = v
        if not turned and v[0] <= -359.99:
            out[k + "0" if "." in k else k + ".0"] = [round(v[0] + 360.0, 2), v[1], v[2]]
            turned = True
    anim["bones"][bone]["rotation"] = out
    return anim


# (v0.7.101) o mortal do renascer (v0.7.35) também terminava a -360: na troca pro estado seguinte (a contorção da fase
# 2) o GeckoLib desgirava a volta inteira em 3 ticks, girando pelos pés, e ele sumia dentro do chão por ~0,15 s (visto
# quadro a quadro na gravação de 01/12). O mesmo conserto: o quadro de duração zero quando a volta fecha.
ANIMS["revive_flip"] = _sem_volta(ANIMS["revive_flip"])


# (v0.7.100, LM 29/11: "É a mesma animação dele quando ele cai em ragdoll/termina de comer alguém (essa a animação toca
# quando ele se levanta, ele não se levanta normalmente. Mas sim dando um mortal)") o levantar do ragdoll com o mortal
# do emote: de bruços (a pose do revive_lie, onde o corpo mole termina), ele salta pro agachado do emote em 0,25 s e dá
# o mortal pra trás (sobe ~3 blocos, a volta inteira), cai em pé e mexe os braços (1,57 s). Sem espaço em cima (o mortal
# sobe ~3,3 blocos), o cliente usa o levantar antigo (ragdoll_getup); os dois cabem no Ragdoll.GETUP (37 ticks).
_BF = adaptada_keys("backflip")
BF_AGACHA = 0.1      # o agachado do emote, de onde ele sai do chão
BF_SALTA = 0.25      # de bruços até esse agachado
_RFL = [(0.0, _rev(90.0, (0, 2.0, 0)))] + [(round(t - BF_AGACHA + BF_SALTA, 4), p) for t, p in _BF
                                           if t >= BF_AGACHA - 1e-9]
ANIMS["ragdoll_flip"] = _sem_volta(animation(1.85, _RFL, "hold_on_last_frame", ground=False))

# (v0.7.101, LM 01/12: "Vai ser aleatório (chance 2x maior para jogadores)") o mortal depois de comer: do alto da flexão
# do banquete (o feed_mob), o mesmo salto pro agachado e o mesmo mortal (FroggyState.FLIP_UP, 37 ticks).
_FFL = [(0.0, flexao_pose(0.0))] + [(round(t - BF_AGACHA + BF_SALTA, 4), p) for t, p in _BF if t >= BF_AGACHA - 1e-9]
ANIMS["feast_flip"] = _sem_volta(animation(1.85, _FFL, "hold_on_last_frame", ground=False))

# (v0.7.106, LM 13/12: "o froggydude mod vai ter as mesmas animações que o jogador tem quando lookout3d pega ele")
# Agarrado pelo Lookout3D: o corpo reto e parado, em pé como o boneco do jogador. O giro do corpo inteiro (erguido,
# girado, deitado) e os braços, pernas e cabeça de cada golpe vêm do código (client.cutscene.HeldPose), no tempo do
# golpe dele.
ANIMS["held"] = animation(1.0, [(0.0, pose(knee=0.0))], True, ground=False)


def main():
    data = json.load(open(MAIN))
    for name, anim in ANIMS.items():
        data["animations"][name] = anim
    # saíram (v0.5.0: a cena do corpo no Extremo foi tirada)
    for gone in ("corpse_toss", "corpse_shake"):
        data["animations"].pop(gone, None)
    with open(MAIN, "w") as f:
        json.dump(data, f, indent=2)
    print("atualizado:", ", ".join(ANIMS))

    if "--debug" in sys.argv:
        times = {
            "run": [round(i * 0.25 / 15, 4) for i in range(15)],
            "run_frenzy": [round(i * 0.0375, 4) for i in range(8)],
            "frenzy_idle": [0.0],
            "crouch_idle": [0.0],
            "smash": [0.0, 0.14, 0.25, 0.4],
            "sky_drop": [0.209, 0.315, 0.347, 0.357, 0.4, 0.425, 0.47, round(SKY_LAPIS, 3), round(SKY_ABRE_V, 3),
                         round(SKY_CAI, 3), round(SKY_CAI + 0.3, 3), SKY_FIM],
            "arm_rip": [0.2, 0.42, 0.52, 1.1, 1.22, 2.0],
            "arm_eat": [0.5, 0.64, 4.0],
            "weapon_eat": [0.08, 0.2, 0.3, 0.8, 1.2],
            "contort": [0.46, 0.7, 0.95, 1.2, 1.45, 1.7, 1.95, 2.2, 2.45, 2.7, 2.95],
            "contort_hold": [0.0, 0.76, 1.68],
            "roar": [0.1, 0.25, 0.38],
            "tongue_capture": [0.2, 0.25, 1.0, 3.45],
            "tongue_throw": [0.42, 2.0, 4.2, 5.0],
            "feed": [0.22, 0.52],
            "climb": [round(i * 0.25 / 15, 4) for i in range(15)],
            "jump_pin": [0.2, 0.45, 0.68, 0.76, 1.0],
            "high_jump": [0.2, 0.3, 0.55, 0.75, 0.95, 1.1],
            "pin_hold": [0.0, 0.06, 0.12, 0.15, 0.3, 0.42],
            "feed_mob": [0.0, 0.12, 0.15],
        }
        dbg = {"format_version": "1.8.0", "animations": {}}
        for name, ts in times.items():
            for t in ts:
                dbg["animations"][f"dbg_{name}_{int(round(t * 1000)):04d}"] = static(sample(ANIMS[name], t))
        with open(DEBUG, "w") as f:
            json.dump(dbg, f, indent=1)
        print("poses de teste:", len(dbg["animations"]))


if __name__ == "__main__":
    main()
