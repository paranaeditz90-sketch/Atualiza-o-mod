/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity.voice;

import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.player.PlayerSight;
import com.froggydude.world.HuntPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

import javax.annotation.Nullable;

/**
 * (v0.7.83, LM 30/11: "achei um bug de voz: ele fala 'I see you hihihi, you can't hide from me' simplesmente de dia e
 * do nada. Acho que seria bom um diretor de voz: ele aponta se tal situação exige essa voz em específico ou não (ele não
 * manda nada principal, e não pode sobrepor)") O diretor de voz.
 * <p>
 * Toda fala passa por ele antes de tocar ({@link FroggydudeEntity#speak}): ele olha o que a frase DIZ e o que está
 * acontecendo e só deixa ou cala. Não escolhe fala, não dispara cena, não mexe no resto da IA; a fala calada some como se
 * o canal estivesse ocupado (quem chamou segue sem ela). Nunca deixa sobrepor: o canal único da voz continua valendo
 * (uma fala por vez).
 * <p>
 * As regras são pelo sentido da frase:
 * <ul>
 * <li>"I see you... you can't hide from me": só com ela se escondendo de verdade (agachada, no escuro, num lugar fechado
 * ou no meio da mata) ou depois de ela ter sumido da vista dele. De dia, a céu aberto, ela andando normal: calado.</li>
 * <li>"you can't run, you can't hide", "get back here", "you think you can escape", "never lose prey", "become food":
 * só com ela fugindo dele ou escondida/sumida.</li>
 * <li>Falas de fome e de caça soltas ("I'm hungry", "hey humans"...): caladas enquanto ele está escondido de propósito
 * (emboscada, espreita, invisível, sumindo da vista pro plano do manhunt, cortando caminho até o esconderijo) - falar
 * entregaria ele.</li>
 * </ul>
 * O resto (dor, morte, comer, em cima da vítima...) já só é chamado na própria cena e passa direto.
 */
public final class VoiceDirector {

    /** O veredito: pode ou não, e por quê (vai pro log e pro /froggydude pensamento). */
    public record Verdict(boolean ok, String why) {
        static final Verdict OK = new Verdict(true, "");

        static Verdict no(String why) {
            return new Verdict(false, why);
        }
    }

    /** Luz (bloco + céu, com a noite) até onde conta como escuro. */
    private static final int DARK_LIGHT = 7;
    /** Andando pra longe dele mais rápido que isso (blocos/tick) = fugindo. */
    private static final double FLEE_SPEED = 0.08D;

    private VoiceDirector() {
    }

    /** Essa fala, nessa situação, faz sentido agora? */
    public static Verdict judge(FroggydudeEntity f, VoiceSituation situation, VoiceLine line) {
        if (!(f.level() instanceof ServerLevel)) return Verdict.OK;
        ServerPlayer p = subject(f);
        switch (line) {
            case I_SEE_YOU -> {
                if (p == null) return Verdict.no("\"I see you\" sem ninguém por perto");
                String hide = hiding(f, p);
                return hide != null ? Verdict.OK
                        : Verdict.no("\"I see you, you can't hide\" com " + p.getScoreboardName() + " " + exposed(f, p));
            }
            case CANT_RUN_CANT_HIDE, GET_BACK_HERE, YOU_THINK_ESCAPE, NEVER_LOSE_PREY, BECOME_FOOD -> {
                if (situation != VoiceSituation.CHASE && situation != VoiceSituation.SEARCH
                        && situation != VoiceSituation.CAUGHT_UP) {
                    break;
                }
                if (p == null) return Verdict.no("\"" + line.clip + "\" sem ninguém por perto");
                if (fleeing(f, p) || hiding(f, p) != null || !f.mind().perceives(p)) return Verdict.OK;
                return Verdict.no("\"" + line.clip + "\" com " + p.getScoreboardName() + " nem fugindo nem escondida");
            }
            default -> {
            }
        }
        // escondido de propósito: as falas soltas entregariam ele
        if (situation == VoiceSituation.HUNGRY || situation == VoiceSituation.SPOT || situation == VoiceSituation.WANTS_MORE) {
            String hidden = selfHidden(f);
            if (hidden != null) return Verdict.no("\"" + line.clip + "\" " + hidden);
        }
        return Verdict.OK;
    }

    /** Quem a fala tem em mente: o alvo, ou quem a Mente está pensando, ou o jogador mais perto (32 blocos). */
    @Nullable
    private static ServerPlayer subject(FroggydudeEntity f) {
        if (f.getTarget() instanceof ServerPlayer t && t.isAlive()) return t;
        Player s = f.mind().subject();
        if (s instanceof ServerPlayer sp) return sp;
        Player near = f.level().getNearestPlayer(f, 32.0D);
        return near instanceof ServerPlayer np && !np.isSpectator() ? np : null;
    }

    /** Por que ela está "se escondendo" (o motivo), ou null se não está. */
    @Nullable
    static String hiding(FroggydudeEntity f, ServerPlayer p) {
        if (p.isCrouching()) return "agachada";
        BlockPos eye = BlockPos.containing(p.getEyePosition());
        ServerLevel level = (ServerLevel) p.level();
        if (level.getMaxLocalRawBrightness(eye) <= DARK_LIGHT) return "no escuro";
        // teto em cima (casa, caverna, até de vidro: o céu "vê" através do vidro, o teto não)
        if (eye.getY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, eye.getX(), eye.getZ())) return "num lugar fechado";
        if (HuntPlan.forestHere(level, p)) return "no meio da mata";
        // ela sumiu da vista dele (a Mente procura): o "você não pode se esconder" faz sentido
        if (!f.mind().perceives(p)) return "sumida da vista dele";
        return null;
    }

    /** Pro log: o que ela está fazendo à vista. */
    private static String exposed(FroggydudeEntity f, ServerPlayer p) {
        boolean day = p.level().isDay();
        boolean sees = PlayerSight.sees(p, f);
        return (day ? "de dia" : "à noite") + ", a céu aberto, " + (sees ? "olhando pra ele" : "andando normal");
    }

    /**
     * Andando pra longe dele. (v0.7.94, pente fino) No servidor o jogador não tem velocidade própria (o xo vira o x todo
     * tick), então "p.getX() - p.xo" dava sempre zero e as falas da perseguição ("get back here", "you can't hide") ficavam
     * caladas a céu aberto. Agora vale a velocidade que o combate mede do alvo dele; de quem não é o alvo, não dá pra saber.
     */
    static boolean fleeing(FroggydudeEntity f, ServerPlayer p) {
        if (f.getTarget() != p) return false;
        net.minecraft.world.phys.Vec3 v = f.targetVelocity();
        double mx = v.x;
        double mz = v.z;
        double ax = p.getX() - f.getX();
        double az = p.getZ() - f.getZ();
        double len = Math.sqrt(ax * ax + az * az);
        if (len < 1.0E-3D) return false;
        return (mx * ax + mz * az) / len > FLEE_SPEED;
    }

    /** Ele está escondido de propósito agora? (o motivo, ou null) */
    @Nullable
    private static String selfHidden(FroggydudeEntity f) {
        if (f.getFroggyState() == FroggyState.AMBUSH) return "na emboscada";
        if (f.isInvisible()) return "invisível (no susto)";
        if (f.isStalking()) return "espreitando";
        if (f.meltingAway()) return "sumindo da vista pro plano";
        if (f.cuttingOff()) return "cortando caminho até o esconderijo";
        return null;
    }
}
