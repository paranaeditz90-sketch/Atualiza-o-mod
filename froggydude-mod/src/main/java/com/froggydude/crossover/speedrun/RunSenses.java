/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import com.froggydude.entity.FroggydudeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Predicate;

/**
 * (v0.7.107) O que o Lookout3D sabe do mundo quando joga: só o que ele VIU. A cada tick saem uns raios dos olhos dele,
 * dentro do campo de visão (pra onde a cabeça aponta); o que um raio acerta primeiro é o que ele vê (folha na frente
 * esconde o tronco; minério dentro da pedra ele não sabe que existe). O LM (14/12) não queria o "raio-X" da IA do
 * PlayerEngine, que quebrava coisa fora da vista.
 *
 * <p>(v0.7.108, LM 16/12: "Sistema para detectar mobs, sons") Os olhos também veem criaturas: dentro do campo de
 * visão, com a linha de visão livre (vidro deixa ver, folha não) e mais perto no escuro (a aranha, de olho aceso, ele vê
 * de longe), e entendem o que cada uma faz (vindo nele, mirando o arco, inflando). Os ouvidos (os eventos de som em
 * {@link LookoutRunner}) dizem o que cada som parece ser. Tudo vai pra {@link RunMemory}. Minério de carvão e de ferro e
 * a lava que ele vê também ficam lembrados (a fase 2 e o perigo).</p>
 */
final class RunSenses {

    /** O que interessa pra ele lembrar. */
    enum Kind {
        LOG("madeira"), STONE("pedra"), COAL("carvão"), IRON("ferro"), LAVA("lava"),
        // (etapa 2: o portal do Nether)
        DIAMOND("diamante"), GRAVEL("cascalho"), WATER("água"), OBSIDIAN("obsidiana"),
        // (etapa 3: a fortaleza do Nether e a gaiola do blaze)
        NETHER_BRICK("tijolo do Nether"), SPAWNER("gaiola de monstro"),
        // (etapa 4c: a sala do portal do End)
        END_FRAME("moldura do portal do End");

        final String label;

        Kind(String label) {
            this.label = label;
        }
    }

    private static final int MAX_PER_KIND = 160;
    /**
     * O tijolo da fortaleza ele lembra muito mais (a fortaleza tem pontes pra todo lado): com 160, o tijolo da ponte do
     * outro lado (visto uma vez) era o primeiro a ser esquecido e ele ficava rondando só a ponte onde estava.
     */
    private static final int MAX_BRICKS = 1600;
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
        if (st.is(BlockTags.COAL_ORES)) return Kind.COAL;
        if (st.is(BlockTags.IRON_ORES)) return Kind.IRON;
        if (st.getFluidState().is(FluidTags.LAVA)) return Kind.LAVA;
        if (st.is(BlockTags.DIAMOND_ORES)) return Kind.DIAMOND;
        if (st.is(Blocks.GRAVEL)) return Kind.GRAVEL;
        if (st.is(Blocks.OBSIDIAN)) return Kind.OBSIDIAN;
        if (st.getFluidState().is(FluidTags.WATER) && st.getFluidState().isSource()) return Kind.WATER;
        if (st.is(Blocks.NETHER_BRICKS) || st.is(Blocks.NETHER_BRICK_FENCE) || st.is(Blocks.NETHER_BRICK_STAIRS)) {
            return Kind.NETHER_BRICK;
        }
        if (st.is(Blocks.SPAWNER)) return Kind.SPAWNER;
        if (st.is(Blocks.END_PORTAL_FRAME)) return Kind.END_FRAME;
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
            // a lava para o olhar (ele vê e lembra); a água não (dá pra ver o fundo, e com a cabeça na água ele ainda vê)
            BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, body) {
                @Override
                public net.minecraft.world.phys.shapes.VoxelShape getFluidShape(net.minecraft.world.level.material.FluidState fs,
                        net.minecraft.world.level.BlockGetter g, BlockPos pos) {
                    return fs.is(FluidTags.LAVA) ? fs.getShape(g, pos) : net.minecraft.world.phys.shapes.Shapes.empty();
                }
            });
            if (hit.getType() == HitResult.Type.MISS) continue;
            BlockPos pos = hit.getBlockPos();
            Kind k = classify(level.getBlockState(pos));
            if (k != null) remember(k, pos, now);
            if (i % 3 == 0) { // a superfície da água (pra encher o balde)
                BlockHitResult wh = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, body));
                if (wh.getType() != HitResult.Type.MISS && classify(level.getBlockState(wh.getBlockPos())) == Kind.WATER) {
                    remember(Kind.WATER, wh.getBlockPos(), now);
                }
            }
        }
    }

    /**
     * A gaiola de monstro chama atenção (o bicho girando dentro, o fogo em volta): no campo de visão e sem nada na frente,
     * até 40 blocos, ele vê, como vê uma criatura (com os raios espalhados, um bloco só a 15 blocos escapava fácil; da
     * ponte, o jogador vê o trono da gaiola do outro lado da fortaleza).
     */
    void lookForSpawners(Mob body) {
        Level level = body.level();
        Vec3 eye = body.getEyePosition();
        float yaw = body.getYHeadRot(), pitch = body.getXRot();
        int cx = body.getBlockX() >> 4, cz = body.getBlockZ() >> 4;
        long now = level.getGameTime();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (!level.hasChunk(cx + dx, cz + dz)) continue;
                for (net.minecraft.world.level.block.entity.BlockEntity be : level.getChunk(cx + dx, cz + dz).getBlockEntities().values()) {
                    if (!(be instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity)) continue;
                    BlockPos sp = be.getBlockPos();
                    Vec3 c = Vec3.atCenterOf(sp);
                    if (eye.distanceToSqr(c) > 40D * 40D || !inView(eye, yaw, pitch, c)) continue;
                    // (a cerca e o degrau colados na gaiola não tapam: dá pra ver por entre a cerca)
                    BlockHitResult hit = level.clip(new ClipContext(eye, c, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, body));
                    if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().distSqr(sp) <= 3D) remember(Kind.SPAWNER, sp, now);
                }
            }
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
        int max = k == Kind.NETHER_BRICK ? MAX_BRICKS : MAX_PER_KIND;
        if (m.size() <= max) return;
        if (max <= MAX_PER_KIND) {
            long oldestKey = 0L, oldest = Long.MAX_VALUE;
            for (Map.Entry<Long, Long> e : m.entrySet()) {
                if (e.getValue() < oldest) {
                    oldest = e.getValue();
                    oldestKey = e.getKey();
                }
            }
            m.remove(oldestKey);
            return;
        }
        // a lista grande: esquece de uma vez o oitavo mais velho, contado (com vários do mesmo tick, "mais velho que o
        // corte" podia não tirar nenhum e a lista crescer sem fim)
        java.util.List<Map.Entry<Long, Long>> all = new java.util.ArrayList<>(m.entrySet());
        all.sort(Map.Entry.comparingByValue());
        int drop = Math.max(1, all.size() / 8);
        long[] keys = new long[drop];
        for (int i = 0; i < drop; i++) keys[i] = all.get(i).getKey();
        for (long key : keys) m.remove(key);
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

    /** Tudo o que ele lembra desse tipo perto de um ponto (a lagoa de lava inteira, pra largar de uma vez). */
    java.util.List<BlockPos> knownNear(Kind k, BlockPos center, double radius) {
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        double r2 = radius * radius;
        for (long key : seen.get(k).keySet()) {
            BlockPos p = BlockPos.of(key);
            if (p.distSqr(center) <= r2) out.add(p);
        }
        return out;
    }

    // ------------------------------------------------------------------ ver criaturas

    /** Até onde ele vê uma criatura (no claro). */
    static final double SEE_RANGE = 48D; // (era 32: o Nether a 40 e o enderman a 28 não valiam acima de 32)

    /**
     * Olha as criaturas em volta: só as que estão no campo de visão (pra onde a cabeça aponta), com a linha de visão
     * livre e perto o bastante pra luz que tem lá; a que encosta nele (até ~1,8 bloco) ele sente mesmo atrás.
     */
    static void watch(Mob body, RunMemory mem, long now) {
        Level level = body.level();
        Vec3 eye = body.getEyePosition();
        float yaw = body.getYHeadRot(), pitch = body.getXRot();
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(SEE_RANGE),
                x -> x != body && x.isAlive())) {
            if (e.isInvisible() || (e instanceof Player p && p.isSpectator())) continue;
            Vec3 c = e.position().add(0D, e.getBbHeight() * 0.6D, 0D);
            double d = eye.distanceTo(c);
            if (d > SEE_RANGE) continue;
            if (d > 1.8D) {
                if (!inView(eye, yaw, pitch, c) && !inView(eye, yaw, pitch, e.getEyePosition())) continue;
                if (d > sightRange(level, e)) continue;
                if (!visible(level, eye, e, c, body)) continue;
            }
            mem.saw(e, now, doing(e, body));
        }
    }

    /** Dentro do campo de visão (o mesmo dos blocos). */
    static boolean inView(Vec3 eye, float yaw, float pitch, Vec3 p) {
        double dx = p.x - eye.x, dy = p.y - eye.y, dz = p.z - eye.z;
        float y = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
        float pt = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG));
        return Math.abs(Mth.wrapDegrees(y - yaw)) <= HALF_YAW && Math.abs(pt - pitch) <= HALF_PITCH + 10F;
    }

    /**
     * No escuro ele vê de perto; aceso, pegando fogo ou a aranha (os olhos brilham) de longe. O blaze e o cubo de magma
     * brilham (de longe); no Nether a luz de fundo deixa ver uns 20 blocos mesmo no escuro (no jogo dá pra ver o piglin
     * zumbi longe lá).
     */
    static double sightRange(Level level, LivingEntity e) {
        if (e.isCurrentlyGlowing() || e.isOnFire() || e instanceof Blaze || e instanceof MagmaCube) return SEE_RANGE;
        int light = level.getMaxLocalRawBrightness(e.blockPosition());
        double r = 6D + 26D * light / 15D;
        if (e instanceof Spider) r = Math.max(r, 20D);
        // a ovelha (branca, no campo) de dia se vê de longe: no teste das camas ele andou 3 min por planície sem ver
        // nenhuma a mais de 32 blocos (o jogador, de dia, vê até onde o mundo aparece)
        if (e instanceof net.minecraft.world.entity.animal.Sheep && light >= 12) r = SEE_RANGE;
        // o enderman é alto e preto com os olhos roxos: de noite, no escuro, o jogador vê de longe
        if (e instanceof net.minecraft.world.entity.monster.EnderMan) r = Math.max(r, 28D);
        // o Nether tem a luz do ambiente (o jogador vê até a neblina, uns 40 blocos): no teste ele só via enderman a 20 e
        // passava por eles na floresta distorcida
        if (level.dimensionType().ambientLight() > 0F) r = Math.max(r, 40D);
        return r;
    }

    /**
     * Dá pra ver um pedaço dela? O jogador vê o enderman pela perna ou pelo ombro, no vão entre dois fungos: além da
     * cabeça e do meio do corpo, o alto, a perna e os dois lados (no teste ele não via nenhum dos 2 a 4 enderman a menos
     * de 40 blocos na floresta distorcida: a linha até a cabeça e até o meio passava pelo fungo).
     */
    static boolean visible(Level level, Vec3 eye, LivingEntity e, Vec3 mid, Entity self) {
        if (clear(level, eye, e.getEyePosition(), self) || clear(level, eye, mid, self)) return true;
        double h = e.getBbHeight(), w = e.getBbWidth() * 0.45D;
        Vec3 base = e.position();
        Vec3 side = new Vec3(mid.z - eye.z, 0D, eye.x - mid.x);
        side = side.lengthSqr() < 1.0E-6D ? Vec3.ZERO : side.normalize().scale(w);
        Vec3[] pts = {base.add(0D, h * 0.95D, 0D), base.add(0D, h * 0.2D, 0D), mid.add(side), mid.subtract(side)};
        for (Vec3 p : pts) if (clear(level, eye, p, self)) return true;
        return false;
    }

    private static boolean clear(Level level, Vec3 from, Vec3 to, Entity self) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, self)).getType()
                == HitResult.Type.MISS;
    }

    /** O que dá pra ver que ela está fazendo. */
    static String doing(LivingEntity e, Mob body) {
        if (e instanceof Creeper c && c.getSwellDir() > 0) return "inflando";
        if (e instanceof AbstractSkeleton s && s.isUsingItem()) return "mirando o arco";
        if (e instanceof EnderMan en && en.isCreepy()) return "bravo";
        if (e instanceof Mob m && m.getTarget() == body) return "vindo em mim";
        if (e instanceof Player) return "";
        Vec3 v = e.getDeltaMovement();
        if (v.horizontalDistanceSqr() > 4.0E-4D) {
            Vec3 to = body.position().subtract(e.position());
            return v.x * to.x + v.z * to.z > 0D ? "chegando" : "andando";
        }
        return "parado";
    }

    static boolean hostile(LivingEntity e) {
        return e instanceof Enemy;
    }

    static boolean animal(LivingEntity e) {
        return e instanceof Animal;
    }

    private static final Map<EntityType<?>, String> NAMES = new HashMap<>();

    static {
        NAMES.put(EntityType.ZOMBIE, "zumbi");
        NAMES.put(EntityType.HUSK, "zumbi do deserto");
        NAMES.put(EntityType.DROWNED, "afogado");
        NAMES.put(EntityType.ZOMBIE_VILLAGER, "aldeão zumbi");
        NAMES.put(EntityType.SKELETON, "esqueleto");
        NAMES.put(EntityType.STRAY, "esqueleto do gelo");
        NAMES.put(EntityType.CREEPER, "creeper");
        NAMES.put(EntityType.SPIDER, "aranha");
        NAMES.put(EntityType.CAVE_SPIDER, "aranha da caverna");
        NAMES.put(EntityType.ENDERMAN, "enderman");
        NAMES.put(EntityType.WITCH, "bruxa");
        NAMES.put(EntityType.SLIME, "slime");
        NAMES.put(EntityType.PHANTOM, "phantom");
        NAMES.put(EntityType.COW, "vaca");
        NAMES.put(EntityType.PIG, "porco");
        NAMES.put(EntityType.SHEEP, "ovelha");
        NAMES.put(EntityType.CHICKEN, "galinha");
        NAMES.put(EntityType.RABBIT, "coelho");
        NAMES.put(EntityType.HORSE, "cavalo");
        NAMES.put(EntityType.VILLAGER, "aldeão");
        NAMES.put(EntityType.IRON_GOLEM, "golem de ferro");
        NAMES.put(EntityType.WOLF, "lobo");
        NAMES.put(EntityType.BAT, "morcego");
        NAMES.put(EntityType.SQUID, "lula");
        NAMES.put(EntityType.BLAZE, "blaze");
        NAMES.put(EntityType.WITHER_SKELETON, "esqueleto wither");
        NAMES.put(EntityType.ZOMBIFIED_PIGLIN, "piglin zumbi");
        NAMES.put(EntityType.PIGLIN, "piglin");
        NAMES.put(EntityType.PIGLIN_BRUTE, "piglin bruto");
        NAMES.put(EntityType.GHAST, "ghast");
        NAMES.put(EntityType.MAGMA_CUBE, "cubo de magma");
        NAMES.put(EntityType.HOGLIN, "hoglin");
        NAMES.put(EntityType.STRIDER, "lavagante");
    }

    /** O nome que ele dá (em português; jogador pelo nome). */
    static String nameOf(LivingEntity e) {
        if (e instanceof Player p) return p.getGameProfile().getName();
        if (e instanceof FroggydudeEntity) return "FroggyDude";
        String n = NAMES.get(e.getType());
        return n != null ? n : e.getType().getDescription().getString().toLowerCase(java.util.Locale.ROOT);
    }

    // ------------------------------------------------------------------ ouvir

    /** O que um som parece ser, pra quem ouve (pelo nome do som e pela categoria dele no jogo). */
    static RunMemory.SoundKind soundKind(@Nullable SoundEvent ev, SoundSource src) {
        String p = ev == null ? "" : ev.getLocation().getPath();
        if (p.equals("entity.creeper.primed")) return RunMemory.SoundKind.FUSE;
        if (p.contains("arrow") || p.endsWith(".shoot")) return RunMemory.SoundKind.ARROW;
        if (p.contains("explode")) return RunMemory.SoundKind.EXPLOSION;
        if (p.startsWith("block.lava")) return RunMemory.SoundKind.LAVA;
        if (src == SoundSource.HOSTILE) return RunMemory.SoundKind.HOSTILE;
        if (src == SoundSource.PLAYERS) return RunMemory.SoundKind.PLAYER;
        if (src == SoundSource.NEUTRAL && p.startsWith("entity.")) return RunMemory.SoundKind.ANIMAL;
        return RunMemory.SoundKind.OTHER;
    }

    /** "chiado de creeper", "passos de zumbi", "arco atirando", "vaca"... */
    static String soundWhat(RunMemory.SoundKind k, @Nullable SoundEvent ev, @Nullable LivingEntity src) {
        String p = ev == null ? "" : ev.getLocation().getPath();
        String who = src != null ? nameOf(src) : k.label;
        return switch (k) {
            case FUSE -> "chiado de creeper";
            case ARROW -> p.contains("hit") ? "flecha batendo" : "arco atirando";
            case EXPLOSION -> "explosão";
            case LAVA -> "lava";
            default -> p.endsWith(".step") ? "passos de " + who : who;
        };
    }
}
