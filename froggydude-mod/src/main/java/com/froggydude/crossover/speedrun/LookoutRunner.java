/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ITeleporter;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * (v0.7.107, LM 14-16/12) O Lookout3D jogando como um jogador de verdade, pra zerar o jogo: tudo no NOSSO mod (o mod
 * dele não muda; sem o FroggyDude instalado ele é o de sempre), sem mod extra, mexendo só como o jogador mexe.
 *
 * <p>Fase 1 (esta): madeira -> mesa -> picareta de madeira -> pedra -> picareta de pedra, do jeito que o LM pediu
 * ("parecendo jogador real"; "corre enquanto pula, quebra na mesma velocidade e jeito de olhar pra um bloco que um
 * jogador comum, se agacha pra colocar bloco, entende como funciona o jogo: viu creeper = corre ou bate indo pra trás ou
 * usa escudo"):</p>
 * <ul>
 * <li>só sabe o que viu ({@link RunSenses}); nada de raio-X;</li>
 * <li>olha pro bloco antes de quebrar, mira na face, quebra no tempo do jogador (a ferramenta, a mão, no ar e
 * debaixo d'água mais devagar), com a rachadura, o som e o braço batendo; o que está na frente sai antes;</li>
 * <li>termina o objetivo que começou (só um perigo interrompe; depois ele volta);</li>
 * <li>corre pulando nas retas, agacha pra pôr bloco, sobe pondo bloco embaixo de si, cava em escada pra baixo;</li>
 * <li>pega o que cai no chão, fabrica pelas receitas do jogo (2x2 nas mãos, 3x3 na mesa), põe a mesa no chão e leva
 * ela de volta;</li>
 * <li>monstro perto: bate com a arma esperando a recarga; creeper: bate e recua, foge se ele começar a inflar, ou
 * levanta o escudo; o monstro trata ele como trata o jogador.</li>
 * </ul>
 *
 * <p>Ele mexe o próprio corpo pelos controles de criatura do Minecraft (andar, olhar, pular), como a IA do mod dele
 * faz; a IA dele, parada e sem presa, não briga com isso (LookOutEntity.chase só para a navegação). Cada decisão deixa
 * o motivo em texto ({@link #describe()}).</p>
 *
 * <p>(v0.7.108) Sentidos e memória (LM 16/12: "Sistema para detectar mobs, sons"): ele vê as criaturas no campo de
 * visão e ouve os sons do jogo em volta ({@link RunSenses}, os eventos de som aqui embaixo); o que ouviu e não está vendo
 * faz ele virar a cabeça pra olhar; a briga só conta com o que ele percebeu ({@link RunMemory}): o creeper que chega
 * quieto por trás ele só nota pelos passos ou pelo chiado.</p>
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutRunner implements RunPlan.Doer {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<UUID, LookoutRunner> RUNNERS = new HashMap<>();
    private static final String SAVE_KEY = "froggydude_run";
    /** Alcance da mão (o do jogador no sobrevivência é 4,5 até o bloco). */
    static final double REACH = 4.4D;
    /** Multiplicadores de velocidade que dão a do jogador: anda ~4,3 blocos/s; correndo ~5,6 (+ o pulo da corrida). */
    private static final double WALK = 0.85D, SPRINT = 0.74D;
    /** TESTE: imprime cada pensamento novo (a cena de teste liga). */
    public static boolean verbose;

    // ------------------------------------------------------------------ registro

    /** Começa a jogar (só no servidor). false = já está jogando. */
    public static boolean start(Mob body) {
        if (body.level().isClientSide || RUNNERS.containsKey(body.getUUID())) return false;
        LookoutRunner r = new LookoutRunner(body);
        RUNNERS.put(body.getUUID(), r);
        r.begin();
        return true;
    }

    public static boolean stop(Entity body) {
        LookoutRunner r = RUNNERS.remove(body.getUUID());
        if (r == null) return false;
        r.end(true);
        return true;
    }

    @Nullable
    public static LookoutRunner of(Entity body) {
        return RUNNERS.get(body.getUUID());
    }

    public static boolean running(Entity body) {
        return RUNNERS.containsKey(body.getUUID());
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (RUNNERS.isEmpty()) return;
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide) return;
        LookoutRunner r = RUNNERS.get(e.getUUID());
        if (r == null || r.body != e) return;
        try {
            r.tick();
            r.brakeAtEdge();
        } catch (RuntimeException ex) {
            LOGGER.error("[FroggyDude] Lookout3D jogando: erro, parando", ex);
            RUNNERS.remove(e.getUUID());
            r.end(true);
        }
    }

    /** Volta a jogar quando o pedaço do mundo carrega de novo (ou o mundo abre). */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Mob m)) return;
        CompoundTag tag = m.getPersistentData().getCompound(SAVE_KEY);
        LookoutRunner old = RUNNERS.get(m.getUUID());
        // (etapa 2) atravessou o portal: o jogo cria a cópia do outro lado (mesmo UUID) antes de tirar o corpo velho
        boolean crossed = old != null && old.body != m && old.body.level() != m.level();
        if (tag.getBoolean("On") && (old == null || crossed)) {
            LookoutRunner r = new LookoutRunner(m);
            RUNNERS.put(m.getUUID(), r);
            r.begin();
        }
    }

    /** Saiu do mundo: descarregou (guarda pra continuar) ou sumiu de vez (o mod dele indo embora: deixa cair tudo). */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        LookoutRunner r = RUNNERS.get(event.getEntity().getUUID());
        if (r == null || r.body != event.getEntity()) return;
        RUNNERS.remove(event.getEntity().getUUID());
        Entity.RemovalReason why = event.getEntity().getRemovalReason();
        r.end(why != null && why.shouldDestroy());
    }

    /**
     * Morreu: deixa cair tudo o que tinha, como o jogador (o que está nas mãos é cópia do inventário: sai das mãos
     * antes, senão cairia em dobro; o evento vem antes do jogo soltar o que a criatura segura).
     */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LookoutRunner r = RUNNERS.remove(event.getEntity().getUUID());
        if (r == null) return;
        r.end(true);
    }

    /**
     * (etapa 3) A vara do blaze só cai quando quem mata é jogador (a regra do jogo, pra fazenda de blaze não dar vara).
     * O Lookout3D aqui joga como o jogador: o blaze que morre pela mão dele solta o que soltaria pro jogador (a tabela do
     * próprio jogo, 0 ou 1 vara). Só isso: nada de experiência nem de conquista no nome de ninguém.
     */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (RUNNERS.isEmpty() || !(event.getEntity() instanceof Blaze dead) || event.isRecentlyHit()) return;
        if (!(dead.level() instanceof ServerLevel sl)) return;
        Entity killer = event.getSource().getEntity();
        LookoutRunner r = killer == null ? null : RUNNERS.get(killer.getUUID());
        if (r == null || r.body != killer) return; // um jogador de verdade bateu por último: o jogo já fez a conta
        LootParams params = new LootParams.Builder(sl)
                .withParameter(LootContextParams.THIS_ENTITY, dead)
                .withParameter(LootContextParams.ORIGIN, dead.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, event.getSource())
                .withOptionalParameter(LootContextParams.KILLER_ENTITY, killer)
                .withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, event.getSource().getDirectEntity())
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, FakePlayerFactory.getMinecraft(sl))
                .create(LootContextParamSets.ENTITY);
        int[] rods = {0};
        sl.getServer().getLootData().getLootTable(dead.getLootTable()).getRandomItems(params, dead.getLootTableSeed(), st -> {
            ItemEntity it = new ItemEntity(sl, dead.getX(), dead.getY(), dead.getZ(), st);
            it.setDefaultPickUpDelay();
            event.getDrops().add(it);
            rods[0] += st.getCount();
        });
        if (verbose) System.out.println("[RUN] " + r.age + " matei um blaze: soltou " + rods[0] + " vara(s) em " + dead.blockPosition().toShortString());
    }

    // ------------------------------------------------------------------ os ouvidos (os sons do jogo, no servidor)

    /** Som tocado num ponto (o passo, o gemido e o chiado das criaturas vêm por aqui, no lugar delas). */
    @SubscribeEvent
    public static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (RUNNERS.isEmpty() || event.getLevel().isClientSide || event.getSound() == null) return;
        if (ownVoice(event.getLevel(), event.getSound().value(), event.getPosition(), null)) {
            event.setCanceled(true);
            return;
        }
        hearAll(event.getLevel(), event.getPosition(), event.getSound().value(), event.getSource(), event.getNewVolume(), null, true);
    }

    @SubscribeEvent
    public static void onSoundAt(PlayLevelSoundEvent.AtEntity event) {
        if (RUNNERS.isEmpty() || event.getLevel().isClientSide || event.getSound() == null) return;
        Entity e = event.getEntity();
        if (ownVoice(event.getLevel(), event.getSound().value(), e.position(), e)) {
            event.setCanceled(true);
            return;
        }
        hearAll(event.getLevel(), e.position(), event.getSound().value(), event.getSource(), event.getNewVolume(),
                e instanceof LivingEntity le ? le : null, false);
    }

    /**
     * Os barulhos do próprio Lookout3D (a voz, a risada, o grito do mod dele) enquanto ele joga: ficam mudos (LM 16/12:
     * "Ele solta sons do nada, seria o certo usar esses sons só quando ele quisesse lutar contra o froggydude"). Os sons
     * do jogo (passos, quebrar, pôr bloco) continuam.
     */
    private static boolean ownVoice(Level level, SoundEvent sound, Vec3 pos, @Nullable Entity source) {
        String mod = com.froggydude.crossover.Lookout3DCompat.modId();
        if (mod == null || !mod.equals(sound.getLocation().getNamespace())) return false;
        for (LookoutRunner r : RUNNERS.values()) {
            if (r.level != level) continue;
            if (source == r.body || r.body.getBoundingBox().inflate(1.0D).contains(pos)) {
                voicesMuted++;
                return true;
            }
        }
        return false;
    }

    /** TESTE: quantos barulhos do mod dele ficaram mudos (a cena de teste mostra no log). */
    public static int voicesMuted;

    /** O estrondo da explosão o servidor não toca (é no cliente): vem pelo evento da explosão. */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (RUNNERS.isEmpty() || event.getLevel().isClientSide) return;
        hearKind(event.getLevel(), event.getExplosion().getPosition(), RunMemory.SoundKind.EXPLOSION, "explosão", 4F, null);
    }

    /** O barulho do jogador quebrando bloco (também é tocado só no cliente). */
    @SubscribeEvent
    public static void onBlockBroken(BlockEvent.BreakEvent event) {
        if (RUNNERS.isEmpty() || !(event.getLevel() instanceof Level lv) || lv.isClientSide) return;
        hearKind(lv, Vec3.atCenterOf(event.getPos()), RunMemory.SoundKind.PLAYER, "bloco quebrando", 1F, event.getPlayer());
    }

    private static void hearAll(Level level, Vec3 pos, SoundEvent sound, SoundSource src, float volume,
                                @Nullable LivingEntity source, boolean findSource) {
        RunMemory.SoundKind kind = null;
        for (LookoutRunner r : RUNNERS.values()) {
            if (r.level != level || source == r.body || !r.canHear(pos, volume)) continue;
            if (pos.distanceToSqr(r.body.position()) < 1.0E-4D) continue; // o barulho dele mesmo
            if (kind == null) kind = RunSenses.soundKind(sound, src);
            if (kind == RunMemory.SoundKind.OTHER) return; // bloco, chuva, música: não interessa
            LivingEntity who = source != null || !findSource ? source : sourceAt(level, pos);
            if (who == r.body) continue;
            // sem dono e dentro do corpo dele: é o barulho do próprio Lookout3D (o mod dele toca na altura da cabeça)
            if (who == null && r.body.getBoundingBox().inflate(0.6D).contains(pos)) continue;
            r.memory.heard(who, pos, kind, RunSenses.soundWhat(kind, sound, who), level.getGameTime());
        }
    }

    private static void hearKind(Level level, Vec3 pos, RunMemory.SoundKind kind, String what, float volume,
                                 @Nullable LivingEntity who) {
        for (LookoutRunner r : RUNNERS.values()) {
            if (r.level != level || who == r.body || !r.canHear(pos, volume)) continue;
            r.memory.heard(who, pos, kind, what, level.getGameTime());
        }
    }

    /** Quem fez o barulho que tocou bem no lugar dela (o jogo toca o som da criatura na posição dela). */
    @Nullable
    private static LivingEntity sourceAt(Level level, Vec3 pos) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos, pos).inflate(0.3D))) {
            if (e.position().distanceToSqr(pos) < 1.0E-4D) return e;
        }
        return null;
    }

    /**
     * Dá pra ouvir daqui: o alcance do som no jogo (16 blocos, mais pros sons fortes) e baixinho de longe não (o passo,
     * que é fraco, só de perto).
     */
    private boolean canHear(Vec3 pos, float volume) {
        double range = 16D * Math.max(1F, volume);
        double d = body.getEyePosition().distanceTo(pos);
        if (d > range) return false;
        return Math.min(volume, 1F) * (1D - d / range) >= 0.04D;
    }

    // ------------------------------------------------------------------ estado

    final Mob body;
    final Level level;
    final RunInventory inv = new RunInventory();
    final RunSenses senses = new RunSenses();
    final RunMemory memory = new RunMemory();
    // prestar atenção num som: vira a cabeça pra lá por uns ticks
    private long lastAlarm = Long.MIN_VALUE, lastPlayerGlance = Long.MIN_VALUE / 2, lastGlance = Long.MIN_VALUE / 2;
    private long attendStart;
    private int attend, attendId = -1;
    @Nullable
    private Vec3 attendAt;
    private final RandomSource rng = RandomSource.create();
    private String thought = "acordando";
    @Nullable
    private Objective objective;
    private int pause = 20;
    private int age;
    private float oldStep = 1.1F;
    // o caminho
    @Nullable
    private RunPath path;
    @Nullable
    private Object pathKey;
    private int pathStep, stepTicks, replans, hopWait;
    private float stepBest = Float.MAX_VALUE;
    // quebrar
    @Nullable
    private BlockPos mining;
    private float progress;
    private int soundWait;
    // agachado
    private int sneak;
    // a mesa de trabalho e a fornalha que ele pôs no chão
    @Nullable
    BlockPos table, furnace;
    /** O plano (o que cada coisa precisa; v0.7.108). */
    private final RunPlan plan = new RunPlan(this);
    private final Set<Long> gaveUp = new HashSet<>();
    // juntar o que caiu
    @Nullable
    private BlockPos collectAt;
    private int collectTicks;
    // o que caiu e ficou no chão (ele volta pra pegar): o item que está buscando e os que não deu pra pegar
    private int dropId = -1, dropTicks;
    private final Set<Integer> lostDrops = new HashSet<>();
    // (etapa 2) o portal do Nether: onde está aceso e em que dimensão; o lugar que ele escolheu; a água que ele derramou
    // pra fazer obsidiana e ainda não pegou de volta
    @Nullable
    BlockPos portal;
    @Nullable
    private ResourceKey<Level> portalDim;
    @Nullable
    private RunPortal.Site site;
    @Nullable
    private BlockPos pouredWater;
    // luta
    @Nullable
    private Mob foe;
    private int attackWait, backOff;
    // o monstro que ele não alcança (o blaze no alto da ponte, atrás da cerca): deixa de lado por um tempo
    private final Map<Integer, Long> ignoreFoe = new HashMap<>();
    private int foeTrack = -1, foeStall;
    private double foeBest;
    // (etapa 3) onde fica a fortaleza do Nether (o "instinto"); o netherrack que ele está pegando pra ponte
    @Nullable
    private BlockPos fortressHint;
    private boolean fortressLooked;
    // (etapa 3) o instinto da gaiola do blaze: o pedaço do começo da fortaleza e a gaiola que ele "sente" (com erro)
    @Nullable
    private net.minecraft.world.level.ChunkPos fortressStart;
    @Nullable
    private BlockPos throneFelt;
    private boolean throneLooked;
    @Nullable
    private BlockPos stockAt;
    private int stockWait;
    // olhar em volta
    private float scanFrom;
    private int scanTicks;
    // TESTE: o que ele fez de "jogador" (o log da cena de teste mostra)
    private int hops, sneakPlaces, blocksBroken, hits;
    private boolean fighting;

    private LookoutRunner(Mob body) {
        this.body = body;
        this.level = body.level();
    }

    private void begin() {
        CompoundTag tag = body.getPersistentData().getCompound(SAVE_KEY);
        if (tag.contains("Inv")) {
            inv.load(tag.getCompound("Inv"));
        } else { // começando agora: o que ele já segurava vira dele (vai pro inventário, não some)
            for (EquipmentSlot hand : new EquipmentSlot[] {EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
                ItemStack own = body.getItemBySlot(hand);
                if (!own.isEmpty()) {
                    ItemStack left = inv.add(own.copy());
                    if (!left.isEmpty()) body.spawnAtLocation(left);
                    body.setItemSlot(hand, ItemStack.EMPTY);
                }
            }
        }
        // a mesa e a fornalha ficaram na outra dimensão (atravessou o portal): esquece
        boolean sameDim = !tag.contains("Dim") || tag.getString("Dim").equals(level.dimension().location().toString());
        if (sameDim && tag.contains("Table")) table = BlockPos.of(tag.getLong("Table"));
        if (sameDim && tag.contains("Furnace")) furnace = BlockPos.of(tag.getLong("Furnace"));
        ResourceLocation pd = ResourceLocation.tryParse(tag.getString("PortalDim"));
        if (tag.contains("Portal") && pd != null) {
            portal = BlockPos.of(tag.getLong("Portal"));
            portalDim = ResourceKey.create(Registries.DIMENSION, pd);
        }
        plan.loadDone(tag.getIntArray("Done"));
        if (sameDim && tag.contains("Site")) {
            CompoundTag st = tag.getCompound("Site");
            site = new RunPortal.Site(BlockPos.of(st.getLong("O")), Direction.from3DDataValue(st.getInt("A")),
                    Direction.from3DDataValue(st.getInt("F")));
        }
        oldStep = body.maxUpStep();
        body.setMaxUpStep(0.6F); // degrau de 1 bloco: só pulando, como o jogador (o dele sobe 1,1 andando)
        save();
        if (!sameDim) think("cheguei: " + (inNether() ? "o Nether" : "o mundo normal"));
        else think(tag.contains("Inv") ? "continuando: " + plan.missing() : "começando: vou zerar o jogo");
    }

    /**
     * Parou (comando, morte ou erro, forget = true): as mãos dele só tinham cópias, então saem; tudo o que ele juntou
     * cai no chão, como o jogador que morre (nada some). Saiu do mundo carregado (forget = false): guarda pra continuar.
     */
    private void end(boolean forget) {
        body.setMaxUpStep(Math.max(oldStep, 0.6F));
        body.setSprinting(false);
        body.setShiftKeyDown(false);
        if (body.isUsingItem()) body.stopUsingItem();
        stopMining();
        if (forget) {
            body.getPersistentData().remove(SAVE_KEY);
            body.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            body.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            for (ItemStack st : inv.items) if (!st.isEmpty()) body.spawnAtLocation(st.copy());
            inv.items.replaceAll(st -> ItemStack.EMPTY);
        } else {
            save();
        }
    }

    private void save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("On", true);
        tag.put("Inv", inv.save());
        tag.putString("Dim", level.dimension().location().toString());
        tag.putIntArray("Done", plan.done());
        if (table != null) tag.putLong("Table", table.asLong());
        if (furnace != null) tag.putLong("Furnace", furnace.asLong());
        if (portal != null && portalDim != null) {
            tag.putLong("Portal", portal.asLong());
            tag.putString("PortalDim", portalDim.location().toString());
        }
        if (site != null) {
            CompoundTag st = new CompoundTag();
            st.putLong("O", site.origin().asLong());
            st.putInt("A", site.along().get3DDataValue());
            st.putInt("F", site.front().get3DDataValue());
            tag.put("Site", st);
        }
        body.getPersistentData().put(SAVE_KEY, tag);
    }

    public String thought() {
        return thought;
    }

    /** "pensando: ... | fazendo: ... | inventário: {...}" (o comando e o teste). */
    public String describe() {
        return "pensando: " + thought + " | objetivo: " + (objective == null ? "-" : objective.name())
                + " | inventário: " + inv.summary() + " | pulos correndo=" + hops + " quebrou=" + blocksBroken
                + " pôs agachado=" + sneakPlaces + " golpes=" + hits + " | " + perception();
    }

    /** "vê: zumbi (vindo em mim, 6), vaca (9) | ouve: chiado de creeper atrás (4)". */
    public String perception() {
        return "vê: " + seen() + " | ouve: " + heard();
    }

    /** "zumbi (vindo em mim, 6), vaca (9)": o que está vendo agora. */
    public String seen() {
        return memory.seenSummary(body.position(), level.getGameTime());
    }

    /** "chiado de creeper atrás (4)": o que ouviu nos últimos 5 s. */
    public String heard() {
        return memory.heardSummary(body.position(), body.getYHeadRot(), level.getGameTime());
    }

    /** "madeira 12, pedra 30, carvão 2, ferro 1, lava 0; criaturas 3". */
    public String remembers() {
        StringBuilder sb = new StringBuilder();
        for (RunSenses.Kind k : RunSenses.Kind.values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(k.label).append(' ').append(senses.known(k));
        }
        return sb.append("; criaturas ").append(memory.recent(level.getGameTime(), RunMemory.FORGET_CREATURE).size()).toString();
    }

    public String inventory() {
        return inv.summary();
    }

    /** Põe no inventário dele (o comando / o teste); devolve o que não coube. */
    public ItemStack give(ItemStack stack) {
        ItemStack left = inv.add(stack.copy());
        save();
        return left;
    }

    private void think(String s) {
        if (s.equals(thought)) return;
        thought = s;
        if (verbose) System.out.println("[RUN] " + age + " " + s);
        LOGGER.debug("[FroggyDude] Lookout3D jogando: {}", s);
    }

    // ------------------------------------------------------------------ o tick

    private void tick() {
        age++;
        if (verbose) watchFall();
        if (age % 100 == 0) save();
        if (sneak > 0 && --sneak == 0) body.setShiftKeyDown(false);
        if (hopWait > 0) hopWait--;
        if (attackWait > 0) attackWait--;
        // preso por um golpe do sapo (LookoutHeld põe NoAI) ou num ato do mod dele (atordoado, rindo...): espera
        if (body.isNoAi() || !idleAct()) {
            stopMining();
            return;
        }
        pickUp();
        if (age % 20 == 0) provoke();
        long now = level.getGameTime();
        // no aberto ele vê mais longe (o lago a 60 blocos brilha; no Nether, a fortaleza do outro lado do lago de lava); no
        // túnel e na caverna, 40
        senses.look(body, path != null ? 6 : 10, inNether() || level.canSeeSky(body.blockPosition().above()) ? 64D : 40D);
        if (age % 4 == 0) RunSenses.watch(body, memory, now);
        if (age % 10 == 0 && inNether()) senses.lookForSpawners(body);
        LivingEntity hitter = body.getLastHurtByMob();
        if (hitter != null && hitter != body && body.tickCount - body.getLastHurtByMobTimestamp() <= 1) {
            memory.saw(hitter, now, "me bateu"); // apanhou: sabe de onde veio, mesmo de costas
        }
        if (age % 20 == 0) memory.forget(level, now);
        // derramou a lava da moldura: a água vai antes de qualquer coisa (senão a lava escorre pelo lugar todo); são
        // uns poucos ticks
        boolean midCast = objective instanceof BuildPortal bp && bp.midCast();
        // caiu na lava (o Lookout3D não queima: o mod dele é imune a fogo; o jogador morreria): antes de tudo (menos a
        // água do portal), vai pra margem (o caminho não sai de dentro da lava)
        if (!midCast && escapeLava()) return;
        if (!midCast && fight()) {
            fighting = true;
            if (attend > 0) {
                attend = 0;
                attendId = -1;
            }
            return;
        }
        if (fighting) { // acabou a briga: volta pro que estava fazendo, pensando o caminho de novo daqui
            fighting = false;
            clearPath();
            if (objective != null) think("voltando: " + objective.name());
        }
        if (!midCast) noticeSounds(now);
        if (attend > 0 && !midCast) { // ouviu algo que não está vendo: para e olha pra lá (o jogador vira a câmera)
            attend--;
            stopMoving();
            stopMining();
            if (attendAt != null) lookAt(attendAt, 35F);
            if (attend == 0) {
                endGlance(now);
                if (objective != null) think(objective.name());
            }
            return;
        }
        if (pause > 0) {
            pause--;
            stopMoving();
            return;
        }
        if (objective == null) {
            objective = decide();
            think(objective.name());
        }
        if (watchdog()) return;
        Boolean r = objective.tick();
        if (r != null) {
            if (!r && verbose) System.out.println("[RUN] " + age + " não deu: " + objective.name());
            objective = null;
            clearPath();
            stopMining();
            pause = 6 + rng.nextInt(10); // o tempo de "pensar" entre uma coisa e outra
        }
    }

    @Nullable
    private BlockPos shore;

    /**
     * Dentro da lava (ou boiando em cima dela: o Lookout3D não afunda): vai pra margem mais perto (pulando: na lava o pulo
     * sobe), olhando pra ela. true = saindo da lava.
     */
    private boolean escapeLava() {
        boolean onLava = body.isInLava()
                || level.getFluidState(BlockPos.containing(body.getX(), body.getY() - 0.3D, body.getZ())).is(FluidTags.LAVA);
        if (!onLava) {
            if (shore != null) {
                shore = null;
                clearPath();
                if (objective != null) think("saí da lava: " + objective.name());
            }
            return false;
        }
        stopMining();
        if (shore != null) { // não chega mais perto (o pilar da ponte no caminho): outra margem
            double d = body.position().distanceTo(Vec3.atBottomCenterOf(shore));
            if (d < shoreBest - 0.5D) {
                shoreBest = d;
                shoreStall = 0;
            } else if (++shoreStall > 80) {
                badShores.add(shore.asLong());
                shore = null;
            }
        }
        if (shore == null || !fits(shore)) {
            shore = nearestShore();
            shoreBest = Double.MAX_VALUE;
            shoreStall = 0;
        }
        body.getJumpControl().jump();
        if (shore == null) {
            think("caí na lava: procurando a margem");
            return true;
        }
        Vec3 c = Vec3.atBottomCenterOf(shore);
        moveTo(c, false);
        lookAt(c.add(0D, 1.2D, 0D), 30F);
        think("caí na lava: indo pra margem (" + shore.toShortString() + ")");
        return true;
    }

    private double shoreBest;
    private int shoreStall;
    private final Set<Long> badShores = new HashSet<>();

    /**
     * O "agachar na beira" do jogador: o embalo (o fim de uma corrida, o passo que acabou) não leva ele pra fora da beira
     * (o fim do corredor da fortaleza que dá no vazio: ele parava pra olhar em volta e escorregava pro mar de lava). Só no
     * chão, fora da lava e da água, e nunca num passo de descer ou cair de propósito.
     */
    void brakeAtEdge() {
        if (!body.onGround() || body.isInWater() || body.isInLava() || body.isNoAi()) return;
        Vec3 v = body.getDeltaMovement();
        double sp = Math.sqrt(v.x * v.x + v.z * v.z);
        if (sp < 0.02D) return;
        if (path != null && pathStep < path.steps.size()) {
            int k = path.steps.get(pathStep).kind();
            if (k == RunPath.DROP || k == RunPath.DOWN) return;
        }
        if (safeSpot(body.position().add(v.x / sp * 0.55D, 0D, v.z / sp * 0.55D))) return;
        body.setDeltaMovement(0D, v.y, 0D);
        body.getMoveControl().setWantedPosition(body.getX(), body.getY(), body.getZ(), 0D);
        body.setSprinting(false);
        if (verbose && age % 20 == 0) System.out.println("[RUN] " + age + " freei na beira em " + body.blockPosition().toShortString());
    }

    /**
     * O chão firme mais perto (fora da lava, com dois blocos livres), com pouca subida: perto, procura bloco por bloco;
     * longe (o mar de lava do Nether é grande), em anéis até 64 blocos.
     */
    @Nullable
    private BlockPos nearestShore() {
        BlockPos feet = body.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(feet.offset(-10, -2, -10), feet.offset(10, 4, 10))) {
            double d = p.distSqr(feet) + Math.max(0, p.getY() - feet.getY()) * 6D;
            if (d >= bestD || badShores.contains(p.asLong()) || !fits(p)) continue;
            best = p.immutable();
            bestD = d;
        }
        if (best != null) return best;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int r = 12; r <= 64; r += 4) {
            int n = Math.max(24, r * 2);
            for (int a = 0; a < n; a++) {
                double ang = a * Math.PI * 2D / n;
                int x = feet.getX() + (int) Math.round(Math.cos(ang) * r), z = feet.getZ() + (int) Math.round(Math.sin(ang) * r);
                for (int y = feet.getY() + 4; y >= feet.getY() - 2; y--) {
                    q.set(x, y, z);
                    if (!level.isLoaded(q) || badShores.contains(q.asLong()) || !fits(q)) continue;
                    double d = q.distSqr(feet) + Math.max(0, y - feet.getY()) * 6D;
                    if (d < bestD) {
                        bestD = d;
                        best = q.immutable();
                    }
                    break;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    // TESTE: de onde ele caiu e o que estava acontecendo (o log da cena de teste)
    @Nullable
    private Vec3 lastGround;
    private boolean fallLogged;

    private void watchFall() {
        if (body.onGround() || body.isInWater() || body.isInLava()) {
            lastGround = body.position();
            fallLogged = false;
            return;
        }
        if (fallLogged || body.fallDistance < 3F) return;
        fallLogged = true;
        StringBuilder sb = new StringBuilder();
        for (Entity e : level.getEntities(body, body.getBoundingBox().inflate(2D))) sb.append(' ').append(e.getType().toShortString());
        RunPath.Step st = path == null || path.steps.isEmpty() ? null : path.steps.get(Math.min(pathStep, path.steps.size() - 1));
        System.out.println("[RUN] " + age + " caindo! de " + (lastGround == null ? "?" : String.format(java.util.Locale.ROOT,
                "%.2f,%.2f,%.2f", lastGround.x, lastGround.y, lastGround.z)) + " ato=" + (idleAct() ? "livre" : "do mod dele")
                + " luta=" + fighting + " olhando=" + attend + " objetivo=" + (objective == null ? "-" : objective.name())
                + " passo=" + (st == null ? "-" : kindName(st.kind()) + " " + st.feet().toShortString()) + " perto:" + sb);
    }

    // ------------------------------------------------------------------ o vigia: nada de ficar empacado pra sempre

    @Nullable
    private BlockPos wdSpot;
    private int wdBroken, wdItems, wdTicks;

    /**
     * 30 s no mesmo lugar sem quebrar nada e sem o inventário mudar, fazendo a mesma coisa (um caminho que vai e volta,
     * uma fornalha sem fogo): larga o objetivo e pensa de novo do zero. true = largou agora.
     */
    private boolean watchdog() {
        if (objective == null || objective instanceof Idle) {
            wdTicks = 0;
            return false;
        }
        BlockPos here = body.blockPosition();
        int items = 0;
        for (ItemStack st : inv.items) items += st.getCount();
        if (wdSpot == null || here.distManhattan(wdSpot) > 3 || blocksBroken != wdBroken || items != wdItems) {
            wdSpot = here;
            wdBroken = blocksBroken;
            wdItems = items;
            wdTicks = 0;
            return false;
        }
        if (++wdTicks < 600) return false;
        wdTicks = 0;
        think("empacado em \"" + objective.name() + "\": desisti, pensando de novo");
        objective.giveUp(); // o alvo que travou fica de lado (senão o plano manda pro mesmo lugar)
        objective = null;
        clearPath();
        stopMining();
        pause = 10;
        return true;
    }

    // ------------------------------------------------------------------ o que fazer agora

    interface Objective {
        String name();

        /** O vigia largou: o que esse objetivo mirava fica de lado por um tempo. */
        default void giveUp() {
        }

        /** null = continua; true = feito; false = não deu (ele pensa de novo). */
        @Nullable
        Boolean tick();
    }

    /**
     * O que fazer agora: o próximo passo do plano ({@link RunPlan}); antes de sair de perto, leva a mesa e a fornalha
     * (vazia) de volta, como o speedrunner.
     */
    private Objective decide() {
        if (table != null && level.isLoaded(table) && !level.getBlockState(table).is(Blocks.CRAFTING_TABLE)) table = null;
        if (furnace != null && level.isLoaded(furnace) && !level.getBlockState(furnace).is(Blocks.FURNACE)) furnace = null;
        Objective o = plan.next();
        // passando perto de água com o balde vazio: enche já (o speedrunner não volta depois procurando)
        if (!inNether() && !(o instanceof FillBucket) && inv.count(Items.WATER_BUCKET) == 0 && inv.count(Items.BUCKET) > 0
                && senses.nearest(RunSenses.Kind.WATER, level, body.getEyePosition(),
                        p -> !gaveUp.contains(p.asLong()) && p.distManhattan(body.blockPosition()) < 16) != null) {
            return new FillBucket(false, p -> p.distManhattan(body.blockPosition()) >= 16);
        }
        // fabricar nas mãos é ali mesmo: não precisa levar a mesa pra isso
        boolean leaving = !(o instanceof CraftInHands);
        if (leaving && !(o instanceof CraftAtTable) && tableNear() && inv.count(Items.CRAFTING_TABLE) == 0) {
            return new PickUp("a mesa", Blocks.CRAFTING_TABLE, false);
        }
        if (leaving && !(o instanceof Smelt) && furnaceNear() && furnaceEmpty() && inv.count(Items.FURNACE) == 0) {
            return new PickUp("a fornalha", Blocks.FURNACE, true);
        }
        if (o != null) return o;
        return new Idle("fiz o que sei até aqui (" + plan.text().replace("pronto: ", "") + ")");
    }

    /** Em que etapa ele está (1 ferro, 2 portal, 3 fortaleza e blaze; 4 = fez tudo o que sabe por enquanto). O teste para por aqui. */
    public int stage() {
        return plan.stage();
    }

    /** O plano agora: "picareta de ferro > barra de ferro 9 > ferro bruto 9" (o teste mostra na tela). */
    public String planText() {
        return plan.text();
    }

    // ------------------------------------------------------------------ o plano pede, o cérebro faz (RunPlan.Doer)

    @Override
    public RunInventory items() {
        return inv;
    }

    @Override
    public Objective gather(RunSenses.Kind kind, String what, Predicate<ItemStack> counted, int want) {
        return new Gather(kind, what, counted, want);
    }

    @Override
    public Objective craftHands(String what, Predicate<ItemStack> result, int want) {
        return new CraftInHands(what, result, want);
    }

    @Override
    public Objective craftTable(String what, Predicate<ItemStack> result, int want) {
        return new CraftAtTable(what, result, want);
    }

    @Override
    public Objective smelt(String what, Predicate<ItemStack> input, Predicate<ItemStack> output, int want) {
        return new Smelt(what, input, output, want);
    }

    @Override
    public boolean tableNear() {
        return table != null && body.distanceToSqr(Vec3.atCenterOf(table)) < 20D * 20D;
    }

    @Override
    public boolean furnaceNear() {
        return furnace != null && body.distanceToSqr(Vec3.atCenterOf(furnace)) < 20D * 20D;
    }

    @Override
    public boolean coalKnown() {
        BlockPos feet = body.blockPosition();
        return senses.nearest(RunSenses.Kind.COAL, level, body.getEyePosition(),
                p -> !gaveUp.contains(p.asLong()) && p.distManhattan(feet) < 24) != null;
    }

    @Override
    public int inFurnace(Predicate<ItemStack> what) {
        if (!furnaceNear() || !(level.getBlockEntity(furnace) instanceof AbstractFurnaceBlockEntity f)) return 0;
        int n = 0;
        for (int slot : new int[] {0, 2}) {
            ItemStack st = f.getItem(slot);
            if (!st.isEmpty() && what.test(st)) n += st.getCount();
        }
        return n;
    }

    @Override
    public Objective find(RunSenses.Kind kind, String what) {
        return new Gather(kind, what, null, 0);
    }

    @Override
    public boolean knows(RunSenses.Kind kind) {
        return senses.nearest(kind, level, body.getEyePosition(), p -> !gaveUp.contains(p.asLong())) != null;
    }

    @Override
    public Objective fillBucket(boolean lava) {
        return new FillBucket(lava, p -> false);
    }

    @Override
    public Objective buildPortal() {
        return new BuildPortal();
    }

    @Override
    public Objective enterPortal() {
        return new EnterPortal();
    }

    @Override
    public boolean portalLit() {
        return portal != null && level.dimension() == portalDim
                && (!level.isLoaded(portal) || level.getBlockState(portal).is(Blocks.NETHER_PORTAL));
    }

    @Override
    public boolean inNether() {
        return level.dimension() == Level.NETHER;
    }

    @Override
    public boolean atFortress() {
        if (!inNether()) return false;
        BlockPos feet = body.blockPosition();
        return senses.nearest(RunSenses.Kind.NETHER_BRICK, level, body.getEyePosition(), p -> p.distSqr(feet) <= 12 * 12) != null;
    }

    @Override
    public Objective goFortress() {
        return new GoFortress();
    }

    @Override
    public Objective huntBlazes(int want) {
        return new HuntBlazes(want);
    }

    /** A fornalha não tem nada dentro (dá pra levar sem perder nada). */
    private boolean furnaceEmpty() {
        if (furnace == null || !(level.getBlockEntity(furnace) instanceof AbstractFurnaceBlockEntity f)) return true;
        return f.getItem(0).isEmpty() && f.getItem(2).isEmpty();
    }

    /**
     * Junta N de um material: acha (o que viu), vai até onde a mão alcança, quebra, junta o que caiu. Sem o que contar
     * (counted null), só acha: procura até ver um (a lava, a água pro balde).
     */
    private final class Gather implements Objective {
        final RunSenses.Kind kind;
        final String what;
        final Predicate<ItemStack> counted;
        final int want;
        final boolean findOnly;
        /** O cascalho que caiu (e não o sílex): ele põe no chão e quebra de novo. */
        @Nullable
        Placing regravel;
        @Nullable
        BlockPos target;
        int seek;
        @Nullable
        BlockPos explore;
        int digY = Integer.MIN_VALUE, digs, tunnels, climbFails;
        /** Os pedaços (8x8) do subterrâneo onde ele já foi procurando (a caverna nova vale mais). */
        final Set<Long> visited = new HashSet<>();
        boolean caveWalk;
        int searching;
        /** O rumo da procura andando (mantém a direção, como o jogador). */
        float heading = Float.NaN;
        boolean exploreFailed, relocate;
        int stuckHere;
        @Nullable
        BlockPos digFrom, tunnelTo;
        @Nullable
        Direction tunnelDir;
        /** Já chegou na altura do minério (só sai desse modo se subir muito: nada de ficar trocando no limite). */
        boolean atDepth;
        // sem progresso: onde estava e quantos blocos tinha quebrado da última vez que andou
        @Nullable
        BlockPos lastSpot;
        int lastBroken, stuckTicks;

        Gather(RunSenses.Kind kind, String what, @Nullable Predicate<ItemStack> counted, int want) {
            this.kind = kind;
            this.what = what;
            this.findOnly = counted == null;
            this.counted = counted == null ? s -> false : counted;
            this.want = want;
        }

        @Override
        public String name() {
            return findOnly ? "procurando " + what : "pegando " + what + " (" + inv.count(counted) + "/" + want + ")";
        }

        @Override
        public void giveUp() {
            if (target != null) gaveUp.add(target.asLong());
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (findOnly) return knows(kind) ? Boolean.TRUE : search();
            if (collecting()) return null;
            if (inv.count(counted) >= want) return true;
            if (target != null && RunSenses.classify(level.getBlockState(target)) != kind) {
                target = null;
                clearPath();
            }
            // antes de quebrar outro: o que ele já quebrou e ficou no chão (caiu no buraco, rolou no barranco)
            if (target == null && fetchDrop(counted, what) == null) return null;
            // o sílex: o cascalho que caiu ele põe no chão do lado e quebra de novo (10% de chance de sílex por vez)
            if (target == null && kind == RunSenses.Kind.GRAVEL && inv.count(Items.GRAVEL) > 0) {
                if (regravel == null) regravel = new Placing(Items.GRAVEL, "o cascalho");
                Boolean p = regravel.tick();
                if (p == null) return null;
                if (p == Boolean.TRUE) {
                    target = regravel.placed;
                    think("quebrando o cascalho de novo (pra cair sílex)");
                }
                regravel = null;
            }
            if (target == null) {
                BlockPos feet = body.blockPosition();
                target = senses.nearest(kind, level, body.getEyePosition(),
                        p -> !gaveUp.contains(p.asLong()) && !p.equals(feet.below()) && p.getY() <= feet.getY() + 6
                                && (kind != RunSenses.Kind.LOG || dropsToGround(p)));
                if (target != null) {
                    think("vi " + kind.label + " em " + target.toShortString() + ": indo pegar");
                    clearPath();
                    seek = 0;
                    explore = null;
                }
            }
            if (target == null) return search();
            think(name());
            if (!inReach(target)) {
                Boolean r = follow(target, mineGoal(target));
                // chegou na meta mas a mão ainda não alcança: um passo pra perto (e larga se não der)
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(target))) {
                    if (verbose) System.out.println("[RUN] " + age + " larguei " + what + " em " + target.toShortString()
                            + (r == Boolean.FALSE ? " (sem caminho)" : " (a mão não alcança)"));
                    gaveUp.add(target.asLong());
                    target = null;
                    clearPath();
                }
                return null;
            }
            stopMoving();
            Boolean m = mine(target);
            if (m == Boolean.TRUE) {
                if (verbose) System.out.println("[RUN] " + age + " quebrei " + what + " em " + target.toShortString());
                senses.forget(target);
                collect(target);
                target = null;
            } else if (m == Boolean.FALSE) {
                if (verbose) System.out.println("[RUN] " + age + " larguei " + what + " em " + target.toShortString() + " (não dá pra quebrar)");
                gaveUp.add(target.asLong());
                target = null;
            }
            return null;
        }

        /**
         * Não viu nada: olha em volta; depois anda pra procurar (pedra: cava em escada pra baixo; minério: desce em
         * escada até a altura onde ele aparece mais e cava túneis em galho, como o jogador: cada bloco quebrado mostra
         * os blocos do lado).
         */
        @Nullable
        private Boolean search() {
            if (seek < 60) {
                if (seek == 0) think("procurando " + what + ": olhando em volta");
                seek++;
                lookAround();
                return null;
            }
            // minério e lava: desce até a altura certa e cava túnel; água e cascalho: túnel na caverna onde está (na
            // superfície, anda procurando)
            if (kind == RunSenses.Kind.IRON || kind == RunSenses.Kind.COAL || kind == RunSenses.Kind.LAVA
                    || (kind == RunSenses.Kind.GRAVEL && underground())) {
                return mineForOre();
            }
            // árvore é lá em cima; água também (rio, lago: no túnel ele pode cavar 20 min sem achar): sobe em escada.
            // Começou a subir, sobe até o fim (na boca da caverna um bloco "vê o céu" e o de baixo não: ele ficava
            // trocando entre subir e andar a cada 6 ticks, parado no mesmo lugar)
            // (andando pra explorar ele termina o trecho: o caminho pode passar por um buraco, e lá embaixo ele
            // achava que estava debaixo da terra e subia de novo, sem fim)
            if ((kind == RunSenses.Kind.LOG || kind == RunSenses.Kind.WATER) && explore == null
                    && (digY != Integer.MIN_VALUE || (underground() && climbFails < 2))) {
                int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        body.getBlockX(), body.getBlockZ());
                if (digY == Integer.MIN_VALUE) {
                    digY = top;
                    think("subindo pra superfície pra achar " + what);
                }
                Boolean r = follow("subir " + digY, heightGoal(digY));
                if (r != null) {
                    if (r == Boolean.FALSE) climbFails++; // não sobe daqui: depois de 2 vezes, anda procurando
                    digY = Integer.MIN_VALUE;
                    seek = 0;
                }
                return null;
            }
            if (kind == RunSenses.Kind.STONE && digs < 4) {
                if (digY == Integer.MIN_VALUE) {
                    digY = body.getBlockY() - 7;
                    digFrom = body.blockPosition();
                    think("cavando em escada pra achar pedra");
                }
                Boolean r = follow("cavar " + digY, depthGoal(digFrom, digY));
                if (r != null) {
                    digY = Integer.MIN_VALUE;
                    digs++;
                    seek = 0;
                }
                return null;
            }
            if (explore == null) {
                // escolhe um rumo e segue nele (virando à toa a cada trecho ele andava em círculo perto de onde estava);
                // se não deu pra chegar, vira 90 graus
                if (Float.isNaN(heading)) heading = body.getYRot();
                else if (exploreFailed) heading += rng.nextBoolean() ? 90F : -90F;
                float yaw = heading + (rng.nextFloat() - 0.5F) * 50F;
                Vec3 d = Vec3.directionFromRotation(0F, yaw);
                explore = BlockPos.containing(body.getX() + d.x * 32D, body.getY(), body.getZ() + d.z * 32D);
                think("andando pra procurar " + what);
            }
            Boolean r = follow(explore, xzGoal(explore, 3D));
            if (r != null) {
                exploreFailed = r == Boolean.FALSE;
                explore = null;
                seek = 0;
            }
            return null;
        }

        /**
         * Minério: o ferro aparece mais perto da altura 16, o carvão perto da 96 e na pedra exposta da superfície; a lava,
         * nas cavernas bem abaixo do zero (ali a "água" das cavernas pode ser lava); água e cascalho, onde ele está.
         */
        @Nullable
        private Boolean mineForOre() {
            searching++;
            int depth = switch (kind) {
                case IRON -> 16;
                case COAL -> Math.min(body.getBlockY(), 48);
                // as cavernas com água abaixo de -10 podem ser de lava; 2,5 min sem achar: desce até perto do -54, onde
                // as cavernas são lagos de lava
                case LAVA -> searching > 3000 ? -48 : -25;
                default -> body.getBlockY();
            };
            if (body.getBlockY() <= depth + 3) atDepth = true;
            else if (body.getBlockY() > depth + 12) atDepth = false;
            if (noProgress()) { // empacou (mesmo lugar, nada quebrado): muda o rumo
                tunnelTo = null;
                digY = Integer.MIN_VALUE;
                tunnels++;
                clearPath();
                // a segunda vez no mesmo canto (escada alagando, buraco sem saída): anda pra longe e cava lá
                if (++stuckHere >= 2) {
                    stuckHere = 0;
                    relocate = true;
                    explore = null;
                    think("empacado aqui: indo cavar em outro lugar");
                } else {
                    think("empacado: mudando de rumo");
                }
            }
            if (relocate) {
                if (explore == null) {
                    float yaw = (Float.isNaN(heading) ? body.getYRot() : heading) + 90F + rng.nextFloat() * 180F;
                    heading = yaw;
                    Vec3 d = Vec3.directionFromRotation(0F, yaw);
                    explore = BlockPos.containing(body.getX() + d.x * 24D, body.getY(), body.getZ() + d.z * 24D);
                }
                Boolean r = follow("longe " + explore.asLong(), xzGoal(explore, 4D));
                if (r != null) {
                    relocate = false;
                    explore = null;
                    atDepth = false;
                }
                return null;
            }
            if (!atDepth) {
                if (digY == Integer.MIN_VALUE) {
                    digY = Math.max(depth, body.getBlockY() - 12);
                    digFrom = body.blockPosition();
                    think("cavando em escada até a altura do " + what);
                }
                Boolean r = follow("cavar " + digY, depthGoal(digFrom, digY));
                if (r != null) {
                    digY = Integer.MIN_VALUE;
                    seek = 40; // olha em volta um pouco e continua descendo
                }
                return null;
            }
            if (tunnelTo == null) {
                // caverna aberta do lado: anda por ela (no túnel ele só vê as paredes; na caverna vê longe), pros
                // lados que ainda não visitou
                BlockPos open = openDirection(visited);
                caveWalk = open != null;
                if (open != null) {
                    tunnelTo = open;
                    think("andando pela caverna pra achar " + what);
                } else { // túnel reto de 16; depois vira pro lado (mineração em galho)
                    tunnelDir = tunnelDir == null ? body.getDirection()
                            : (tunnels % 2 == 0 ? tunnelDir.getClockWise() : tunnelDir.getCounterClockWise());
                    tunnelTo = body.blockPosition().relative(tunnelDir, 16);
                    think("cavando um túnel pra achar " + what);
                }
                visited.add(cell(tunnelTo));
            }
            Boolean r = follow("túnel " + tunnelTo.asLong(), caveWalk ? nearGoal(tunnelTo, 3D) : tunnelGoal(tunnelTo));
            if (r != null) {
                tunnelTo = null;
                tunnels++;
                seek = 50;
            }
            return null;
        }

        /** 20 s no mesmo lugar sem quebrar nada. */
        private boolean noProgress() {
            BlockPos here = body.blockPosition();
            if (lastSpot == null || here.distManhattan(lastSpot) > 3 || blocksBroken != lastBroken) {
                lastSpot = here;
                lastBroken = blocksBroken;
                stuckTicks = 0;
                return false;
            }
            if (++stuckTicks < 400) return false;
            stuckTicks = 0;
            return true;
        }
    }

    private static long cell(BlockPos p) {
        return BlockPos.asLong(p.getX() >> 3, p.getY() >> 3, p.getZ() >> 3);
    }

    /**
     * O lado mais aberto daqui (a caverna): 8 direções na altura dos olhos e um pouco pra baixo; o que tem mais espaço
     * livre (pelo menos 7 blocos) e cai num pedaço ainda não visitado. null = tudo fechado (cava túnel).
     */
    @Nullable
    private BlockPos openDirection(Set<Long> visited) {
        Vec3 eye = body.getEyePosition();
        BlockPos best = null;
        double bestScore = 7D;
        for (int i = 0; i < 8; i++) {
            float yaw = i * 45F;
            for (float pitch : new float[] {0F, 20F}) {
                Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
                Vec3 end = eye.add(dir.scale(24D));
                if (!level.isLoaded(BlockPos.containing(end))) continue;
                BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, body));
                double free = hit.getType() == HitResult.Type.MISS ? 24D : eye.distanceTo(hit.getLocation());
                Vec3 at = eye.add(dir.scale(Math.min(free - 1.5D, 16D)));
                BlockPos to = BlockPos.containing(at.x, body.getY(), at.z);
                double score = free - (visited.contains(cell(to)) ? 12D : 0D);
                if (hit.getType() == HitResult.Type.BLOCK && level.getFluidState(hit.getBlockPos()).is(FluidTags.LAVA)) continue;
                if (score > bestScore) {
                    bestScore = score;
                    best = to;
                }
            }
        }
        return best;
    }

    /** Debaixo da terra (sem céu em cima e bem abaixo da superfície daqui). */
    private boolean underground() {
        BlockPos feet = body.blockPosition();
        if (level.canSeeSky(feet.above())) return false;
        int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
        return feet.getY() < top - 4;
    }

    /** Subir até essa altura (a escada pra cima, cavando o teto). */
    private static RunPath.Goal heightGoal(int y) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.getY() >= y;
            }

            @Override
            public double h(BlockPos f) {
                return Math.max(0, y - f.getY()) * 30D;
            }
        };
    }

    /** Chegar no fim do túnel (mesma altura, do lado). */
    private static RunPath.Goal tunnelGoal(BlockPos p) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return Math.abs(f.getX() - p.getX()) <= 1 && Math.abs(f.getZ() - p.getZ()) <= 1 && Math.abs(f.getY() - p.getY()) <= 1;
            }

            @Override
            public double h(BlockPos f) {
                return Math.sqrt(f.distSqr(p)) * 4.6D;
            }
        };
    }

    /** Fabricar nas mãos (2x2): para, olha pras mãos (o jogador abre o inventário) e faz. */
    private final class CraftInHands implements Objective {
        final String what;
        final Predicate<ItemStack> result;
        final int want;
        int t;

        CraftInHands(String what, Predicate<ItemStack> result, int want) {
            this.what = what;
            this.result = result;
            this.want = want;
        }

        @Override
        public String name() {
            return "fazendo " + what;
        }

        @Override
        @Nullable
        public Boolean tick() {
            stopMoving();
            if (inv.count(result) >= want) return true;
            Vec3 ahead = body.getLookAngle().multiply(1D, 0D, 1D);
            if (ahead.lengthSqr() < 1.0E-4D) ahead = new Vec3(0D, 0D, 1D);
            lookAt(body.getEyePosition().add(ahead.normalize().scale(0.6D)).add(0D, -1.1D, 0D), 20F);
            hold(ItemStack.EMPTY);
            if (++t < 14 || t % 6 != 0) return null;
            CraftingRecipe r = RunCraft.find(level, inv, result, false);
            if (r == null) return false;
            ItemStack left = RunCraft.craft(level, inv, r);
            if (!left.isEmpty()) body.spawnAtLocation(left);
            return null;
        }
    }

    /** Pôr uma estação no chão (a mesa, a fornalha): agachado, do lado, num chão livre (vai pra um se não tem). */
    private final class Placing {
        final Item item;
        final String what;
        int t, fails, moves;
        @Nullable
        BlockPos spot, room, placed;
        final Set<Long> badSpots = new HashSet<>();

        Placing(Item item, String what) {
            this.item = item;
            this.what = what;
        }

        /** null = pondo; TRUE = pôs (em {@link #placed}); FALSE = não dá. */
        @Nullable
        Boolean tick() {
            ItemStack tb = inv.first(s -> s.is(item));
            if (tb.isEmpty()) return false;
            if (spot == null) spot = tableSpot(badSpots);
            if (spot == null) {
                // sem chão livre do lado (em cima do toco, no meio das folhas, num buraco): vai pra um lugar aberto
                if (room == null) {
                    if (++moves > 3) return false;
                    room = openGround();
                    if (room == null) return false;
                    think("sem lugar pra " + what + " aqui: indo pra um chão livre");
                }
                Boolean r = follow("lugar pra " + what + " " + room.asLong(), atGoal(room));
                if (r != null) room = null;
                return null;
            }
            stopMoving();
            hold(tb);
            sneak(16);
            Vec3 aim = Vec3.atBottomCenterOf(spot);
            lookAt(aim, 40F);
            if (!aimed(aim, 15F) || ++t < 6) return null;
            t = 0;
            if (place(spot, tb)) {
                placed = spot.immutable();
                think("pus " + what + " no chão");
                return true;
            }
            // não coube ali (alguém em cima, o próprio corpo): tenta outro lugar; 4 vezes e desiste
            badSpots.add(spot.asLong());
            spot = null;
            return ++fails >= 4 ? Boolean.FALSE : null;
        }
    }

    /** Fabricar na mesa (3x3): põe a mesa no chão se precisar (agachado), vai até ela, "abre" e faz. */
    private final class CraftAtTable implements Objective {
        final String what;
        final Predicate<ItemStack> result;
        final int want;
        int t;
        final Placing placing = new Placing(Items.CRAFTING_TABLE, "a mesa");

        CraftAtTable(String what, Predicate<ItemStack> result, int want) {
            this.what = what;
            this.result = result;
            this.want = want;
        }

        @Override
        public String name() {
            return "fazendo " + what + " na mesa";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inv.count(result) >= want) return true;
            if (table != null && level.isLoaded(table) && !level.getBlockState(table).is(Blocks.CRAFTING_TABLE)) table = null;
            // a mesa que ele deixou está longe e ele tem outra: põe a nova aqui
            if (table != null && body.distanceToSqr(Vec3.atCenterOf(table)) > 20D * 20D && inv.count(Items.CRAFTING_TABLE) > 0) {
                table = null;
            }
            if (table == null) {
                Boolean p = placing.tick();
                if (p == Boolean.TRUE) table = placing.placed;
                return p == Boolean.FALSE ? Boolean.FALSE : null;
            }
            Vec3 c = Vec3.atCenterOf(table);
            if (!inReach(table)) {
                Boolean r = follow(table, mineGoal(table));
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(table))) {
                    table = null; // não chega na mesa: esquece ela (o próximo plano faz ou põe outra)
                    return false;
                }
                return null;
            }
            stopMoving();
            hold(ItemStack.EMPTY);
            lookAt(c, 40F);
            if (!aimed(c, 15F)) return null;
            if (++t == 4) body.swing(InteractionHand.MAIN_HAND, true); // clique direito: abre a mesa
            if (t < 18 || t % 6 != 0) return null;
            CraftingRecipe r = RunCraft.find(level, inv, result, true);
            if (r == null) return false;
            ItemStack left = RunCraft.craft(level, inv, r);
            if (!left.isEmpty()) body.spawnAtLocation(left);
            think("fiz " + what);
            return null;
        }
    }

    /** Quebra a mesa (ou a fornalha vazia) e leva junto (o speedrunner faz isso pra não fazer outra). */
    private final class PickUp implements Objective {
        final String what;
        final Block block;
        final boolean isFurnace;

        PickUp(String what, Block block, boolean isFurnace) {
            this.what = what;
            this.block = block;
            this.isFurnace = isFurnace;
        }

        @Nullable
        private BlockPos pos() {
            return isFurnace ? furnace : table;
        }

        private void forget() {
            if (isFurnace) furnace = null;
            else table = null;
        }

        @Override
        public String name() {
            return "pegando " + what + " de volta";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            BlockPos at = pos();
            if (at == null || (level.isLoaded(at) && !level.getBlockState(at).is(block))) {
                forget();
                return true;
            }
            if (!inReach(at)) {
                Boolean r = follow(at, mineGoal(at));
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(at))) {
                    forget(); // não dá pra chegar: deixa lá
                    return false;
                }
                return null;
            }
            stopMoving();
            Boolean m = mine(at);
            if (m == Boolean.TRUE) {
                forget();
                collect(at);
            }
            return m == Boolean.FALSE ? Boolean.FALSE : null;
        }
    }

    /**
     * Fundir na fornalha de verdade do jogo: põe a fornalha no chão (agachado) se precisar, vai até ela, "abre", põe o
     * que vai fundir e o combustível (carvão; sem carvão, tábua ou tronco), espera do lado e tira o que ficou pronto.
     */
    private final class Smelt implements Objective {
        final String what;
        final Predicate<ItemStack> input, output;
        final int want;
        int t;
        final Placing placing = new Placing(Items.FURNACE, "a fornalha");

        Smelt(String what, Predicate<ItemStack> input, Predicate<ItemStack> output, int want) {
            this.what = what;
            this.input = input;
            this.output = output;
            this.want = want;
        }

        @Override
        public String name() {
            return "fundindo " + what + " (" + inv.count(output) + "/" + want + ")";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (inv.count(output) >= want) return true;
            if (furnace != null && level.isLoaded(furnace) && !level.getBlockState(furnace).is(Blocks.FURNACE)) furnace = null;
            if (furnace != null && body.distanceToSqr(Vec3.atCenterOf(furnace)) > 20D * 20D && inv.count(Items.FURNACE) > 0) {
                furnace = null;
            }
            if (furnace == null) {
                Boolean p = placing.tick();
                if (p == Boolean.TRUE) furnace = placing.placed;
                return p == Boolean.FALSE ? Boolean.FALSE : null;
            }
            if (!inReach(furnace)) {
                Boolean r = follow(furnace, mineGoal(furnace));
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(furnace))) {
                    furnace = null;
                    return false;
                }
                return null;
            }
            stopMoving();
            hold(ItemStack.EMPTY);
            Vec3 c = Vec3.atCenterOf(furnace);
            t++;
            if (t % 40 < 25) { // olha a fornalha (e de vez em quando em volta, esperando)
                lookAt(c, 40F);
                if (!aimed(c, 15F)) return null;
            } else {
                lookAround();
            }
            if (t == 6) body.swing(InteractionHand.MAIN_HAND, true); // clique direito: abre
            if (t < 12 || t % 10 != 0) return null;
            if (!(level.getBlockEntity(furnace) instanceof AbstractFurnaceBlockEntity f)) return false;
            ItemStack done = f.getItem(2); // tira o que ficou pronto
            if (!done.isEmpty() && done.getItem() != Items.AIR && output.test(done)) {
                ItemStack left = inv.add(done.copy());
                f.setItem(2, left);
                body.swing(InteractionHand.MAIN_HAND, true);
            }
            int coming = f.getItem(0).getCount() + f.getItem(2).getCount();
            int pending = want - inv.count(output) - coming;
            if (pending > 0) { // põe o que falta fundir
                ItemStack in = f.getItem(0);
                ItemStack src = inv.first(input);
                if (src.isEmpty() && coming == 0) return false; // não tem o que fundir: pensa de novo
                if (!src.isEmpty() && (in.isEmpty() || ItemStack.isSameItemSameTags(in, src))) {
                    int k = Math.min(pending, Math.min(src.getCount(), src.getMaxStackSize() - in.getCount()));
                    if (k > 0) {
                        if (in.isEmpty()) f.setItem(0, src.copyWithCount(k));
                        else in.grow(k);
                        src.shrink(k);
                        f.setChanged();
                        body.swing(InteractionHand.MAIN_HAND, true);
                    }
                }
            }
            fuel(f);
            think("esperando a fornalha: " + name());
            return null;
        }

        /** Combustível pro que está lá dentro, se o espaço do combustível está vazio: carvão (8 cada), senão tábua/tronco. */
        private void fuel(AbstractFurnaceBlockEntity f) {
            int toSmelt = f.getItem(0).getCount();
            if (toSmelt == 0 || !f.getItem(1).isEmpty()) return;
            boolean lit = level.getBlockState(furnace).getValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT);
            if (lit && toSmelt <= 1) return; // o fogo que está aceso dá conta
            ItemStack fuel = inv.first(s -> s.is(Items.COAL) || s.is(Items.CHARCOAL));
            int k;
            if (!fuel.isEmpty()) {
                k = Math.min(fuel.getCount(), (toSmelt + 7) / 8);
            } else {
                fuel = inv.first(s -> s.is(ItemTags.PLANKS));
                if (fuel.isEmpty()) fuel = inv.first(s -> s.is(ItemTags.LOGS));
                if (fuel.isEmpty()) return;
                k = Math.min(fuel.getCount(), (int) Math.ceil(toSmelt / 1.5D));
            }
            f.setItem(1, fuel.copyWithCount(k));
            fuel.shrink(k);
            f.setChanged();
        }
    }

    /** Sem nada pra fazer agora: olha em volta (e pensa de novo daqui a pouco). */
    private final class Idle implements Objective {
        final String why;
        int t;

        Idle(String why) {
            this.why = why;
        }

        @Override
        public String name() {
            return why;
        }

        @Override
        @Nullable
        public Boolean tick() {
            hold(inv.first(s -> s.getItem() instanceof net.minecraft.world.item.PickaxeItem));
            if (t % 80 < 60) lookAround();
            else stopMoving();
            return ++t > 240 ? Boolean.TRUE : null;
        }
    }

    // ------------------------------------------------------------------ etapa 2: baldes e o portal do Nether

    /** Uma fonte desse líquido (a que o balde pega: a lava parada, não a que escorre). */
    private boolean source(BlockPos p, boolean lava) {
        var fs = level.getFluidState(p);
        return fs.isSource() && fs.is(lava ? FluidTags.LAVA : FluidTags.WATER);
    }

    /**
     * Derrama o balde nesse lugar do jeito do jogo (o balde de verdade do jogo faz: o som, a água que some no Nether...),
     * com o braço, e o balde volta vazio pro inventário. true = derramou.
     */
    private boolean pour(BlockPos pos, ItemStack full) {
        if (!(full.getItem() instanceof BucketItem bucket)) return false;
        if (!bucket.emptyContents(null, level, pos, null, full)) return false;
        body.swing(InteractionHand.MAIN_HAND, true);
        full.shrink(1);
        ItemStack left = inv.add(new ItemStack(Items.BUCKET));
        if (!left.isEmpty()) body.spawnAtLocation(left);
        return true;
    }

    /** Pega o líquido com o balde vazio (a fonte some, o balde enche). true = pegou. */
    private boolean scoop(BlockPos pos, ItemStack empty) {
        BlockState st = level.getBlockState(pos);
        if (empty.isEmpty() || !(st.getBlock() instanceof BucketPickup bp)) return false;
        ItemStack got = bp.pickupBlock(level, pos, st);
        if (got.isEmpty()) return false;
        bp.getPickupSound(st).ifPresent(snd -> level.playSound(null, pos, snd, SoundSource.BLOCKS, 1F, 1F));
        level.gameEvent(body, GameEvent.FLUID_PICKUP, pos);
        body.swing(InteractionHand.MAIN_HAND, true);
        empty.shrink(1);
        ItemStack left = inv.add(got);
        if (!left.isEmpty()) body.spawnAtLocation(left);
        senses.forget(pos);
        return true;
    }

    /**
     * Enche um balde vazio numa fonte (água ou lava) que ele viu: chega até onde a mão alcança, mira na superfície e pega.
     * skip = fontes que não servem (a lava que ele mesmo derramou na moldura do portal).
     */
    private final class FillBucket implements Objective {
        final boolean lava;
        final Predicate<BlockPos> skip;
        @Nullable
        BlockPos target;
        int t;

        FillBucket(boolean lava, Predicate<BlockPos> skip) {
            this.lava = lava;
            this.skip = skip;
        }

        private String fluid() {
            return lava ? "lava" : "água";
        }

        @Override
        public String name() {
            return "enchendo o balde de " + fluid();
        }

        @Nullable
        private BlockPos nearest() {
            BlockPos p = senses.nearest(lava ? RunSenses.Kind.LAVA : RunSenses.Kind.WATER, level, body.getEyePosition(),
                    q -> !gaveUp.contains(q.asLong()) && source(q, lava) && !skip.test(q));
            if (p != null || !lava) return p;
            // só viu lava escorrendo: a lagoa de onde ela vem está ali do lado (o jogador vê a lagoa inteira)
            BlockPos flow = senses.nearest(RunSenses.Kind.LAVA, level, body.getEyePosition(), q -> !gaveUp.contains(q.asLong()));
            if (flow == null) return null;
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(flow.offset(-4, -2, -4), flow.offset(4, 3, 4))) {
                if (!source(q, true) || skip.test(q) || gaveUp.contains(q.asLong())) continue;
                double d = q.distSqr(body.blockPosition());
                if (d < bestD) {
                    bestD = d;
                    best = q.immutable();
                }
            }
            if (best == null) gaveUp.add(flow.asLong()); // escorrida sem lagoa por perto: esquece
            return best;
        }

        @Override
        @Nullable
        public Boolean tick() {
            ItemStack empty = inv.first(s -> s.is(Items.BUCKET));
            if (empty.isEmpty()) return inv.count(lava ? Items.LAVA_BUCKET : Items.WATER_BUCKET) > 0;
            if (target != null && !source(target, lava)) {
                target = null;
                clearPath();
            }
            if (target == null) {
                target = nearest();
                if (target == null) return false; // não lembra de nenhuma: o plano manda procurar
                think("vi " + fluid() + " em " + target.toShortString() + ": indo encher o balde");
                clearPath();
                t = 0;
            }
            if (!inReach(target)) {
                Boolean r = follow("balde " + target.asLong(), mineGoal(target));
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(target))) {
                    if (verbose) System.out.println("[RUN] " + age + " não chego na " + fluid() + " em " + target.toShortString());
                    gaveUp.add(target.asLong());
                    target = null;
                    clearPath();
                }
                return null;
            }
            stopMoving();
            hold(empty);
            Vec3 aim = Vec3.atCenterOf(target).add(0D, 0.4D, 0D); // a superfície
            lookAt(aim, 40F);
            if (!aimed(aim, 15F) || ++t < 5) return null;
            if (!scoop(target, empty)) {
                gaveUp.add(target.asLong());
                target = null;
                return null;
            }
            think("enchi o balde de " + fluid());
            return true;
        }
    }

    /**
     * O portal de balde (a geometria em {@link RunPortal}): escolhe um lugar perto da lava, vai pra frente dele, limpa o
     * 4x5, põe pedra nos cantos e, em cada lugar da moldura, derrama lava e logo depois água do lado (a lava vira
     * obsidiana na hora) e pega a água de volta; a lava ele busca na lagoa, um balde por vez, como o speedrunner. No fim
     * espera a água escorrer e acende com o isqueiro.
     */
    private final class BuildPortal implements Objective {
        @Nullable
        private Objective fetch;
        @Nullable
        private BlockPos casting;
        private int phase, t, lightTries, fails, waits, standFails;
        private final Set<Long> badSites = new HashSet<>();

        @Override
        public String name() {
            if (fetch != null) return "portal: " + fetch.name();
            return site == null ? "fazendo o portal: procurando lugar perto da lava"
                    : "fazendo o portal: obsidiana " + obsidian() + "/10";
        }

        /** Entre a lava e a água (uns poucos ticks): nada interrompe. */
        boolean midCast() {
            return casting != null && phase == 1 && fetch == null;
        }

        private int obsidian() {
            int n = 0;
            if (site != null) for (BlockPos p : site.order()) if (!site.corner(p) && level.getBlockState(p).is(Blocks.OBSIDIAN)) n++;
            return n;
        }

        /** As fontes de lava em volta (a lagoa que ele vê): quantos baldes dá pra encher ali. */
        private int lavaSources(BlockPos c, int r) {
            int n = 0;
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 3, r))) {
                if (level.isLoaded(q) && source(q, true)) n++;
            }
            return n;
        }

        /** Larga esse lugar (não dá pra chegar, não acende) e pensa outro. */
        private void dropSite(String why) {
            if (site == null) return;
            if (verbose) System.out.println("[RUN] " + age + " larguei o lugar do portal em " + site.stand().toShortString() + " (" + why + ")");
            badSites.add(site.key());
            site = null;
            casting = null;
            standFails = 0;
            clearPath();
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (portalLit()) return true;
            if (collecting()) return null;
            if (fetch != null) { // foi encher um balde (lava na lagoa, ou água)
                Boolean r = fetch.tick();
                if (r == null) return null;
                fetch = null;
                clearPath();
                if (r == Boolean.FALSE && ++fails > 4) {
                    // a lava daqui acabou: o portal começa de novo perto da próxima lagoa (a obsidiana que ficou aqui só
                    // sai com picareta de diamante)
                    if (site != null && inv.count(Items.LAVA_BUCKET) == 0) dropSite("a lava daqui acabou");
                    return false; // o plano procura mais lava
                }
                return null;
            }
            if (site == null) {
                BlockPos lava = senses.nearest(RunSenses.Kind.LAVA, level, body.getEyePosition(), q -> !gaveUp.contains(q.asLong()));
                if (lava == null) return false;
                // poça pequena (1, 2 fontes) não dá 10 baldes: ele olha a lagoa inteira antes e procura uma maior
                int sources = lavaSources(lava, 8);
                if (sources < 10) {
                    if (verbose) System.out.println("[RUN] " + age + " lava pouca em " + lava.toShortString() + " (" + sources + " fontes)");
                    think("lava pouca ali (" + sources + " baldes): procurando uma lagoa maior");
                    for (BlockPos q : senses.knownNear(RunSenses.Kind.LAVA, lava, 10D)) gaveUp.add(q.asLong());
                    gaveUp.add(lava.asLong());
                    return false;
                }
                site = RunPortal.find(level, lava, body.blockPosition(), s -> badSites.contains(s.key()));
                if (site == null) {
                    if (verbose) System.out.println("[RUN] " + age + " sem lugar pro portal perto da lava em " + lava.toShortString());
                    // essa lagoa não serve (apertada, água em volta): larga ela inteira; o plano procura outra
                    for (BlockPos q : senses.knownNear(RunSenses.Kind.LAVA, lava, 10D)) gaveUp.add(q.asLong());
                    gaveUp.add(lava.asLong());
                    return false;
                }
                think("vou fazer o portal aqui: na frente de " + site.stand().toShortString());
                save();
            }
            RunPortal.Site s = site;
            // a água que ele derramou e não pegou (a briga interrompeu): pega de volta primeiro
            if (casting == null && pouredWater != null) {
                if (!source(pouredWater, false)) {
                    pouredWater = null;
                } else {
                    ItemStack empty = inv.first(st -> st.is(Items.BUCKET));
                    if (empty.isEmpty()) {
                        pouredWater = null;
                    } else if (work(pouredWater)) {
                        hold(empty);
                        Vec3 aim = Vec3.atCenterOf(pouredWater);
                        lookAt(aim, 40F);
                        if (aimed(aim, 15F) && ++t >= 4) {
                            scoop(pouredWater, empty);
                            pouredWater = null;
                            t = 0;
                        }
                    }
                    return null;
                }
            }
            if (casting != null) return cast(casting);
            // 1) limpa: o vão do meio inteiro e os lugares da moldura (os cantos servem com qualquer bloco)
            for (int r = 4; r >= 0; r--) {
                for (int c = 0; c < 4; c++) {
                    BlockPos p = s.at(c, r);
                    if (s.corner(p)) continue;
                    BlockState st = level.getBlockState(p);
                    if (st.is(Blocks.OBSIDIAN) && (c == 0 || c == 3 || r == 0 || r == 4)) continue;
                    if (st.canBeReplaced() || !st.getFluidState().isEmpty()) continue;
                    if (!work(p)) return null;
                    stopMoving();
                    think("fazendo o portal: abrindo espaço");
                    if (mine(p) == Boolean.FALSE) dropSite("não dá pra cavar " + p.toShortString());
                    return null;
                }
            }
            // 2) na ordem: os cantos (pedra) e a moldura (lava + água)
            for (BlockPos p : s.order()) {
                BlockState st = level.getBlockState(p);
                if (s.corner(p)) {
                    if (!st.canBeReplaced()) continue;
                    ItemStack block = throwaway();
                    if (block.isEmpty()) continue; // sem bloco: o portal acende sem os cantos (eles só ajudam a apoiar)
                    if (!work(p)) return null;
                    stopMoving();
                    hold(block);
                    sneak(10);
                    Vec3 aim = Vec3.atCenterOf(p);
                    lookAt(aim, 40F);
                    if (!aimed(aim, 15F) || ++t < 5) return null;
                    t = 0;
                    if (!place(p, block)) dropSite("não coube o canto em " + p.toShortString());
                    return null;
                }
                if (st.is(Blocks.OBSIDIAN)) continue;
                casting = p.immutable();
                phase = source(p, true) ? 1 : 0; // a lava já está lá (a briga interrompeu): só falta a água
                t = 0;
                return cast(p);
            }
            // 3) a moldura pronta: espera a água escorrer do vão e acende com o isqueiro
            for (BlockPos p : s.inside()) {
                BlockState st = level.getBlockState(p);
                if (st.isAir() || st.is(BlockTags.FIRE)) continue;
                if (!st.getFluidState().isEmpty()) {
                    stopMoving();
                    think("fazendo o portal: esperando a água escorrer");
                    if (++waits > 200) dropSite("água parada no meio");
                    return null;
                }
                if (!work(p)) return null;
                mine(p);
                return null;
            }
            return light(s);
        }

        /**
         * Chega onde a mão alcança (de preferência de pé na frente do portal, de onde alcança tudo). Longe, primeiro chega
         * perto (3 blocos: o caminho de longe, cavando, é mais fácil de achar); só larga o lugar depois de 3 tentativas.
         * true = alcança.
         */
        private boolean work(BlockPos p) {
            if (inReach(p)) return true;
            RunPortal.Site s = site;
            if (s == null) return false;
            BlockPos stand = s.stand();
            BlockPos feet = body.blockPosition();
            Boolean r;
            if (feet.equals(stand)) r = Boolean.TRUE;
            else if (feet.distSqr(stand) > 9D) r = follow("perto do portal " + stand.asLong(), nearGoal(stand, 3D)) == Boolean.FALSE ? Boolean.FALSE : null;
            else r = follow("portal " + stand.asLong(), atGoal(stand));
            if (r == Boolean.FALSE) {
                clearPath();
                if (++standFails >= 3) dropSite("não chego na frente dele");
            } else if (r == Boolean.TRUE && nudgeToward(p)) {
                dropSite("a mão não alcança " + p.toShortString());
            }
            return false;
        }

        /**
         * Um lugar da moldura: derrama a lava (fase 0), derrama a água do lado (1; a lava vira obsidiana), pega a água de
         * volta (2). Sem balde de lava, vai encher na lagoa; sem água, vai encher onde viu.
         */
        @Nullable
        private Boolean cast(BlockPos p) {
            RunPortal.Site s = site;
            if (s == null) {
                casting = null;
                return null;
            }
            BlockPos w = s.waterFor(p);
            if (phase == 0 && inv.count(Items.LAVA_BUCKET) == 0) {
                if (inv.count(Items.BUCKET) == 0) return false;
                fetch = new FillBucket(true, q -> s.contains(q));
                think("fazendo o portal: indo encher o balde de lava");
                return null;
            }
            if (phase <= 1 && inv.count(Items.WATER_BUCKET) == 0) {
                fetch = new FillBucket(false, q -> false);
                think("fazendo o portal: indo encher o balde de água");
                return null;
            }
            if (!work(p) || !work(w)) return null;
            stopMoving();
            t++;
            if (phase == 0) { // a lava no lugar da moldura
                ItemStack lb = inv.first(st -> st.is(Items.LAVA_BUCKET));
                hold(lb);
                Vec3 aim = Vec3.atCenterOf(p);
                lookAt(aim, 40F);
                if (!aimed(aim, 12F) || t < 6) return null;
                BlockState st = level.getBlockState(p);
                if (!st.canBeReplaced() && st.getFluidState().isEmpty()) { // algo caiu ali: o próximo tick limpa
                    casting = null;
                    return null;
                }
                if (!pour(p, lb)) {
                    dropSite("não deu pra derramar a lava em " + p.toShortString());
                    return null;
                }
                phase = level.getBlockState(p).is(Blocks.OBSIDIAN) ? 3 : 1; // já encostou numa água que escorria
                t = 0;
                return null;
            }
            if (phase == 1) { // a água do lado: a lava parada vira obsidiana
                ItemStack wb = inv.first(st -> st.is(Items.WATER_BUCKET));
                hold(wb);
                Vec3 aim = Vec3.atCenterOf(w);
                lookAt(aim, 40F);
                if (!aimed(aim, 12F) || t < 4) return null;
                if (!pour(w, wb)) {
                    dropSite("não deu pra derramar a água em " + w.toShortString());
                    return null;
                }
                pouredWater = w.immutable();
                phase = 2;
                t = 0;
                return null;
            }
            if (phase == 2) { // pega a água de volta (antes dela escorrer pra longe)
                ItemStack eb = inv.first(st -> st.is(Items.BUCKET));
                hold(eb);
                Vec3 aim = Vec3.atCenterOf(w);
                lookAt(aim, 40F);
                if (!aimed(aim, 15F) || t < 3) return null;
                if (source(w, false)) scoop(w, eb);
                pouredWater = null;
            }
            casting = null;
            t = 0;
            if (level.getBlockState(p).is(Blocks.OBSIDIAN)) think("fazendo o portal: obsidiana " + obsidian() + "/10");
            else if (verbose) System.out.println("[RUN] " + age + " não virou obsidiana em " + p.toShortString() + ": " + level.getBlockState(p));
            return null;
        }

        /** O isqueiro no chão do vão: o fogo acende o portal (se a moldura está certa, o jogo faz o roxo). */
        @Nullable
        private Boolean light(RunPortal.Site s) {
            BlockPos fire = s.fireAt();
            if (!work(fire)) return null;
            ItemStack fs = inv.first(st -> st.is(Items.FLINT_AND_STEEL));
            if (fs.isEmpty()) return false;
            stopMoving();
            hold(fs);
            Vec3 aim = Vec3.atBottomCenterOf(fire);
            lookAt(aim, 40F);
            if (!aimed(aim, 12F) || ++t < 8) return null;
            t = 0;
            level.setBlock(fire, BaseFireBlock.getState(level, fire), 11);
            level.playSound(null, fire, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, rng.nextFloat() * 0.4F + 0.8F);
            level.gameEvent(body, GameEvent.BLOCK_PLACE, fire);
            body.swing(InteractionHand.MAIN_HAND, true);
            fs.hurtAndBreak(1, body, e -> { });
            if (level.getBlockState(fire).is(Blocks.NETHER_PORTAL)) {
                portal = fire.immutable();
                portalDim = level.dimension();
                site = null;
                save();
                think("acendi o portal do Nether!");
                return true;
            }
            if (verbose) System.out.println("[RUN] " + age + " o fogo não acendeu o portal (" + level.getBlockState(fire) + ")");
            if (++lightTries > 3) dropSite("não acende");
            return null;
        }
    }

    /** Entra no portal e fica dentro (o jogador espera uns 4 s no roxo antes de ir) e atravessa. */
    private final class EnterPortal implements Objective {
        int inside;

        @Override
        public String name() {
            return inside > 0 ? "dentro do portal: indo pro Nether" : "indo pro portal do Nether";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inNether()) return true;
            if (!portalLit() || portal == null) return false;
            BlockPos in = portal;
            if (!level.getBlockState(body.blockPosition()).is(Blocks.NETHER_PORTAL)) {
                inside = 0;
                Boolean r = follow("entrar " + in.asLong(), atGoal(in));
                if (r == Boolean.FALSE) return false;
                if (r == Boolean.TRUE) moveTo(Vec3.atBottomCenterOf(in), false);
                return null;
            }
            stopMoving();
            Vec3 ahead = body.getLookAngle().multiply(1D, 0D, 1D);
            if (ahead.lengthSqr() > 1.0E-4D) lookAt(body.getEyePosition().add(ahead.normalize().scale(4D)), 10F);
            if (++inside == 1) think("dentro do portal: esperando ele me levar");
            if (inside < 80 || body.isOnPortalCooldown()) return null;
            travel(body.blockPosition());
            return null;
        }
    }

    /**
     * Atravessa pro outro lado. O jogo só leva uma criatura se já existe portal lá; o jogador, se não tem, ganha um novo
     * perto do ponto equivalente (do jeito do jogo: acha lugar, ou faz a plataforma de obsidiana): aqui é igual.
     */
    private void travel(BlockPos at) {
        if (!(level instanceof ServerLevel from)) return;
        ServerLevel dest = from.getServer().getLevel(from.dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER);
        if (dest == null) return;
        stopMining();
        think("atravessando o portal");
        save(); // o inventário vai junto (a cópia do corpo do outro lado leva os dados)
        body.handleInsidePortal(at); // o jogo guarda por qual portal ele entrou (o eixo do portal do outro lado)
        body.setPortalCooldown(); // como o jogo faz: chegando do outro lado em cima do portal, não volta na hora
        Entity moved = body.changeDimension(dest, new ITeleporter() {
            @Override
            public PortalInfo getPortalInfo(Entity entity, ServerLevel destWorld, Function<ServerLevel, PortalInfo> defaultPortalInfo) {
                PortalInfo info = defaultPortalInfo.apply(destWorld); // um portal que já existe lá
                if (info != null) return info;
                double scale = DimensionType.getTeleportationScale(entity.level().dimensionType(), destWorld.dimensionType());
                BlockPos target = destWorld.getWorldBorder().clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
                Direction.Axis axis = entity.level().getBlockState(at).getOptionalValue(NetherPortalBlock.AXIS).orElse(Direction.Axis.X);
                var made = destWorld.getPortalForcer().createPortal(target, axis);
                if (made.isEmpty()) return null;
                return PortalShape.createPortalInfo(destWorld, made.get(), axis, new Vec3(0.5D, 0D, 0D), entity,
                        entity.getDeltaMovement(), entity.getYRot(), entity.getXRot());
            }
        });
        if (moved == null) {
            think("o portal não me levou");
            return;
        }
        undoom(moved);
        LOGGER.debug("[FroggyDude] Lookout3D jogando: atravessou pra {}", dest.dimension().location());
    }

    /**
     * O mod do Lookout3D marca pra sumir um Lookout3D "carregado" que a perseguição dele não esperava (é o que a cópia do
     * outro lado do portal parece pra ele, se a perseguição dele não está rodando): esse aqui está jogando, não some.
     */
    private static void undoom(Entity e) {
        try {
            java.lang.reflect.Field f = e.getClass().getDeclaredField("doomed");
            f.setAccessible(true);
            if (f.getBoolean(e)) f.setBoolean(e, false);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // outra criatura (ou outra versão do mod dele): nada a fazer
        }
    }

    // ------------------------------------------------------------------ etapa 3: a fortaleza do Nether e os blazes

    /**
     * Onde fica a fortaleza do Nether mais perto. O "instinto de speedrunner" (LM 17/12): o jogador experiente sabe pra
     * que lado ir, não o lugar exato; aqui ele sabe o rumo e uma distância com erro ({@link GoFortress}) e só "vê" a
     * fortaleza quando os tijolos dela entram na vista dele.
     */
    @Nullable
    private BlockPos fortressHint() {
        if (fortressLooked || !(level instanceof ServerLevel sl) || !inNether()) return fortressHint;
        fortressLooked = true;
        // mundo sem estruturas: não tem fortaleza (procurar aqui travaria o servidor indo longe à toa)
        if (!sl.getServer().getWorldData().worldGenOptions().generateStructures()) return null;
        long t0 = System.nanoTime();
        try {
            BlockPos found = nearestFortress(sl, body.blockPosition());
            if (found != null) {
                fortressHint = found.offset(8, 0, 8);
                fortressStart = lastFortressStart;
            }
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a fortaleza", e);
        }
        if (verbose) System.out.println("[RUN] " + age + " a fortaleza (de verdade) fica em "
                + (fortressHint == null ? "lugar nenhum perto" : fortressHint.getX() + ", " + fortressHint.getZ())
                + String.format(java.util.Locale.ROOT, " (busca: %.1f ms)", (System.nanoTime() - t0) / 1.0E6D));
        return fortressHint;
    }

    /**
     * A fortaleza mais perto de verdade, sem travar o servidor. O jeito do jogo (o do comando /locate) pega a primeira
     * que acha na "célula" mais perto (cada célula tem 27 pedaços de lado): do lado da borda de uma célula, a da célula
     * vizinha pode estar na metade da distância (no teste: 480 blocos em vez de 260). E pra saber se a célula tem
     * fortaleza ou bastião, ele gera o pedaço do mundo: 1,9 s parado no teste (no celular seria pior). Aqui: o mesmo
     * sorteio que o jogo faz entre fortaleza e bastião, conferindo só o bioma (microssegundos), nas células até 2 anéis
     * em volta; a mais perto (em blocos) é confirmada do jeito do jogo (1 pedaço gerado, se ainda não existe).
     */
    @Nullable
    static BlockPos nearestFortress(ServerLevel sl, BlockPos from) {
        var fortress = sl.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(BuiltinStructures.FORTRESS);
        if (fortress.isEmpty()) return null;
        var structure = fortress.get().value();
        var state = sl.getChunkSource().getGeneratorState();
        int cx = from.getX() >> 4, cz = from.getZ() >> 4;
        for (var setHolder : state.possibleStructureSets()) {
            var set = setHolder.value();
            if (set.structures().stream().noneMatch(e -> e.structure().value() == structure)) continue;
            if (!(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement rs)) continue;
            List<net.minecraft.world.level.ChunkPos> found = new java.util.ArrayList<>();
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    var cp = rs.getPotentialStructureChunk(state.getLevelSeed(), cx + rs.spacing() * i, cz + rs.spacing() * j);
                    if (!rs.isStructureChunk(state, cp.x, cp.z)) continue;
                    var picked = pickStructure(sl, set, cp, state.getLevelSeed());
                    if (picked != null && picked.value() == structure) found.add(cp);
                }
            }
            found.sort(java.util.Comparator.comparingDouble(cp ->
                    sqr(rs.getLocatePos(cp).getX() - from.getX()) + sqr(rs.getLocatePos(cp).getZ() - from.getZ())));
            for (int i = 0; i < Math.min(3, found.size()); i++) { // confirma a mais perto (a conta do bioma é quase sempre certa)
                var cp = found.get(i);
                var res = sl.structureManager().checkStructurePresence(cp, structure, false);
                if (res == net.minecraft.world.level.levelgen.structure.StructureCheckResult.START_NOT_PRESENT) continue;
                if (res != net.minecraft.world.level.levelgen.structure.StructureCheckResult.START_PRESENT) {
                    var chunk = sl.getChunk(cp.x, cp.z, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS);
                    var start = sl.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), structure, chunk);
                    if (start == null || !start.isValid()) continue;
                }
                lastFortressStart = cp;
                return rs.getLocatePos(cp);
            }
        }
        return null;
    }

    /** O pedaço do começo da última fortaleza achada (o instinto da gaiola lê as peças dela). */
    @Nullable
    private static net.minecraft.world.level.ChunkPos lastFortressStart;

    /**
     * Qual estrutura do conjunto (fortaleza ou bastião, no Nether) nasce nesse pedaço: o mesmo sorteio com peso que o
     * jogo faz ao gerar (ChunkGenerator.createStructures); a que não cabe no bioma sai e sorteia de novo.
     */
    @Nullable
    private static net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure> pickStructure(ServerLevel sl,
            net.minecraft.world.level.levelgen.structure.StructureSet set, net.minecraft.world.level.ChunkPos cp, long seed) {
        var list = new java.util.ArrayList<>(set.structures());
        if (list.size() == 1) return biomeFits(sl, list.get(0).structure(), cp) ? list.get(0).structure() : null;
        var random = new net.minecraft.world.level.levelgen.WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(0L));
        random.setLargeFeatureSeed(seed, cp.x, cp.z);
        int total = 0;
        for (var e : list) total += e.weight();
        while (!list.isEmpty()) {
            int j = random.nextInt(total);
            int k = 0;
            for (var e : list) {
                j -= e.weight();
                if (j < 0) break;
                k++;
            }
            var e = list.get(k);
            if (biomeFits(sl, e.structure(), cp)) return e.structure();
            list.remove(k);
            total -= e.weight();
        }
        return null;
    }

    /** O bioma do começo da estrutura deixa ela nascer ali (a fortaleza começa na altura 64; o bastião, na 33). */
    private static boolean biomeFits(ServerLevel sl, net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure> st,
                                     net.minecraft.world.level.ChunkPos cp) {
        int y = st.is(BuiltinStructures.FORTRESS) ? 64 : 33;
        var biome = sl.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(
                net.minecraft.core.QuartPos.fromBlock(cp.getMinBlockX()), net.minecraft.core.QuartPos.fromBlock(y),
                net.minecraft.core.QuartPos.fromBlock(cp.getMinBlockZ()), sl.getChunkSource().randomState().sampler());
        return st.value().biomes().contains(biome);
    }

    /** "norte", "sudeste"... (o rumo que o jogo usa: 0 = sul, 90 = oeste, 180 = norte, 270 = leste). */
    private static String compass(float yaw) {
        String[] names = {"sul", "sudoeste", "oeste", "noroeste", "norte", "nordeste", "leste", "sudeste"};
        return names[Math.floorMod(Math.round(yaw / 45F), 8)];
    }

    private static float yawTo(double dx, double dz) {
        return (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
    }

    /**
     * No Nether, com menos de 16 blocos pra ponte e pra torre: quebra o netherrack do lado (a parede e o teto, nunca o
     * chão) e pega, como o speedrunner faz no caminho. true = pegando agora.
     */
    private boolean stockBlocks() {
        if (!inNether() || throwawayCount() >= 16) {
            stockAt = null;
            return false;
        }
        if (stockAt != null && !level.getBlockState(stockAt).is(Blocks.NETHERRACK)) stockAt = null;
        if (stockAt == null) {
            if (stockWait > 0) {
                stockWait--;
                return false;
            }
            BlockPos feet = body.blockPosition();
            double best = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(feet.offset(-2, 0, -2), feet.offset(2, 2, 2))) {
                if (!level.getBlockState(p).is(Blocks.NETHERRACK) || !inReach(p) || gaveUp.contains(p.asLong())) continue;
                boolean lava = false;
                for (Direction d : Direction.values()) lava |= level.getFluidState(p.relative(d)).is(FluidTags.LAVA);
                if (lava) continue;
                double d = body.getEyePosition().distanceToSqr(Vec3.atCenterOf(p));
                if (d < best) {
                    best = d;
                    stockAt = p.immutable();
                }
            }
            if (stockAt == null) { // nada do lado (na ponte, no corredor de tijolo): segue e tenta mais adiante
                stockWait = 40;
                return false;
            }
            think("pegando netherrack pra ponte e pra torre (tenho " + throwawayCount() + ")");
        }
        stopMoving();
        Boolean m = mine(stockAt);
        if (m == Boolean.TRUE) {
            collect(stockAt);
            stockAt = null;
        } else if (m == Boolean.FALSE) {
            gaveUp.add(stockAt.asLong());
            stockAt = null;
        }
        return true;
    }

    /**
     * Vai pra fortaleza do Nether como o speedrunner: sabe mais ou menos pra que lado ela fica (o instinto, com uns 15
     * graus e um quarto da distância de erro), vai em trechos de 32 blocos olhando em volta de vez em quando, e quando
     * vê os tijolos dela (de longe: a fortaleza é grande) vai direto pra lá. No caminho junta netherrack pra ponte.
     */
    private final class GoFortress implements Objective {
        @Nullable
        BlockPos felt, leg;
        float heading = Float.NaN;
        int legs, legFails, seek, misses;

        @Override
        public String name() {
            return "indo pra fortaleza do Nether";
        }

        @Override
        public void giveUp() {
            leg = null;
            legFails++;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (!inNether()) return false;
            if (collecting()) return null;
            if (atFortress()) {
                think("cheguei na fortaleza do Nether");
                return true;
            }
            if (stockBlocks()) return null;
            BlockPos brick = senses.nearest(RunSenses.Kind.NETHER_BRICK, level, body.getEyePosition(), p -> !gaveUp.contains(p.asLong()));
            if (brick != null) {
                think("vi a fortaleza (" + brick.toShortString() + "): indo lá");
                Boolean r = follow("fortaleza " + brick.asLong(), nearGoal(brick, 3D));
                if (r == Boolean.FALSE) gaveUp.add(brick.asLong());
                return null;
            }
            // olha em volta no começo e a cada 2 trechos (a fortaleza aparece de longe, do outro lado do lago de lava)
            if (seek < 60) {
                if (seek == 0) think("olhando em volta procurando a fortaleza");
                seek++;
                lookAround();
                return null;
            }
            if (felt == null && misses == 0) {
                BlockPos h = fortressHint();
                if (h != null) {
                    double dx = h.getX() - body.getX(), dz = h.getZ() - body.getZ();
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    float yaw = yawTo(dx, dz) + (rng.nextFloat() - 0.5F) * 30F;
                    double guess = dist * (0.8D + rng.nextDouble() * 0.4D);
                    Vec3 d = Vec3.directionFromRotation(0F, yaw);
                    felt = BlockPos.containing(body.getX() + d.x * guess, body.getY(), body.getZ() + d.z * guess);
                    think("instinto: a fortaleza fica pro " + compass(yaw) + ", uns " + Math.max(10, Math.round(guess / 10D) * 10) + " blocos");
                }
            }
            if (leg == null) {
                float yaw;
                double len = 32D;
                if (felt != null) {
                    double dx = felt.getX() - body.getX(), dz = felt.getZ() - body.getZ();
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist < 20D) {
                        // chegou onde achava e não viu nada: procura em volta (o instinto acerta a região, não o lugar)
                        misses++;
                        felt = fortressHint == null || misses > 6 ? null
                                : fortressHint.offset(rng.nextInt(97) - 48, 0, rng.nextInt(97) - 48);
                        seek = 0;
                        think("a fortaleza não estava aqui: procurando em volta");
                        return null;
                    }
                    yaw = yawTo(dx, dz);
                    len = Math.min(32D, dist);
                } else {
                    if (Float.isNaN(heading)) heading = body.getYRot();
                    yaw = heading;
                }
                // o último trecho não deu (parede de lava, penhasco): desvia 45, 90, 135 graus, um lado de cada vez
                if (legFails > 0) yaw += (legFails % 2 == 1 ? 1F : -1F) * 45F * ((legFails + 1) / 2);
                yaw += (rng.nextFloat() - 0.5F) * 16F;
                if (felt == null && legFails > 0) heading = yaw;
                Vec3 d = Vec3.directionFromRotation(0F, yaw);
                leg = BlockPos.containing(body.getX() + d.x * len, body.getY(), body.getZ() + d.z * len);
                think(felt != null ? "indo pro " + compass(yaw) + " (o instinto diz que a fortaleza é pra lá)" : "andando pelo Nether procurando a fortaleza");
            }
            travelling = true;
            Boolean r;
            try {
                r = follow("trecho " + leg.asLong(), xzGoal(leg, 3D));
            } finally {
                travelling = false;
            }
            if (r != null) {
                legFails = r == Boolean.FALSE ? Math.min(legFails + 1, 6) : 0;
                leg = null;
                if (++legs % 2 == 0) seek = 0;
            }
            return null;
        }
    }

    /**
     * Na fortaleza, caça blaze até ter as varas (cada blaze solta 0 ou 1). A briga é no {@link #fight()}: o blaze que
     * vem pra cima dele. Aqui: o blaze que ele vê longe (vai até ele); a gaiola do blaze que ele viu (fica perto dela
     * esperando eles nascerem, como o speedrunner; a gaiola só solta blaze com um jogador a até 16 blocos); senão anda
     * pela fortaleza (pontes e corredores), olhando.
     */
    private final class HuntBlazes implements Objective {
        final int want;
        @Nullable
        BlockPos walkTo;
        /** O trecho de agora é "andar pra lá" (só x/z: a parte da fortaleza que ele ainda não viu), não um chão visto. */
        boolean walkFlat;
        final Set<Long> visited = new HashSet<>();
        int seek, waited, nothingNew, heardId = -1;
        @Nullable
        BlockPos atSpawner;
        @Nullable
        GoFortress lost;

        HuntBlazes(int want) {
            this.want = want;
        }

        @Override
        public String name() {
            return "caçando blaze (varas " + inv.count(Items.BLAZE_ROD) + "/" + want + ")";
        }

        @Override
        public void giveUp() {
            if (walkTo != null) gaveUp.add(walkTo.asLong());
            walkTo = null;
            // o vigia largou ele parado na gaiola (ela não solta blaze): essa gaiola descansa um tempo
            if (atSpawner != null) restSpawner.put(atSpawner.asLong(), level.getGameTime() + 2400L);
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (!inNether()) return false;
            if (collecting()) return null;
            if (inv.count(Items.BLAZE_ROD) >= want) {
                think("tenho as " + want + " varas de blaze");
                return true;
            }
            // a vara que caiu (o blaze morre no ar: ela cai no chão, às vezes longe dele)
            if (fetchDrop(st -> st.is(Items.BLAZE_ROD), "a vara de blaze") == null) return null;
            long now = level.getGameTime();
            // um blaze que ele está vendo e que não veio pra briga (longe, atrás da cerca): vai até ele
            Mob blaze = seenBlaze(now);
            if (blaze != null) {
                waited = 0;
                think("vi um blaze: indo até ele");
                Boolean r = follow("blaze " + blaze.getId(), nearGoal(blaze.blockPosition(), 3D));
                if (r == Boolean.FALSE) ignoreFoe.put(blaze.getId(), now + 400L);
                return null;
            }
            // ouviu um blaze (a respiração dele se ouve de longe, atrás da parede): vai pro lado do barulho (o mesmo blaze
            // até chegar: com vários blazes fazendo barulho ele não fica trocando de rumo a cada passo)
            RunMemory.Creature heard = heardId >= 0 ? memory.get(heardId) : null;
            if (heard == null || !heard.heardWithin(now, 200) || !(level.getEntity(heard.id) instanceof Blaze hb) || !hb.isAlive()) {
                heard = heardBlaze(now);
                heardId = heard == null ? -1 : heard.id;
            }
            if (heard != null && heard.pos != null) {
                BlockPos at = BlockPos.containing(heard.pos);
                think("ouvi um blaze: indo pro lado do barulho");
                Boolean r = follow("som de blaze " + heard.id, nearGoal(at, 4D));
                if (r == Boolean.FALSE) ignoreFoe.put(heard.id, now + 400L);
                if (r != null) { // chegou (ou não dá): esquece esse barulho
                    heard.heardAt = Long.MIN_VALUE / 2;
                    heardId = -1;
                }
                return null;
            }
            BlockPos spawner = senses.nearest(RunSenses.Kind.SPAWNER, level, body.getEyePosition(),
                    p -> restSpawner.getOrDefault(p.asLong(), Long.MIN_VALUE) < now);
            atSpawner = null;
            if (spawner != null) {
                Vec3 c = Vec3.atCenterOf(spawner);
                if (body.getEyePosition().distanceTo(c) > 3.2D) {
                    waited = 0;
                    think("vi a gaiola do blaze (" + spawner.toShortString() + "): indo pra perto dela");
                    // colado na gaiola: os blazes nascem a até 4 blocos dela, a maioria no alcance da espada
                    Boolean r = follow("gaiola " + spawner.asLong(), nearGoal(spawner, 2.0D));
                    if (r == Boolean.FALSE) restSpawner.put(spawner.asLong(), now + 1200L);
                    return null;
                }
                // perto da gaiola: espera os blazes nascerem, a espada na mão, olhando em volta
                atSpawner = spawner;
                stopMoving();
                hold(inv.bestWeapon());
                if (waited++ == 0) think("na gaiola do blaze: esperando eles nascerem");
                if (waited % 100 < 70) lookAround();
                else lookAt(c, 20F);
                // 28 s sem nascer nada (a gaiola só solta blaze com um jogador a até 16 blocos): procura blaze solto pela
                // fortaleza e volta pra gaiola daqui a 1 min (antes do vigia de 30 s largar tudo e ele voltar pra ela)
                if (waited > 560) {
                    restSpawner.put(spawner.asLong(), now + 1200L);
                    waited = 0;
                    atSpawner = null;
                    think("a gaiola não soltou blaze: andando pela fortaleza");
                }
                return null;
            }
            // anda pela fortaleza: um chão de tijolo que ainda não visitou, e olha em volta em cada parada
            if (seek < 40) {
                if (seek == 0) think("olhando em volta procurando blaze");
                seek++;
                lookAround();
                return null;
            }
            if (walkTo == null) {
                walkTo = fortressFloor(visited);
                walkFlat = false;
                if (walkTo == null && atFortress()) {
                    // nada novo à vista (o corredor todo visto): anda pra parte da fortaleza que ainda não viu (o meio
                    // dela; ou um rumo novo), e depois de duas vezes sem nada novo volta a rondar o que já viu (os blazes
                    // nascem com o tempo)
                    if (++nothingNew >= 2) {
                        visited.clear();
                        nothingNew = 0;
                    }
                    walkTo = wanderLeg();
                    walkFlat = true;
                    think("nada novo por aqui: andando pra outra parte da fortaleza");
                } else if (walkTo == null) {
                    // não lembra da fortaleza (o mundo carregou de novo, ele se afastou): o instinto de novo
                    if (lost == null) lost = new GoFortress();
                    Boolean r = lost.tick();
                    if (r != null) {
                        lost = null;
                        seek = 0;
                    }
                    return null;
                } else {
                    nothingNew = 0;
                    think((openAbove(walkTo) ? "indo pra ponte da fortaleza" : "andando pela fortaleza") + " procurando blaze ("
                            + walkTo.toShortString() + ")");
                }
                lost = null;
                visited.add(cell(walkTo));
            }
            Boolean r = follow("fortaleza " + walkTo.asLong(), walkFlat ? xzGoal(walkTo, 3D) : nearGoal(walkTo, 2D));
            if (r != null) {
                if (r == Boolean.FALSE) gaveUp.add(walkTo.asLong());
                walkTo = null;
                seek = 0;
            }
            return null;
        }
    }

    /**
     * Um trecho de 24 blocos pra parte da fortaleza que ele ainda não viu: pro meio dela (o instinto) se está longe do
     * meio; senão um rumo que ele vai mudando.
     */
    private BlockPos wanderLeg() {
        BlockPos hint = fortressHint();
        BlockPos throne = restSpawnersAll() ? null : throneFelt();
        float yaw;
        if (throne != null && sqr(throne.getX() - body.getX()) + sqr(throne.getZ() - body.getZ()) > 12D * 12D && rng.nextInt(4) > 0) {
            yaw = yawTo(throne.getX() - body.getX(), throne.getZ() - body.getZ()); // o instinto da gaiola
        } else if (hint != null && sqr(hint.getX() - body.getX()) + sqr(hint.getZ() - body.getZ()) > 40D * 40D && rng.nextInt(3) > 0) {
            yaw = yawTo(hint.getX() - body.getX(), hint.getZ() - body.getZ());
        } else {
            yaw = body.getYRot() + 60F + rng.nextFloat() * 240F;
        }
        Vec3 d = Vec3.directionFromRotation(0F, yaw);
        return BlockPos.containing(body.getX() + d.x * 24D, body.getY(), body.getZ() + d.z * 24D);
    }

    /** As gaiolas que não soltaram blaze (descansam um tempo; fica no cérebro: o objetivo novo lembra). */
    private final Map<Long, Long> restSpawner = new HashMap<>();

    /** A gaiola que ele sente já foi achada e está descansando (não solta blaze): o instinto não puxa pra ela agora. */
    private boolean restSpawnersAll() {
        if (throneFelt == null || restSpawner.isEmpty()) return false;
        long now = level.getGameTime();
        for (Map.Entry<Long, Long> e : restSpawner.entrySet()) {
            if (e.getValue() > now && BlockPos.of(e.getKey()).distSqr(throneFelt) < 20 * 20) return true;
        }
        return false;
    }

    /** O blaze que ele ouviu (e não viu) nos últimos 10 s, até 40 blocos, o mais perto. */
    @Nullable
    private RunMemory.Creature heardBlaze(long now) {
        RunMemory.Creature best = null;
        double bestD = 40D * 40D;
        for (RunMemory.Creature c : memory.recent(now, 200)) {
            if (!c.heardWithin(now, 200) || c.pos == null || !(level.getEntity(c.id) instanceof Blaze b) || !b.isAlive()) continue;
            Long ig = ignoreFoe.get(c.id);
            if (ig != null && ig > now) continue;
            double d = body.position().distanceToSqr(c.pos);
            if (d < bestD) {
                best = c;
                bestD = d;
            }
        }
        return best;
    }

    /** O blaze mais perto que ele viu nos últimos 5 s (e que não deixou de lado por não alcançar). */
    @Nullable
    private Mob seenBlaze(long now) {
        Mob best = null;
        double bestD = 48D * 48D;
        for (RunMemory.Creature c : memory.recent(now, 100)) {
            if (!c.seenWithin(now, 100) || !(level.getEntity(c.id) instanceof Blaze b) || !b.isAlive()) continue;
            Long ig = ignoreFoe.get(b.getId());
            if (ig != null && ig > now) continue;
            double d = body.distanceToSqr(b);
            if (d < bestD) {
                best = b;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * O instinto da gaiola do blaze: o speedrunner conhece o jeito da fortaleza e sabe mais ou menos pra que lado fica a
     * gaiola (ela fica num "trono" do lado de uma ponte). Aqui: o trono mais perto, entre as peças da fortaleza, com erro
     * de uns 8 blocos; ele só VÊ a gaiola quando ela entra na vista ({@link RunSenses#lookForSpawners}).
     */
    @Nullable
    private BlockPos throneFelt() {
        if (throneLooked || !(level instanceof ServerLevel sl)) return throneFelt;
        fortressHint();
        if (fortressStart == null) return null;
        throneLooked = true;
        try {
            var fortress = sl.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(BuiltinStructures.FORTRESS);
            if (fortress.isEmpty()) return null;
            var chunk = sl.getChunk(fortressStart.x, fortressStart.z, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS);
            var start = sl.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), fortress.get().value(), chunk);
            if (start == null || !start.isValid()) return null;
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (var piece : start.getPieces()) {
                if (!(piece instanceof net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces.MonsterThrone)) continue;
                BlockPos c = piece.getBoundingBox().getCenter();
                double d = c.distSqr(body.blockPosition());
                if (d < bestD) {
                    bestD = d;
                    best = c;
                }
            }
            if (best != null) {
                throneFelt = best.offset(rng.nextInt(17) - 8, 0, rng.nextInt(17) - 8);
                think("instinto: a gaiola do blaze deve ficar pro " + compass(yawTo(throneFelt.getX() - body.getX(), throneFelt.getZ() - body.getZ())));
            }
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a gaiola", e);
        }
        return throneFelt;
    }

    /**
     * Um chão da fortaleza que ele viu (tijolo com dois blocos livres em cima), ainda não visitado, a uns 28 blocos. Como
     * o speedrunner: prefere as pontes (no aberto, sem teto: é onde ficam a gaiola do blaze e os blazes; no corredor
     * fechado ele só vê parede) e o rumo do meio da fortaleza (o começo dela é um cruzamento de pontes: o instinto).
     */
    @Nullable
    private BlockPos fortressFloor(Set<Long> visited) {
        BlockPos feet = body.blockPosition();
        BlockPos hint = fortressHint();
        double here = hint == null ? 0D : Math.sqrt(sqr(feet.getX() - hint.getX()) + sqr(feet.getZ() - hint.getZ()));
        BlockPos throne = restSpawnersAll() ? null : throneFelt();
        double hereThrone = throne == null ? 0D : Math.sqrt(sqr(feet.getX() - throne.getX()) + sqr(feet.getZ() - throne.getZ()));
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        for (BlockPos b : senses.knownNear(RunSenses.Kind.NETHER_BRICK, feet, 64D)) {
            BlockPos f = b.above();
            if (!level.isLoaded(f) || !level.getBlockState(b).is(Blocks.NETHER_BRICKS) || !fits(f)) continue;
            if (visited.contains(cell(f)) || gaveUp.contains(f.asLong())) continue;
            if (edge(f)) continue; // a mureta da ponte (o vazio do lado): o meio da ponte serve igual
            double d = Math.sqrt(f.distSqr(feet));
            if (d < 8D) continue;
            double score = -Math.abs(d - 28D) * 0.5D;
            if (openAbove(f)) score += 12D;
            // o lado da fortaleza mais longe de onde ele já andou (cobre a fortaleza toda, em vez de rondar o mesmo canto)
            score += Math.min(6, cellsFrom(visited, cell(f))) * 2.5D;
            // o instinto da gaiola: chegar mais perto dela pesa mais que tudo (até uns 12 blocos dela: dali ele vê)
            if (throne != null && hereThrone > 12D) {
                score += Math.max(0D, hereThrone - Math.sqrt(sqr(f.getX() - throne.getX()) + sqr(f.getZ() - throne.getZ()))) * 1.5D;
            }
            // longe do meio da fortaleza, ir pro meio pesa mais que tudo (a ponte comprida da ponta leva pro nada); já no
            // meio, não puxa mais (senão ele ficava rondando o meio e não ia pras pontes em volta, onde fica a gaiola)
            if (hint != null && here > 40D) {
                score += Math.max(0D, here - Math.sqrt(sqr(f.getX() - hint.getX()) + sqr(f.getZ() - hint.getZ()))) * 1.0D;
            }
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        return best;
    }

    private static double sqr(double v) {
        return v * v;
    }

    /** Quantos pedaços (8x8) até o pedaço visitado mais perto (sem nenhum visitado: 6). */
    private static int cellsFrom(Set<Long> visited, long c) {
        int cx = BlockPos.getX(c), cz = BlockPos.getZ(c), best = 6;
        for (long v : visited) best = Math.min(best, Math.max(Math.abs(BlockPos.getX(v) - cx), Math.abs(BlockPos.getZ(v) - cz)));
        return best;
    }

    /** Em pé ali, algum lado é o vazio (sem chão até 3 blocos pra baixo). */
    private boolean edge(BlockPos feet) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!safeSpot(Vec3.atBottomCenterOf(feet.relative(d)))) return true;
        }
        return false;
    }

    /** Sem teto em cima (a ponte da fortaleza, não o corredor fechado). */
    private boolean openAbove(BlockPos feet) {
        for (int k = 2; k <= 7; k++) {
            if (!level.getBlockState(feet.above(k)).isAir()) return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ andar

    private void clearPath() {
        path = null;
        pathKey = null;
        pathStep = 0;
        stepTicks = 0;
        replans = 0;
        nudges = 0;
    }

    /**
     * Segue um caminho até a meta (o caminho é refeito se mudou a meta, se travou ou se só deu pra chegar perto).
     * null = andando; true = chegou; false = não tem como.
     */
    @Nullable
    private Boolean follow(Object key, RunPath.Goal goal) {
        BlockPos feet = body.blockPosition();
        if (!key.equals(pathKey)) {
            clearPath();
            pathKey = key;
        }
        if (path == null) {
            if (goal.done(feet)) return true;
            path = travelling ? RunPath.find(level, feet, goal, costs, 8000, 1.5D) : RunPath.find(level, feet, goal, costs, 5000);
            pathStep = 0;
            stepTicks = 0;
            stepBest = Float.MAX_VALUE;
            if (verbose) {
                System.out.println("[RUN] " + age + " caminho de " + feet.toShortString() + ": "
                        + (path == null ? "nenhum" : path.steps.size() + " passos" + (path.complete ? "" : " (parcial)")
                        + " " + kinds(path)));
            }
            if (path == null || path.steps.isEmpty()) {
                path = null;
                return ++replans > 2 ? Boolean.FALSE : null;
            }
        }
        if (pathStep >= path.steps.size()) {
            boolean complete = path.complete;
            path = null;
            if (complete || goal.done(body.blockPosition())) return true;
            return ++replans > 6 ? Boolean.FALSE : null;
        }
        skipAhead();
        RunPath.Step st = path.steps.get(pathStep);
        Boolean r = doStep(st);
        if (mining != null) stepTicks = 0; // quebrando o que está no caminho: não é travar
        if (r == Boolean.TRUE) {
            pathStep++;
            stepTicks = 0;
            stepBest = Float.MAX_VALUE;
        } else if (r == null && ++stepTicks >= 30 && stepTicks < 46) {
            wiggle(st); // 1,5 s sem chegar mais perto: o jogador pula e mexe pro lado (quina, meio-bloco, bicho na frente)
        } else if (r == Boolean.FALSE || stepTicks > 70) {
            if (verbose) {
                System.out.println("[RUN] " + age + " travou no passo " + pathStep + " (" + kindName(st.kind()) + " pra "
                        + st.feet().toShortString() + ") em " + String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f",
                        body.getX(), body.getY(), body.getZ()) + (r == Boolean.FALSE ? " (não deu)" : " (tempo)") + " " + stuckInfo(st));
            }
            // marca o lugar e pensa o caminho de novo daqui, por outro lado (o mesmo caminho travaria de novo); o
            // destino nunca (a frente do portal, o item: sem ele não tem objetivo)
            if (avoidUntil.size() > 256) avoidUntil.clear();
            if (!goal.done(st.feet())) avoidUntil.put(st.feet().asLong(), level.getGameTime() + 600L);
            path = null;
            stopMoving();
            if (++replans > 6) return false;
        }
        return null;
    }

    /** Travou sem chegar mais perto: um pulo (se está no chão) e um passinho pro lado, como o jogador faz. */
    private void wiggle(RunPath.Step st) {
        if (stepTicks == 30 && body.onGround() && headroom()) body.getJumpControl().jump();
        float side = (age / 8) % 2 == 0 ? 0.7F : -0.7F;
        // o passinho pro lado (e um pouco pra frente) só se tem chão lá: na beira da ponte, o lado é o vazio
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        Vec3 to = body.position().add(Mth.cos(yaw) * side * 1.3D - Mth.sin(yaw) * 0.5D, 0D, Mth.sin(yaw) * side * 1.3D + Mth.cos(yaw) * 0.5D);
        if (safeSpot(to)) body.getMoveControl().strafe(0.4F, side);
    }

    /** O que tinha em volta quando travou (pro log do teste: achar a causa de verdade). */
    private String stuckInfo(RunPath.Step st) {
        StringBuilder sb = new StringBuilder("[");
        sb.append(body.onGround() ? "chão" : "ar");
        if (body.horizontalCollision) sb.append(" batendo");
        if (body.isInWater()) sb.append(" água");
        sb.append(String.format(java.util.Locale.ROOT, " vel=%.2f", body.getDeltaMovement().horizontalDistance()));
        BlockPos to = st.feet();
        sb.append(" pés:").append(blockName(to)).append(" cabeça:").append(blockName(to.above()))
                .append(" chão:").append(blockName(to.below()));
        for (Entity e : level.getEntities(body, body.getBoundingBox().inflate(0.6D))) {
            sb.append(" bicho:").append(e.getType().toShortString());
        }
        return sb.append(']').toString();
    }

    private String blockName(BlockPos p) {
        BlockState bs = level.getBlockState(p);
        String n = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(bs.getBlock()).getPath();
        return bs.getCollisionShape(level, p).isEmpty() ? n : n + "*";
    }

    /** Um passo: abre o caminho (de cima pra baixo), sobe pondo bloco, ou anda até o próximo bloco. */
    @Nullable
    private Boolean doStep(RunPath.Step s) {
        BlockPos to = s.feet();
        for (BlockPos b : toClear(s)) {
            BlockState bs = level.getBlockState(b);
            if (RunPath.passable(level, b, bs)) continue;
            stopMoving();
            Boolean m = mine(b);
            return m == Boolean.FALSE ? Boolean.FALSE : null;
        }
        if (s.kind() == RunPath.PILLAR) return pillar(s.from());
        if (s.kind() == RunPath.BRIDGE && level.getBlockState(to.below()).canBeReplaced()) return bridge(s.from(), to.below());
        Vec3 target = Vec3.atBottomCenterOf(to);
        // andando: vai reto até o nó mais longe que dá pra alcançar em linha reta (o jogador não anda em zigue-zague
        // de quadradinho em quadradinho; segura o W olhando pra onde vai)
        Vec3 goTo = target;
        if (s.kind() == RunPath.WALK) {
            int far = straightReach();
            if (far > pathStep) goTo = Vec3.atBottomCenterOf(path.steps.get(far).feet());
        }
        double runX = goTo.x - body.getX(), runZ = goTo.z - body.getZ();
        double run = Math.sqrt(runX * runX + runZ * runZ);
        // a reta termina na beira (a ponte da fortaleza, o barranco): chega andando, sem o embalo da corrida e do pulo
        // (o embalo levava ele um bloco além do fim da reta)
        boolean edge = run > 1.0E-3D && !safeSpot(goTo.add(runX / run * 1.1D, 0D, runZ / run * 1.1D));
        // corre nas retas (e continua correndo no ar do pulo); pára de correr se bateu em algo, como o jogador
        boolean sprint = s.kind() == RunPath.WALK && !body.isInWater() && !body.horizontalCollision
                && (run >= (edge ? 4.5D : 2.5D) || (body.isSprinting() && !body.onGround()));
        moveTo(goTo, sprint);
        lookAhead(goTo, s.kind());
        double dx = body.getX() - target.x, dz = body.getZ() - target.z;
        double flat = dx * dx + dz * dz;
        if (s.kind() == RunPath.UP && flat < 1.4D && body.onGround()) body.getJumpControl().jump();
        // corre pulando nas retas (o jogador acelera assim: o pulo correndo empurra pra frente)
        if (sprint && run >= (edge ? 5.5D : 2.8D) && body.onGround() && hopWait == 0 && headroom()) {
            body.getJumpControl().jump();
            hopWait = 3;
            hops++;
        }
        // boiando ele fica mais alto que o bloco da água (até ~0,7): na água a altura conta com folga
        boolean levelOk = body.isInWater() ? Math.abs(body.getY() - to.getY()) < 1.0D
                : Math.abs(body.getY() - to.getY()) < 0.6D && body.onGround();
        if (flat < (s.kind() == RunPath.WALK ? 0.3D : 0.12D) && levelOk) return true;
        // sem chegar mais perto por muito tempo = travou
        if (flat < stepBest - 0.01F) {
            stepBest = (float) flat;
            stepTicks = Math.min(stepTicks, 20);
        }
        return null;
    }

    private static String kindName(int k) {
        return switch (k) {
            case RunPath.WALK -> "anda";
            case RunPath.UP -> "sobe";
            case RunPath.DOWN -> "desce";
            case RunPath.DROP -> "cai";
            case RunPath.PILLAR -> "torre";
            case RunPath.BRIDGE -> "ponte";
            default -> "?";
        };
    }

    private static String kinds(RunPath p) {
        StringBuilder sb = new StringBuilder();
        for (RunPath.Step s : p.steps) sb.append(kindName(s.kind()).charAt(0));
        return sb.toString();
    }

    private static BlockPos[] toClear(RunPath.Step s) {
        BlockPos to = s.feet();
        // cavando o chão embaixo dos pés (o mesmo x/z): só o bloco de baixo (e cai)
        boolean straightDown = to.getX() == s.from().getX() && to.getZ() == s.from().getZ() && to.getY() < s.from().getY();
        return switch (s.kind()) {
            case RunPath.WALK, RunPath.BRIDGE -> new BlockPos[] {to.above(), to};
            case RunPath.UP -> new BlockPos[] {s.from().above(2), to.above(), to};
            case RunPath.DOWN -> straightDown ? new BlockPos[] {to} : new BlockPos[] {to.above(2), to.above(), to};
            case RunPath.DROP -> straightDown ? new BlockPos[] {s.from().below()} : new BlockPos[0];
            case RunPath.PILLAR -> new BlockPos[] {s.from().above(2)};
            default -> new BlockPos[0];
        };
    }

    /**
     * A ponte: parado na beira (no meio do bloco de onde sai), agachado, olha pra baixo, pra face do bloco em que está
     * pisando que dá pro buraco, e põe o bloco ali do lado (no buraco, na lava, na água); depois anda pra cima dele.
     */
    @Nullable
    private Boolean bridge(BlockPos from, BlockPos floor) {
        ItemStack block = throwaway();
        if (block.isEmpty()) return false;
        if (!floor.equals(bridgeAt)) { // outra ponte (ou outro bloco dela): conta as falhas do zero
            bridgeAt = floor;
            bridgeFails = 0;
        }
        Vec3 c = Vec3.atBottomCenterOf(from);
        double dx = body.getX() - c.x, dz = body.getZ() - c.z;
        if (dx * dx + dz * dz > 1.2D * 1.2D || Math.abs(body.getY() - from.getY()) > 0.6D) return false; // fora do lugar
        if (dx * dx + dz * dz > 0.16D) { // ainda não está no bloco da beira: chega no meio dele (sem correr)
            moveTo(c, false);
            return null;
        }
        stopMoving();
        hold(block);
        sneak(14);
        Vec3 aim = Vec3.atCenterOf(from.below()).add((floor.getX() - from.getX()) * 0.5D, 0D, (floor.getZ() - from.getZ()) * 0.5D);
        lookAt(aim, 40F);
        if (!aimed(aim, 15F) || !body.onGround()) return null;
        if (place(floor, block)) {
            bridgeFails = 0;
            return null; // no próximo tick o chão está lá: anda
        }
        if (++bridgeFails <= 30) return null; // alguém em cima (o item, o bicho): espera sair
        bridgeFails = 0;
        return Boolean.FALSE;
    }

    private int bridgeFails;
    @Nullable
    private BlockPos bridgeAt;

    /** Sobe um bloco pondo bloco embaixo de si: agacha, pula e, lá em cima, põe o bloco onde estava. */
    @Nullable
    private Boolean pillar(BlockPos from) {
        ItemStack block = throwaway();
        if (block.isEmpty()) return false;
        // em cima do lugar certo antes de pular (empurrado pra fora dele, ele pulava do lado e caía da beira)
        Vec3 c = Vec3.atBottomCenterOf(from);
        double ox = body.getX() - c.x, oz = body.getZ() - c.z;
        if (body.onGround() && level.getBlockState(from).canBeReplaced()) {
            if (ox * ox + oz * oz > 0.8D * 0.8D || Math.abs(body.getY() - from.getY()) > 0.6D) return false; // fora: pensa de novo
            if (ox * ox + oz * oz > 0.2D * 0.2D) {
                moveTo(c, false);
                return null;
            }
        }
        hold(block);
        sneak(12);
        stopMoving();
        Vec3 aim = Vec3.atBottomCenterOf(from);
        lookAt(aim, 60F);
        if (level.getBlockState(from).canBeReplaced()) {
            if (body.onGround() && body.getY() < from.getY() + 0.5D) body.getJumpControl().jump();
            if (body.getY() >= from.getY() + 1.0D) place(from, block);
            return null;
        }
        return body.onGround() && body.getY() >= from.getY() + 0.99D ? Boolean.TRUE : null;
    }

    /**
     * O nó mais à frente (até 6) que dá pra alcançar andando reto daqui: só passos de andar, no mesmo nível, sem nada
     * pra quebrar, e a linha (com a largura do corpo) toda em chão firme e livre.
     */
    private int straightReach() {
        if (path == null) return pathStep;
        int y = path.steps.get(pathStep).feet().getY();
        if (body.getY() < y - 0.6D || body.getY() > y + 1.35D) return pathStep; // no ar do pulo correndo ainda vale
        int best = pathStep;
        int max = Math.min(path.steps.size() - 1, pathStep + 6);
        for (int k = pathStep; k <= max; k++) {
            RunPath.Step s = path.steps.get(k);
            if (s.kind() != RunPath.WALK || s.feet().getY() != y) break;
            boolean clear = true;
            for (BlockPos b : toClear(s)) {
                if (!RunPath.passable(level, b, level.getBlockState(b))) {
                    clear = false;
                    break;
                }
            }
            if (!clear) break;
            if (k == pathStep) continue;
            if (!lineWalkable(body.position(), Vec3.atBottomCenterOf(s.feet()), y)) break;
            best = k;
        }
        return best;
    }

    /** A linha reta (com a largura do corpo) passa só por chão firme, sem buraco, sem água e sem nada no caminho. */
    private boolean lineWalkable(Vec3 from, Vec3 to, int y) {
        double dx = to.x - from.x, dz = to.z - from.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-3D) return true;
        double ux = dx / len, uz = dz / len;
        double sx = -uz * 0.34D, sz = ux * 0.34D;
        BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
        for (double t = 0D; t <= len + 1.0E-3D; t += 0.25D) {
            double px = from.x + ux * t, pz = from.z + uz * t;
            for (int k = -1; k <= 1; k++) {
                c.set(Mth.floor(px + sx * k), y, Mth.floor(pz + sz * k));
                BlockState feetSt = level.getBlockState(c);
                if (!feetSt.getFluidState().isEmpty() || !RunPath.passable(level, c, feetSt)) return false;
                BlockPos head = c.above();
                if (!RunPath.passable(level, head, level.getBlockState(head))) return false;
                BlockPos floor = c.below();
                if (!RunPath.standable(level, floor, level.getBlockState(floor))) return false;
            }
        }
        return true;
    }

    /** Andando reto ele passa por cima dos nós do meio: chegou num mais à frente, pula pra ele. */
    private void skipAhead() {
        if (path == null || path.steps.get(pathStep).kind() != RunPath.WALK) return;
        BlockPos feet = body.blockPosition();
        int max = Math.min(path.steps.size() - 1, pathStep + 6);
        for (int k = pathStep + 1; k <= max; k++) {
            if (path.steps.get(k).kind() != RunPath.WALK) {
                max = k - 1;
                break;
            }
        }
        for (int k = max; k > pathStep; k--) {
            if (path.steps.get(k).feet().equals(feet)) {
                pathStep = k;
                stepTicks = 0;
                stepBest = Float.MAX_VALUE;
                return;
            }
        }
    }

    private boolean headroom() {
        BlockPos head = body.blockPosition().above(2);
        return RunPath.passable(level, head, level.getBlockState(head));
    }

    /**
     * Um passo reto na direção do bloco (a meta do caminho conta do meio do bloco; o corpo pode estar na beira).
     * true = desistiu (2 s sem a mão alcançar): quem chamou larga esse bloco.
     */
    private boolean nudgeToward(BlockPos p) {
        Vec3 c = Vec3.atBottomCenterOf(p);
        moveTo(new Vec3(c.x, body.getY(), c.z), false);
        lookAt(Vec3.atCenterOf(p), 30F);
        if (++nudges > 40) {
            nudges = 0;
            gaveUp.add(p.asLong());
            stopMoving();
            return true;
        }
        return false;
    }

    private int nudges;

    private void moveTo(Vec3 p, boolean sprint) {
        body.setSprinting(sprint);
        body.getMoveControl().setWantedPosition(p.x, p.y, p.z, sprint ? SPRINT : WALK);
    }

    private void stopMoving() {
        body.setSprinting(false);
    }

    /**
     * Olhando pra onde anda (o jogador mira pra frente e segura o W): na direção do passo, uns 4 blocos à frente, um
     * pouco pra baixo; subindo, um pouco pra cima; descendo a escada, pro chão.
     */
    private void lookAhead(Vec3 goTo, int kind) {
        double dx = goTo.x - body.getX(), dz = goTo.z - body.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.25D) {
            if (path == null || pathStep + 1 >= path.steps.size()) return;
            BlockPos n = path.steps.get(pathStep + 1).feet();
            dx = n.getX() + 0.5D - body.getX();
            dz = n.getZ() + 0.5D - body.getZ();
            len = Math.sqrt(dx * dx + dz * dz);
            if (len < 1.0E-3D) return;
        }
        double drop = switch (kind) {
            case RunPath.UP -> 0.6D;
            case RunPath.DOWN -> -2.2D;
            case RunPath.DROP, RunPath.BRIDGE -> -2.8D;
            default -> -0.6D;
        };
        Vec3 eye = body.getEyePosition();
        lookAt(new Vec3(eye.x + dx / len * 4D, eye.y + drop, eye.z + dz / len * 4D), 20F);
    }

    private void lookAround() {
        stopMoving();
        if (scanTicks <= 0) {
            scanFrom = body.getYHeadRot();
            scanTicks = 60;
        }
        float yaw = scanFrom + (60 - scanTicks) * 6F;
        scanTicks--;
        Vec3 dir = Vec3.directionFromRotation(8F, yaw);
        lookAt(body.getEyePosition().add(dir.scale(8D)), 30F);
    }

    /**
     * Vira a cabeça pra lá: de lado na velocidade dada (o giro do jogador); pra cima/baixo chega na hora, porque o
     * controle de olhar das criaturas zera o ângulo a cada tick e só deixaria 45° (ele nunca mirava no bloco bem em
     * cima ou bem embaixo).
     */
    private void lookAt(Vec3 p, float speed) {
        body.getLookControl().setLookAt(p.x, p.y, p.z, speed, 90F);
        // o jogador vira o corpo inteiro; a criatura só vira a cabeça até 75° do corpo e, parada, desiste e volta a
        // cabeça pra frente: com o alvo de lado ou atrás, o corpo vai junto
        float yaw = (float) (Mth.atan2(p.z - body.getZ(), p.x - body.getX()) * Mth.RAD_TO_DEG) - 90F;
        float diff = Mth.wrapDegrees(yaw - body.yBodyRot);
        if (Math.abs(diff) > 40F) {
            float turn = body.yBodyRot + Mth.clamp(diff, -35F, 35F);
            body.setYBodyRot(turn);
            if (!body.getMoveControl().hasWanted()) body.setYRot(turn);
        }
    }

    /** A cabeça já aponta pra lá (até tol graus). */
    private boolean aimed(Vec3 p, float tol) {
        Vec3 eye = body.getEyePosition();
        double dx = p.x - eye.x, dy = p.y - eye.y, dz = p.z - eye.z;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90F;
        float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG));
        return Math.abs(Mth.wrapDegrees(yaw - body.getYHeadRot())) < tol && Math.abs(pitch - body.getXRot()) < tol;
    }

    private void sneak(int ticks) {
        body.setShiftKeyDown(true);
        sneak = Math.max(sneak, ticks);
    }

    private boolean inReach(BlockPos p) {
        return body.getEyePosition().distanceTo(Vec3.atCenterOf(p)) <= REACH;
    }

    private RunPath.Goal mineGoal(BlockPos t) {
        Vec3 c = Vec3.atCenterOf(t);
        double eh = body.getEyeHeight();
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                if (f.equals(t) || f.above().equals(t) || f.below().equals(t)) return false;
                return c.distanceTo(new Vec3(f.getX() + 0.5D, f.getY() + eh, f.getZ() + 0.5D)) <= REACH - 0.2D;
            }

            @Override
            public double h(BlockPos f) {
                return Math.max(0D, c.distanceTo(new Vec3(f.getX() + 0.5D, f.getY() + eh, f.getZ() + 0.5D)) - 3.8D) * 4.6D;
            }
        };
    }

    private static RunPath.Goal xzGoal(BlockPos p, double r) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                double dx = f.getX() - p.getX(), dz = f.getZ() - p.getZ();
                return dx * dx + dz * dz <= r * r;
            }

            @Override
            public double h(BlockPos f) {
                double dx = f.getX() - p.getX(), dz = f.getZ() - p.getZ();
                return Math.sqrt(dx * dx + dz * dz) * 4.6D;
            }
        };
    }

    private static RunPath.Goal depthGoal(BlockPos from, int y) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.getY() <= y;
            }

            @Override
            public double h(BlockPos f) {
                double dx = f.getX() - from.getX(), dz = f.getZ() - from.getZ();
                return Math.max(0, f.getY() - y) * 30D + Math.sqrt(dx * dx + dz * dz) * 0.5D;
            }
        };
    }

    private final RunPath.Costs costs = new RunPath.Costs() {
        @Override
        public double breakTicks(BlockPos pos, BlockState st) {
            if (pos.equals(table) || level.getBlockEntity(pos) != null) return RunPath.INF;
            float h = st.getDestroySpeed(level, pos);
            if (h < 0F) return RunPath.INF;
            if (h == 0F) return 2D;
            ItemStack tool = inv.bestTool(st);
            float speed = tool.isEmpty() ? 1F : tool.getDestroySpeed(st);
            boolean harvest = !st.requiresCorrectToolForDrops() || (!tool.isEmpty() && tool.isCorrectToolForDrops(st));
            double ticks = Math.ceil(1D / (speed / h / (harvest ? 30F : 100F))) + 6D;
            // na viagem longa, cavar custa mais (mirar, bater, pegar o que caiu: no túnel reto ele andava 1 bloco/s);
            // andar pelo aberto, contornando, sai mais rápido
            if (travelling) ticks += 10D;
            return ticks > 300D ? RunPath.INF : ticks;
        }

        @Override
        public int blocks() {
            return throwawayCount();
        }

        @Override
        public boolean avoid(BlockPos feet) {
            Long until = avoidUntil.get(feet.asLong());
            return until != null && until > level.getGameTime();
        }
    };
    /** A viagem longa (o caminho até a fortaleza): busca gulosa e cavar custando mais. */
    private boolean travelling;

    /** Onde ele travou agora há pouco (o caminho novo passa por outro lado por 30 s). */
    private final Map<Long, Long> avoidUntil = new HashMap<>();

    /** Um bloco qualquer pra pôr embaixo (terra, pedregulho...), como o jogador guarda. */
    private ItemStack throwaway() {
        return inv.first(LookoutRunner::isThrowaway);
    }

    private int throwawayCount() {
        return inv.count(LookoutRunner::isThrowaway);
    }

    private static boolean isThrowaway(ItemStack s) {
        return s.is(Items.DIRT) || s.is(Items.COBBLESTONE) || s.is(Items.COBBLED_DEEPSLATE) || s.is(Items.NETHERRACK)
                || s.is(Items.GRANITE) || s.is(Items.DIORITE) || s.is(Items.ANDESITE) || s.is(Items.BLACKSTONE)
                || s.is(Items.BASALT);
    }

    // ------------------------------------------------------------------ as mãos

    /** O que está na mão aparece na mão dele (cópia: o de verdade fica no inventário). */
    private void hold(ItemStack s) {
        ItemStack cur = body.getMainHandItem();
        boolean same = s.isEmpty() ? cur.isEmpty() : ItemStack.isSameItemSameTags(cur, s);
        if (!same) body.setItemSlot(EquipmentSlot.MAINHAND, s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
    }

    private void holdOff(ItemStack s) {
        ItemStack cur = body.getOffhandItem();
        boolean same = s.isEmpty() ? cur.isEmpty() : ItemStack.isSameItemSameTags(cur, s);
        if (!same) body.setItemSlot(EquipmentSlot.OFFHAND, s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
    }

    private void stopMining() {
        if (mining != null) level.destroyBlockProgress(body.getId(), mining, -1);
        mining = null;
        progress = 0F;
    }

    /** O ponto da face do bloco que está virada pros olhos (onde o jogador mira). */
    private static Vec3 aimPoint(BlockPos pos, Vec3 eye) {
        Vec3 c = Vec3.atCenterOf(pos);
        Direction d = Direction.getNearest(eye.x - c.x, eye.y - c.y, eye.z - c.z);
        return c.add(d.getStepX() * 0.45D, d.getStepY() * 0.45D, d.getStepZ() * 0.45D);
    }

    /**
     * Quebra como o jogador: mira na face (espera a cabeça chegar lá), a melhor ferramenta na mão, o tempo de quebra
     * do jogo (sem a ferramenta certa: bem mais devagar e não cai nada; no ar e debaixo d'água: 5x mais devagar), a
     * rachadura, o som de bater e o braço. O que está na frente (folha, terra) sai antes.
     * null = quebrando; true = quebrou (ou não tinha nada); false = não dá.
     */
    @Nullable
    private Boolean mine(BlockPos target) {
        BlockState st = level.getBlockState(target);
        if (RunPath.passable(level, target, st) && st.getFluidState().isEmpty()) {
            if (target.equals(mining)) stopMining();
            return true;
        }
        if (st.getDestroySpeed(level, target) < 0F || !st.getFluidState().isEmpty()) return false;
        Vec3 eye = body.getEyePosition();
        if (eye.distanceTo(Vec3.atCenterOf(target)) > REACH + 0.6D) {
            if (verbose) System.out.println("[RUN] " + age + " longe demais pra quebrar " + target.toShortString());
            return false;
        }
        BlockPos pos = target;
        Vec3 aim = aimPoint(pos, eye);
        BlockHitResult hit = level.clip(new ClipContext(eye, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body));
        if (hit.getType() == HitResult.Type.BLOCK && !hit.getBlockPos().equals(target)) {
            BlockPos ob = hit.getBlockPos();
            BlockState os = level.getBlockState(ob);
            if (ob.equals(body.blockPosition().below()) || os.getDestroySpeed(level, ob) < 0F
                    || eye.distanceTo(Vec3.atCenterOf(ob)) > REACH || os.is(Blocks.OBSIDIAN) || os.is(Blocks.CRYING_OBSIDIAN)
                    || os.is(Blocks.NETHER_PORTAL)) return false; // a moldura do portal ele não quebra pra passar
            pos = ob.immutable();
            st = os;
            aim = aimPoint(pos, eye);
        }
        for (Direction d : Direction.values()) { // lava do lado: nunca abre (o jogador olha antes)
            if (level.getFluidState(pos.relative(d)).is(FluidTags.LAVA)) return false;
        }
        float hardness = st.getDestroySpeed(level, pos);
        ItemStack tool = inv.bestTool(st);
        hold(tool);
        lookAt(aim, 45F);
        if (!aimed(aim, 12F)) return null;
        if (!pos.equals(mining)) {
            stopMining();
            mining = pos;
            progress = 0F;
        }
        float speed = tool.isEmpty() ? 1F : tool.getDestroySpeed(st);
        int eff = tool.getEnchantmentLevel(Enchantments.BLOCK_EFFICIENCY);
        if (eff > 0 && speed > 1F) speed += eff * eff + 1;
        boolean harvest = !st.requiresCorrectToolForDrops() || (!tool.isEmpty() && tool.isCorrectToolForDrops(st));
        if (!body.onGround()) speed /= 5F;
        if (body.isEyeInFluid(FluidTags.WATER)) speed /= 5F;
        progress += hardness == 0F ? 1F : speed / hardness / (harvest ? 30F : 100F);
        body.swing(InteractionHand.MAIN_HAND, true); // segurando o botão: o jogo recomeça o balanço na metade
        if (soundWait-- <= 0) {
            SoundType s = st.getSoundType(level, pos, body);
            level.playSound(null, pos, s.getHitSound(), SoundSource.BLOCKS, (s.getVolume() + 1F) / 8F, s.getPitch() * 0.5F);
            soundWait = 4;
        }
        level.destroyBlockProgress(body.getId(), pos, Math.min(9, (int) (progress * 10F)));
        if (progress < 1F) return null;
        // quebrou
        level.destroyBlockProgress(body.getId(), pos, -1);
        BlockEntity be = level.getBlockEntity(pos);
        level.destroyBlock(pos, false, body);
        if (harvest) Block.dropResources(st, level, pos, be, body, tool);
        if (!tool.isEmpty() && tool.isDamageableItem()) tool.hurtAndBreak(1, body, e -> { });
        mining = null;
        progress = 0F;
        blocksBroken++;
        for (Direction d : Direction.values()) senses.notice(level, pos.relative(d));
        nudges = 0;
        return pos.equals(target) ? Boolean.TRUE : null;
    }

    /** Põe o bloco (agachado, olhando, o braço e o som do jogo). true = pôs. */
    private boolean place(BlockPos pos, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem bi)) return false;
        if (!level.getBlockState(pos).canBeReplaced()) return false;
        BlockState st = bi.getBlock().defaultBlockState();
        if (st.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            st = st.setValue(BlockStateProperties.HORIZONTAL_FACING, body.getDirection().getOpposite());
        }
        if (!st.canSurvive(level, pos) || !level.isUnobstructed(st, pos, CollisionContext.empty())) return false;
        level.setBlock(pos, st, 3);
        level.gameEvent(body, GameEvent.BLOCK_PLACE, pos);
        SoundType s = st.getSoundType(level, pos, body);
        level.playSound(null, pos, s.getPlaceSound(), SoundSource.BLOCKS, (s.getVolume() + 1F) / 2F, s.getPitch() * 0.8F);
        body.swing(InteractionHand.MAIN_HAND, true);
        stack.shrink(1);
        if (body.isShiftKeyDown()) sneakPlaces++;
        return true;
    }

    /**
     * Um lugar perto (até 8 blocos) onde ele cabe em pé e tem chão livre do lado pra mesa (o mais perto).
     */
    @Nullable
    private BlockPos openGround() {
        BlockPos feet = body.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int dy = -3; dy <= 2; dy++) {
            for (int dx = -8; dx <= 8; dx++) {
                for (int dz = -8; dz <= 8; dz++) {
                    double d = dx * dx + dz * dz + dy * dy * 2;
                    if (d >= bestD || (dx == 0 && dz == 0)) continue;
                    q.set(feet.getX() + dx, feet.getY() + dy, feet.getZ() + dz);
                    if (!level.isLoaded(q) || !fits(q)) continue;
                    boolean side = false;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        BlockPos t = q.relative(dir);
                        if (level.getBlockState(t).canBeReplaced() && level.getFluidState(t).isEmpty()
                                && RunPath.standable(level, t.below(), level.getBlockState(t.below()))) {
                            side = true;
                            break;
                        }
                    }
                    if (side) {
                        best = q.immutable();
                        bestD = d;
                    }
                }
            }
        }
        return best;
    }

    /** O corpo cabe em pé aqui (chão firme, dois blocos livres, sem água). */
    private boolean fits(BlockPos p) {
        BlockState f = level.getBlockState(p), h = level.getBlockState(p.above()), b = level.getBlockState(p.below());
        return f.getFluidState().isEmpty() && RunPath.passable(level, p, f) && RunPath.passable(level, p.above(), h)
                && RunPath.standable(level, p.below(), b);
    }

    /** Chegar a até r blocos dali (em 3D). */
    private static RunPath.Goal nearGoal(BlockPos p, double r) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.distSqr(p) <= r * r;
            }

            @Override
            public double h(BlockPos f) {
                return Math.max(0D, Math.sqrt(f.distSqr(p)) - r) * 4.6D;
            }
        };
    }

    private static RunPath.Goal atGoal(BlockPos p) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.equals(p);
            }

            @Override
            public double h(BlockPos f) {
                return Math.sqrt(f.distSqr(p)) * 4.6D;
            }
        };
    }

    /** Onde pôr a mesa: do lado (ou a 2 blocos), no chão firme, fora do corpo dele e dos lugares que não deram. */
    @Nullable
    private BlockPos tableSpot(Set<Long> bad) {
        BlockPos feet = body.blockPosition();
        Direction face = body.getDirection();
        for (int k = 0; k < 4; k++) {
            int dist = k % 2 == 0 ? 1 : 2, dy = k < 2 ? 0 : -1; // do lado; a 2; um degrau abaixo
            for (Direction d : new Direction[] {face, face.getClockWise(), face.getCounterClockWise(), face.getOpposite()}) {
                BlockPos p = feet.relative(d, dist).above(dy);
                if (bad.contains(p.asLong()) || body.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(p))) continue;
                if (level.getBlockState(p).canBeReplaced() && RunPath.standable(level, p.below(), level.getBlockState(p.below()))
                        && body.getEyePosition().distanceTo(Vec3.atCenterOf(p)) <= REACH) {
                    return p;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ pegar o que caiu

    private static final int COLLECT_TICKS = 140;

    private void collect(BlockPos at) {
        collectAt = at.immutable();
        collectTicks = COLLECT_TICKS;
    }

    /**
     * Vai pegar o que caiu do bloco que ele quebrou (até 7 s): no mesmo nível e perto, anda reto até lá; se caiu num
     * buraco ou num degrau, vai pelo caminho (desce, sobe). true = ainda pegando.
     */
    private boolean collecting() {
        if (collectTicks <= 0 || collectAt == null) return false;
        collectTicks--;
        ItemEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(collectAt).inflate(6D))) {
            double d = it.distanceToSqr(body);
            if (it.isAlive() && d < bestD && d < 14D * 14D) {
                best = it;
                bestD = d;
            }
        }
        if (best == null) {
            if (collectTicks < COLLECT_TICKS - 15) {
                collectTicks = 0;
                return false;
            }
            stopMoving();
            return true; // espera cair
        }
        if (collectTicks == 0 && verbose) {
            System.out.println("[RUN] " + age + " o tempo de pegar acabou: ficou em " + best.blockPosition().toShortString());
        }
        if (goGet(best) == Boolean.FALSE) {
            if (verbose) System.out.println("[RUN] " + age + " sem caminho até o que caiu em " + best.blockPosition().toShortString());
            collectTicks = 0;
        }
        return true;
    }

    /**
     * Vai até o item no chão e pisa em cima. Parado em cima da copa (folha), quebra a folha de baixo pra ele cair.
     * null = indo; true = chegou do lado; false = não tem como chegar.
     */
    @Nullable
    private Boolean goGet(ItemEntity it) {
        Vec3 ip = it.position();
        // ainda caindo: olha e espera parar (o caminho até um ponto no ar não existe; era assim que ele largava o tronco
        // que caía no buraco do lado dele)
        if (!it.onGround() && !it.isInWater() && it.getDeltaMovement().y < -0.01D) {
            stopMoving();
            lookAt(ip.add(0D, 0.2D, 0D), 25F);
            return null;
        }
        BlockPos under = BlockPos.containing(ip.x, ip.y - 0.2D, ip.z);
        if (level.getBlockState(under).is(BlockTags.LEAVES)) {
            if (inReach(under)) {
                stopMoving();
                mine(under);
                return null;
            }
            Boolean r = follow("folha " + under.asLong(), mineGoal(under));
            return r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(under)) ? Boolean.FALSE : null;
        }
        lookAt(ip.add(0D, 0.2D, 0D), 25F);
        double fdx = ip.x - body.getX(), fdz = ip.z - body.getZ();
        if (Math.sqrt(fdx * fdx + fdz * fdz) < 3D && Math.abs(ip.y - body.getY()) < 0.45D) {
            moveTo(ip, false);
            return null;
        }
        Boolean r = follow("item " + it.getId(), pickupGoal(ip));
        if (r == Boolean.TRUE) moveTo(ip, false); // chegou do lado: pisa em cima
        return r;
    }

    /**
     * O que ele quebrou e ficou no chão (caiu no buraco do tronco, rolou no barranco, parou na copa): o jogador volta e
     * pega antes de quebrar outro. null = indo buscar; true = não tem nada largado por perto (ou desistiu dele).
     */
    @Nullable
    private Boolean fetchDrop(Predicate<ItemStack> what, String label) {
        ItemEntity it = dropId >= 0 && level.getEntity(dropId) instanceof ItemEntity e && e.isAlive() ? e : null;
        if (it == null) {
            dropId = -1;
            double bestD = 12D * 12D;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(12D, 6D, 12D))) {
                if (!e.isAlive() || !what.test(e.getItem()) || lostDrops.contains(e.getId())) continue;
                double d = e.distanceToSqr(body);
                if (d < bestD) {
                    bestD = d;
                    it = e;
                }
            }
            if (it == null) return true;
            if (lostDrops.size() > 64) lostDrops.clear();
            dropId = it.getId();
            dropTicks = 0;
            clearPath();
            think("pegando " + label + " que ficou no chão em " + it.blockPosition().toShortString());
        }
        Boolean r = ++dropTicks > 300 ? Boolean.FALSE : goGet(it);
        if (r != Boolean.FALSE) return null;
        if (verbose) System.out.println("[RUN] " + age + " desisti do que caiu em " + it.blockPosition().toShortString()
                + (dropTicks > 300 ? " (tempo)" : " (sem caminho)"));
        lostDrops.add(it.getId());
        dropId = -1;
        clearPath();
        return true;
    }

    /**
     * O tronco cai no chão quando quebra (os troncos de baixo saem antes); o galho da copa cai em cima das folhas, onde a
     * mão não chega: esse ele deixa (o jogador corta o tronco, não a copa).
     */
    private boolean dropsToGround(BlockPos p) {
        BlockPos.MutableBlockPos q = p.mutable();
        for (int k = 0; k < 16; k++) {
            q.move(Direction.DOWN);
            BlockState s = level.getBlockState(q);
            if (s.is(BlockTags.LOGS) || s.getCollisionShape(level, q).isEmpty()) continue;
            return !s.is(BlockTags.LEAVES);
        }
        return true;
    }

    /** Onde os pés podem estar pra pegar o item (a mão do jogador pega a 1 bloco de lado e meio de altura). */
    private static RunPath.Goal pickupGoal(Vec3 item) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                double dx = Math.abs(f.getX() + 0.5D - item.x), dz = Math.abs(f.getZ() + 0.5D - item.z);
                return dx <= 1.0D && dz <= 1.0D && item.y >= f.getY() - 0.45D && item.y <= f.getY() + 1.6D;
            }

            @Override
            public double h(BlockPos f) {
                double dx = f.getX() + 0.5D - item.x, dz = f.getZ() + 0.5D - item.z, dy = f.getY() - item.y;
                return Math.sqrt(dx * dx + dz * dz + dy * dy) * 4.6D;
            }
        };
    }

    private void pickUp() {
        if (age % 2 != 0) return;
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(1.0D, 0.5D, 1.0D))) {
            if (!it.isAlive() || it.hasPickUpDelay()) continue;
            ItemStack st = it.getItem();
            int before = st.getCount();
            ItemStack left = inv.add(st);
            int taken = before - left.getCount();
            if (taken <= 0) continue;
            body.take(it, taken);
            if (left.isEmpty()) it.discard();
            else it.setItem(left);
        }
    }

    // ------------------------------------------------------------------ perigo e luta

    /** Os monstros tratam ele como tratam o jogador (o zumbi vem, o creeper chega perto pra explodir). */
    private void provoke() {
        boolean dark = !level.isDay();
        for (Monster m : level.getEntitiesOfClass(Monster.class, body.getBoundingBox().inflate(16D),
                m -> m != body && m.isAlive() && m.getTarget() == null && !(m instanceof FroggydudeEntity))) {
            if (m.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("lookout")) continue;
            if (hunts(m, dark) && m.hasLineOfSight(body)) m.setTarget(body);
        }
    }

    /**
     * Os monstros que caçam o jogador (e, aqui, ele). O piglin zumbi é Zombie pro jogo, mas é neutro: só vem se apanhar
     * (e aí vem o bando inteiro); o ghast, o cubo de magma e o hoglin só atacam jogador de verdade: ele deixa quietos.
     */
    private static boolean hunts(Mob m, boolean dark) {
        return m instanceof Creeper || (m instanceof Zombie && !(m instanceof ZombifiedPiglin)) || m instanceof AbstractSkeleton
                || m instanceof Witch || m instanceof Blaze || (m instanceof Spider && dark);
    }

    /**
     * O perigo que ele vai resolver agora, entre os monstros que ele PERCEBEU nos últimos 3 s (viu ou ouviu): creeper
     * perto (ou chiando), quem vem nele, qualquer um colado; quem bateu nele ele sabe quem foi.
     */
    @Nullable
    private Mob pickFoe() {
        long now = level.getGameTime();
        LivingEntity hurtBy = body.getLastHurtByMob();
        boolean recent = hurtBy != null && body.tickCount - body.getLastHurtByMobTimestamp() < 120;
        Mob best = null;
        double bestD = Double.MAX_VALUE;
        for (RunMemory.Creature c : memory.recent(now, 60)) {
            if (!c.hostile || !(level.getEntity(c.id) instanceof Mob m) || !m.isAlive()) continue;
            if (m instanceof FroggydudeEntity || m.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("lookout")) {
                continue;
            }
            double d = body.distanceTo(m);
            boolean coming = m.getTarget() == body || (recent && m == hurtBy);
            if (m instanceof EnderMan && !coming) continue; // enderman: não olha, não mexe
            if ((m instanceof ZombifiedPiglin || m instanceof AbstractPiglin) && !coming) continue; // neutros: deixa quieto
            boolean fuse = m instanceof Creeper && fuseKnown(c, m, now);
            // só briga com o que está vendo: o que só ouviu atrás da parede ele olha (noticeSounds), não sai batendo na
            // pedra; o chiado bem perto ele foge mesmo sem ver; quem bateu nele ele sabe quem foi
            boolean sees = c.seenWithin(now, 40) || (recent && m == hurtBy);
            if (!sees && !(fuse && d < 5.5D)) continue;
            // o que ele não alcançava (no alto, atrás da cerca): só se chegar perto de novo (o chiado conta sempre)
            Long ignored = ignoreFoe.get(m.getId());
            if (ignored != null && ignored > now && d > 3D && !fuse) continue;
            // colado nele: só o que ataca (o cubo de magma e o ghast não ligam pra ele)
            boolean close = d < 3.5D && (coming || hunts(m, !level.isDay()));
            if (!(m instanceof Creeper && d < 8D || fuse && d < 10D || coming && d < 14D || close)) continue;
            if (d < bestD) {
                best = m;
                bestD = d;
            }
        }
        if (best == null && recent && hurtBy instanceof Mob hm && hm.isAlive() && body.distanceTo(hm) < 16D
                && !(hm instanceof FroggydudeEntity)) {
            best = hm;
        }
        return best;
    }

    /**
     * Ele sabe que o creeper vai explodir: está vendo (o piscar branco aparece na hora) ou ouviu o chiado agora há pouco
     * (o chiado não some quando o creeper faz outro barulho).
     */
    private static boolean fuseKnown(@Nullable RunMemory.Creature c, @Nullable Mob m, long now) {
        if (c == null) return false;
        if (c.seenWithin(now, 4) && m instanceof Creeper cr) return cr.getSwellDir() > 0 || now - c.fuseAt <= 10;
        return now - c.fuseAt <= 30;
    }

    /**
     * Ouviu algo que pede pra olhar e não sabe de quem é: vira a cabeça pra lá (o mais sério dos sons novos). Não fica
     * olhando a cada passo do mesmo bicho; se olhou e não viu nada (atrás da parede), esquece aquele barulho por um
     * tempo; quebrando um bloco, só larga pra olhar se for perto ou sério.
     */
    private void noticeSounds(long now) {
        List<RunMemory.Heard> news = memory.alarmsSince(lastAlarm);
        lastAlarm = memory.newestSoundSeq();
        for (RunMemory.Heard h : news) {
            RunMemory.Creature c = h.sourceId() >= 0 ? memory.get(h.sourceId()) : null;
            if (c != null && c.seenWithin(now, 40)) continue; // está vendo quem foi: nada de novo
            boolean serious = h.kind() == RunMemory.SoundKind.FUSE || h.kind() == RunMemory.SoundKind.ARROW
                    || h.kind() == RunMemory.SoundKind.EXPLOSION;
            if (c != null && !serious && now - c.lookedAt < 100) continue; // já olhou por ele agora há pouco
            if (h.pos().distanceToSqr(body.position()) < 0.25D) continue;
            if (!serious && mining != null && h.pos().distanceToSqr(body.position()) > 8D * 8D) continue; // termina o bloco
            if (!serious && now - lastGlance < 40) continue;
            if (h.kind() == RunMemory.SoundKind.PLAYER) { // jogador por perto: uma olhada de vez em quando
                if (now - lastPlayerGlance < 400) continue;
                lastPlayerGlance = now;
            }
            if (c != null) c.lookedAt = now;
            lastGlance = now;
            attendId = c != null ? c.id : -1;
            attendStart = now;
            attendAt = h.pos().add(0D, c != null ? 1.2D : 0.5D, 0D);
            attend = h.kind() == RunMemory.SoundKind.FUSE ? 12 : 20;
            think("ouvi " + h.what() + " " + RunMemory.side(body.position(), body.getYHeadRot(), h.pos()) + ": olhando o que é");
            return;
        }
    }

    /** Acabou a olhada: se não viu quem fez o barulho (atrás da parede, no buraco), deixa pra lá por ~30 s. */
    private void endGlance(long now) {
        RunMemory.Creature c = attendId >= 0 ? memory.get(attendId) : null;
        if (c != null && c.seenAt < attendStart) c.lookedAt = now + 500L;
        attendId = -1;
    }

    /**
     * Perigo perto: larga o que está fazendo (sem esquecer: volta depois) e resolve como o jogador. Creeper: bate e
     * recua (o golpe empurra); se ele começar a inflar perto, foge correndo e pulando, ou levanta o escudo. O resto:
     * a melhor arma, chega perto e bate quando a arma recarregou; escudo contra o esqueleto mirando.
     */
    private boolean fight() {
        if (age % 4 == 0 || (foe != null && !foe.isAlive())) foe = pickFoe();
        ItemStack shield = inv.first(s -> s.getItem() instanceof ShieldItem);
        holdOff(shield);
        if (foe == null) {
            if (body.isUsingItem()) body.stopUsingItem();
            return false;
        }
        stopMining();
        Mob m = foe;
        double d = body.distanceTo(m);
        boolean creeper = m instanceof Creeper;
        long now = level.getGameTime();
        ItemStack weapon = inv.bestWeapon();
        hold(weapon);
        // 10 s brigando sem chegar mais perto nem bater (o blaze no alto da ponte, o esqueleto atrás da cerca): deixa
        // esse de lado por 20 s e volta pro que estava fazendo (o caminho de verdade chega lá, a briga só anda reto)
        if (m.getId() != foeTrack) {
            foeTrack = m.getId();
            foeBest = d;
            foeStall = 0;
        } else if (d < foeBest - 0.5D) {
            foeBest = d;
            foeStall = 0;
        } else if (++foeStall > 200 && d > 3.2D && !creeper) { // (creeper nunca: ele espera o creeper de propósito)
            ignoreFoe.put(m.getId(), now + 400L);
            if (ignoreFoe.size() > 64) ignoreFoe.values().removeIf(t -> t < now);
            think("não alcanço " + RunSenses.nameOf(m) + ": deixando de lado");
            foe = null;
            foeTrack = -1;
            if (body.isUsingItem()) body.stopUsingItem();
            return false;
        }
        if (m instanceof Blaze blaze) return fightBlaze(blaze, weapon, shield);
        lookAt(m.getEyePosition(), 60F);
        if (creeper && fuseKnown(memory.get(m.getId()), m, now) && d < 5.5D) {
            if (!shield.isEmpty() && d < 3.5D) {
                raiseShield();
                body.setSprinting(false);
                think("o creeper vai explodir: escudo levantado");
            } else {
                flee(m);
                think("o creeper está inflando: correndo pra longe");
            }
            return true;
        }
        if (backOff > 0) {
            backOff--;
            stepBack(m);
            return true;
        }
        if (m instanceof AbstractSkeleton && m.isUsingItem() && !shield.isEmpty() && d > 3D) raiseShield();
        else if (body.isUsingItem()) body.stopUsingItem();
        if (d > 2.9D) {
            if (creeper && d < 4.5D) {
                body.setSprinting(false); // espera ele vir: chegar perto de creeper é pedir pra explodir
                stepBack(m);
            } else {
                approach(m, d > 5D);
            }
            think((creeper ? "creeper perto: " : "monstro: ") + "indo pra cima com " + (weapon.isEmpty() ? "a mão" : weapon.getHoverName().getString()));
            return true;
        }
        if (attackWait > 0) {
            if (creeper) stepBack(m);
            else body.setSprinting(false);
            return true;
        }
        strike(m, weapon);
        if (creeper) {
            backOff = 10;
            think("creeper: bati e estou recuando");
        } else {
            think("lutando com " + m.getName().getString());
        }
        return true;
    }

    @Nullable
    private BlockPos foeFloor;

    /**
     * Vai pra cima do monstro: reto, como o jogador, enquanto a reta é livre e chega mais perto; travou (a cerca da janela
     * da fortaleza, a parede, a beira) por 2 s: pelo caminho de verdade, contornando (o esqueleto wither do outro lado da
     * cerca ele alternava com outro e nunca chegava).
     */
    private void approach(Mob m, boolean sprint) {
        if (foeStall < 40 && !body.horizontalCollision && safeAhead(m.position())) {
            chase(m.position(), sprint);
            return;
        }
        BlockPos at = m.blockPosition();
        if (foeFloor == null || foeFloor.distSqr(at) > 4D) foeFloor = at;
        int before = pathStep;
        Boolean r = follow("monstro " + m.getId() + " " + foeFloor.asLong(), nearGoal(foeFloor, 1.5D));
        if (r == Boolean.FALSE) chase(m.position(), false);
        else if (pathStep > before) foeStall = Math.min(foeStall, 60); // contornando: andar no caminho também é chegar
    }

    /** O golpe: abaixa o escudo, o braço, o dano da arma (correndo, o golpe empurra) e a recarga da arma. */
    private void strike(Mob m, ItemStack weapon) {
        if (body.isUsingItem()) body.stopUsingItem();
        body.swing(InteractionHand.MAIN_HAND, true);
        body.doHurtTarget(m);
        hits++;
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        if (body.isSprinting() || m instanceof Creeper) m.knockback(0.5D, Mth.sin(yaw), -Mth.cos(yaw)); // o golpe correndo empurra
        attackWait = RunCombat.cooldownOf(weapon);
        foeStall = 0;
    }

    /**
     * O blaze voa e atira 3 bolas de fogo (ele fica pegando fogo um pouco antes: o jogador vê). Do jeito do jogador: vai
     * pra cima dele; quando ele "acende", levanta o escudo de frente pra ele (as bolas batem no escudo) e chega devagar;
     * bate quando ele está no alcance da espada (3 blocos) e ela recarregou; o blaze no alto ele espera descer (o blaze
     * desce até a altura de quem ele ataca), de escudo.
     */
    private boolean fightBlaze(Blaze m, ItemStack weapon, ItemStack shield) {
        Vec3 eye = body.getEyePosition();
        Vec3 mid = m.getBoundingBox().getCenter();
        lookAt(mid, 60F);
        boolean inReach = m.getBoundingBox().distanceToSqr(eye) <= 3.0D * 3.0D;
        if (inReach && attackWait == 0 && aimed(mid, 30F)) {
            strike(m, weapon);
            think("blaze: bati com " + (weapon.isEmpty() ? "a mão" : weapon.getHoverName().getString()));
            return true;
        }
        boolean charged = m.isOnFire(); // o blaze "acende" antes de atirar
        double dx = m.getX() - body.getX(), dz = m.getZ() - body.getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        double up = m.getY() - body.getY();
        // o blaze um pouco acima, perto na horizontal: o jogador pula e bate no alto do pulo
        // (na beira não: o pulo com o embalo levava ele pra fora da ponte, no mar de lava)
        if (!inReach && attackWait == 0 && flat < 2.6D && up > 0.6D && up < 3.6D && body.onGround() && headroom()
                && !edge(body.blockPosition())) {
            if (body.isUsingItem()) body.stopUsingItem();
            body.getJumpControl().jump();
            think("blaze um pouco acima: pulando pra bater");
            return true;
        }
        if (!shield.isEmpty() && body.onGround() && (charged || attackWait > 0 || up > 3D)) raiseShield();
        else if (body.isUsingItem() && !charged) body.stopUsingItem();
        boolean blocking = body.isUsingItem();
        // a vara que caiu do blaze que ele matou: pega entre um golpe e outro (o blaze de agora não está no alcance)
        ItemEntity rod = nearbyRod(5D);
        if (rod != null && !inReach) {
            if (goGet(rod) != Boolean.FALSE) {
                think("pegando a vara de blaze entre um golpe e outro");
                return true;
            }
        }
        if (flat > 1.6D) {
            // pelo caminho de verdade até o chão embaixo do blaze (sobe a escada do trono da gaiola, pula o degrau); o
            // blaze em cima do vazio (sem chão embaixo): vai reto até a beira e espera ele vir, de escudo
            BlockPos under = floorUnder(m);
            if (under != null && (blazeFloor == null || blazeFloor.distSqr(under) > 4D)) blazeFloor = under;
            Boolean r = under == null ? Boolean.FALSE : follow("blaze " + blazeFloor.asLong(), nearGoal(blazeFloor, 1.5D));
            if (r == Boolean.FALSE) {
                Vec3 to = new Vec3(m.getX(), body.getY(), m.getZ());
                if (blocking) chaseSlow(to);
                else chase(to, flat > 6D);
            }
        } else {
            body.setSprinting(false);
        }
        think(up > 3D ? "blaze no alto: esperando ele descer, de escudo"
                : charged && blocking ? "blaze vai atirar: escudo levantado" : "blaze: indo pra cima dele");
        return true;
    }

    @Nullable
    private BlockPos blazeFloor;

    /** Uma vara de blaze no chão, perto (a que caiu do blaze que ele matou). */
    @Nullable
    private ItemEntity nearbyRod(double r) {
        ItemEntity best = null;
        double bestD = r * r;
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(r))) {
            if (!it.isAlive() || !it.getItem().is(Items.BLAZE_ROD) || lostDrops.contains(it.getId())) continue;
            double d = it.distanceToSqr(body);
            if (d < bestD) {
                best = it;
                bestD = d;
            }
        }
        return best;
    }

    /** O chão logo embaixo do blaze (até 8 blocos), onde dá pra ficar em pé e bater nele; null = ele está no vazio. */
    @Nullable
    private BlockPos floorUnder(Mob m) {
        BlockPos.MutableBlockPos q = m.blockPosition().mutable();
        for (int k = 0; k <= 8; k++) {
            if (fits(q)) return q.immutable();
            if (!RunPath.passable(level, q, level.getBlockState(q)) && k > 0) return null; // bateu em parede/chão sem lugar
            q.move(Direction.DOWN);
        }
        return null;
    }

    /**
     * Vai pra cima do monstro sem cair da beira (a ponte da fortaleza, o barranco) nem pisar na lava: o passo da frente
     * precisa de chão no máximo 2 blocos abaixo (ou ser uma parede/degrau). Na beira ele para e espera o monstro vir.
     */
    private void chase(Vec3 to, boolean sprint) {
        if (!safeAhead(to)) {
            body.setSprinting(false);
            return;
        }
        moveTo(to, sprint);
    }

    /** Andando de escudo levantado (o jogador anda bem devagar defendendo). */
    private void chaseSlow(Vec3 to) {
        body.setSprinting(false);
        if (safeAhead(to)) body.getMoveControl().setWantedPosition(to.x, to.y, to.z, WALK * 0.55D);
    }

    private boolean safeAhead(Vec3 to) {
        Vec3 dir = to.subtract(body.position()).multiply(1D, 0D, 1D);
        if (dir.lengthSqr() < 1.0E-4D) return true;
        return safeSpot(body.position().add(dir.normalize().scale(0.9D)));
    }

    /**
     * Dá pra pisar ali sem cair da beira: chão até 3 blocos abaixo (ou parede, ou água) e nada de lava, fogo ou magma.
     * (A ponte da fortaleza não tem chão do lado: um passinho pro lado e ele caía 30 blocos no mar de lava.)
     */
    private boolean safeSpot(Vec3 p) {
        BlockPos.MutableBlockPos q = BlockPos.containing(p.x, p.y + 0.2D, p.z).mutable();
        for (int k = 0; k < 5; k++) {
            BlockState st = level.getBlockState(q);
            if (st.getFluidState().is(FluidTags.LAVA) || st.is(Blocks.FIRE) || st.is(Blocks.SOUL_FIRE) || st.is(Blocks.MAGMA_BLOCK)) {
                return false;
            }
            if (!st.getFluidState().isEmpty() || !st.getCollisionShape(level, q).isEmpty()) return true; // parede, chão, água
            q.move(Direction.DOWN);
        }
        return false; // mais de 3 blocos de queda: a beira
    }

    private void raiseShield() {
        if (body.getOffhandItem().getItem() instanceof ShieldItem && !body.isUsingItem()) body.startUsingItem(InteractionHand.OFF_HAND);
    }

    /** Anda pra trás olhando pro monstro (o corpo virado pra ele). */
    private void stepBack(Mob m) {
        float yaw = (float) (Mth.atan2(m.getZ() - body.getZ(), m.getX() - body.getX()) * Mth.RAD_TO_DEG) - 90F;
        body.setYRot(yaw);
        body.setYBodyRot(yaw);
        body.setSprinting(false);
        float r = yaw * Mth.DEG_TO_RAD; // atrás: só se tem chão (na beira, fica e aguenta)
        if (safeSpot(body.position().add(Mth.sin(r) * 1.1D, 0D, -Mth.cos(r) * 1.1D))) body.getMoveControl().strafe(-0.6F, 0F);
    }

    /** Foge correndo e pulando, pro lado contrário. */
    private void flee(Mob m) {
        Vec3 away = body.position().subtract(m.position()).multiply(1D, 0D, 1D);
        if (away.lengthSqr() < 1.0E-4D) away = new Vec3(1D, 0D, 0D);
        Vec3 to = body.position().add(away.normalize().scale(8D));
        chase(to, true);
        if (body.onGround() && hopWait == 0) {
            body.getJumpControl().jump();
            hopWait = 3;
        }
    }

    // ------------------------------------------------------------------ o ato do mod dele

    /** O método act() de cada classe (sem ele = não tem atos: sempre livre). */
    private static final Map<Class<?>, java.util.Optional<Method>> ACT = new HashMap<>();

    /** O Lookout3D está parado no mod dele (IDLE): só aí dá pra mexer nele. */
    private boolean idleAct() {
        java.util.Optional<Method> m = ACT.computeIfAbsent(body.getClass(), c -> {
            try {
                return java.util.Optional.of(c.getMethod("act"));
            } catch (NoSuchMethodException | SecurityException e) {
                return java.util.Optional.empty();
            }
        });
        if (m.isEmpty()) return true;
        try {
            Object a = m.get().invoke(body);
            return !(a instanceof Enum<?> en) || "IDLE".equals(en.name());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }
}
