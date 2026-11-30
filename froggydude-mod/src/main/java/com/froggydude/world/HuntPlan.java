/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.world;

import com.froggydude.entity.FroggydudeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * (v0.7.80, LM 29/11: "durante os 45 segundos, o froggydude fica mapeando a área e planejando o melhor jeito possível
 * para assustar/matar os jogadores"; 30/11: o plano é segredo, só no {@code /froggydude pensamento}; à vista ele só
 * encara os jogadores, v0.7.81) O levantamento da contagem do manhunt e o plano que sai dele.
 * <p>
 * <b>Mapear.</b> Enquanto a contagem corre, um pouco por tick (pra não pesar no celular), ele lê o terreno em volta de
 * cada jogador (um disco de 40 blocos, de 4 em 4, do mais perto pro mais longe, e de novo quando o jogador anda):
 * mata fechada, breu, passagem estreita, água, mirante. Embaixo da terra lê as galerias em volta (breu e corredores).
 * Também conta quem bateu nele na contagem.
 * <p>
 * <b>Planejar</b> (na hora de soltar, {@link #decide}): quem caçar primeiro (sozinho longe dos outros, mais fraco, quem
 * bateu nele, mais perto) e o 1º ataque pelo terreno de quem ele escolheu: mata fechada = emboscada; céu aberto =
 * pulo do céu; embaixo da terra = o susto no escuro; senão, perseguição. Os lugares marcados ficam guardados pro resto
 * da caçada.
 * <p>
 * Um manhunt por vez (o do mundo aberto): o estado é estático e zera no começo, no fim e se o servidor mudar.
 */
public final class HuntPlan {

    /** O 1º ataque do plano. */
    public enum Opener {
        EMBOSCADA("emboscada na mata"),
        PULO_DO_CEU("pulo do céu"),
        SUSTO("susto no escuro"),
        PERSEGUICAO("perseguição");

        public final String label;

        Opener(String label) {
            this.label = label;
        }
    }

    /** Os tipos de lugar que ele marca. */
    public enum Kind {
        MATA("mata fechada"),
        BREU("breu"),
        PASSAGEM("passagem estreita"),
        MIRANTE("mirante"),
        AGUA("água");

        public final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    public record Spot(Kind kind, BlockPos pos) {
    }

    /** O plano: quem, como abre e por quê. */
    public record Plan(UUID target, String targetName, Opener opener, String why) {
    }

    /** Raio do disco lido em volta de cada jogador, e o passo da grade. */
    static final int RADIUS = 40;
    static final int STEP = 4;
    /** Células lidas por tick (na superfície; embaixo da terra, metade: cada uma lê várias alturas). */
    static final int BUDGET = 12;
    /** Andou isso do centro da última leitura: lê de novo em volta de onde ele está agora. */
    static final double RECENTER = 16.0D;
    /** No máximo tantos lugares de cada tipo; cheio, o novo entra no lugar do mais longe do centro da leitura. */
    static final int SPOTS_PER_KIND = 24;
    /** Dois lugares do mesmo tipo mais perto que isso contam como um. */
    static final double SPOT_GAP = 6.0D;
    /** (v0.7.84) Na caçada, lugar mais longe que isso de quem ele caça é esquecido (abre vaga pros novos). */
    static final double FORGET = 72.0D;
    /** (v0.7.84) Na caçada, o centro da leitura vai tantos blocos na frente dela (no rumo em que corre). */
    static final double LEAD = 36.0D;

    /** O disco em volta do centro, do mais perto pro mais longe. */
    private static final int[][] CELLS = buildCells();

    /** O que ele leu de cada jogador. */
    static final class Prey {
        final UUID id;
        String name;
        int hits;
        BlockPos center;
        int next;
        boolean underground;
        int cells;
        int forest;
        int open;
        int water;
        int dark;
        int narrow;

        Prey(ServerPlayer p) {
            this.id = p.getUUID();
            this.name = p.getScoreboardName();
            this.center = p.blockPosition();
        }
    }

    private static WeakReference<MinecraftServer> serverRef = new WeakReference<>(null);
    private static final Map<UUID, Prey> PREY = new LinkedHashMap<>();
    private static final Map<Kind, List<Spot>> SPOTS = new EnumMap<>(Kind.class);
    private static boolean surveying;
    private static int turn;
    @Nullable
    private static Plan plan;

    private HuntPlan() {
    }

    // ---------------------------------------------------------------- ciclo

    /** O manhunt começou: zera e começa a mapear. */
    public static void begin(MinecraftServer server) {
        clear();
        serverRef = new WeakReference<>(server);
        surveying = true;
    }

    /** O manhunt acabou (ganhou, perdeu, parou): esquece tudo. */
    public static void clear() {
        PREY.clear();
        SPOTS.clear();
        surveying = false;
        plan = null;
        turn = 0;
    }

    /** Ele está mapeando agora (a contagem do manhunt corre e o levantamento é deste servidor)? */
    public static boolean surveying(MinecraftServer server) {
        if (serverRef.get() != server) {
            if (surveying || plan != null) clear();
            return false;
        }
        return surveying;
    }

    /** Alguém bateu nele na contagem (conta pro "quem caçar primeiro"). */
    public static void provoked(ServerPlayer p) {
        if (!surveying) return;
        prey(p).hits++;
    }

    @Nullable
    public static Plan plan() {
        return plan;
    }

    // ---------------------------------------------------------------- mapear

    /** Um pouco do levantamento (chamado a cada tick da contagem, pelo FroggyDude parado). */
    public static void tick(ServerLevel level, FroggydudeEntity froggy) {
        if (!surveying(level.getServer())) return;
        List<ServerPlayer> runners = runners(level, froggy);
        if (runners.isEmpty()) return;
        ServerPlayer p = runners.get(Math.floorMod(turn++, runners.size()));
        Prey prey = prey(p);
        if (prey.next >= CELLS.length) {
            // terminou a volta: se ele andou, lê de novo em volta de onde está
            if (Math.sqrt(prey.center.distSqr(p.blockPosition())) < RECENTER) return;
            prey.center = p.blockPosition();
            prey.next = 0;
        }
        if (prey.next == 0) prey.underground = underground(level, p);
        readSome(level, prey, prey.underground ? BUDGET / 2 : BUDGET);
    }

    /**
     * (v0.7.84) Depois de solto ele segue lendo o terreno de quem caça, bem devagar (4 pontos por tick), pra ter
     * esconderijo na frente dela no "corta caminho" (FroggyCombatGoal). Correndo, o disco é lido {@link #LEAD} blocos à
     * frente dela, no rumo ({@code vel}, blocos/tick): é lá que ela vai passar. Os lugares que ficaram longe saem.
     */
    public static void trail(ServerLevel level, ServerPlayer target, Vec3 vel) {
        if (serverRef.get() != level.getServer()) {
            // carregou o mundo no meio do manhunt (o mapa não é salvo): recomeça a ler daqui
            clear();
            serverRef = new WeakReference<>(level.getServer());
        }
        Prey prey = prey(target);
        if (prey.next >= CELLS.length) {
            BlockPos lead = target.blockPosition();
            double speed = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            if (speed > 0.1D) lead = BlockPos.containing(target.getX() + vel.x / speed * LEAD, target.getY(), target.getZ() + vel.z / speed * LEAD);
            if (Math.sqrt(prey.center.distSqr(lead)) < RECENTER) return;
            prey.center = lead;
            prey.next = 0;
            BlockPos her = target.blockPosition();
            for (List<Spot> l : SPOTS.values()) l.removeIf(sp -> sp.pos().distSqr(her) > FORGET * FORGET);
        }
        if (prey.next == 0) prey.underground = underground(level, target);
        readSome(level, prey, prey.underground ? 2 : 4);
    }

    /** Lê os próximos {@code budget} pontos do disco em volta do centro dessa pessoa. */
    private static void readSome(ServerLevel level, Prey prey, int budget) {
        for (int i = 0; i < budget && prey.next < CELLS.length; i++, prey.next++) {
            int x = prey.center.getX() + CELLS[prey.next][0];
            int z = prey.center.getZ() + CELLS[prey.next][1];
            if (!level.isLoaded(new BlockPos(x, prey.center.getY(), z))) continue;
            if (prey.underground) readCave(level, prey, x, z);
            else readSurface(level, prey, x, z);
        }
    }

    /** Um quadradinho da superfície: água, mata (folha acima do chão), aberto, breu debaixo da copa, passagem, mirante. */
    private static void readSurface(ServerLevel level, Prey prey, int x, int z) {
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        BlockPos feet = new BlockPos(x, ground, z);
        prey.cells++;
        if (level.getFluidState(feet.below()).is(FluidTags.WATER)) {
            prey.water++;
            mark(Kind.AGUA, feet, prey.center);
            return;
        }
        int canopy = top - ground;
        if (canopy >= 3) {
            prey.forest++;
            mark(Kind.MATA, feet, prey.center);
            if (level.getBrightness(LightLayer.SKY, feet) < 8 && level.getBrightness(LightLayer.BLOCK, feet) < 4) {
                prey.dark++;
                mark(Kind.BREU, feet, prey.center);
            }
        } else {
            prey.open++;
            if (ground - prey.center.getY() >= 8) mark(Kind.MIRANTE, feet, prey.center);
        }
        if (corridor(level, feet)) {
            prey.narrow++;
            mark(Kind.PASSAGEM, feet, prey.center);
        }
    }

    /** Embaixo da terra: as alturas perto da dele, procurando chão com 2 de ar em cima (galeria), no escuro ou estreita. */
    private static void readCave(ServerLevel level, Prey prey, int x, int z) {
        prey.cells++;
        boolean dark = false;
        boolean narrow = false;
        for (int dy = -6; dy <= 6; dy += 2) {
            BlockPos feet = new BlockPos(x, prey.center.getY() + dy, z);
            if (!standable(level, feet)) continue;
            if (!dark && level.getBrightness(LightLayer.BLOCK, feet) <= 3 && level.getBrightness(LightLayer.SKY, feet) == 0) {
                dark = true;
                mark(Kind.BREU, feet, prey.center);
            }
            if (!narrow && corridor(level, feet)) {
                narrow = true;
                mark(Kind.PASSAGEM, feet, prey.center);
            }
            if (dark && narrow) break;
        }
        if (dark) prey.dark++;
        if (narrow) prey.narrow++;
    }

    /** Dá pra ficar em pé aqui: chão firme e 2 blocos livres. */
    private static boolean standable(ServerLevel level, BlockPos feet) {
        return solid(level, feet.below()) && free(level, feet) && free(level, feet.above());
    }

    /** Um corredor de 1 de largura: parede dos dois lados num eixo e livre nos dois lados do outro. */
    private static boolean corridor(ServerLevel level, BlockPos feet) {
        if (!free(level, feet) || !free(level, feet.above())) return false;
        boolean wallsX = solid(level, feet.east()) && solid(level, feet.west());
        boolean wallsZ = solid(level, feet.north()) && solid(level, feet.south());
        boolean openX = free(level, feet.east()) && free(level, feet.west());
        boolean openZ = free(level, feet.north()) && free(level, feet.south());
        return wallsX && openZ || wallsZ && openX;
    }

    private static boolean solid(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        return st.isCollisionShapeFullBlock(level, pos);
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        return st.getCollisionShape(level, pos).isEmpty() && st.getFluidState().isEmpty();
    }

    /** Sem céu em cima e sem luz do céu nos olhos: está numa caverna/mina. */
    static boolean underground(ServerLevel level, ServerPlayer p) {
        BlockPos eye = BlockPos.containing(p.getEyePosition());
        return !level.canSeeSky(eye) && level.getBrightness(LightLayer.SKY, eye) == 0;
    }

    private static void mark(Kind kind, BlockPos pos, BlockPos center) {
        List<Spot> list = SPOTS.computeIfAbsent(kind, k -> new ArrayList<>());
        for (Spot s : list) {
            if (s.pos().distSqr(pos) < SPOT_GAP * SPOT_GAP) return;
        }
        if (list.size() >= SPOTS_PER_KIND) {
            // (v0.7.84) cheio: sai o mais longe do centro da leitura, se o novo estiver mais perto (na caçada ela anda;
            // antes ficavam os 10 primeiros pra sempre e nada na frente dela entrava)
            int far = -1;
            double farD = center.distSqr(pos);
            for (int i = 0; i < list.size(); i++) {
                double d = center.distSqr(list.get(i).pos());
                if (d > farD) {
                    farD = d;
                    far = i;
                }
            }
            if (far < 0) return;
            list.remove(far);
        }
        list.add(new Spot(kind, pos.immutable()));
    }

    // ---------------------------------------------------------------- o que ele marcou

    /** Os lugares marcados (cópia), pro resto da caçada. */
    public static List<Spot> spots() {
        List<Spot> all = new ArrayList<>();
        for (List<Spot> l : SPOTS.values()) all.addAll(l);
        return Collections.unmodifiableList(all);
    }

    /** Pro {@code /froggydude pensamento} enquanto mapeia: o que já achou. */
    public static String progress() {
        return "mapeando a área: " + marked();
    }

    /** Os lugares marcados até agora, por tipo ("mata fechada 10, breu 4"), ou "nada marcado ainda". */
    static String marked() {
        StringBuilder b = new StringBuilder();
        for (Kind k : Kind.values()) {
            List<Spot> l = SPOTS.get(k);
            int n = l == null ? 0 : l.size();
            if (n > 0) b.append(b.length() == 0 ? "" : ", ").append(k.label).append(' ').append(n);
        }
        return b.length() == 0 ? "nada marcado ainda" : b.toString();
    }

    // ---------------------------------------------------------------- planejar

    /**
     * A contagem acabou: escolhe quem caçar primeiro e como abrir. Para de mapear (os lugares ficam). Null se não tem
     * ninguém pra caçar na dimensão dele.
     */
    @Nullable
    public static Plan decide(ServerLevel level, FroggydudeEntity froggy) {
        surveying = false;
        List<ServerPlayer> runners = runners(level, froggy);
        if (runners.isEmpty()) return null;
        ServerPlayer best = null;
        float bestScore = -1F;
        List<String> bestWhy = List.of();
        for (ServerPlayer p : runners) {
            Prey prey = prey(p);
            List<String> why = new ArrayList<>();
            float isolation = 0F;
            if (runners.size() > 1) {
                double nearest = Double.MAX_VALUE;
                for (ServerPlayer o : runners) {
                    if (o != p) nearest = Math.min(nearest, o.distanceTo(p));
                }
                isolation = (float) Math.min(nearest / 48.0D, 1.0D);
                if (nearest >= 24.0D) why.add(String.format(Locale.ROOT, "sozinho, a %.0f blocos dos outros", nearest));
            }
            float armor = Mth.clamp(p.getArmorValue() / 20F, 0F, 1F);
            float life = Mth.clamp(p.getHealth() / Math.max(1F, p.getMaxHealth()), 0F, 1F);
            float weakness = (1F - armor) * 0.6F + (1F - life) * 0.4F;
            if (armor <= 0.1F) why.add("sem armadura");
            if (life < 0.6F) why.add("machucado");
            float provoked = Math.min(prey.hits * 0.35F, 1F);
            if (prey.hits > 0) why.add("bateu " + prey.hits + "x nele");
            double dist = p.distanceTo(froggy);
            float closeness = 1F - (float) Math.min(dist / 96.0D, 1.0D);
            float score = isolation + 0.8F * weakness + 0.9F * provoked + 0.5F * closeness;
            if (best == null || score > bestScore) {
                best = p;
                bestScore = score;
                if (runners.size() == 1) why.add(0, "a única presa");
                else if (why.isEmpty()) why.add("o mais perto");
                bestWhy = why;
            }
        }
        Prey prey = prey(best);
        Opener opener = opener(level, best, prey);
        String terrain = terrainWhy(level, best, prey, opener);
        String why = String.join(", ", bestWhy) + "; abre com " + opener.label + " (" + terrain + "); marcou: " + marked();
        plan = new Plan(best.getUUID(), best.getScoreboardName(), opener, why);
        return plan;
    }

    /** O 1º ataque pelo terreno de quem ele escolheu: a leitura dos 45 s e o lugar exato dela agora. */
    static Opener opener(ServerLevel level, ServerPlayer p, Prey prey) {
        if (underground(level, p)) return Opener.SUSTO;
        float cells = Math.max(1, prey.cells);
        if (forestHere(level, p) || prey.forest / cells >= 0.35F) return Opener.EMBOSCADA;
        if (level.canSeeSky(p.blockPosition().above()) && prey.open / cells >= 0.5F) return Opener.PULO_DO_CEU;
        return Opener.PERSEGUICAO;
    }

    private static String terrainWhy(ServerLevel level, ServerPlayer p, Prey prey, Opener opener) {
        int cells = Math.max(1, prey.cells);
        return switch (opener) {
            case SUSTO -> "embaixo da terra, " + prey.dark + " pontos de breu em volta";
            case EMBOSCADA -> forestHere(level, p) ? "dentro da mata" : Math.round(100F * prey.forest / cells) + "% de mata em volta";
            case PULO_DO_CEU -> Math.round(100F * prey.open / cells) + "% de céu aberto em volta";
            case PERSEGUICAO -> "nada que ajude, " + prey.cells + " pontos lidos";
        };
    }

    /** Ela está no meio da mata agora (copa em cima e em boa parte do quadrado de 9 em volta)? */
    public static boolean forestHere(ServerLevel level, ServerPlayer p) {
        int n = 0;
        int cx = p.getBlockX();
        int cz = p.getBlockZ();
        for (int dx = -4; dx <= 4; dx += 2) {
            for (int dz = -4; dz <= 4; dz += 2) {
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, cx + dx, cz + dz);
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, cx + dx, cz + dz);
                if (top - ground >= 3) n++;
            }
        }
        return n >= 12; // de 25
    }

    // ---------------------------------------------------------------- apoio

    private static Prey prey(ServerPlayer p) {
        Prey prey = PREY.computeIfAbsent(p.getUUID(), id -> new Prey(p));
        prey.name = p.getScoreboardName();
        return prey;
    }

    static List<ServerPlayer> runners(ServerLevel level, FroggydudeEntity froggy) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) {
            if (!p.isAlive() || p.isSpectator() || p.isCreative() || p.level() != froggy.level()) continue;
            out.add(p);
        }
        return out;
    }

    private static int[][] buildCells() {
        List<int[]> cells = new ArrayList<>();
        for (int dx = -RADIUS; dx <= RADIUS; dx += STEP) {
            for (int dz = -RADIUS; dz <= RADIUS; dz += STEP) {
                if (dx * dx + dz * dz <= RADIUS * RADIUS) cells.add(new int[]{dx, dz});
            }
        }
        cells.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
        return cells.toArray(new int[0][]);
    }
}
