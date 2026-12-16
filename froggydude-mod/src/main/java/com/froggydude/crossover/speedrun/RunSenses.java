/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * (v0.7.107) O que o Lookout3D sabe do mundo quando joga: só o que ele VIU. A cada tick saem uns raios dos olhos dele,
 * dentro do campo de visão (pra onde a cabeça aponta); o que um raio acerta primeiro é o que ele vê (folha na frente
 * esconde o tronco; minério dentro da pedra ele não sabe que existe). O LM (14/12) não queria o "raio-X" da IA do
 * PlayerEngine, que quebrava coisa fora da vista.
 */
final class RunSenses {

    /** O que interessa pra ele lembrar. */
    enum Kind { LOG, STONE }

    private static final int MAX_PER_KIND = 160;
    /** Meio campo de visão (graus): o do jogador é ~70 de lado (FOV 70 normal) e ~40 pra cima/baixo. */
    private static final float HALF_YAW = 65F, HALF_PITCH = 40F;

    private final Map<Kind, Map<Long, Long>> seen = new EnumMap<>(Kind.class);
    private final RandomSource rng = RandomSource.create();

    RunSenses() {
        for (Kind k : Kind.values()) seen.put(k, new HashMap<>());
    }

    @Nullable
    static Kind classify(BlockState st) {
        if (st.is(BlockTags.LOGS)) return Kind.LOG;
        if (st.is(Blocks.STONE) || st.is(Blocks.COBBLESTONE) || st.is(Blocks.DEEPSLATE) || st.is(Blocks.COBBLED_DEEPSLATE)) {
            return Kind.STONE;
        }
        return null;
    }

    /** Olha: os raios saem pra onde a cabeça está virada, espalhados no campo de visão. */
    void look(Mob body, int rays, double range) {
        Level level = body.level();
        Vec3 eye = body.getEyePosition();
        float yaw = body.getYHeadRot(), pitch = body.getXRot();
        long now = level.getGameTime();
        for (int i = 0; i < rays; i++) {
            float y = yaw + (rng.nextFloat() * 2F - 1F) * HALF_YAW;
            float p = pitch + (rng.nextFloat() * 2F - 1F) * HALF_PITCH;
            Vec3 end = eye.add(Vec3.directionFromRotation(p, y).scale(range));
            if (!level.isLoaded(BlockPos.containing(end))) continue; // não carrega mundo pra olhar
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, body));
            if (hit.getType() == HitResult.Type.MISS) continue;
            BlockPos pos = hit.getBlockPos();
            Kind k = classify(level.getBlockState(pos));
            if (k != null) remember(k, pos, now);
        }
    }

    /** Viu de perto (o bloco do lado que ele acabou de abrir cavando). */
    void notice(Level level, BlockPos pos) {
        Kind k = classify(level.getBlockState(pos));
        if (k != null) remember(k, pos, level.getGameTime());
    }

    private void remember(Kind k, BlockPos pos, long now) {
        Map<Long, Long> m = seen.get(k);
        m.put(pos.asLong(), now);
        if (m.size() > MAX_PER_KIND) {
            long oldestKey = 0L, oldest = Long.MAX_VALUE;
            for (Map.Entry<Long, Long> e : m.entrySet()) {
                if (e.getValue() < oldest) {
                    oldest = e.getValue();
                    oldestKey = e.getKey();
                }
            }
            m.remove(oldestKey);
        }
    }

    void forget(BlockPos pos) {
        for (Map<Long, Long> m : seen.values()) m.remove(pos.asLong());
    }

    int known(Kind k) {
        return seen.get(k).size();
    }

    /**
     * O mais perto que ele lembra e que ainda está lá (o que sumiu ele esquece). ok = o que serve (não desistiu dele,
     * não é o bloco onde está pisando...).
     */
    @Nullable
    BlockPos nearest(Kind k, Level level, Vec3 from, Predicate<BlockPos> ok) {
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (Iterator<Long> it = seen.get(k).keySet().iterator(); it.hasNext(); ) {
            BlockPos p = BlockPos.of(it.next());
            if (level.isLoaded(p) && classify(level.getBlockState(p)) != k) {
                it.remove();
                continue;
            }
            if (!ok.test(p)) continue;
            double d = from.distanceToSqr(p.getX() + 0.5D, p.getY() + 0.5D, p.getZ() + 0.5D);
            if (d < bestD) {
                bestD = d;
                best = p;
            }
        }
        return best;
    }

    /** Os monstros que ele vê (linha de visão) perto: o que um jogador notaria. */
    static List<Mob> threats(Mob body, double range) {
        List<Mob> out = new ArrayList<>();
        for (Mob m : body.level().getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(range),
                m -> m != body && m.isAlive() && m instanceof Enemy)) {
            if (body.hasLineOfSight(m)) out.add(m);
        }
        return out;
    }
}
