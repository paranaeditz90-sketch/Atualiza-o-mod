/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.phys.Vec3;

/**
 * (etapa 6, LM 22/12: "Acelera a viagem primeiro, depois o dragão") O dragão, do lado dele. O dragão do jogo só enxerga
 * jogador: com o Lookout3D ele voava em volta sem ligar, pousava e ia embora em 5 s. Aqui ele trata o Lookout3D como
 * trata o jogador, com as fases do próprio jogo: atira a bola de fogo roxa nele, vira a cabeça pra ele quando está
 * pousado, ruge e sopra. Com um jogador de verdade (sobrevivência) por perto, nada disto roda: vale o do jogo.
 */
final class RunDragon {
    /** A cabeça do dragão pousado fica a 6,5 blocos do meio e 1 abaixo do corpo (o jogo). */
    static final double HEAD = 6.5D;
    /** Voando em volta por mais que isto com ele já no meio da ilha, o dragão pousa (o sorteio do jogo passa de 2 min às vezes). */
    private static final int CIRCLE = 500;
    /**
     * Depois de levar cama na cara ele volta com raiva: dá meia volta e desce direto, em vez de rodar 1 min se curando nos
     * cristais (com 1 min entre um pouso e outro ele voltava sempre com a vida cheia, e as 5 camas não davam conta).
     */
    private static final int ANGRY = 120;

    private int scan, circling;
    private boolean angry;

    /** Levou uma cama: o próximo pouso vem logo. */
    void hit() {
        angry = true;
        circling = 0;
    }

    /** O sapo largou ele: o dragão já desce (no teste ele ficou 24 s só correndo em volta, sem ninguém pra brigar). */
    void frogGone() {
        angry = true;
        circling = Math.max(circling, ANGRY - 10);
    }

    /** O dragão vivo (ou morrendo) do End; null = não tem, ou ainda não carregou. */
    @Nullable
    static EnderDragon find(ServerLevel end) {
        long now = end.getGameTime();
        if (now == foundAt && foundIn.get() == end && (found.get() == null || !found.get().isRemoved())) return found.get(); // (chamado várias vezes por tick)
        // (a lista de dragões do jogo só traz o vivo: na animação da morte, 10 s, ele sumia)
        var all = end.getEntities(net.minecraft.world.entity.EntityType.ENDER_DRAGON, d -> !d.isRemoved());
        EnderDragon d = all.isEmpty() ? null : all.get(0);
        foundAt = now;
        foundIn = new java.lang.ref.WeakReference<>(end);
        found = new java.lang.ref.WeakReference<>(d);
        return d;
    }

    private static long foundAt = -1L;
    private static java.lang.ref.WeakReference<ServerLevel> foundIn = new java.lang.ref.WeakReference<>(null);
    private static java.lang.ref.WeakReference<EnderDragon> found = new java.lang.ref.WeakReference<>(null);

    /** O dragão deste mundo já morreu (e não tem outro). */
    static boolean dead(ServerLevel end) {
        var fight = end.getDragonFight();
        return fight != null && fight.hasPreviouslyKilledDragon() && find(end) == null;
    }

    /** Em cima do pilar do portal de saída, no meio da ilha: onde o dragão pousa. */
    static BlockPos perch(ServerLevel end) {
        return end.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EndPodiumFeature.getLocation(BlockPos.ZERO));
    }

    static boolean sitting(EnderDragon d) {
        return d.getPhaseManager().getCurrentPhase().isSitting();
    }

    static boolean in(EnderDragon d, EnderDragonPhase<?> phase) {
        return d.getPhaseManager().getCurrentPhase().getPhase() == phase;
    }

    /** Onde o vento das asas pega quem passa (as mesmas caixas do jogo). */
    static java.util.List<net.minecraft.world.phys.AABB> wings(EnderDragon d) {
        var parts = d.getSubEntities(); // cabeça, pescoço, corpo, 3 de rabo, 2 asas
        return java.util.List.of(parts[6].getBoundingBox().inflate(4D, 2D, 4D).move(0D, -2D, 0D),
                parts[7].getBoundingBox().inflate(4D, 2D, 4D).move(0D, -2D, 0D));
    }

    /** A cabeça, o pescoço e o tronco: o dragão quebra o bloco em que eles encostam (com folga: parado ele balança). */
    static java.util.List<net.minecraft.world.phys.AABB> flesh(EnderDragon d) {
        var parts = d.getSubEntities();
        return java.util.List.of(parts[0].getBoundingBox().inflate(0.4D), parts[1].getBoundingBox().inflate(0.4D), parts[2].getBoundingBox().inflate(0.4D));
    }

    /** O dano da explosão da cama num ponto a essa distância, sem nada na frente (a conta do jogo, força 5). */
    static double blast(Vec3 from, Vec3 at) {
        double i = 1D - from.distanceTo(at) / 10D;
        return i <= 0D ? 0D : (int) ((i * i + i) / 2D * 7D * 10D + 1D);
    }

    /** Um tick do dragão enxergando ele. ready = ele já está no meio da ilha com a cama pronta, esperando o pouso. */
    void see(EnderDragon d, Mob him, boolean ready, RandomSource rng) {
        if (d.isDeadOrDying() || in(d, EnderDragonPhase.DYING)) return;
        if (d.level().getNearestPlayer(d.getX(), d.getY(), d.getZ(), 150D, p -> !p.isSpectator()
                && p instanceof net.minecraft.world.entity.player.Player pl && !pl.isCreative()) != null) return;
        var phases = d.getPhaseManager();
        if (in(d, EnderDragonPhase.SITTING_SCANNING)) {
            if (d.distanceToSqr(him) > 34D * 34D) return; // longe: o jogo levanta voo sozinho em 5 s
            turnTo(d, him);
            if (++scan > 25) {
                scan = 0;
                phases.setPhase(EnderDragonPhase.SITTING_ATTACKING);
            }
            return;
        }
        scan = 0;
        if (in(d, EnderDragonPhase.HOLDING_PATTERN)) {
            circling++;
            if (ready && angry && circling > ANGRY) {
                circling = 0;
                phases.setPhase(EnderDragonPhase.LANDING); // direto pro pilar
            } else if (ready && circling > CIRCLE) {
                circling = 0;
                phases.setPhase(EnderDragonPhase.LANDING_APPROACH);
            } else if (circling % 60 == 0 && d.distanceToSqr(him) < 100D * 100D && rng.nextInt(ready ? 10 : 5) == 0) {
                // (a poça da bola de fogo dura 30 s: atirando mais que isto, o meio da ilha ficava sem lugar pra esperar)
                phases.setPhase(EnderDragonPhase.STRAFE_PLAYER);
                phases.getPhase(EnderDragonPhase.STRAFE_PLAYER).setTarget(him);
            }
        } else if (!in(d, EnderDragonPhase.STRAFE_PLAYER)) circling = 0;
    }

    /** Pousado, vira devagar pra quem está perto (a mesma conta que o jogo faz com o jogador). */
    private static void turnTo(EnderDragon d, Mob him) {
        Vec3 to = new Vec3(him.getX() - d.getX(), 0D, him.getZ() - d.getZ()).normalize();
        Vec3 face = new Vec3(Mth.sin(d.getYRot() * Mth.DEG_TO_RAD), 0D, -Mth.cos(d.getYRot() * Mth.DEG_TO_RAD)).normalize();
        float off = (float) (Math.acos(Mth.clamp(face.dot(to), -1D, 1D)) * Mth.RAD_TO_DEG) + 0.5F;
        if (off <= 10F) return;
        double dx = him.getX() - d.head.getX(), dz = him.getZ() - d.head.getZ();
        double turn = Mth.clamp(Mth.wrapDegrees(180D - Mth.atan2(dx, dz) * Mth.RAD_TO_DEG - d.getYRot()), -100D, 100D);
        d.yRotA *= 0.8F;
        float far = (float) Math.sqrt(dx * dx + dz * dz) + 1F;
        d.yRotA += (float) (turn * (0.7F / Math.min(far, 40F) / far));
        d.setYRot(d.getYRot() + d.yRotA);
    }
}
