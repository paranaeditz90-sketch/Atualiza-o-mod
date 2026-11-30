/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity.ai;

import com.froggydude.brain.Scent;
import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.mind.Belief;
import com.froggydude.mind.Mind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * (v0.7.68, a Mente) Procurar: quando ele está pensando em alguém (ouviu um barulho, teve uma pista, perdeu de vista) mas
 * não está vendo, ele vai até o lugar mais provável da crença (Belief), para, olha em volta (o que ele olha e não tem
 * ninguém sai da lista), e vai pro próximo. Acabou a lista ou o tempo: desiste (Mind.giveUp), com raiva. Achou: o combate
 * assume (ele passou a perceber).
 * <p>
 * (v0.7.69) Só sem alvo: com alvo quem anda é o combate (que escala, arromba e sai de buraco); com rastro fresco de quem
 * sumiu, quem segue é o faro (FroggyTrackGoal, pelo caminho que ela fez). Lugar sem caminho ou que não chega (2 s sem
 * avançar): sai da lista e vai pro próximo - antes ele ficava parado ali.
 */
public class FroggySearchGoal extends Goal {

    private final FroggydudeEntity froggy;
    @Nullable
    private Vec3 spot;
    private int repath;
    /** Olhando em volta no lugar (ticks que faltam). */
    private int scan;
    private float scanBase;
    /** Pra ver se ele está empacado: onde estava na última conferência (a cada 2 s) e os ticks desde ela. */
    private Vec3 checkPos = Vec3.ZERO;
    private int checkTicks;

    public FroggySearchGoal(FroggydudeEntity froggy) {
        this.froggy = froggy;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean busy() {
        FroggyState s = froggy.getFroggyState();
        return s != FroggyState.CHASE && s != FroggyState.IDLE || froggy.isHolding() || froggy.inSkyRage();
    }

    /**
     * (v0.7.94, pente fino) Quem ele não pode caçar agora (as mesmas regras do faro, FroggyTrackGoal.valid): de trégua com
     * ela (depois de zombar e ir embora), escondido dela se curando, ou acabou de comer ela. Antes a procura ignorava isso
     * e ele voltava correndo pra onde ela estava, no meio da trégua.
     */
    private boolean offLimits(Player p) {
        return froggy.underTruce(p) || froggy.hidingFrom(p) || froggy.isFedOn(p);
    }

    @Override
    public boolean canUse() {
        if (froggy.tickCount % 5 != 0 || busy() || froggy.getTarget() != null) return false;
        Player p = froggy.mind().subject();
        if (p == null || froggy.mind().perceives(p) || froggy.mind().searchSince() < 0 || offLimits(p)) return false;
        if (trailFresh(p)) return false;
        return !froggy.mind().belief().isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        Player p = froggy.mind().subject();
        return p != null && froggy.getTarget() == null && !froggy.mind().perceives(p) && !busy() && !offLimits(p)
                && froggy.mind().searchSince() >= 0 && !froggy.mind().belief().isEmpty();
    }

    /** Quem acabou de sumir e deixou rastro aqui perto: o faro segue o caminho dela (é melhor que adivinhar). */
    private boolean trailFresh(Player p) {
        if (!p.getUUID().equals(froggy.getRecentlyLostPrey()) || !(froggy.level() instanceof ServerLevel sl)) return false;
        return Scent.nearest(sl, froggy.position(), 40.0D * FroggyConfig.ai().sense, p.getUUID()) != null;
    }

    @Override
    public void start() {
        spot = null;
        repath = 0;
        scan = 0;
        if (froggy.getFroggyState() == FroggyState.IDLE) froggy.setFroggyState(FroggyState.CHASE);
    }

    @Override
    public void tick() {
        Mind m = froggy.mind();
        if (m.shouldGiveUp()) {
            froggy.ribbit(2.0F); // frustrado
            m.giveUp();
            return;
        }
        if (scan > 0) {
            scan--;
            froggy.getNavigation().stop();
            // olha pros lados, devagar: esquerda, direita, atrás
            float a = scanBase + (scan > 20 ? -70F : scan > 10 ? 70F : 180F);
            double rad = Math.toRadians(a);
            froggy.getLookControl().setLookAt(froggy.getX() - Math.sin(rad) * 6, froggy.getEyeY(), froggy.getZ() + Math.cos(rad) * 6,
                    20.0F, 20.0F);
            return;
        }
        if (spot != null && froggy.position().distanceTo(spot) < 2.2D) {
            // chegou: para e olha em volta
            scan = 30;
            scanBase = froggy.getYHeadRot();
            spot = null;
            return;
        }
        if (spot != null) {
            // (v0.7.69) não chega lá: o caminho acabou longe dali (parede, buraco) ou 2 s sem sair do lugar. Esse lugar sai
            // da lista e ele vai pro próximo (antes ficava parado ali). Contornar um muro não conta: ele está andando.
            boolean stuck = false;
            if (++checkTicks >= 40) {
                stuck = froggy.position().distanceToSqr(checkPos) < 0.5D * 0.5D;
                checkPos = froggy.position();
                checkTicks = 0;
            }
            if (stuck || froggy.getNavigation().isDone()) {
                m.belief().drop(spot);
                spot = null;
                return;
            }
        }
        if (spot == null || --repath <= 0) {
            Belief.Cell c = m.belief().best(froggy.position());
            if (c == null) return;
            Vec3 next = c.center();
            if (spot == null || next.distanceToSqr(spot) > 1.0D) {
                checkPos = froggy.position();
                checkTicks = 0;
            }
            spot = next;
            repath = 20;
            // perdeu agora: corre; procurando faz tempo: vai firme, olhando (v0.7.69: 1,0 era o passo de mob à toa)
            boolean fresh = froggy.level().getGameTime() - m.searchSince() < 200;
            if (!froggy.getNavigation().moveTo(spot.x, spot.y, spot.z, fresh ? 1.6D : 1.3D)) {
                m.belief().drop(spot); // nem caminho tem
                spot = null;
                return;
            }
            froggy.setTracking(fresh); // de quatro, farejando
        }
        if (spot != null) froggy.getLookControl().setLookAt(spot.x, spot.y + 1.2D, spot.z, 20.0F, 20.0F);
    }

    @Override
    public void stop() {
        froggy.setTracking(false);
        spot = null;
        scan = 0;
        froggy.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
