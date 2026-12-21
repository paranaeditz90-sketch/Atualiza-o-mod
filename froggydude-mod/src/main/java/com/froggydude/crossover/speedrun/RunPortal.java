/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * (v0.7.108, LM 16/12: "Desde ir até o nether até achar a fortaleza e por fim o the end") O portal do Nether do jeito do
 * speedrunner, sem picareta de diamante (o "portal de balde"): perto de uma lagoa de lava ele limpa um espaço 4x5, põe
 * pedra nos cantos e, em cada um dos 10 lugares da moldura, derrama lava do balde e logo depois água do lado: a lava
 * parada que encosta na água vira obsidiana na hora (a regra do jogo); a água ele pega de volta com o outro balde. Depois
 * acende com o isqueiro. Aqui fica só a geometria (onde, em que ordem, onde vai a água); quem faz é o
 * {@link LookoutRunner}.
 */
final class RunPortal {

    private RunPortal() {
    }

    /**
     * Um lugar pro portal: o canto de baixo (coluna 0, linha 0; a linha 0 fica na altura dos pés, em cima do chão), pra
     * que lado vai a largura e pra que lado é a frente (onde ele fica construindo).
     */
    record Site(BlockPos origin, Direction along, Direction front) {

        BlockPos at(int col, int row) {
            return origin.relative(along, col).above(row);
        }

        /** O retângulo 4x5 (moldura, cantos e o vão do meio). */
        boolean contains(BlockPos p) {
            for (int c = 0; c < 4; c++) {
                BlockPos b = at(c, 0);
                if (p.getX() == b.getX() && p.getZ() == b.getZ() && p.getY() >= b.getY() && p.getY() <= b.getY() + 4) return true;
            }
            return false;
        }

        boolean corner(BlockPos p) {
            return p.equals(at(0, 0)) || p.equals(at(3, 0)) || p.equals(at(0, 4)) || p.equals(at(3, 4));
        }

        /**
         * A ordem de fazer: os cantos de baixo, a base, o lado esquerdo e o direito de baixo pra cima, os cantos de cima
         * e o topo (cada bloco tem um vizinho firme quando chega a vez dele).
         */
        List<BlockPos> order() {
            return List.of(at(0, 0), at(3, 0), at(1, 0), at(2, 0), at(0, 1), at(0, 2), at(0, 3), at(3, 1), at(3, 2), at(3, 3),
                    at(0, 4), at(3, 4), at(1, 4), at(2, 4));
        }

        /** O vão do meio (2x3), onde o portal acende. */
        List<BlockPos> inside() {
            List<BlockPos> out = new ArrayList<>();
            for (int r = 1; r <= 3; r++) for (int c = 1; c <= 2; c++) out.add(at(c, r));
            return out;
        }

        /** Onde ele fica: na frente do meio, a 2 blocos (alcança a moldura toda dali). */
        BlockPos stand() {
            return at(1, 0).relative(front, 2);
        }

        /** O bloco de baixo do vão, onde o fogo do isqueiro acende o portal. */
        BlockPos fireAt() {
            return at(1, 1);
        }

        /**
         * Onde vai a água pra lava desse lugar virar obsidiana (do lado ou em cima, nunca embaixo: a regra do jogo):
         * a base e os lados, a água vai no vão do meio; o topo, na frente.
         */
        BlockPos waterFor(BlockPos p) {
            if (p.equals(at(1, 0)) || p.equals(at(2, 0))) return p.above();
            BlockPos b0 = at(0, 0), b3 = at(3, 0);
            if (p.getX() == b0.getX() && p.getZ() == b0.getZ()) return p.relative(along);
            if (p.getX() == b3.getX() && p.getZ() == b3.getZ()) return p.relative(along.getOpposite());
            return p.relative(front);
        }

        /**
         * Os lugares onde a água pode ir pra lava de p virar obsidiana, o de costume primeiro: em cima e dos lados (embaixo
         * não vale, a regra do jogo), fora da moldura (no vão do meio pode: a água ele pega de volta). Na caverna o de
         * costume pode ser pedra com lava do lado, que ele não cava: ele largava a moldura com 9 de 10.
         */
        List<BlockPos> waterSpots(BlockPos p) {
            List<BlockPos> out = new ArrayList<>();
            out.add(waterFor(p));
            for (BlockPos q : new BlockPos[] {p.relative(front), p.relative(front.getOpposite()), p.above(), p.relative(along),
                    p.relative(along.getOpposite())}) {
                if (out.contains(q)) continue;
                if (contains(q) && !inside().contains(q)) continue; // outro bloco da moldura (ou canto)
                out.add(q);
            }
            return out;
        }

        long key() {
            return origin.asLong() * 31L + along.ordinal() * 7L + front.ordinal();
        }
    }

    /** Os blocos de uma região, lidos uma vez (a busca testa milhares de lugares). */
    private static final class Grid {
        final BlockPos min;
        final int sx, sy, sz;
        final BlockState[] states;

        Grid(Level level, BlockPos min, BlockPos max) {
            this.min = min;
            sx = max.getX() - min.getX() + 1;
            sy = max.getY() - min.getY() + 1;
            sz = max.getZ() - min.getZ() + 1;
            states = new BlockState[sx * sy * sz];
            BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
            for (int x = 0; x < sx; x++) {
                for (int y = 0; y < sy; y++) {
                    for (int z = 0; z < sz; z++) {
                        q.set(min.getX() + x, min.getY() + y, min.getZ() + z);
                        states[(x * sy + y) * sz + z] = level.isLoaded(q) ? level.getBlockState(q) : null;
                    }
                }
            }
        }

        @Nullable
        BlockState get(BlockPos p) {
            int x = p.getX() - min.getX(), y = p.getY() - min.getY(), z = p.getZ() - min.getZ();
            if (x < 0 || y < 0 || z < 0 || x >= sx || y >= sy || z >= sz) return null;
            return states[(x * sy + y) * sz + z];
        }
    }

    /**
     * O melhor lugar pro portal perto da lava: pouco pra cavar, chão firme embaixo, ele de pé na frente, e nada de lava
     * nem água a 2 blocos (a água derramada não pode encostar na lagoa, e cavar do lado da lava ele não cava). null = não
     * tem lugar bom ali.
     */
    @Nullable
    static Site find(Level level, BlockPos lava, BlockPos near, Predicate<Site> skip) {
        Grid g = new Grid(level, lava.offset(-17, -6, -17), lava.offset(17, 11, 17));
        Site best = null;
        double bestScore = Double.MAX_VALUE;
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -10; dz <= 10; dz++) {
                    BlockPos o = lava.offset(dx, dy, dz);
                    for (Direction along : new Direction[] {Direction.EAST, Direction.SOUTH}) {
                        for (Direction front : new Direction[] {along.getClockWise(), along.getCounterClockWise()}) {
                            Site s = new Site(o, along, front);
                            double sc = score(level, g, s, lava, near, bestScore);
                            if (sc < bestScore && !skip.test(s)) {
                                bestScore = sc;
                                best = s;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Quanto custa esse lugar (blocos pra cavar e distâncias); MAX_VALUE = não serve (ou não ganha do melhor até agora). */
    private static double score(Level level, Grid g, Site s, BlockPos lava, BlockPos near, double limit) {
        int dig = 0;
        for (int c = 0; c < 4; c++) {
            BlockPos ground = s.at(c, 0).below();
            BlockState gs = g.get(ground);
            if (gs == null || !RunPath.standable(level, ground, gs)) return Double.MAX_VALUE;
            for (int r = 0; r < 5; r++) {
                BlockPos p = s.at(c, r);
                BlockState st = g.get(p);
                if (st == null || !st.getFluidState().isEmpty()) return Double.MAX_VALUE;
                if (st.canBeReplaced()) continue;
                if (st.getDestroySpeed(level, p) < 0F || st.hasBlockEntity()) return Double.MAX_VALUE;
                dig++;
            }
        }
        // de pé na frente (o chão firme; o corpo e a cabeça livres ou dá pra cavar) e o passo entre ele e a moldura
        BlockPos stand = s.stand();
        BlockState floor = g.get(stand.below());
        if (floor == null || !RunPath.standable(level, stand.below(), floor)) return Double.MAX_VALUE;
        for (BlockPos p : new BlockPos[] {stand, stand.above(), s.at(1, 0).relative(s.front()), s.at(1, 1).relative(s.front()),
                s.at(2, 0).relative(s.front()), s.at(2, 1).relative(s.front())}) {
            BlockState st = g.get(p);
            if (st == null || st.getFluidState().is(FluidTags.LAVA)) return Double.MAX_VALUE;
            if (RunPath.passable(level, p, st)) continue;
            if (st.getDestroySpeed(level, p) < 0F || st.hasBlockEntity()) return Double.MAX_VALUE;
            dig++;
        }
        // a distância de onde ele fica até a lava conta 2,5 vezes: são 10 idas e voltas (uma por obsidiana); cavar um bloco
        // a mais é uma vez só (no teste, o lugar ficou a 11 blocos da lagoa e cada obsidiana levava 10 s de caminhada)
        double cost = dig * 3D + Math.sqrt(lava.distSqr(stand)) * 2.5D + Math.sqrt(near.distSqr(stand)) * 0.4D;
        if (cost >= limit) return Double.MAX_VALUE;
        // nada de lava nem água perto da moldura (de -2 a +2 em volta, a frente inteira até onde ele fica)
        for (int c = -2; c <= 5; c++) {
            for (int r = -1; r <= 6; r++) {
                for (int d = -2; d <= 3; d++) {
                    BlockPos p = s.at(c, r).relative(s.front(), d);
                    BlockState st = g.get(p);
                    if (st == null) return Double.MAX_VALUE;
                    if (!st.getFluidState().isEmpty() && (st.getFluidState().is(FluidTags.LAVA) || (c >= 0 && c <= 3 && r >= 0 && r <= 4
                            && d >= 0 && d <= 2))) {
                        return Double.MAX_VALUE;
                    }
                }
            }
        }
        return cost;
    }
}
