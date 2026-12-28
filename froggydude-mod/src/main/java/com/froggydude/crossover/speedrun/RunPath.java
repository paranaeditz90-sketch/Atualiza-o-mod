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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * (v0.7.107) O caminho do Lookout3D quando ele joga, só com o que o jogador faz (LM 14/12: "Só o que um jogador
 * faz"): andar, subir 1 bloco pulando, descer, cair até 3 blocos, nadar, cavar o que está na frente (o tempo de quebra
 * entra no custo) e subir pondo bloco embaixo de si. Nada de atravessar parede nem pular mais alto que o jogador.
 *
 * <p>(etapa 3, o Nether) A ponte: agachado na beira, põe um bloco do lado do que está pisando (sobre o buraco, a lava,
 * a água) e anda pra cima dele, bloco por bloco. Quantos blocos dá pra pôr (a ponte e a torre) depende do que ele tem
 * ({@link Costs#blocks()}). Lava encostando no corpo custa mais (um passo em falso e cai; ela escorre).</p>
 *
 * Os pés de cada passo são um bloco; o corpo ocupa ele e o de cima. Pedaço de mundo não carregado conta como parede
 * (nunca carrega mundo pra pensar).
 */
final class RunPath {

    static final int WALK = 0, UP = 1, DOWN = 2, DROP = 3, PILLAR = 4, BRIDGE = 5;
    static final double INF = 1.0E9D;
    /** Ticks pra andar um bloco (o jogador anda ~4,3 blocos/s). */
    private static final double STEP = 4.6D;

    record Step(BlockPos feet, int kind, BlockPos from) {
    }

    interface Goal {
        boolean done(BlockPos feet);

        double h(BlockPos feet);
    }

    interface Costs {
        /** Ticks pra quebrar esse bloco com a melhor ferramenta (INF = não dá ou não deve). */
        double breakTicks(BlockPos pos, BlockState st);

        /** Quantos blocos ele tem pra pôr embaixo de si (terra, pedregulho, netherrack...): a torre e a ponte. */
        int blocks();

        /** Um lugar onde ele já travou agora há pouco (o caminho novo passa por outro lado). */
        default boolean avoid(BlockPos feet) {
            return false;
        }

        /** Um lugar que dá pra passar mas não vale a pena (a caverna, na viagem por cima da terra): quanto custa a mais. */
        default double extra(BlockPos feet) {
            return 0D;
        }

        /** Anda na diagonal também (a viagem por cima da terra): sem ela o morro de lado virava uma escada em zigue-zague. */
        default boolean diagonal() {
            return false;
        }

        /** Quanto a mais custa subir 1 bloco (além do passo). */
        default double climb() {
            return 2D;
        }

        /** De quantos blocos ele pode cair (sem cavar: o buraco, o barranco). O jogador, 3 (mais machuca). */
        default int maxDrop() {
            return 3;
        }
    }

    final List<Step> steps;
    /** Chegou mesmo (false = só o mais perto que deu dentro do limite). */
    final boolean complete;

    private RunPath(List<Step> steps, boolean complete) {
        this.steps = steps;
        this.complete = complete;
    }

    private static final class Node {
        final BlockPos pos;
        Node parent;
        int kind;
        /** Quantos blocos o caminho até aqui pôs (a ponte e a torre gastam do que ele tem). */
        int placed;
        double g;
        final double h;
        boolean closed;

        Node(BlockPos pos, double h) {
            this.pos = pos;
            this.h = h;
        }
    }

    /** Uma entrada da fila: o nó com o custo de quando entrou (achou caminho melhor = entra de novo; a velha é pulada). */
    private record Open(Node node, double f) {
    }

    @Nullable
    static RunPath find(Level level, BlockPos start, Goal goal, Costs costs, int maxNodes) {
        return find(level, start, goal, costs, maxNodes, 1D);
    }

    /**
     * hWeight > 1: a busca "gulosa" (vai mais direto pro destino e chega mais longe com os mesmos nós, aceitando um caminho
     * um pouco pior): a viagem longa no Nether.
     */
    @Nullable
    static RunPath find(Level level, BlockPos start, Goal goal, Costs costs, int maxNodes, double hWeight) {
        Map<Long, Node> nodes = new HashMap<>();
        PriorityQueue<Open> open = new PriorityQueue<>((a, b) -> Double.compare(a.f(), b.f()));
        Node first = new Node(start.immutable(), goal.h(start));
        nodes.put(start.asLong(), first);
        open.add(new Open(first, first.h * hWeight));
        Node best = first;
        int expanded = 0;
        Search s = new Search(level, costs);
        while (!open.isEmpty() && expanded < maxNodes) {
            Open o = open.poll();
            Node n = o.node();
            if (n.closed || o.f() > n.g + n.h * hWeight + 1.0E-9D) continue; // já visto ou entrada velha
            n.closed = true;
            expanded++;
            if (goal.done(n.pos)) return build(n, true);
            if (n.h < best.h || (n.h == best.h && n.g < best.g)) best = n;
            s.expand(n.pos, n.kind, costs.blocks() - n.placed, (pos, kind, cost) -> {
                if (costs.avoid(pos)) return;
                double g = n.g + cost + costs.extra(pos);
                Node m = nodes.get(pos.asLong());
                if (m == null) {
                    m = new Node(pos, goal.h(pos));
                    nodes.put(pos.asLong(), m);
                } else if (m.closed || g >= m.g) {
                    return;
                }
                m.g = g;
                m.parent = n;
                m.kind = kind;
                m.placed = n.placed + (kind == PILLAR || kind == BRIDGE ? 1 : 0);
                open.add(new Open(m, g + m.h * hWeight));
            });
        }
        return best == first ? null : build(best, false);
    }

    private static RunPath build(Node end, boolean complete) {
        List<Step> out = new ArrayList<>();
        for (Node n = end; n.parent != null; n = n.parent) out.add(new Step(n.pos, n.kind, n.parent.pos));
        Collections.reverse(out);
        return new RunPath(out, complete);
    }

    private interface Sink {
        void add(BlockPos pos, int kind, double cost);
    }

    /** As contas de um passo (com cache dos blocos lidos nesta busca). */
    private static final class Search {
        private final Level level;
        private final Costs costs;
        private final Map<Long, BlockState> cache = new HashMap<>();

        Search(Level level, Costs costs) {
            this.level = level;
            this.costs = costs;
        }

        @Nullable
        BlockState state(BlockPos p) {
            long k = p.asLong();
            BlockState st = cache.get(k);
            if (st == null) {
                if (!level.isLoaded(p) || level.isOutsideBuildHeight(p)) return null;
                st = level.getBlockState(p);
                cache.put(k, st);
            }
            return st;
        }

        boolean passable(BlockPos p) {
            BlockState st = state(p);
            return st != null && RunPath.passable(level, p, st);
        }

        boolean standable(BlockPos below) {
            BlockState st = state(below);
            return st != null && RunPath.standable(level, below, st);
        }

        boolean water(BlockPos p) {
            BlockState st = state(p);
            return st != null && st.getFluidState().is(FluidTags.WATER);
        }

        boolean lava(BlockPos p) {
            BlockState st = state(p);
            return st != null && st.getFluidState().is(FluidTags.LAVA);
        }

        /**
         * Lava encostando nos pés ou na cabeça custa mais (ela escorre; um empurrão e ele cai dentro); lava logo acima da
         * cabeça (escorrendo pra baixo) nunca. Andar na beira (um lado sem chão até 3 blocos pra baixo: a mureta da ponte
         * da fortaleza, o penhasco) também custa mais: ele anda pelo meio, como o jogador (na mureta de 1 bloco do
         * cruzamento das pontes ele caía 30 blocos no mar de lava).
         */
        double lavaRisk(BlockPos feet) {
            if (lava(feet.above(2))) return INF;
            double r = 0D;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = feet.relative(d);
                if (lava(n)) r += 12D;
                if (lava(n.above())) r += 12D;
                if (openSide(n)) r += 12D;
            }
            return r;
        }

        /** Esse lado é o vazio: dá pra pisar ali e não tem chão (nem água) até 3 blocos pra baixo. */
        private boolean openSide(BlockPos n) {
            if (!passable(n) || water(n)) return false;
            for (int k = 1; k <= 3; k++) {
                BlockPos q = n.below(k);
                BlockState st = state(q);
                if (st == null || st.getFluidState().is(FluidTags.WATER)) return false; // não carregado; água segura a queda
                if (st.getFluidState().is(FluidTags.LAVA)) return true;
                if (!st.getCollisionShape(level, q).isEmpty()) return false;
            }
            return true;
        }

        /** Ticks pra deixar esse espaço livre pro corpo (0 se já está; INF se não dá). */
        double clear(BlockPos p) {
            return clear(p, false);
        }

        /** afloat: boiando na água funda (sem chão, o jogo quebra 5 vezes mais devagar: nada até uma saída sem cavar). */
        double clear(BlockPos p, boolean afloat) {
            BlockState st = state(p);
            if (st == null) return INF;
            if (RunPath.passable(level, p, st)) return st.getFluidState().is(FluidTags.WATER) ? 2D : 0D;
            if (!st.getFluidState().isEmpty()) return INF;
            boolean wet = false;
            for (Direction d : Direction.values()) {
                BlockState n = state(p.relative(d));
                if (n == null || n.getFluidState().is(FluidTags.LAVA)) return INF; // abrir lava: nunca
                if (d != Direction.DOWN && n.getFluidState().is(FluidTags.WATER)) wet = true;
            }
            double t = costs.breakTicks(p, st);
            if (t >= INF) return INF;
            if (afloat) t *= 5D;
            // abrir a parede de um lago alaga o túnel (e ele boia sem conseguir descer): evita quando dá (o custo de uns
            // 3 s a mais por bloco; muito mais que isso a busca desistia antes de achar caminho perto da água)
            if (wet) t += 60D;
            BlockState up = state(p.above());
            if (up != null && up.getBlock() instanceof FallingBlock) t += 30D; // areia/cascalho caindo na cara
            return t;
        }

        /**
         * Um passo na diagonal (plano, subindo ou descendo 1), só com tudo aberto: os dois lados livres (o corpo passa raspando
         * na quina), nada pra cavar, chão embaixo de pelo menos um dos lados, sem água nem lava perto.
         */
        private void diagonal(BlockPos a, BlockPos s1, BlockPos s2, BlockPos b, Sink out) {
            if (!passable(s1) || !passable(s2) || !passable(s1.above()) || !passable(s2.above()) || !passable(b.above())) return;
            if (water(b) || water(s1) || water(s2)) return;
            if (!standable(s1.below()) && !standable(s2.below())) return;
            if (passable(b)) {
                if (standable(b.below())) {
                    double risk = lavaRisk(b);
                    if (risk < INF) out.add(b.immutable(), WALK, STEP * 1.42D + risk);
                    return;
                }
                BlockPos d = b.below();
                if (passable(d) && !water(d) && standable(d.below())) {
                    double risk = lavaRisk(d);
                    if (risk < INF) out.add(d.immutable(), DOWN, STEP * 1.42D + 1D + risk);
                }
                return;
            }
            BlockState step = state(b);
            BlockPos u = b.above();
            if (step == null || !RunPath.standable(level, b, step) || !passable(u.above()) || !passable(a.above(2))
                    || !passable(s1.above(2)) || !passable(s2.above(2))) return;
            double risk = lavaRisk(u);
            if (risk < INF) out.add(u.immutable(), UP, STEP * 1.42D + costs.climb() + risk);
        }

        /** Debaixo d'água (pés e cabeça): ele boia, não fica aí (o corpo sobe sozinho até a superfície). */
        boolean submerged(BlockPos p) {
            return water(p) && water(p.above());
        }

        /**
         * Os passos daqui. arrivedBy = como chegou aqui (chegou pela torre ou pela ponte: o chão é o bloco que ele vai
         * pôr, que ainda não está lá); blocksLeft = quantos blocos ainda tem pra pôr.
         */
        void expand(BlockPos a, int arrivedBy, int blocksLeft, Sink out) {
            boolean inWater = water(a);
            // mergulhado: a única coisa que acontece é subir (ele boia)
            if (submerged(a)) {
                out.add(a.above().immutable(), UP, STEP + 2D);
                return;
            }
            boolean floor = arrivedBy == PILLAR || arrivedBy == BRIDGE || standable(a.below());
            boolean afloat = inWater && !floor;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos b0 = a.relative(dir);
                // reto (na água, nadando na superfície)
                boolean ground = standable(b0.below());
                if ((ground || water(b0)) && !submerged(b0)) {
                    double c = clear(b0, afloat) + clear(b0.above(), afloat) + lavaRisk(b0);
                    if (c < INF) out.add(b0.immutable(), WALK, STEP + c + (water(b0) ? 4D : 0D));
                }
                // a ponte: sem chão na frente (buraco, lava, água), agachado na beira põe um bloco e anda
                if (!ground && !inWater && floor && blocksLeft > 0 && !water(b0)) {
                    BlockState gap = state(b0.below());
                    if (gap != null && gap.canBeReplaced()) {
                        double c = clear(b0) + clear(b0.above()) + lavaRisk(b0);
                        boolean lavaUnder = lava(b0.below()) || lava(b0.below(2));
                        if (c < INF) out.add(b0.immutable(), BRIDGE, STEP * 2D + 8D + c + (lavaUnder ? 6D : 0D));
                    }
                }
                // subir 1 (pula): o bloco da frente é o degrau
                BlockState step = state(b0);
                if (step != null && !RunPath.passable(level, b0, step) && RunPath.standable(level, b0, step)) {
                    BlockPos b1 = b0.above();
                    double c = clear(a.above(2), afloat) + clear(b1, afloat) + clear(b1.above(), afloat) + lavaRisk(b1);
                    if (c < INF) out.add(b1.immutable(), UP, STEP + costs.climb() + c);
                } else if (inWater && water(b0.above()) && !submerged(b0.above())) {
                    out.add(b0.above().immutable(), UP, STEP + 6D);
                }
                // dentro d'água ele não desce (boia): sai da água pra cavar ou cair (era assim que ele ficava parado no
                // meio do lago tentando chegar no fundo)
                if (inWater) continue;
                // descer 1 (cavando o que estiver no caminho: a escada pra baixo)
                BlockPos bd = b0.below();
                if (standable(bd.below()) && !submerged(bd)) {
                    double c = clear(b0.above()) + clear(b0) + clear(bd) + lavaRisk(bd);
                    if (c < INF) out.add(bd.immutable(), DOWN, STEP + 1D + c);
                }
                // cair 2 ou 3 (sem cavar: só se o buraco já está lá)
                if (!standable(b0.below()) && passable(b0) && passable(b0.above())) {
                    for (int k = 1; k <= costs.maxDrop(); k++) {
                        BlockPos t = b0.below(k);
                        if (!passable(t)) break;
                        if (k >= 2 && standable(t.below()) && !submerged(t)) {
                            double risk = lavaRisk(t);
                            if (risk < INF) out.add(t.immutable(), DROP, STEP + 2D + k + risk);
                            break;
                        }
                    }
                }
            }
            if (floor && !inWater && costs.diagonal()) {
                for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) diagonal(a, a.offset(dx, 0, 0), a.offset(0, 0, dz), a.offset(dx, 0, dz), out);
            }
            // cavar o bloco embaixo dos pés e descer (no chão logo abaixo, ou caindo até 3 na caverna de baixo): era o
            // que faltava pra ele voltar da superfície pra caverna quando não dá pra fazer escada até lá
            // (o bloco que ele acabou de pôr pra subir ou atravessar ele não cava)
            if (!inWater && arrivedBy != PILLAR && arrivedBy != BRIDGE) {
                BlockPos under = a.below();
                double c = clear(under);
                if (c > 0D && c < INF) {
                    if (standable(under.below()) && !submerged(under)) {
                        double risk = lavaRisk(under);
                        if (risk < INF) out.add(under.immutable(), DOWN, STEP + 1D + c + risk);
                    } else if (passable(under.below())) {
                        for (int k = 2; k <= Math.max(4, costs.maxDrop() + 1); k++) {
                            BlockPos t = a.below(k);
                            if (!passable(t)) break;
                            if (standable(t.below()) && !submerged(t)) {
                                double risk = lavaRisk(t);
                                if (risk < INF) out.add(t.immutable(), DROP, STEP + 3D + k + c + risk);
                                break;
                            }
                        }
                    }
                }
            }
            // subir pondo bloco embaixo (agachado, como o jogador)
            if (blocksLeft > 0 && !inWater && floor) {
                double c = clear(a.above(2)) + lavaRisk(a.above());
                if (c < INF) out.add(a.above().immutable(), PILLAR, 10D + c);
            }
        }
    }

    static boolean passable(Level level, BlockPos p, BlockState st) {
        if (st.getFluidState().is(FluidTags.LAVA)) return false;
        // no End o fogo é só o das camas dele, e o corpo dele não queima: passa por cima (senão a luta com o dragão virava labirinto)
        if (st.is(Blocks.FIRE) && level.dimension() != Level.END || st.is(Blocks.SOUL_FIRE) || st.is(Blocks.COBWEB) || st.is(Blocks.SWEET_BERRY_BUSH)
                || st.is(Blocks.POWDER_SNOW) || st.is(Blocks.WITHER_ROSE)) return false;
        return st.getCollisionShape(level, p).isEmpty();
    }

    static boolean standable(Level level, BlockPos below, BlockState st) {
        if (st.is(Blocks.MAGMA_BLOCK) || st.is(Blocks.CACTUS) || st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE)) {
            return false;
        }
        var shape = st.getCollisionShape(level, below);
        if (shape.isEmpty()) return false;
        // cerca, muro, portão: 1,5 de altura; o pulo do jogador não sobe isso (ele travava pulando contra a cerca)
        return shape.max(Direction.Axis.Y) <= 1.0D;
    }
}
