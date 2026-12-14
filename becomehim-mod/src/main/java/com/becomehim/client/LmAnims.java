package com.becomehim.client;

import com.becomehim.LmAttack;
import com.becomehim.LmAttacks;
import com.becomehim.LmTongue;
import com.becomehim.LmFinish;
import com.becomehim.LmMode;
import com.becomehim.LmModes;
import com.becomehim.LmMove;
import com.becomehim.LmTransform;
import com.becomehim.LmWallClimb;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animation.RawAnimation;

/** Qual animação do FroggyDude o jogador faz agora, e em que velocidade. */
final class LmAnims {

    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    static final RawAnimation CROUCH_IDLE = RawAnimation.begin().thenLoop("crouch_idle");
    /** (0.7.1) Em pé e agachado: igual jogador (tronco inclinado), parado e andando. */
    // (0.7.1) segurando o agachar parado no Em pé: o começo do pulo alto, travado até pular
    static final RawAnimation SKY_PREP = RawAnimation.begin().thenPlayAndHold("sky_prep");
    static final RawAnimation SNEAK_WALK = RawAnimation.begin().thenLoop("sneak_walk");
    /** (v0.3.9) Nadando: o dardo do vídeo (a mesma animação do mod da IA). */
    static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
    static final RawAnimation CLIMB = RawAnimation.begin().thenLoop("climb");
    static final RawAnimation HOP = RawAnimation.begin().thenLoop("pad_hop");
    /** Cópias dos pulos do Froggydude que já começam no ar (tools/make_anims.py). */
    static final RawAnimation LEAP = RawAnimation.begin().thenPlayAndHold("leap_air");
    static final RawAnimation SKY = RawAnimation.begin().thenPlayAndHold("sky_air");
    /** Transformação (as do Froggydude: a contorção acertada com o vídeo). */
    static final RawAnimation CONTORT = RawAnimation.begin().thenPlayAndHold("contort");
    static final RawAnimation CONTORT_HOLD = RawAnimation.begin().thenLoop("contort_hold");
    static final RawAnimation ROAR = RawAnimation.begin().thenPlayAndHold("roar");
    /** Montado socando (0,5 s = 2 socos: 1 a cada 0,25 s, como no vídeo) e as mordidas. */
    static final RawAnimation SMASH = RawAnimation.begin().thenLoop("sky_smash");
    /** (v0.3.5) a mordida montado é a velha (o feed_mob até a 0.7.16 do Froggydude): a flexão nova mordia o ar. */
    static final RawAnimation BITES = RawAnimation.begin().thenLoop("smash_bite");
    /** Na boca: o bote curto da mordida, segurando (parado / andando), a sacudida e o arremesso. */
    static final RawAnimation GRAB_START = RawAnimation.begin().thenPlayAndHold("grab_start");
    static final RawAnimation GRAB_HOLD = RawAnimation.begin().thenLoop("grab_hold");
    static final RawAnimation GRAB_WALK = RawAnimation.begin().thenLoop("grab_walk");
    static final RawAnimation GRAB_SHAKE = RawAnimation.begin().thenLoop("grab_shake");
    static final RawAnimation GRAB_THROW = RawAnimation.begin().thenPlayAndHold("grab_throw");
    private static final int GRAB_START_TICKS = 6;
    /** (Become HIM...) A língua: atira e ergue, segura (parado / andando), puxa pra boca e o arremesso. */
    static final RawAnimation TONGUE_START = RawAnimation.begin().thenPlayAndHold("tongue_cap_start");
    static final RawAnimation TONGUE_HOLD = RawAnimation.begin().thenLoop("tongue_cap_hold");
    static final RawAnimation TONGUE_WALK = RawAnimation.begin().thenLoop("tongue_cap_walk");
    static final RawAnimation TONGUE_PULL = RawAnimation.begin().thenPlayAndHold("tongue_cap_pull");
    static final RawAnimation TONGUE_THROW = RawAnimation.begin().thenPlayAndHold("tongue_throw_end");
    /** No monte de pedaços: deitando, deitado (a cabeça esfrega, afunda e olha) e levantando. */
    static final RawAnimation PILE_DROP = RawAnimation.begin().thenPlayAndHold("pile_drop");
    static final RawAnimation PILE_LIE = RawAnimation.begin().thenLoop("pile_lie");
    static final RawAnimation PILE_RISE = RawAnimation.begin().thenPlayAndHold("pile_rise");
    /** As mordidas do vídeo: a cabeça mergulha a cada 0,24 s (o smash_bite tem 0,6 s). */
    private static final double BITE_SPEED = 0.6D / 0.24D;
    /** Finalização (LmFinish): monta, cava, abre, come e encara. */
    static final RawAnimation FIN_MOUNT = RawAnimation.begin().thenPlayAndHold("fin_mount");
    static final RawAnimation FIN_DIG = RawAnimation.begin().thenLoop("fin_dig");
    static final RawAnimation FIN_OPEN = RawAnimation.begin().thenPlayAndHold("fin_open");
    static final RawAnimation FIN_FEED = RawAnimation.begin().thenLoop("fin_feed");
    static final RawAnimation FIN_STARE = RawAnimation.begin().thenLoop("fin_stare");
    /** O mortal saindo do monte e os braços abertos quando pousa. */
    static final RawAnimation FLIP = RawAnimation.begin().thenPlayAndHold("flip");
    static final RawAnimation TADA = RawAnimation.begin().thenLoop("tada");
    /** (roda) O estalo do pescoço e a raiva "()" parada (do mod da IA 0.7.40). */
    static final RawAnimation RAGE_CRACK = RawAnimation.begin().thenPlayAndHold("rage_crack");
    static final RawAnimation RAGE_IDLE = RawAnimation.begin().thenLoop("rage_idle");
    static final RawAnimation TIRED = RawAnimation.begin().thenLoop("tired");
    /** (0.7.0) Os gestos novos da roda, com as animações do mod da IA. */
    static final RawAnimation HOWL = RawAnimation.begin().thenPlayAndHold("intro");
    static final RawAnimation GLITCH = RawAnimation.begin().thenPlayAndHold("rage2");
    static final RawAnimation SKY_RAGE = RawAnimation.begin().thenPlay("sky_tip").thenLoop("sky_rise");
    static final RawAnimation BACKFLIP = RawAnimation.begin().thenPlayAndHold("backflip");
    /** A explosão: voa de costas dando cambalhota, cai e levanta (o "flung" do mod da IA, 1,7 s). */
    static final RawAnimation FLUNG = RawAnimation.begin().thenPlayAndHold("flung");
    /** (roda) A cutscene da cabeça: olha, crava a boca e chacoalha (head_grab, 4,2 s). */
    static final RawAnimation HEAD_GRAB = RawAnimation.begin().thenPlayAndHold("head_grab");
    /** (roda, armado) Arranca o braço (2 s) e come (4,5 s), as do mod da IA. */
    static final RawAnimation ARM_RIP = RawAnimation.begin().thenPlayAndHold("arm_rip");
    static final RawAnimation ARM_EAT = RawAnimation.begin().thenPlayAndHold("arm_eat");
    /** (roda) No teto, de cabeça pra baixo, e o mergulho de lá (os do mod da IA). */
    static final RawAnimation CEILING_HANG = RawAnimation.begin().thenLoop("ceiling_hang");
    /** (roda) A língua puxa a arma da mão (tongue_grab) e ele come sacudindo a cabeça (weapon_eat). */
    static final RawAnimation STEAL = RawAnimation.begin().thenPlayAndHold("tongue_grab");
    static final RawAnimation WEAPON_EAT = RawAnimation.begin().thenPlayAndHold("weapon_eat");
    /** (roda) O chicote da língua (o puxão usa o tongue_grab, o mesmo do roubo). */
    static final RawAnimation WHIP = RawAnimation.begin().thenPlayAndHold("tongue_whip");
    static final RawAnimation CEILING_DIVE = RawAnimation.begin().thenPlayAndHold("ceiling_dive");
    /** Fase 2: correndo em pé curvado, desesperado. */
    static final RawAnimation FRENZY_RUN = RawAnimation.begin().thenLoop("run_frenzy");
    static final RawAnimation FRENZY_IDLE = RawAnimation.begin().thenLoop("frenzy_idle");

    /** Abaixo disso (blocos por tick) ele está parado. */
    private static final double MOVING = 0.02D;
    /** Na parede/escada, subindo menos que isso por tick = parado ou escorregando (a animação congela, agarrado). */
    private static final double CLIMB_STILL = 0.01D;
    /** O resto do embalo do mortal no pouso não conta como andar (andar de verdade passa disso). */
    private static final double TADA_MOVING = 0.06D;

    private LmAnims() {
    }

    static RawAnimation pick(AbstractClientPlayer p) {
        LmActsClient.Act act = LmActsClient.get(p);
        if (act != null) {
            if (act.kind == LmAttack.SMASH) return act.age < LmAttacks.BITE_FROM ? SMASH : BITES;
            // martelando em pé: os mesmos golpes com os dois punhos, enquanto segurar
            if (act.kind == LmAttack.HAMMER) return SMASH;
            if (act.kind == LmAttack.GRAB) {
                if (act.shake >= 0) return TONGUE_PULL;
                if (act.age < LmTongue.LIFT_END) return TONGUE_START;
                return groundSpeed(p) > MOVING ? TONGUE_WALK : TONGUE_HOLD;
            }
            if (act.kind == LmAttack.THROW) return TONGUE_THROW;
            if (act.kind == LmAttack.NECK_CRACK) return RAGE_CRACK;
            if (act.kind == LmAttack.HOWL) return HOWL;
            if (act.kind == LmAttack.GLITCH) return GLITCH;
            if (act.kind == LmAttack.SKY_RAGE) return SKY_RAGE;
            if (act.kind == LmAttack.BACKFLIP) return BACKFLIP;
            // cansado: parado ofegando; andando, o andar de sempre (ele segue cansado quando para)
            if (act.kind == LmAttack.TIRED) return groundSpeed(p) > MOVING ? WALK : TIRED;
            if (act.kind == LmAttack.ARM_RIP) return ARM_RIP;
            if (act.kind == LmAttack.CEILING) return CEILING_HANG;
            if (act.kind == LmAttack.HEAD_GRAB) return HEAD_GRAB;
            if (act.kind == LmAttack.FLUNG) return FLUNG;
            if (act.kind == LmAttack.STEAL) return STEAL;
            if (act.kind == LmAttack.WHIP) return WHIP;
            if (act.kind == LmAttack.PULL) return STEAL;
            if (act.kind == LmAttack.WEAPON_EAT) return WEAPON_EAT;
            if (act.kind == LmAttack.CEILING_DIVE) return CEILING_DIVE;
            if (act.kind == LmAttack.ARM_EAT) return ARM_EAT;
            if (act.kind == LmAttack.RAGE) {
                // começa com o estalo; parado, o "()"; andando, avança agachado (a corrida da fase 2)
                if (act.age < LmAttacks.NECK_CRACK_TICKS) return RAGE_CRACK;
                return groundSpeed(p) > MOVING ? FRENZY_RUN : RAGE_IDLE;
            }
            if (act.kind == LmAttack.PILE) return act.age < LmActsClient.PILE_DROP ? PILE_DROP : PILE_LIE;
            if (act.kind == LmAttack.RISE) return PILE_RISE;
            if (act.kind == LmAttack.FINISH) {
                return switch (LmFinish.phase(act.age)) {
                    case MOUNT -> FIN_MOUNT;
                    case DIG -> FIN_DIG;
                    case OPEN -> FIN_OPEN;
                    case FEED -> FIN_FEED;
                    case STARE -> FIN_STARE;
                };
            }
        }
        // (v0.3.9) nadando vem antes do mortal e do "tada" do pouso: cair na água conta como pouso e o tada (braços
        // abertos, até andar rápido no chão) ficava no lugar do nado
        if (p.isVisuallySwimming()) return SWIM;
        if (LmMoves.flipTurn(p, 0F) >= 0F || LmMoves.flipAir(p)) return FLIP;
        // pousou: braços abertos, até sair andando
        if (LmMoves.tada(p) && groundSpeed(p) <= TADA_MOVING) return TADA;
        LmTransform.Phase tp = LmTransformClient.phase(p);
        if (tp != null) {
            return switch (tp) {
                case CONTORT -> CONTORT;
                case HOLD -> CONTORT_HOLD;
                case ROAR -> ROAR;
            };
        }
        LmMode mode = LmModes.get(p);
        LmMove move = LmMoves.airborne(p);
        boolean moving = groundSpeed(p) > MOVING;
        if (p.onClimbable() && !p.onGround()) return CLIMB;
        // (0.7.1) em pé (e na fase 2), o soco normal é a marreta, no ritmo dos cliques (LmPunch)
        // (0.7.2) batendo correndo, a marreta sai em qualquer jeito (no galope também)
        if (move != LmMove.SKY && move != LmMove.POUNCE
                && LmPunch.active(p, net.minecraft.client.Minecraft.getInstance().getFrameTime())
                && (mode == LmMode.STAND || mode == LmMode.FRENZY || LmPunch.fromRun(p))) {
            return SMASH;
        }
        if (move == LmMove.SKY) return SKY;
        if (move == LmMove.POUNCE) return LEAP;
        if (mode == LmMode.GALLOP) {
            if (move == LmMove.LEAP) return LEAP;
            if (move == LmMove.HOP) return HOP;
            // (0.7.3) correndo e agachando ele não trava: segue o galope, só mais devagar (o agachar já freia o
            // passo). Parado segurando o agachar (carregando o pulo alto) ele fica baixinho.
            if (moving) return RUN;
            return CROUCH_IDLE;
        }
        if (mode == LmMode.FRENZY) return moving ? FRENZY_RUN : FRENZY_IDLE;
        // (0.7.1) agachado andando: igual jogador; parado: o preparo do pulo alto, travado até pular (soltar cancela).
        // No galope o agachar continua sendo o de carregar o pulo alto, com as mãos no chão.
        if (p.isShiftKeyDown() && p.onGround()) return moving ? SNEAK_WALK : SKY_PREP;
        return moving ? WALK : IDLE;
    }

    /**
     * Galope: a cadência quase não muda, o que cresce é a passada (igual ao Froggydude:
     * a ~0,7 b/t a velocidade fica em ~1, passada de ~3,7 blocos). Em pé: o passo
     * acompanha a velocidade.
     */
    static double speed(AbstractClientPlayer p) {
        LmActsClient.Act act = LmActsClient.get(p);
        if (act != null) {
            if (act.kind == LmAttack.SMASH && act.age >= LmAttacks.BITE_FROM) return BITE_SPEED;
            // arrastando: o passo acompanha a velocidade
            if (act.kind == LmAttack.GRAB && act.shake < 0 && act.age >= LmTongue.LIFT_END && groundSpeed(p) > MOVING) {
                return Mth.clamp(groundSpeed(p) * 8.0D, 0.5D, 1.6D);
            }
            return 1D;
        }
        // (v0.3.5) na parede (e na escada) é o galope da parede do Froggydude: a passada acompanha a subida (a 10 b/s,
        // uma passada de ~2,5 blocos a cada 0,25 s, como no vídeo; na escada, mais devagar, sem correr no lugar);
        // parado ou escorregando, fica agarrado
        if (pick(p) == CLIMB) {
            double up = p.getY() - p.yo;
            return up > CLIMB_STILL ? Mth.clamp(up / LmWallClimb.CLIMB_VY, 0.4D, 1D) : 0D;
        }
        LmMode mode = LmModes.get(p);
        double v = groundSpeed(p);
        if (v <= MOVING || !p.onGround()) return 1D;
        if (mode == LmMode.GALLOP) return runSpeed(v);
        if (mode == LmMode.FRENZY) return runSpeed(v);
        return Mth.clamp(v * 7.0D, 0.5D, 2.0D);
    }

    static double runSpeed(double v) {
        return Mth.clamp(0.3D + v * 0.95D, 0.45D, 1.3D);
    }

    /** (0.7.3) Andando no chão (o mesmo limite das animações). */
    static boolean moving(AbstractClientPlayer p) {
        return groundSpeed(p) > MOVING;
    }

    /** Quanto andou no chão no último tick (serve pra todos os jogadores, até os de longe). */
    static double groundSpeed(AbstractClientPlayer p) {
        double dx = p.getX() - p.xo;
        double dz = p.getZ() - p.zo;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
