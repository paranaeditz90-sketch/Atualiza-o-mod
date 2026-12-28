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
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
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
import net.minecraft.world.food.FoodProperties;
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
import net.minecraftforge.event.entity.living.LootingLevelEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.ArrayList;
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

    /** O corpo de um que está jogando, onde estiver (null = nenhum). */
    @Nullable
    public static Mob anyone() {
        for (LookoutRunner r : RUNNERS.values()) if (r.body.isAlive() && !r.body.isRemoved()) return r.body;
        return null;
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
            r.endStrafe();
            if (verbose) {
                r.accountStill();
                r.recordTrail();
            }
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
        // (ou o corpo velho foi guardado com o pedaço do mundo, sem o jogo avisar que ele saiu: ver onLeave)
        boolean crossed = old != null && old.body != m && (old.body.level() != m.level() || old.body.isRemoved());
        if (tag.getBoolean("On") && (old == null || crossed)) {
            LookoutRunner r = new LookoutRunner(m);
            RUNNERS.put(m.getUUID(), r);
            r.begin();
            if (crossed) undoom(m); // (o portal do End leva ele pelo próprio jogo, não pelo travel)
        }
    }

    /** Saiu do mundo: descarregou (guarda pra continuar) ou sumiu de vez (o mod dele indo embora: deixa cair tudo). */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        LookoutRunner r = RUNNERS.get(event.getEntity().getUUID());
        if (r == null || r.body != event.getEntity()) return;
        Entity.RemovalReason why = event.getEntity().getRemovalReason();
        if (verbose) System.out.println("[RUN] " + r.age + " saiu do mundo (" + why + ") em " + event.getEntity().position()
                + " " + r.level.dimension().location());
        // sem motivo: ele está vivo, só pisou num pedaço do mundo que ainda não carregou (o jogo esconde a criatura e avisa que
        // ela saiu, mas NÃO avisa quando ela volta). Tirando ele daqui, ficava parado pra sempre, sem continuar a corrida
        if (why == null) {
            r.save();
            return;
        }
        RUNNERS.remove(event.getEntity().getUUID());
        r.end(why.shouldDestroy());
    }

    /** O mundo fechou: nada dele fica pro próximo. */
    @SubscribeEvent
    public static void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        RUNNERS.clear();
    }

    /**
     * Morreu: deixa cair tudo o que tinha, como o jogador (o que está nas mãos é cópia do inventário: sai das mãos
     * antes, senão cairia em dobro; o evento vem antes do jogo soltar o que a criatura segura).
     */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LookoutRunner r = RUNNERS.remove(event.getEntity().getUUID());
        if (r == null) return;
        if (verbose) System.out.println("[RUN] " + r.age + " morreu (" + event.getSource().getMsgId() + ") em " + r.body.position());
        r.end(true);
    }

    /**
     * (LM 21/12: "Dar o dobro de sorte para ele (ex: Matar uma ovelha ganha 2 Lãs)"; escolheu "ovelha e pérola") A sorte
     * em dobro do Lookout3D, só nisso: o enderman que ele mata solta pérola como se a espada tivesse Pilhagem I (0 a 2, em
     * média 1; o jogo dá 0 ou 1, em média meia). (LM 22/12: a vara do blaze também; a mesma conta, e vale pra vara que sai
     * em {@link #onDrops}, que usa a tabela do jogo.) A ovelha está em {@link #onDrops}.
     */
    @SubscribeEvent
    public static void onLooting(LootingLevelEvent event) {
        if (RUNNERS.isEmpty() || !(event.getEntity() instanceof EnderMan || event.getEntity() instanceof Blaze) || event.getDamageSource() == null) return;
        Entity killer = event.getDamageSource().getEntity();
        LookoutRunner r = killer == null ? null : RUNNERS.get(killer.getUUID());
        if (r != null && r.body == killer) event.setLootingLevel(Math.max(event.getLootingLevel(), 1));
    }

    /**
     * (etapa 3) A vara do blaze só cai quando quem mata é jogador (a regra do jogo, pra fazenda de blaze não dar vara).
     * O Lookout3D aqui joga como o jogador: o blaze que morre pela mão dele solta o que soltaria pro jogador (a tabela do
     * próprio jogo; com a sorte em dobro, 0 a 2 varas). Só isso: nada de experiência nem de conquista no nome de ninguém.
     */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (verbose && !RUNNERS.isEmpty() && event.getEntity() instanceof EnderMan en && event.getSource().getEntity() != null) {
            LookoutRunner k = RUNNERS.get(event.getSource().getEntity().getUUID());
            if (k != null) { // TESTE: quantos enderman ele mata e quantas pérolas caem (o ritmo das pérolas)
                int n = 0;
                for (ItemEntity it : event.getDrops()) if (it.getItem().is(Items.ENDER_PEARL)) n += it.getItem().getCount();
                System.out.println("[RUN] " + k.age + " matei um enderman: soltou " + n + " pérola(s)");
            }
        }
        // (LM 21/12) a sorte em dobro: a ovelha que ele mata solta o dobro de lã (2 no lugar de 1; a tosquiada não tem lã)
        if (!RUNNERS.isEmpty() && event.getEntity() instanceof net.minecraft.world.entity.animal.Sheep sheep
                && event.getSource().getEntity() != null) {
            LookoutRunner k = RUNNERS.get(event.getSource().getEntity().getUUID());
            if (k != null && k.body == event.getSource().getEntity()) {
                List<ItemEntity> extra = new ArrayList<>();
                for (ItemEntity it : event.getDrops()) {
                    if (!it.getItem().is(ItemTags.WOOL)) continue;
                    ItemEntity copy = new ItemEntity(sheep.level(), it.getX(), it.getY(), it.getZ(), it.getItem().copy());
                    copy.setDefaultPickUpDelay();
                    extra.add(copy);
                }
                event.getDrops().addAll(extra);
                if (verbose && !extra.isEmpty()) System.out.println("[RUN] " + k.age + " matei uma ovelha: " + (extra.size() * 2) + " lã(s)");
            }
        }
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
    /** (etapa 4) A fome dele, como a do jogador (LM 17/12: "come como jogador"). */
    final RunFood food = new RunFood();
    final RunSenses senses = new RunSenses();
    final RunMemory memory = new RunMemory();
    // prestar atenção num som: vira a cabeça pra lá por uns ticks
    private long lastAlarm = Long.MIN_VALUE, lastPlayerGlance = Long.MIN_VALUE / 2, lastGlance = Long.MIN_VALUE / 2;
    private long attendStart;
    private int attend, attendId = -1;
    // o barulho que ele olha andando (sem parar): pra onde e por quantos ticks; o que ouviu é perigo (para pra olhar)
    @Nullable
    private Vec3 soundLook;
    private int soundLookTicks;
    private boolean attendSerious, soundLooked;
    @Nullable
    private Vec3 attendAt;
    private final RandomSource rng = RandomSource.create();
    private String thought = "acordando";
    @Nullable
    private Objective objective;
    /** Quanto esperar depois de um "não deu" que não tem o que fazer (o caminho que não existe). */
    private int rest;
    private int pause = 5; // acabou de chegar: um instante (o speedrunner já sai correndo)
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
    /** A altura dele quando foi buscar o que caiu (o barato que caiu bem mais fundo fica lá). */
    private double dropFromY;
    private final Set<Integer> lostDrops = new HashSet<>();
    // (etapa 2) o portal do Nether: onde está aceso e em que dimensão; o lugar que ele escolheu; a água que ele derramou
    // pra fazer obsidiana e ainda não pegou de volta
    @Nullable
    BlockPos portal;
    @Nullable
    private ResourceKey<Level> portalDim;
    @Nullable
    private RunPortal.Site site;
    /**
     * Os lugares de portal que não deram, e até quando (tempo do jogo): o que nunca serve (obsidiana no meio, não acende)
     * pra sempre; o resto (não chega, bicho na frente, água parada) por 2 min. Valem entre um portal e outro: largando o
     * portal e começando outro, ele escolhia o mesmo lugar ruim de novo, em volta, sem fim.
     */
    private final java.util.Map<Long, Long> portalBans = new java.util.HashMap<>();

    /** A lagoa onde ele está largando lugares de portal, e quantos já largou ali. */
    @Nullable
    private BlockPos poolAt;
    private int poolDrops;

    private boolean portalBanned(long key) {
        Long until = portalBans.get(key);
        return until != null && level.getGameTime() < until;
    }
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
    // a tela de fabricar que ele "abriu" (o inventário ou a mesa) e até quando ela conta como aberta: fabricando várias
    // coisas seguidas, o jogador não fecha e abre de novo a cada uma
    private long guiUntil = -1L;
    @Nullable
    private BlockPos guiTable;
    // olhando em volta andando (ticks que faltam): a cabeça vai pros lados enquanto ele segue o caminho
    private int glance;
    private boolean glanceWide;
    // TESTE (LM 17/12: "ele pensa demais parado"): por que ele está parado, tick a tick
    private String why = "";
    @Nullable
    private Vec3 stillFrom;
    private int stillRun, ticksAll, stillAll;
    private String stillWhy = "";
    private final Map<String, Integer> stillBy = new java.util.TreeMap<>();
    // TESTE: o que ele fez de "jogador" (o log da cena de teste mostra)
    private int hops, sneakPlaces, blocksBroken, hits;
    private boolean fighting;

    private LookoutRunner(Mob body) {
        this.body = body;
        this.level = body.level();
    }

    private void begin() {
        CompoundTag tag = body.getPersistentData().getCompound(SAVE_KEY);
        food.load(tag.getCompound("Food"));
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
        // (etapa 4) chegou pelo portal: lembra dele (é por ele que volta, como o speedrunner; o do outro lado o jogo liga)
        if (!sameDim) {
            BlockPos here = portalAround(body.blockPosition());
            if (here != null) {
                portal = here;
                portalDim = level.dimension();
                if (verbose) System.out.println("[RUN] " + age + " cheguei pelo portal em " + here.toShortString() + ": vou lembrar (pra voltar)");
            }
        }
        oldStep = body.maxUpStep();
        body.setMaxUpStep(0.6F); // degrau de 1 bloco: só pulando, como o jogador (o dele sobe 1,1 andando)
        save();
        if (!sameDim) think("cheguei: " + (inNether() ? "o Nether" : inEnd() ? "o End" : "o mundo normal"));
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
        tag.put("Food", food.save());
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

    /**
     * TESTE: conta o tick em que ele não saiu do lugar (menos de 0,03 bloco de lado) e o motivo; um trecho parado de 1 s
     * ou mais vai pro log com o que ele pensava.
     */
    // TESTE: a velocidade andando pelo caminho, de 5 em 5 s
    private int spdTicks, spdSprint, spdGround, spdSteps;
    private double spdDist;
    @Nullable
    private Vec3 spdFrom;

    private void accountSpeed() {
        Vec3 p = body.position();
        if (path != null && spdFrom != null) {
            spdTicks++;
            spdDist += Math.sqrt(sqr(p.x - spdFrom.x) + sqr(p.z - spdFrom.z));
            if (body.isSprinting()) spdSprint++;
            if (body.onGround()) spdGround++;
        }
        spdFrom = p;
        if (age % 100 == 0) {
            if (spdTicks >= 60) {
                System.out.println("[RUN] " + age + String.format(java.util.Locale.ROOT,
                        " ANDAR: %.1f blocos/s (correndo %d%%, no chão %d%%, %d ticks de caminho; velocidade do corpo %.3f)",
                        spdDist / spdTicks * 20D, spdSprint * 100 / spdTicks, spdGround * 100 / spdTicks, spdTicks,
                        body.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)));
            }
            spdTicks = spdSprint = spdGround = spdSteps = 0;
            spdDist = 0D;
        }
    }

    private void accountStill() {
        accountSpeed();
        Vec3 p = body.position();
        boolean still = stillFrom != null && Math.abs(p.x - stillFrom.x) + Math.abs(p.z - stillFrom.z) < 0.03D;
        stillFrom = p;
        ticksAll++;
        if (still) {
            stillAll++;
            stillBy.merge(why, 1, Integer::sum);
            if (stillRun++ == 0) stillWhy = why;
            else if (!stillWhy.contains(why) && stillWhy.length() < 80) stillWhy += "+" + why;
            if (stillRun == 100 || stillRun == 300) { // 5 s parado: o retrato de onde ele está (pra achar a trava)
                RunPath.Step st = path != null && pathStep < path.steps.size() ? path.steps.get(pathStep) : null;
                System.out.println("[RUN] " + age + " RETRATO parado " + stillRun + ": pés " + body.blockPosition().toShortString()
                        + String.format(java.util.Locale.ROOT, " (%.2f, %.2f, %.2f) chão=%s", p.x, p.y, p.z, body.onGround())
                        + " | passo " + (st == null ? "-" : pathStep + "/" + path.steps.size() + " " + kindName(st.kind())
                        + " " + st.feet().toShortString()) + " stepTicks=" + stepTicks
                        + " | quebrando " + (mining == null ? "-" : mining.toShortString() + " " + level.getBlockState(mining).getBlock()
                        + String.format(java.util.Locale.ROOT, " %.2f", progress))
                        + " | pegando " + (collectTicks > 0 ? collectAt : "-") + " drop=" + dropId + " pend=" + pendingPick
                        + " | objetivo " + (objective == null ? "-" : objective.name()));
                for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(4D))) {
                    System.out.println("[RUN]     item " + it.getId() + " " + it.getItem() + String.format(java.util.Locale.ROOT,
                            " em (%.2f, %.2f, %.2f) chão=%s espera=%s no-alcance=%s bloco=%s", it.getX(), it.getY(), it.getZ(),
                            it.onGround(), it.hasPickUpDelay(), inPickup(it), level.getBlockState(it.blockPosition()).getBlock()));
                }
            }
        } else {
            if (stillRun >= 20) System.out.println("[RUN] " + age + " PARADO " + stillRun + " ticks: " + stillWhy + " (" + thought + ")");
            stillRun = 0;
        }
    }

    /** TESTE: "parado 23% (pausa 120, som 300, olhar:HuntBlazes 400)". */
    public String stillSummary() {
        StringBuilder sb = new StringBuilder(String.format(java.util.Locale.ROOT, "parado %d%% de %d", ticksAll == 0 ? 0 : stillAll * 100 / ticksAll, ticksAll));
        stillBy.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(10)
                .forEach(e -> sb.append(", ").append(e.getKey()).append(' ').append(e.getValue()));
        return sb.toString();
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

    /** "vida 236/250, fome 18/20 sat 2.0" (a tela do teste). */
    public String bodyStatus() {
        return String.format(java.util.Locale.ROOT, "vida %.0f/%.0f, ", body.getHealth(), body.getMaxHealth()) + food.summary();
    }

    /** Um bloco de portal aceso aqui ou encostado (o corpo chega dentro do portal, às vezes meio de lado). */
    @Nullable
    private BlockPos portalAround(BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 2, 1))) {
            if (level.isLoaded(p) && level.getBlockState(p).is(Blocks.NETHER_PORTAL)) return p.immutable();
        }
        return null;
    }

    /** TESTE: ele chegou por esse portal (o teste da etapa 4 começa no Nether, em cima de um portal aceso). */
    public void testArrivedBy(BlockPos at) {
        BlockPos p = portalAround(at);
        if (p == null) return;
        portal = p;
        portalDim = level.dimension();
        save();
    }

    /** TESTE: começa na etapa N (as metas das etapas antes dela ficam como feitas). */
    public void testDoneUpTo(int stage) {
        plan.doneUpTo(stage);
        save();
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
        if (body.isInWater()) wetAge = age;
        hunger();
        if (verbose) watchFall();
        if (age % 100 == 0) save();
        if (sneak > 0 && --sneak == 0) body.setShiftKeyDown(false);
        if (hopWait > 0) hopWait--;
        if (attackWait > 0) attackWait--;
        // preso por um golpe do sapo (LookoutHeld põe NoAI) ou num ato do mod dele (atordoado, rindo...): espera
        if (objective instanceof SlayDragon sd) sd.dragonTick(); // (o dragão não espera a briga com o sapo acabar)
        why = "ato";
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
        // a lava que ele ouve de passagem (cavando o ferro, descendo): lembra, pro portal depois (sem ter que procurar)
        // (fazendo o portal não: cada balde que ele enche some uma fonte da memória, e ele "ouvia" a lagoa de novo a cada
        // balde)
        if (age % 40 == 0 && !inNether() && !(objective instanceof BuildPortal) && plan.stage() <= 2
                && !knows(RunSenses.Kind.LAVA)) {
            BlockPos l = hearLava();
            if (l != null) {
                senses.notice(level, l);
                think("ouvi lava em " + l.toShortString() + ": vou lembrar (pro portal)");
            }
        }
        LivingEntity hitter = body.getLastHurtByMob();
        if (hitter != null && hitter != body && body.tickCount - body.getLastHurtByMobTimestamp() <= 1) {
            memory.saw(hitter, now, "me bateu"); // apanhou: sabe de onde veio, mesmo de costas
        }
        if (age % 20 == 0) memory.forget(level, now);
        // derramou a lava da moldura: a água vai antes de qualquer coisa (senão a lava escorre pelo lugar todo); são
        // uns poucos ticks
        boolean midCast = objective instanceof BuildPortal bp && bp.midCast() || objective instanceof SlayDragon sd && sd.busy();
        if (objective instanceof EnterEnd && !inEnd() && touchesEndPortal()) { // antes da lava: ela fica embaixo do portal
            travelToEnd();
            return;
        }
        if (objective instanceof LeaveEnd && inEnd() && touchesEndPortal()) {
            travelHome();
            return;
        }
        // caiu na lava (o Lookout3D não queima: o mod dele é imune a fogo; o jogador morreria): antes de tudo (menos a
        // água do portal), vai pra margem (o caminho não sai de dentro da lava)
        why = "lava";
        if (!midCast && escapeLava()) return;
        // (a caçada, LookoutHunt) o FroggyDude vindo: larga o que está fazendo e corre
        why = "fuga";
        if (!midCast && evade(now)) return;
        why = "briga";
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
        why = "comendo";
        if (!midCast && eating()) return;
        if (!midCast && !(objective instanceof SlayDragon)) noticeSounds(now); // (na luta do dragão tudo é barulho)
        why = "som";
        // ouviu algo que não está vendo: vira a cabeça pra lá sem parar (o jogador mexe a câmera andando; parar 1 s a cada
        // barulho, no Nether barulhento, era metade do tempo parado: LM 17/12, "ele pensa demais parado"). Só o perigo
        // (o chiado do creeper, a flecha, a explosão) faz ele parar e olhar
        if (attend > 0 && !midCast && !attendSerious) {
            soundLook = attendAt;
            soundLookTicks = attend;
            attend = 0;
        }
        if (soundLookTicks > 0 && --soundLookTicks == 0) {
            // só conta como "olhei e não vi" se virou a cabeça de verdade (andando); parado (cavando, fabricando) não
            // virou: não deixa de prestar atenção nesse bicho
            if (soundLooked) endGlance(now);
            else attendId = -1;
            soundLooked = false;
        }
        if (attend > 0 && !midCast) { // o perigo que ele ouviu e não está vendo: para e olha pra lá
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
        why = "pausa";
        if (pause > 0) {
            pause--;
            stopMoving();
            return;
        }
        why = "decidir";
        // o que ele quebrou por último ainda está no pé dele (o jogo só deixa pegar meio segundo depois de cair): o plano
        // conta o inventário, então espera entrar antes de decidir
        if (objective == null && waitPending()) return;
        if (objective == null) {
            restock = rackFromFloor = false;
            objective = decide();
            think(objective.name());
        }
        if (watchdog()) return;
        // a picareta quebrou no meio do que ele fazia: faz outra já, se tem com quê (senão ele seguia cavando no soco)
        if (pickBroke) {
            pickBroke = false;
            if (plan.pickInPocket() && !(objective instanceof CraftAtTable)) {
                think("a picareta quebrou: fazendo outra");
                objective = null;
                clearPath();
                stopMining();
                return;
            }
        }
        why = objective.getClass().getSimpleName();
        Boolean r = objective.tick();
        if (mining != null && why.equals(objective.getClass().getSimpleName())) why = "cavando";
        if (r != null) {
            if (!r && verbose) System.out.println("[RUN] " + age + " não deu: " + objective.name());
            // a picareta reserva não saiu (sem lugar pra mesa): segue sem ela por 30 s, em vez de tentar sem parar
            if (!r && objective instanceof CraftAtTable ct && ct.what.startsWith("outra picareta")) plan.noPickUntil(level.getGameTime() + 600L);
            objective = null;
            clearPath();
            stopMining();
            // o tempo de "pensar" entre uma coisa e outra (LM 17/12: "ele pensa demais parado pra começar a fazer algo,
            // em speedrun isso vai ser uma desvantagem"): era 0,3 a 0,8 s; o speedrunner já sabe o próximo passo. Com a
            // tela de fabricar aberta (fez uma coisa e vai fazer a próxima), nenhuma
            pause = guiOpen() ? 0 : Math.max(rest, 1 + rng.nextInt(3));
            rest = 0;
        }
    }

    // ------------------------------------------------------------------ (etapa 4) a fome e o comer

    private float lastHealth = -1F;
    @Nullable
    private Vec3 lastFoodPos;
    private boolean wasOnGround = true;
    /** Comendo: há quantos ticks (-1 = não está comendo) e o quê. */
    private int eatTicks = -1;
    private ItemStack eatingWhat = ItemStack.EMPTY;

    /**
     * A fome do tick: o que ele fez (correr, pular, apanhar) gasta a comida; de barriga cheia, a vida volta (a conta do
     * jogador, na escala dos 250 de vida dele); com a barra vazia, a fome machuca (até a metade da vida).
     */
    private void hunger() {
        float hp = body.getHealth();
        if (lastHealth >= 0F && hp < lastHealth - 0.01F) food.exhaust(0.1F); // apanhou
        Vec3 p = body.position();
        if (lastFoodPos != null && body.isSprinting()) {
            double dx = p.x - lastFoodPos.x, dz = p.z - lastFoodPos.z;
            food.exhaust((float) (0.1D * Math.sqrt(dx * dx + dz * dz)));
        }
        boolean ground = body.onGround();
        if (wasOnGround && !ground && body.getDeltaMovement().y > 0.2D) food.exhaust(body.isSprinting() ? 0.2F : 0.05F);
        wasOnGround = ground;
        lastFoodPos = p;
        float h = food.tick(hp, body.getMaxHealth());
        if (h > 0F) body.heal(h);
        else if (h < 0F) body.hurt(level.damageSources().starve(), -h);
        lastHealth = body.getHealth();
    }

    /**
     * Come como o jogador (LM 17/12): com fome, ou machucado e sem a barra cheia, e sem briga perto, pega a melhor comida,
     * segura o botão (1,6 s: o braço, as migalhas e o som do jogo) e a barra sobe quando acaba. true = comendo.
     */
    private boolean eating() {
        if (eatTicks >= 0) {
            if (body.isUsingItem() && body.getUsedItemHand() == InteractionHand.MAIN_HAND && ++eatTicks < 80) {
                stopMoving();
                return true;
            }
            if (body.isUsingItem() && body.getUsedItemHand() == InteractionHand.MAIN_HAND) body.stopUsingItem();
            eatTicks = -1; // acabou (o evento do jogo já contou) ou foi interrompido (a briga trocou a mão)
            eatingWhat = ItemStack.EMPTY;
            return false;
        }
        if (age % 10 != 0) return false;
        ItemStack best = ItemStack.EMPTY;
        int bestScore = 0;
        for (ItemStack s : inv.items) {
            int sc = RunFood.score(s);
            if (sc > bestScore) {
                bestScore = sc;
                best = s;
            }
        }
        if (best.isEmpty() || !food.wants(best.getFoodProperties(body), body.getHealth(), body.getMaxHealth())) return false;
        stopMining();
        stopMoving();
        eatingWhat = best.copyWithCount(1);
        body.setItemSlot(EquipmentSlot.MAINHAND, eatingWhat.copy());
        body.startUsingItem(InteractionHand.MAIN_HAND);
        if (!body.isUsingItem()) { // o jogo não deixou (não é de comer pra ele): deixa
            eatingWhat = ItemStack.EMPTY;
            return false;
        }
        eatTicks = 0;
        think("comendo " + eatingWhat.getHoverName().getString() + " (" + food.summary() + ")");
        return true;
    }

    /** O jogo terminou de comer (o evento): tira do inventário e enche a barra. */
    private void ate(ItemStack what) {
        if (eatTicks < 0 || !ItemStack.isSameItem(what, eatingWhat)) return;
        FoodProperties fp = what.getFoodProperties(body);
        inv.take(st -> ItemStack.isSameItemSameTags(st, eatingWhat), 1);
        if (fp != null) food.ate(fp);
        eatTicks = -1;
        think("comi " + what.getHoverName().getString() + " (" + food.summary() + ")");
        save();
    }

    /** O jogo terminou de usar um item na mão de um corpo que está jogando (comer). */
    @SubscribeEvent
    public static void onUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (RUNNERS.isEmpty() || event.getEntity().level().isClientSide) return;
        LookoutRunner r = RUNNERS.get(event.getEntity().getUUID());
        if (r != null && r.body == event.getEntity() && event.getItem().isEdible()) r.ate(event.getItem());
    }

    @Nullable
    private BlockPos shore;

    /**
     * Dentro da lava (ou boiando em cima dela: o Lookout3D não afunda): vai pra margem mais perto (pulando: na lava o pulo
     * sobe), olhando pra ela. true = saindo da lava.
     */
    private boolean escapeLava() {
        boolean onLava = body.isInLava() || level.getFluidState(body.blockPosition()).is(FluidTags.LAVA)
                || level.getFluidState(BlockPos.containing(body.getX(), body.getY() - 0.3D, body.getZ())).is(FluidTags.LAVA);
        // saiu da lava mas ainda não está em pé no chão firme: continua indo pra margem (boiando, ele "sai" da lava a cada
        // balanço; na beirinha o primeiro passo do caminho levava ele de volta, e ele ficava nisso)
        boolean solid = body.onGround() && !level.getBlockState(body.blockPosition().below()).getCollisionShape(level,
                body.blockPosition().below()).isEmpty() && level.getFluidState(body.blockPosition()).isEmpty();
        if (!onLava && shore != null && !solid && ++offLava < 40) { // (no máximo 2 s: a beirinha que nunca fica "firme")
            moveTo(Vec3.atBottomCenterOf(shore), false);
            if (body.horizontalCollision) body.getJumpControl().jump();
            return true;
        }
        if (onLava) offLava = 0;
        if (!onLava) {
            if (solid) raftTries = lavaTicks = 0;
            offLava = 0;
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
            // sem margem perto (o mar de lava embaixo da fortaleza): põe um bloco na lava do lado e sobe nele (a
            // "jangada"); dali o caminho normal faz ponte ou cava escada no paredão
            if (raft()) return true;
            think("caí na lava: procurando a margem");
            return true;
        }
        // margem alta (2 blocos ou mais acima da lava) ou que ele não alcança: o jogador põe um bloco embaixo de si e sobe
        // (na corrida até a fortaleza ele ficou 4 min boiando na lava ao pé de um paredão)
        if ((shoreStall > 30 || shore.getY() > body.getY() + 1.2D || lavaTicks > 160) && blockUnder()) return true;
        lavaTicks++;
        Vec3 c = Vec3.atBottomCenterOf(shore);
        moveTo(c, false);
        lookAt(c.add(0D, 1.2D, 0D), 30F);
        think("caí na lava: indo pra margem (" + shore.toShortString() + ")");
        return true;
    }

    /** Quanto tempo ele está nessa lava (zera de pé no chão firme). */
    private int lavaTicks;

    /** No alto do balanço (os pés fora da lava), põe um bloco na lava embaixo dele e fica de pé em cima. true = pôs. */
    private boolean blockUnder() {
        ItemStack block = throwaway();
        if (block.isEmpty()) return false;
        BlockPos under = new BlockPos(Mth.floor(body.getX()), Mth.floor(body.getY()) - 1, Mth.floor(body.getZ()));
        if (!level.getFluidState(under).is(FluidTags.LAVA) || !level.getFluidState(under.above()).isEmpty()) return false;
        hold(block);
        if (!place(under, block)) return false;
        body.setDeltaMovement(0D, Math.min(0D, body.getDeltaMovement().y), 0D); // cai de pé em cima dele, sem escorregar
        shore = under.above();
        shoreBest = Double.MAX_VALUE;
        shoreStall = 0;
        think("caí na lava: pus um bloco embaixo pra subir");
        return true;
    }

    private double shoreBest;
    private int shoreStall, offLava, raftTries;

    /** Põe um bloco na lava do lado (na superfície, com espaço em cima) e vai pra cima dele. true = fazendo. */
    private boolean raft() {
        ItemStack block = throwaway();
        if (block.isEmpty() || ++raftTries > 12) return false; // 12 tentativas sem sair: deixa (nada de tentar pra sempre)
        BlockPos feet = body.blockPosition();
        {
            int dy = 0; // na altura dos pés: em cima do bloco ele fica fora da lava (um embaixo da lava deixava ele nadando)
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos c = feet.relative(d).above(dy);
                if (badShores.contains(c.above().asLong())) continue; // já falhou
                boolean lava = level.getFluidState(c).is(FluidTags.LAVA);
                boolean solidAlready = !level.getBlockState(c).getCollisionShape(level, c).isEmpty();
                if (!(lava || solidAlready)) continue;
                // em cima dele: ar (sem lava) e lugar pro corpo
                if (!level.getFluidState(c.above()).isEmpty() || !level.getFluidState(c.above(2)).isEmpty()) continue;
                if (!RunPath.passable(level, c.above(), level.getBlockState(c.above()))) continue;
                if (!level.getBlockState(c.above(2)).isAir()) continue;
                if (lava) {
                    hold(block);
                    lookAt(Vec3.atCenterOf(c), 40F);
                    if (!place(c, block)) continue;
                    think("caí na lava: pondo bloco pra subir");
                }
                shore = c.above();
                shoreBest = Double.MAX_VALUE;
                shoreStall = 0;
                return true;
            }
        }
        return false;
    }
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
                + " passo=" + (st == null ? "-" : kindName(st.kind()) + " " + st.feet().toShortString()) + " perto:" + sb
                + " | último bloco quebrado: " + (lastBroke == null ? "-" : lastBroke.toShortString() + " há " + (age - lastBrokeAge)
                + " ticks (" + lastBrokeWhy + ")"));
        // TESTE: os últimos ticks antes da queda (pra achar o que empurrou ele pra fora)
        for (int i = 0; i < TRAIL; i++) {
            String line = trail[(trailAt + i) % TRAIL];
            if (line != null) System.out.println("[RUN]     " + line);
        }
    }

    // TESTE: o último bloco que ele quebrou (o chão que some debaixo dele?)
    @Nullable
    private BlockPos lastBroke;
    private int lastBrokeAge;
    private String lastBrokeWhy = "";
    // TESTE: o rastro dos últimos ticks (posição, velocidade, chão, motivo, passo, pra onde a perna vai)
    private static final int TRAIL = 16;
    private final String[] trail = new String[TRAIL];
    private int trailAt;

    private void recordTrail() {
        Vec3 p = body.position(), v = body.getDeltaMovement();
        RunPath.Step st = path != null && pathStep < path.steps.size() ? path.steps.get(pathStep) : null;
        var mc = body.getMoveControl();
        trail[trailAt] = String.format(java.util.Locale.ROOT, "%d (%.2f,%.2f,%.2f) v(%.2f,%.2f,%.2f) chão=%s corre=%s %s passo=%s quer=%s",
                age, p.x, p.y, p.z, v.x, v.y, v.z, body.onGround(), body.isSprinting(), why,
                st == null ? "-" : kindName(st.kind()) + " " + st.feet().toShortString(),
                mc.hasWanted() ? String.format(java.util.Locale.ROOT, "(%.1f,%.1f)", mc.getWantedX(), mc.getWantedZ()) : "-");
        trailAt = (trailAt + 1) % TRAIL;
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
        // esperando a próxima leva da gaiola do blaze (até 40 s) ele não está empacado: ela tem o tempo dela
        if (++wdTicks < (objective instanceof SlayDragon ? 3600 : objective instanceof HuntBlazes hb && hb.atSpawner != null ? 1200 : 600)) return false;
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
        // (só até o portal: de volta com os olhos do Ender, a água não serve pra mais nada)
        if (!inNether() && !(o instanceof FillBucket) && plan.stage() <= 2 && inv.count(Items.WATER_BUCKET) == 0 && inv.count(Items.BUCKET) > 0
                && senses.nearest(RunSenses.Kind.WATER, level, body.getEyePosition(),
                        p -> !gaveUp.contains(p.asLong()) && p.distManhattan(body.blockPosition()) < 16) != null) {
            return new FillBucket(false, p -> p.distManhattan(body.blockPosition()) >= 16);
        }
        // pouca comida e um bicho de carne perto (no mundo normal): pega (o speedrunner mata o que passa). E a ovelha que
        // passa perto, enquanto faltar lã pras camas: o speedrunner junta a lã de passagem, desde o começo (no teste das
        // camas, procurando só no fim, ele andou 4 min por planície com porco e sem ovelha)
        if (!inNether() && !(o instanceof Smelt) && !(o instanceof CraftInHands) && !(o instanceof CraftAtTable) && !(o instanceof HuntWool)
                && ((foodStock() < FOOD_ENOUGH && seenMeat(level.getGameTime(), 14D) != null)
                        || (plan.wantsWool() && seenSheep(level.getGameTime(), 16D) != null))) {
            return new HuntFood();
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
    public long now() {
        return level.getGameTime();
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
        return senses.nearest(kind, level, body.getEyePosition(),
                p -> !gaveUp.contains(p.asLong()) && (kind != RunSenses.Kind.GRAVEL || dryGravel(p))) != null;
    }

    /**
     * Cascalho seco (sem água em cima). Debaixo d'água ele quebra 5 vezes mais devagar (25 boiando: o Lookout3D nada pra
     * cima na água) e o que cai boia e vai embora: no teste foram 2,5 min no fundo do lago e 80 s no raso da beira, contra
     * 30 s no cascalho seco da margem. Seco e com uma face livre (o ar, a neve fina, a grama: em cima, do lado ou embaixo,
     * no teto da caverna): o de baixo da pilha no fundo do lago não tem água em cima (tem cascalho) e também não dá. Só
     * no mundo carregado (olhar um pedaço descarregado faria o servidor carregar ele na hora: engasgo).
     */
    private boolean dryGravel(BlockPos p) {
        if (!level.isLoaded(p) || !level.isLoaded(p.above()) || !level.getFluidState(p.above()).isEmpty()) return false;
        for (Direction d : Direction.values()) {
            BlockPos n = p.relative(d);
            if (!level.isLoaded(n)) continue;
            BlockState st = level.getBlockState(n);
            if (st.getFluidState().isEmpty() && (st.isAir() || (d != Direction.DOWN && st.canBeReplaced()))) return true;
        }
        return false;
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
        return new EnterPortal(true);
    }

    @Override
    public Objective returnPortal() {
        return new EnterPortal(false);
    }

    @Override
    public boolean portalLit() {
        return portal != null && level.dimension() == portalDim
                && (!level.isLoaded(portal) || level.getBlockState(portal).is(Blocks.NETHER_PORTAL));
    }

    @Override
    public boolean portalFramed() {
        if (site == null || portalLit()) return false;
        for (BlockPos p : site.order()) { // (longe, fora do mundo carregado: não dá pra saber; conta como não pronta)
            if (!site.corner(p) && (!level.isLoaded(p) || !level.getBlockState(p).is(Blocks.OBSIDIAN))) return false;
        }
        return true;
    }

    /**
     * Quanto tempo ele andou na superfície procurando cascalho seco (pra largar e pegar na caverna): da procura de agora
     * (zera na procura nova e ao encher o balde de água, que é outra margem; não conta enquanto a fornalha trabalha).
     */
    private int surfaceGravel;
    /** Adiantando outra coisa enquanto a fornalha trabalha (o sílex do isqueiro). */
    private boolean sideJobbing;

    @Override
    public boolean gravelHopeless() {
        return gravelGaveUp;
    }

    /**
     * Desistiu do cascalho seco nesta margem (a lava primeiro): só a água nova (outra margem) desfaz; a procura nova de
     * cascalho (o que ele viu na caverna e não deu pra pegar) não.
     */
    private boolean gravelGaveUp;

    /** 40 s procurando cascalho seco na superfície sem achar: a margem é funda; o sílex fica pra caverna. */
    private static final int SURFACE_GRAVEL = 800;

    @Override
    public boolean inNether() {
        return level.dimension() == Level.NETHER;
    }

    @Override
    public boolean atFortress() {
        if (!inNether()) return false;
        // na altura do chão dela: o pilar desce até o fundo do mar de lava, e no túnel lá embaixo ele via um tijolo do
        // pilar, achava que tinha chegado e ficava cavando de um lado pro outro procurando blaze (22/12)
        BlockPos feet = body.blockPosition();
        return senses.nearest(RunSenses.Kind.NETHER_BRICK, level, body.getEyePosition(), p -> {
            if (p.distSqr(feet) > 12 * 12) return false;
            BlockPos deck = fortressDeck(p);
            return deck != null && Math.abs(deck.getY() - feet.getY()) <= 2 && deck.distSqr(feet) <= 6 * 6;
        }) != null;
    }

    /**
     * Onde dá pra pisar em cima desse tijolo da fortaleza (até 3 tijolos acima: de baixo da ponte ele só vê o fundo dela,
     * mas sabe que o chão é em cima). null = é pilar ou parede.
     */
    @Nullable
    private BlockPos fortressDeck(BlockPos brick) {
        BlockPos.MutableBlockPos p = brick.mutable();
        for (int k = 0; k <= 3; k++) {
            if (!level.isLoaded(p) || !level.getBlockState(p).is(Blocks.NETHER_BRICKS)) return null;
            if (fits(p.above())) return p.above().immutable();
            p.move(Direction.UP);
        }
        return null;
    }

    /**
     * O tijolo da fortaleza pra onde ir: o mais perto que leva a um chão dela; se só viu pilar, o mais alto que viu (o
     * pilar sobe até a ponte).
     */
    @Nullable
    private BlockPos fortressBrick() {
        BlockPos feet = body.blockPosition(), best = null;
        double bestScore = Double.MAX_VALUE;
        for (BlockPos b : senses.knownNear(RunSenses.Kind.NETHER_BRICK, feet, 160D)) {
            if (gaveUp.contains(b.asLong())) continue;
            BlockPos deck = fortressDeck(b);
            if (deck != null && gaveUp.contains(deck.asLong())) continue;
            double score = Math.sqrt(b.distSqr(feet)) + (deck != null ? 0D : 500D - b.getY() * 3D);
            if (score < bestScore) {
                bestScore = score;
                best = deck != null ? deck : b.immutable();
            }
        }
        return best;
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
        /** Os trechos (16x16) da beira da água onde ele já foi procurar cascalho. */
        final Set<Long> shore = new HashSet<>();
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
            if (kind == RunSenses.Kind.GRAVEL && !findOnly) surfaceGravel = 0; // (procura nova: conta do zero)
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
                                // (depois da etapa 1, a árvore lembrada lá longe não: no teste das camas ele andou 300 blocos de
                                // volta até uma do começo, numa planície sem árvore; procura uma perto)
                                && (kind != RunSenses.Kind.LOG || (dropsToGround(p) && (plan.early() || p.distSqr(feet) < 64 * 64)))
                                && (kind != RunSenses.Kind.GRAVEL || dryGravel(p)));
                if (target != null) {
                    think("vi " + kind.label + " em " + target.toShortString() + ": indo pegar");
                    clearPath();
                    seek = 0;
                    explore = null;
                }
            }
            if (target == null) return search();
            think(name());
            // alcançou só no alto do pulo (subindo um degrau do caminho): segue o caminho até pisar. Parando pra quebrar no ar
            // ele caía, perdia o alcance, pulava de novo, e assim 35 s embaixo do ferro
            boolean hop = path != null && !body.onGround() && !body.isInWater() && !body.isInLava();
            if (hop || !inReach(target)) {
                if (waitPending()) return null;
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
            // a ferramenta que ele tem não faz o bloco cair (a picareta de pedra quebrou: o ferro com a de madeira não
            // cai nada): larga e pensa de novo (o plano faz a ferramenta)
            BlockState ts = level.getBlockState(target);
            ItemStack tt = inv.bestTool(ts);
            if (!findOnly && ts.requiresCorrectToolForDrops() && (tt.isEmpty() || !tt.isCorrectToolForDrops(ts))) {
                think("a ferramenta que tenho não tira " + what + ": fazendo outra");
                return false;
            }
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
            // a lava se ouve através da pedra: ele vai atrás do som (cavando em escada só achava a que o túnel abria)
            if (kind == RunSenses.Kind.LAVA) {
                BlockPos l = hearLava();
                if (l != null) {
                    senses.notice(level, l);
                    double dx = l.getX() + 0.5D - body.getX(), dz = l.getZ() + 0.5D - body.getZ();
                    int dy = l.getY() - body.getBlockY();
                    think("ouvi lava: pro " + compass(yawTo(dx, dz)) + ", uns " + Math.max(1L, Math.round(Math.sqrt(dx * dx + dz * dz)))
                            + " blocos" + (dy < -3 ? " e " + (-dy) + " pra baixo" : dy > 3 ? " e " + dy + " pra cima" : ""));
                    return null; // no próximo tick ele "sabe" da lava: o plano faz o portal ali
                }
                // o instinto: vai pra cima da lagoa (andando, que é rápido) e desce até ouvir (16 blocos)
                BlockPos lh = lavaInstinct();
                if (lh != null) {
                    double dx = lh.getX() + 0.5D - body.getX(), dz = lh.getZ() + 0.5D - body.getZ();
                    if (lavaTrek == null || !lavaTrek.to.equals(lh)) {
                        lavaTrek = new Trek(lh);
                        int dy = lh.getY() - body.getBlockY();
                        think("instinto: lava pro " + compass(yawTo(dx, dz)) + ", uns "
                                + Math.max(10L, Math.round(Math.sqrt(dx * dx + dz * dz) / 10D) * 10L) + " blocos"
                                + (dy < -8 ? ", lá embaixo (" + lh.getY() + ")" : dy > 8 ? ", mais pra cima (" + lh.getY() + ")" : ""));
                    }
                    // perto (a 8 de lado; sai desse modo só a 24: o caminho de descida anda pro lado antes de descer e
                    // tirava ele do raio, e ele voltava pra viagem, num vai e vem sem fim): vai até ficar a 10 blocos
                    // dela, descendo ou subindo; longe: a viagem
                    lavaClose = dx * dx + dz * dz <= (lavaClose ? 24D * 24D : 8D * 8D);
                    Boolean r = lavaClose ? follow("ir pra lava " + lh.toShortString(), nearGoal(lh, 10D)) : lavaTrek.tick(8D);
                    if (r == null) return null;
                    if (r == Boolean.FALSE) { // não chega: larga essa lagoa inteira e sente de novo
                        if (verbose) System.out.println("[RUN] " + age + " larguei a lava do instinto em " + lh.toShortString());
                        giveUpAround(lh, 10, 4, q -> source(q, true));
                        lavaTrek = null;
                        lavaClose = false;
                        return null;
                    }
                    // chegou a 10 e não ouviu (a lava se fechou, a conta errou): olha de perto
                    if (lavaClose) {
                        senses.notice(level, lh);
                        if (!knows(RunSenses.Kind.LAVA)) gaveUp.add(lh.asLong());
                        lavaTrek = null;
                        lavaClose = false;
                    }
                    return null;
                }
            }
            // o cascalho seco: o instinto diz onde (a margem, o barranco, a parede da caverna); chegando perto ele vê e pega
            // (sem instinto: andando pela margem só achava o do fundo do lago, e no túnel às cegas levava 3 min)
            if (kind == RunSenses.Kind.GRAVEL) {
                BlockPos gh = gravelInstinct();
                if (gh != null) {
                    double dx = gh.getX() + 0.5D - body.getX(), dz = gh.getZ() + 0.5D - body.getZ();
                    int dy = gh.getY() - body.getBlockY();
                    if (dx * dx + dz * dz <= 6D * 6D && Math.abs(dy) <= 5) { // perto: ele vê (o tick vai pegar)
                        senses.notice(level, gh);
                        // o tick não pega o chão dele: larga esse (senão ele ficava parado em cima dele pra sempre)
                        if (!knows(RunSenses.Kind.GRAVEL) || gh.equals(body.blockPosition().below())) gaveUp.add(gh.asLong());
                        gravelTrek = null;
                        return null;
                    }
                    if (gravelTrek == null || !gravelTrek.to.equals(gh)) {
                        gravelTrek = new Trek(gh);
                        think("instinto: cascalho pro " + compass(yawTo(dx, dz)) + ", uns "
                                + Math.max(5L, Math.round(Math.sqrt(dx * dx + dz * dz) / 5D) * 5L) + " blocos"
                                + (dy < -5 ? ", " + (-dy) + " pra baixo" : dy > 5 ? ", " + dy + " pra cima" : ""));
                    }
                    // perto (com folga, como na lava): vai até 4 blocos dele, descendo ou subindo; longe: a viagem
                    gravelClose = dx * dx + dz * dz <= (gravelClose ? 20D * 20D : 6D * 6D);
                    Boolean r = gravelClose ? follow("ir pro cascalho " + gh.toShortString(), nearGoal(gh, 4D)) : gravelTrek.tick(5D);
                    if (r == Boolean.FALSE) { // não chega: larga esse (e o monte dele) e sente de novo
                        if (verbose) System.out.println("[RUN] " + age + " larguei o cascalho do instinto em " + gh.toShortString());
                        giveUpAround(gh, 4, 4, q -> level.getBlockState(q).is(Blocks.GRAVEL));
                        gravelTrek = null;
                        gravelClose = false;
                    } else if (r == Boolean.TRUE && gravelClose) { // chegou: ele vê
                        senses.notice(level, gh);
                        if (!knows(RunSenses.Kind.GRAVEL)) gaveUp.add(gh.asLong());
                        gravelTrek = null;
                        gravelClose = false;
                    }
                    return null;
                }
            }
            // olha em volta andando (antes parava 2,5 s pra olhar; a pedra e o minério nem precisam: estão embaixo)
            if (seek < SCAN) {
                if (seek == 0) think("procurando " + what);
                seek = SCAN;
                if (kind != RunSenses.Kind.STONE) glanceWhileWalking();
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
            // (viajando pro rio do instinto, não: debaixo de um barranco alto ele "estava embaixo da terra", subia de torre
            // até o topo do morro, a viagem descia de novo pro barranco, e assim 3 vezes: a água levou 66 s)
            if ((kind == RunSenses.Kind.LOG || (kind == RunSenses.Kind.WATER && waterTrek == null)) && explore == null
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
            // água na superfície: o instinto do speedrunner (o rio, o mar, o pântano se vê de longe; o terreno entrega) diz
            // o rumo da mais perto. No teste ele não tinha visto água nenhuma e andou 370 blocos às cegas (quase 3 min)
            // 40 s sem achar, contando a viagem pro rio (a margem daqui é toda funda): a lava e a moldura primeiro, o sílex
            // na caverna do caminho (com a moldura pronta ele procura até achar)
            if (kind == RunSenses.Kind.GRAVEL && !underground() && !sideJobbing && ++surfaceGravel > SURFACE_GRAVEL
                    && !portalFramed() && inv.count(Items.FLINT) == 0) {
                think("sem cascalho seco por aqui (a margem é funda): a lava primeiro, o sílex eu pego na caverna");
                gravelGaveUp = true;
                return false;
            }
            // (o cascalho também: a margem do rio e do lago costuma ter; mas se ele já sabe de água aqui, ou já encheu o
            // balde, a viagem pro rio do instinto podia ser de 500 blocos: fica na margem que conhece)
            // (viajando, segue mesmo se entrou numa caverna ou debaixo do barranco: a viagem cava; parada ali, ela ficava
            // sem andar e sem deixar ele subir)
            if ((kind == RunSenses.Kind.WATER || (kind == RunSenses.Kind.GRAVEL && !knows(RunSenses.Kind.WATER)
                    && inv.count(Items.WATER_BUCKET) == 0)) && (!underground() || waterTrek != null)) {
                BlockPos hint = waterInstinct();
                if (hint != null) {
                    if (waterTrek == null || !waterTrek.to.equals(hint)) {
                        waterTrek = new Trek(hint);
                        double dx = hint.getX() - body.getX(), dz = hint.getZ() - body.getZ();
                        think((kind == RunSenses.Kind.GRAVEL ? "o cascalho fica na beira do rio: " : "") + "instinto: tem água pro "
                                + compass(yawTo(dx, dz)) + ", uns "
                                + Math.max(10, Math.round(Math.sqrt(dx * dx + dz * dz) / 10D) * 10) + " blocos");
                        glanceWhileWalking();
                    }
                    Boolean r = waterTrek.tick(8D);
                    if (r == null) return null;
                    waterTrek = null;
                    waterHintDone = true; // chegou (ou não deu): procura dali andando
                }
            }
            // o cascalho: anda pela beira da água que ele já viu, um trecho por vez, olhando a margem (andando à toa ele
            // achava cascalho, mas no fundo do lago)
            if (kind == RunSenses.Kind.GRAVEL && explore == null && !underground()) {
                BlockPos sh = shoreAhead(shore);
                if (sh != null) {
                    explore = sh;
                    think("andando pela beira da água pra achar cascalho");
                }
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
                // abaixo do -54 toda caverna é lago de lava: desce direto pra perto dali (ouvindo a lava no caminho; parando
                // no -25 ele cavava 2,5 min às cegas antes de descer mais)
                case LAVA -> -48;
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
            // o rumo do túnel escolhido lá em cima não vale aqui embaixo (e vice-versa): no teste ele descia até a altura
            // do ferro, o túnel velho mandava subir 10 blocos de torre, lá em cima "alto demais" e descia: 4 min nisso
            if (tunnelTo != null && Math.abs(tunnelTo.getY() - body.getBlockY()) > 6) {
                tunnelTo = null;
                clearPath();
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
                    seek = SCAN / 2; // meia olhada (pra um lado e volta) e continua descendo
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
                seek = SCAN; // no túnel não adianta olhar em volta: segue cavando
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

    private static long cell16(BlockPos p) {
        return ((long) (p.getX() >> 4) << 32) ^ ((p.getZ() >> 4) & 0xffffffffL);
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

    /** Pra fora da caverna: onde o céu aparece (a boca dela), ou subindo em escada até a altura do chão lá de cima. */
    private RunPath.Goal outGoal(int top) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.getY() >= top - 1 || level.canSeeSky(f) && f.getY() >= top - 24;
            }

            @Override
            public double h(BlockPos f) {
                return Math.max(0, top - f.getY()) * 12D;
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
        int t, next;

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
            // abre o inventário (0,4 s; já aberto, nada) e cada receita leva 0,2 s (clica e tira com o shift)
            if (t == 0) next = guiOpen() ? 1 : 8;
            if (++t < next) return null;
            next = t + 4;
            CraftingRecipe r = RunCraft.find(level, inv, result, false);
            if (r == null) return false;
            ItemStack left = RunCraft.craft(level, inv, r);
            if (!left.isEmpty()) body.spawnAtLocation(left);
            // (com a mesa aberta, a receita pequena sai na grade dela: a mesa continua aberta)
            if (inv.count(result) >= want) keepGui(guiOpen() ? guiTable : null);
            return null;
        }
    }

    /** Pôr uma estação no chão (a mesa, a fornalha): agachado, do lado, num chão livre (vai pra um se não tem). */
    private final class Placing {
        final Item item;
        final String what;
        int t, fails, moves;
        @Nullable
        BlockPos spot, room, placed, niche;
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
                if (niche != null) { // abrindo o lugar na parede
                    Boolean m = mine(niche);
                    if (m == null) return null;
                    if (m == Boolean.FALSE) badSpots.add(niche.asLong());
                    niche = null;
                    return null;
                }
                // sem chão livre do lado (em cima do toco, no meio das folhas, num buraco): vai pra um lugar aberto
                if (room == null) {
                    if (++moves > 3) return false;
                    room = openGround();
                    if (room == null) { // no poço de 1 bloco não tem: quebra a parede do lado (sem isto ele ficava ali pra sempre)
                        niche = wallToOpen(badSpots);
                        if (niche == null) return false;
                        think("sem lugar pra " + what + " aqui: abrindo um buraco na parede");
                        return null;
                    }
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

    /** A parede do lado dele mais fácil de quebrar, com chão embaixo e sem água nem lava encostada (null = nenhuma). */
    @Nullable
    private BlockPos wallToOpen(Set<Long> bad) {
        BlockPos feet = body.blockPosition(), best = null;
        float bestHard = 6F;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos p = feet.relative(d);
            BlockState st = level.getBlockState(p);
            float h = st.getDestroySpeed(level, p);
            if (bad.contains(p.asLong()) || h < 0F || h >= bestHard || st.canBeReplaced()
                    || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) continue;
            boolean wet = false;
            for (Direction k : Direction.values()) if (!level.getFluidState(p.relative(k)).isEmpty()) wet = true;
            if (wet) continue;
            best = p.immutable();
            bestHard = h;
        }
        return best;
    }

    /** Fabricar na mesa (3x3): põe a mesa no chão se precisar (agachado), vai até ela, "abre" e faz. */
    private final class CraftAtTable implements Objective {
        final String what;
        final Predicate<ItemStack> result;
        final int want;
        int t, next;
        boolean wasOpen;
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
            // a mesa já aberta (acabou de fazer outra coisa nela): segue fabricando, sem mirar nem abrir de novo
            if (t == 0) wasOpen = guiOpen() && table.equals(guiTable);
            boolean open = wasOpen;
            if (t == 0 && open) next = 1;
            if (!open || t > 0) {
                lookAt(c, 40F);
                if (t == 0 && !aimed(c, 15F)) return null;
            }
            if (t == 0 && !open) next = 10;
            if (++t == 3 && !open) body.swing(InteractionHand.MAIN_HAND, true); // clique direito: abre a mesa
            if (t < next) return null;
            next = t + 4;
            CraftingRecipe r = RunCraft.find(level, inv, result, true);
            if (r == null) return false;
            ItemStack left = RunCraft.craft(level, inv, r);
            if (!left.isEmpty()) body.spawnAtLocation(left);
            think("fiz " + what);
            if (inv.count(result) >= want) keepGui(table);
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
            // a mesa/fornalha que caiu no pé dele: espera entrar no inventário (senão o plano acha que não tem e faz outra)
            if (collecting() || waitPending()) return null;
            BlockPos at = pos();
            if (at == null || (level.isLoaded(at) && !level.getBlockState(at).is(block))) {
                forget();
                return true;
            }
            if (isFurnace && pickLeft() <= 0) { // quebrada na mão a fornalha não cai: deixa lá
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
        int t, sides;
        @Nullable
        BlockPos side;
        @Nullable
        Objective sideJob;
        long readyAt;
        int sideTries;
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
            if (sideJob == null && furnace != null && body.distanceToSqr(Vec3.atCenterOf(furnace)) > 20D * 20D
                    && inv.count(Items.FURNACE) > 0) { // (adiantando outra coisa, a fornalha com o ferro continua a dele)
                furnace = null;
            }
            if (furnace == null) {
                Boolean p = placing.tick();
                if (p == Boolean.TRUE) furnace = placing.placed;
                return p == Boolean.FALSE ? Boolean.FALSE : null;
            }
            // o ferro fundindo: adianta outra coisa por perto (o sílex) e volta quando deve estar pronto
            if (sideJob != null) {
                long now = level.getGameTime();
                boolean far = body.distanceToSqr(Vec3.atCenterOf(furnace)) > 18D * 18D;
                boolean worn = pickLeft() < 12; // a picareta acabando: guarda pra pegar a fornalha e pro que vem
                Boolean r;
                sideJobbing = true;
                try {
                    r = now >= readyAt || far || worn ? Boolean.FALSE : sideJob.tick();
                } finally {
                    sideJobbing = false;
                }
                if (r == null) return null;
                think(r ? "pronto (" + sideJob.name() + "): voltando pra fornalha"
                        : (worn ? "a picareta está acabando" : far ? "longe demais da fornalha" : "o ferro deve estar pronto")
                        + ": voltando pra fornalha");
                sideJob = null;
                clearPath();
                stopMining();
                t = 0;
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
            // esperando o ferro fundir (10 s cada barra): cava a pedra em volta, sem sair do lugar (LM 17/12: "ele pensa
            // demais parado"); a pedra ainda serve de bloco pra ponte no Nether. Quebrou uma, volta e olha a fornalha
            if (side != null) {
                think("fundindo " + what + ": cavando a pedra em volta enquanto espera");
                Boolean m = mine(side);
                if (m == Boolean.TRUE) collect(side);
                if (m != null) {
                    side = null;
                    t = 0;
                }
                return null;
            }
            hold(ItemStack.EMPTY);
            Vec3 c = Vec3.atCenterOf(furnace);
            lookAt(c, 40F);
            if (!aimed(c, 15F)) return null;
            t++;
            if (t == 4) body.swing(InteractionHand.MAIN_HAND, true); // clique direito: abre
            if (t < 8 || t % 10 != 8) return null;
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
            // tudo na fornalha e uns 30 s ou mais pela frente: vai adiantar outra coisa (uma vez por fornada)
            int cooking = f.getItem(0).getCount();
            boolean allIn = want - inv.count(output) - cooking - f.getItem(2).getCount() <= 0;
            if (sideTries < 3 && allIn && cooking >= 3 && pickLeft() >= 40) {
                sideTries++;
                sideJob = plan.sideJob();
                if (sideJob != null) {
                    readyAt = level.getGameTime() + cooking * 200L - 20L;
                    think("o ferro fundindo (uns " + cooking * 10 + " s): enquanto isso, " + sideJob.name());
                    return null;
                }
            }
            think("esperando a fornalha: " + name());
            // o que ficou pronto ele já tirou; o resto ainda está fundindo: cava um bloco em volta enquanto isso
            // (até uns 30 blocos por fornada: abre um buraco em volta, às vezes acha minério)
            if (f.getItem(2).isEmpty() && !f.getItem(0).isEmpty() && sides < 30 && pickLeft() >= 20) {
                side = sideBlock();
                if (side != null) sides++;
            }
            return null;
        }

        /** Um bloco de pedra (ou minério) que a mão alcança daqui, na altura do corpo, que não é a fornalha nem a mesa. */
        @Nullable
        private BlockPos sideBlock() {
            BlockPos feet = body.blockPosition();
            Vec3 eye = body.getEyePosition();
            BlockPos best = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(feet.offset(-3, 0, -3), feet.offset(3, 1, 3))) {
                if (q.equals(furnace) || q.equals(table) || gaveUp.contains(q.asLong())) continue;
                RunSenses.Kind k = RunSenses.classify(level.getBlockState(q));
                if (k != RunSenses.Kind.STONE && k != RunSenses.Kind.IRON && k != RunSenses.Kind.COAL) continue;
                double d = eye.distanceTo(Vec3.atCenterOf(q)) - (k == RunSenses.Kind.STONE ? 0D : 3D); // minério antes
                if (d + (k == RunSenses.Kind.STONE ? 0D : 3D) > REACH - 0.4D || d >= bestD) continue;
                boolean wet = false; // água do lado: abrir alaga o lugar (a lava o mine() já recusa)
                for (Direction dir : Direction.values()) {
                    if (!level.getFluidState(q.relative(dir)).isEmpty()) {
                        wet = true;
                        break;
                    }
                }
                if (wet || level.getBlockState(q.above()).getBlock() instanceof net.minecraft.world.level.block.FallingBlock) continue;
                best = q.immutable();
                bestD = d;
            }
            return best;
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
        int t, aimWait;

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
            // a lagoa onde ele está: as fontes que ele viu, ele já encheu; as outras estão ali do lado (na caverna ele vê
            // só um pedaço: depois de 3-4 baldes ele "esquecia" a lagoa, largava o portal e recomeçava em outro lugar)
            BlockPos feet = body.blockPosition(), near = null;
            double nearD = Double.MAX_VALUE;
            for (BlockPos q : BlockPos.betweenClosed(feet.offset(-8, -4, -8), feet.offset(8, 4, 8))) {
                if (!level.isLoaded(q) || !source(q, true) || skip.test(q) || gaveUp.contains(q.asLong())
                        || !level.getBlockState(q.above()).isAir()) continue;
                double d = q.distSqr(feet);
                if (d < nearD) {
                    nearD = d;
                    near = q.immutable();
                }
            }
            if (near != null) {
                senses.notice(level, near);
                return near;
            }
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
            if (verbose && ++aimWait % 60 == 0) System.out.println("[RUN] " + age + String.format(java.util.Locale.ROOT,
                    " balde: mirando há %d ticks em %s de %.2f,%.2f,%.2f (cabeça %.0f/%.0f)", aimWait, target.toShortString(),
                    body.getX(), body.getEyeY(), body.getZ(), body.getYHeadRot(), body.getXRot()));
            if (!aimed(aim, 15F) || ++t < 5) return null;
            if (!scoop(target, empty)) {
                gaveUp.add(target.asLong());
                target = null;
                return null;
            }
            if (!lava) { // outra margem: a procura de cascalho seco começa de novo
                surfaceGravel = 0;
                gravelGaveUp = false;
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
        private boolean nearStand;
        /** Onde vai a água do bloco que ele está fazendo agora. */
        @Nullable
        private BlockPos castWater, castFor;

        /**
         * O primeiro lugar da água que está livre (ar, água); nenhum: o primeiro que dá pra cavar (sem lava do lado: o
         * mine() não abre bloco encostado na lava); nenhum também: o de costume (e larga o lugar se não der).
         */
        private BlockPos waterSpot(RunPortal.Site s, BlockPos p) {
            List<BlockPos> spots = s.waterSpots(p);
            for (BlockPos q : spots) {
                BlockState st = level.getBlockState(q);
                if (st.canBeReplaced() && !st.getFluidState().is(FluidTags.LAVA)) return q;
            }
            next:
            for (BlockPos q : spots) {
                if (level.getBlockState(q).getDestroySpeed(level, q) < 0F) continue;
                for (Direction d : Direction.values()) {
                    if (level.getFluidState(q.relative(d)).is(FluidTags.LAVA)) continue next;
                }
                return q;
            }
            return spots.get(0);
        }

        /** Os cantos que não couberam (opcionais: o portal acende sem eles). */
        private final Set<Long> skipCorners = new HashSet<>();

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
            dropSite(why, false);
        }

        /** forever: o lugar nunca serve (obsidiana no vão, bloco que não cava, não acende); o resto vale de novo em 2 min. */
        private void dropSite(String why, boolean forever) {
            if (site == null) return;
            if (verbose) System.out.println("[RUN] " + age + " larguei o lugar do portal em " + site.stand().toShortString() + " (" + why + ")");
            if (portalBans.size() > 256) portalBans.values().removeIf(t -> t < level.getGameTime());
            portalBans.put(site.key(), forever ? Long.MAX_VALUE : level.getGameTime() + 2400L);
            // 4 lugares largados na mesma lagoa (a caverna apertada: lava do lado de tudo, a água não desce): larga a
            // lagoa inteira e o instinto escolhe outra (no teste ele testou mais de 10 lugares na mesma caverna)
            BlockPos at = site.stand();
            if (poolAt == null || poolAt.distSqr(at) > 16 * 16) {
                poolAt = at.immutable();
                poolDrops = 0;
            }
            if (++poolDrops >= 4) {
                think("essa lagoa não dá portal: procurando outra");
                giveUpPool(poolAt);
                for (BlockPos q : senses.knownNear(RunSenses.Kind.LAVA, poolAt, 14D)) gaveUp.add(q.asLong());
                poolAt = null;
                poolDrops = 0;
            }
            site = null;
            casting = null;
            standFails = 0;
            nearStand = false;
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
                site = RunPortal.find(level, lava, body.blockPosition(), s -> portalBanned(s.key()));
                if (site == null) {
                    if (verbose) System.out.println("[RUN] " + age + " sem lugar pro portal perto da lava em " + lava.toShortString());
                    // essa lagoa não serve (apertada, água em volta, não chega): larga ela inteira, também as fontes que
                    // ele não viu (senão o instinto mandava ele de volta pra mesma caverna); o plano procura outra
                    for (BlockPos q : senses.knownNear(RunSenses.Kind.LAVA, lava, 10D)) gaveUp.add(q.asLong());
                    giveUpPool(lava);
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
                    // obsidiana no vão (a de uma moldura que ele largou) só sai com picareta de diamante: com a de pedra
                    // ele batia 1 min nela e empacava; larga esse lugar e pensa outro
                    if (st.is(Blocks.OBSIDIAN) || st.is(Blocks.CRYING_OBSIDIAN) || st.getDestroySpeed(level, p) < 0F) {
                        dropSite("obsidiana no meio em " + p.toShortString(), true);
                        return null;
                    }
                    if (!work(p)) return null;
                    stopMoving();
                    think("fazendo o portal: abrindo espaço");
                    if (mine(p) == Boolean.FALSE) dropSite("não dá pra cavar " + p.toShortString(), st.getDestroySpeed(level, p) < 0F);
                    return null;
                }
            }
            // 2) na ordem: os cantos (pedra) e a moldura (lava + água)
            for (BlockPos p : s.order()) {
                BlockState st = level.getBlockState(p);
                if (s.corner(p)) {
                    if (!st.canBeReplaced() || skipCorners.contains(p.asLong())) continue;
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
                    // não coube (lava escorrendo ali, um item, ele mesmo): o canto é opcional, segue sem ele (largando o
                    // lugar por isso ele largou 3 lugares seguidos e a lagoa toda no teste)
                    if (!place(p, block)) skipCorners.add(p.asLong());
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
                    // fonte de água no vão não escorre nunca (ele esperava 10 s e largava a moldura PRONTA): tira com o
                    // balde vazio, como o jogador; sem balde vazio, tampa com um bloco (o passo 1 quebra depois)
                    if (st.getFluidState().isSource()) {
                        if (!work(p)) return null;
                        stopMoving();
                        ItemStack eb = inv.first(x -> x.is(Items.BUCKET));
                        ItemStack block = eb.isEmpty() ? throwaway() : ItemStack.EMPTY;
                        hold(eb.isEmpty() ? block : eb);
                        Vec3 aim = Vec3.atCenterOf(p);
                        lookAt(aim, 40F);
                        if (!aimed(aim, 15F) || ++t < 4) return null;
                        t = 0;
                        think("fazendo o portal: tirando a água do meio");
                        boolean ok;
                        if (!(st.getBlock() instanceof BucketPickup)) {
                            // a alga, a planta d'água (o balde não pega): quebra na hora, como o clique do jogador (sobra a
                            // água, que o balde tira depois); o mine() não quebra bloco com água
                            ok = st.getDestroySpeed(level, p) == 0F && level.destroyBlock(p, true, body);
                            if (ok) body.swing(InteractionHand.MAIN_HAND, true);
                        } else {
                            ok = !eb.isEmpty() ? scoop(p, eb) : !block.isEmpty() && place(p, block);
                        }
                        if (!ok && (waits += 4) > 200) dropSite("água parada no meio");
                        return null;
                    }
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
            // (com folga: entra no "na frente" a 3 blocos e só sai a 5; com um limite só, ele trocava de caminho a cada passo
            // na beira, um vai e vem que nunca chegava nem contava falha pra largar o lugar)
            nearStand = feet.distSqr(stand) <= (nearStand ? 25D : 9D);
            if (feet.equals(stand)) r = Boolean.TRUE;
            else if (!nearStand) r = follow("perto do portal " + stand.asLong(), nearGoal(stand, 3D)) == Boolean.FALSE ? Boolean.FALSE : null;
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
            // onde vai a água: o primeiro lugar livre (o de costume pode ser pedra com lava do lado); escolhido antes da lava,
            // fica o mesmo até pegar a água de volta
            if (phase == 0 || castWater == null || !p.equals(castFor)) {
                castWater = waterSpot(s, p);
                castFor = p.immutable();
            }
            BlockPos w = castWater;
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
            // o lugar da água (na frente do bloco da moldura) é pedra: o teto ou a parede da caverna no topo do portal. Cava
            // ANTES de derramar a lava (com lava do lado ele não cava); no teste ele largava a moldura com 8 de 10 aqui
            BlockState wst = level.getBlockState(w);
            if (phase == 0 && !wst.canBeReplaced() && wst.getFluidState().isEmpty()) {
                think("fazendo o portal: abrindo o lugar da água");
                if (mine(w) == Boolean.FALSE) dropSite("não dá pra abrir o lugar da água em " + w.toShortString());
                return null;
            }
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
            strikeFire(fire, fs);
            if (level.getBlockState(fire).is(Blocks.NETHER_PORTAL)) {
                portal = fire.immutable();
                portalDim = level.dimension();
                site = null;
                save();
                think("acendi o portal do Nether!");
                return true;
            }
            if (verbose) System.out.println("[RUN] " + age + " o fogo não acendeu o portal (" + level.getBlockState(fire) + ")");
            if (++lightTries > 3) dropSite("não acende", true);
            return null;
        }
    }

    /**
     * Entra no portal e fica dentro (o jogador espera uns 4 s no roxo antes de ir) e atravessa: pro Nether (o que ele fez)
     * ou de volta pro mundo normal (o do Nether por onde chegou: lá longe, depois das pérolas, vai andando em trechos).
     */
    private final class EnterPortal implements Objective {
        final boolean toNether;
        int inside;
        @Nullable
        Trek trek;
        /** Já contou os blocos do pedaço final (a ponte por cima da lava até o portal). */
        boolean counted;

        EnterPortal(boolean toNether) {
            this.toNether = toNether;
        }

        int lightWait, lightTries;

        /**
         * O portal de volta sumiu (o ghast apagou) ou ele não sabe qual é: acende de novo com o isqueiro o que conhece; sem
         * isqueiro ou sem moldura, procura outro aceso em volta. Sem isso ele ficava no Nether pra sempre com os olhos.
         */
        @Nullable
        private Boolean recover() {
            boolean mine = portal != null && level.dimension() == portalDim;
            ItemStack fs = inv.first(st -> st.is(Items.FLINT_AND_STEEL));
            if (!mine || fs.isEmpty() || lightTries >= 3) {
                BlockPos other = nearestPortal();
                if (other == null) {
                    think("não sei onde está o portal pra voltar");
                    return false;
                }
                portal = other;
                portalDim = level.dimension();
                lightTries = 0;
                save();
                think("achei um portal aceso em " + other.toShortString() + ": vou voltar por ele");
                return null;
            }
            BlockPos fire = portal; // o chão do vão: o bloco livre em cima da obsidiana
            for (int k = 0; k < 4 && level.getBlockState(fire.below()).canBeReplaced(); k++) fire = fire.below();
            if (!level.getBlockState(fire).canBeReplaced()) {
                lightTries = 3;
                return null;
            }
            if (!inReach(fire) || body.blockPosition().equals(fire)) {
                Boolean r = follow("acender " + fire.asLong(), mineGoal(fire));
                if (r == Boolean.FALSE) lightTries++;
                if (r != Boolean.TRUE) return null;
            }
            think("o portal apagou: acendendo de novo");
            stopMoving();
            hold(fs);
            Vec3 aim = Vec3.atBottomCenterOf(fire);
            lookAt(aim, 40F);
            if (!aimed(aim, 15F) || ++lightWait < 8) return null;
            lightWait = 0;
            strikeFire(fire, fs);
            if (level.getBlockState(fire).is(Blocks.NETHER_PORTAL)) {
                portal = fire.immutable();
                save();
                think("acendi o portal de volta");
            } else {
                if (level.getBlockState(fire).is(Blocks.FIRE)) level.removeBlock(fire, false);
                lightTries++;
            }
            return null;
        }

        @Override
        public String name() {
            if (toNether) return inside > 0 ? "dentro do portal: indo pro Nether" : "indo pro portal do Nether";
            return inside > 0 ? "dentro do portal: voltando pro mundo normal" : "voltando pro portal (pro mundo normal)";
        }

        @Override
        public void giveUp() {
            trek = null;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inNether() == toNether) return true;
            if (!portalLit() || portal == null) return toNether ? Boolean.FALSE : recover();
            BlockPos in = portal;
            if (!level.getBlockState(body.blockPosition()).is(Blocks.NETHER_PORTAL)) {
                inside = 0;
                // longe (as pérolas ficaram a centenas de blocos): vai em trechos até perto, depois o caminho até dentro
                double far = Math.sqrt(in.distSqr(body.blockPosition().atY(in.getY())));
                if (far > 40D || (trek != null && far > 16D)) {
                    if (trek == null) {
                        trek = new Trek(in);
                        think((toNether ? "indo pro portal do Nether" : "voltando pro portal") + ": uns "
                                + Math.max(10, Math.round(far / 10D) * 10) + " blocos pro " + compass(yawTo(in.getX() - body.getX(), in.getZ() - body.getZ())));
                    }
                    Boolean t = trek.tick(16D);
                    if (t == Boolean.FALSE) {
                        trek = null;
                        return false;
                    }
                    if (t == null) return null;
                }
                trek = null;
                Boolean got = restocking();
                if (got == null) return null;
                RunPath.Goal to = atGoal(in);
                if (!toNether && !counted && body.onGround()) {
                    counted = true;
                    if (gatherFirst(blocksToGather(to, in))) return null;
                }
                Boolean r = follow("entrar " + in.asLong(), to);
                if (!toNether && r == null && pathRunsOut() && gatherFirst(blocksToGather(to, in))) return null;
                if (r == Boolean.FALSE) {
                    // sem bloco no meio da ponte (a corrida inteira de 22/12 acabou assim, a 6 blocos do portal): busca mais
                    if (!toNether && throwawayCount() < 6 && gatherFirst(Math.max(stockWant, 24))) return null;
                    rest = 30; // não tem caminho nem bloco: espera um pouco antes de pensar de novo (procurava sem parar, 100 ms por tick)
                    return false;
                }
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

    /** O isqueiro: o fogo no bloco (num vão de moldura certa, o jogo faz o portal), o som, o braço e o desgaste. */
    private void strikeFire(BlockPos fire, ItemStack fs) {
        level.setBlock(fire, BaseFireBlock.getState(level, fire), 11);
        level.playSound(null, fire, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1F, rng.nextFloat() * 0.4F + 0.8F);
        level.gameEvent(body, GameEvent.BLOCK_PLACE, fire);
        body.swing(InteractionHand.MAIN_HAND, true);
        fs.hurtAndBreak(1, body, e -> { });
    }

    /** A última vez (tempo do jogo) que procurou um portal aceso em volta (a busca é cara: uma por minuto). */
    private long portalLookedAt = Long.MIN_VALUE / 2;

    /**
     * Um portal aceso do Nether em volta, pelo registro do próprio jogo (o que ele usa pra ligar os portais): até 128
     * blocos e, sem nenhum, até 384. Pro caso de ele não saber por onde chegou (o mundo salvo numa versão antiga).
     */
    @Nullable
    private BlockPos nearestPortal() {
        if (!(level instanceof ServerLevel sl) || level.getGameTime() - portalLookedAt < 1200L) return null;
        portalLookedAt = level.getGameTime();
        BlockPos feet = body.blockPosition();
        for (int radius : new int[] {128, 384}) {
            var found = sl.getPoiManager().getInSquare(h -> h.is(net.minecraft.world.entity.ai.village.poi.PoiTypes.NETHER_PORTAL), feet, radius,
                            net.minecraft.world.entity.ai.village.poi.PoiManager.Occupancy.ANY)
                    .map(net.minecraft.world.entity.ai.village.poi.PoiRecord::getPos)
                    .filter(q -> !level.isLoaded(q) || level.getBlockState(q).is(Blocks.NETHER_PORTAL))
                    .min(java.util.Comparator.comparingDouble(q -> q.distSqr(feet)));
            if (found.isPresent()) return found.get().immutable();
        }
        return null;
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

    // ------------------------------------------------------------------ (etapa 4c) os olhos, a fortaleza do End, o portal

    /** Onde fica a fortaleza do End de verdade (o que o jogo diz pro olho); e a sala do portal dela. */
    @Nullable
    private BlockPos strongholdAt;
    private long strongholdAsked = Long.MIN_VALUE / 2;
    @Nullable
    private net.minecraft.world.level.levelgen.structure.BoundingBox portalRoom;
    private boolean portalRoomLooked;

    @Override
    public boolean inEnd() {
        return level.dimension() == Level.END;
    }

    @Override
    public boolean atEndPortal() {
        if (inNether() || inEnd()) return false;
        BlockPos feet = body.blockPosition();
        return senses.nearest(RunSenses.Kind.END_FRAME, level, body.getEyePosition(),
                p -> p.distSqr(feet) <= 14 * 14 && Math.abs(p.getY() - feet.getY()) <= 6) != null;
    }

    @Override
    public Objective findStronghold() {
        // sempre a mesma: a picareta quebra cavando, ele faz outra e continua de onde parou (uma nova jogava 3 olhos de novo)
        if (stronghold == null) stronghold = new FindStronghold();
        return stronghold;
    }

    @Nullable
    private FindStronghold stronghold;

    @Override
    public Objective enterEnd() {
        return new EnterEnd();
    }

    /** O mesmo lugar que o olho do Ender do jogador segue (a busca do jogo; uma vez por minuto se não achou). */
    @Nullable
    private BlockPos strongholdAt() {
        if (strongholdAt != null || !(level instanceof ServerLevel sl) || level.getGameTime() - strongholdAsked < 1200L) return strongholdAt;
        strongholdAsked = level.getGameTime();
        long t0 = System.nanoTime();
        strongholdAt = sl.findNearestMapStructure(net.minecraft.tags.StructureTags.EYE_OF_ENDER_LOCATED, body.blockPosition(), 100, false);
        if (verbose) System.out.println("[RUN] " + age + " a fortaleza do End (de verdade) fica em "
                + (strongholdAt == null ? "lugar nenhum" : strongholdAt.getX() + ", " + strongholdAt.getZ())
                + String.format(java.util.Locale.ROOT, " (busca: %.1f ms)", (System.nanoTime() - t0) / 1.0E6D));
        return strongholdAt;
    }

    /**
     * O instinto da sala do portal: o speedrunner lê a fortaleza (os corredores, o gráfico do jogo) e cava direto pra sala.
     * Aqui: a peça da sala nesta fortaleza.
     */
    @Nullable
    private net.minecraft.world.level.levelgen.structure.BoundingBox portalRoom() {
        if (portalRoomLooked || strongholdAt == null || !(level instanceof ServerLevel sl)) return portalRoom;
        portalRoomLooked = true;
        try {
            var st = sl.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(BuiltinStructures.STRONGHOLD);
            if (st.isEmpty()) return null;
            var chunk = sl.getChunk(strongholdAt.getX() >> 4, strongholdAt.getZ() >> 4, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS);
            var start = sl.structureManager().getStartForStructure(net.minecraft.core.SectionPos.bottomOf(chunk), st.get().value(), chunk);
            if (start == null || !start.isValid()) return null;
            for (var piece : start.getPieces()) {
                if (piece instanceof net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.PortalRoom) portalRoom = piece.getBoundingBox();
            }
            if (verbose) System.out.println("[RUN] " + age + " a sala do portal (de verdade): " + portalRoom);
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a sala do portal", e);
        }
        return portalRoom;
    }

    /** Em pé dentro da sala do portal (longe da parede), sem importar o lado. */
    private static RunPath.Goal roomGoal(net.minecraft.world.level.levelgen.structure.BoundingBox r) {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return f.getX() > r.minX() && f.getX() < r.maxX() && f.getZ() > r.minZ() && f.getZ() < r.maxZ()
                        && f.getY() > r.minY() && f.getY() <= r.minY() + 4;
            }

            @Override
            public double h(BlockPos f) {
                double dx = Math.max(0, Math.max(r.minX() + 1 - f.getX(), f.getX() - r.maxX() + 1));
                double dz = Math.max(0, Math.max(r.minZ() + 1 - f.getZ(), f.getZ() - r.maxZ() + 1));
                double dy = Math.max(0, Math.max(r.minY() + 1 - f.getY(), f.getY() - r.minY() - 4));
                // cavar custa (uns 25 ticks por bloco): sem isso no palpite a busca se espalha pra todo lado e não desce
                return dy * 22D + Math.sqrt(dx * dx + dz * dz) * 14D;
            }
        };
    }

    /**
     * Acha a fortaleza do End como o speedrunner: joga um olho e vê pra que lado ele voa; anda uns 40 blocos de lado e joga
     * outro; onde os dois rumos se cruzam é lá (com uns 20 blocos de erro). Vai até lá, joga mais um pra acertar o lugar e
     * cava até a sala do portal. O olho que cai inteiro ele pega de volta (1 em 5 quebra, como o do jogador).
     */
    private final class FindStronghold implements Objective {
        /** Depois de quantos ticks no ar ele já sabe o rumo do olho (o olho voa 4 s). */
        private static final int READ_EYE = 45;
        /** 0 = o primeiro olho; 1 = andando de lado; 2 = o segundo; 3 = indo; 4 = o último, lá perto; 5 = andando até em cima da sala do portal; 6 = cavando até ela. */
        int phase, aim, watch, eyeId = -1, fails;
        @Nullable
        BlockPos side, felt, roof;
        @Nullable
        Trek trek;

        @Override
        public String name() {
            return phase >= 5 ? "indo pra sala do portal do End" : "procurando a fortaleza do End";
        }

        @Override
        public void giveUp() {
            trek = null;
            fails++;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inNether() || inEnd()) return false;
            if (atEndPortal()) {
                think("achei a sala do portal do End");
                return true;
            }
            if (collecting()) return null;
            if (eyeId >= 0) {
                watchEye();
                return null;
            }
            if (fetchDrop(st -> st.is(Items.ENDER_EYE), "o olho do Ender") == null) return null;
            BlockPos real = strongholdAt();
            if (real == null) { // mundo sem estruturas: não tem
                think("o olho não aponta pra lugar nenhum: não tem fortaleza do End neste mundo");
                stopMoving();
                lookAround();
                return null;
            }
            double far = Math.sqrt(sqr(real.getX() - body.getX()) + sqr(real.getZ() - body.getZ()));
            switch (phase) {
                case 0, 2, 4 -> throwEye(real);
                case 1 -> {
                    if (side == null) {
                        // de lado e um pouco pra frente: abre o ângulo sem voltar atrás
                        float yaw = yawTo(real.getX() - body.getX(), real.getZ() - body.getZ()) + (rng.nextBoolean() ? 60F : -60F);
                        Vec3 d = Vec3.directionFromRotation(0F, yaw);
                        side = BlockPos.containing(body.getX() + d.x * 40D, body.getY(), body.getZ() + d.z * 40D);
                        think("andando de lado pra jogar outro olho (dois rumos se cruzam no lugar)");
                    }
                    if (go(side, 5D) != null) phase = 2;
                }
                case 3 -> {
                    if (felt == null) {
                        // a conta dos dois rumos: perto de 1% da distância de erro, no mínimo uns 12 blocos
                        double err = Mth.clamp(far * 0.012D, 12D, 40D);
                        felt = real.offset((int) ((rng.nextDouble() * 2D - 1D) * err), 0, (int) ((rng.nextDouble() * 2D - 1D) * err));
                        think("os dois rumos se cruzam a uns " + Math.max(10, Math.round(far / 10D) * 10) + " blocos pro "
                                + compass(yawTo(felt.getX() - body.getX(), felt.getZ() - body.getZ())));
                    }
                    if (go(felt, 8D) != null) phase = 4;
                }
                default -> {
                    var room = portalRoom();
                    if (room == null) {
                        think("a fortaleza daqui não tem sala do portal");
                        return false;
                    }
                    BlockPos over = new BlockPos((room.minX() + room.maxX()) / 2, body.getBlockY(), (room.minZ() + room.maxZ()) / 2);
                    double flat = Math.sqrt(sqr(over.getX() - body.getX()) + sqr(over.getZ() - body.getZ()));
                    // pela superfície até em cima da sala (andar é rápido), e daí cava. Decide uma vez só: conferindo a cada
                    // tick se estava "debaixo da terra", embaixo de uma árvore ele mudava de ideia e ia e voltava
                    if (phase == 5) {
                        if (flat < 8D || body.getY() < room.maxY() + 12) {
                            phase = 6;
                            clearPath();
                            return null;
                        }
                        think("a sala do portal deve ficar pro " + compass(yawTo(over.getX() - body.getX(), over.getZ() - body.getZ()))
                                + ", lá embaixo");
                        if (roof == null) roof = over;
                        if (go(roof, 6D) != null) phase = 6;
                        return null;
                    }
                    think("cavando até a sala do portal do End");
                    Boolean r = follow("sala do portal", roomGoal(room));
                    if (r == Boolean.TRUE) { // dentro da sala: olha em volta até ver a moldura
                        stopMoving();
                        lookAround();
                    } else if (r == Boolean.FALSE && ++fails > 6) {
                        fails = 0;
                        return false;
                    }
                }
            }
            return null;
        }

        /** Anda até lá em trechos. null = andando; senão chegou (ou não dá: segue dali mesmo). */
        @Nullable
        private Boolean go(BlockPos to, double near) {
            if (trek == null || !trek.to.equals(to)) trek = new Trek(to, true);
            Boolean r = trek.tick(near);
            if (r != null) trek = null;
            if (r == Boolean.FALSE) fails++;
            return r;
        }

        /** Olha pra cima, mira e joga o olho (o do jogo: a mesma criatura, o mesmo som). */
        private void throwEye(BlockPos real) {
            stopMoving();
            ItemStack eye = inv.first(st -> st.is(Items.ENDER_EYE));
            if (eye.isEmpty()) { // sem olho pra jogar: vai pelo que já sabe
                phase++;
                return;
            }
            if (aim++ == 0) think(phase == 0 ? "jogando um olho do Ender pra ver o rumo" : phase == 2 ? "jogando o segundo olho" : "jogando um olho pra acertar o lugar");
            hold(eye);
            Vec3 ahead = Vec3.directionFromRotation(-30F, body.getYRot());
            lookAt(body.getEyePosition().add(ahead.scale(6D)), 25F);
            if (aim < 10) return;
            aim = 0;
            var e = new net.minecraft.world.entity.projectile.EyeOfEnder(level, body.getX(), body.getY(0.5D), body.getZ());
            e.setItem(eye);
            e.signalTo(real);
            level.gameEvent(body, GameEvent.PROJECTILE_SHOOT, body.blockPosition());
            level.addFreshEntity(e);
            level.playSound(null, body.blockPosition(), SoundEvents.ENDER_EYE_LAUNCH, SoundSource.NEUTRAL, 0.5F, 0.4F / (rng.nextFloat() * 0.4F + 0.8F));
            level.levelEvent(null, 1003, body.blockPosition(), 0);
            body.swing(InteractionHand.MAIN_HAND, true);
            eye.shrink(1);
            save();
            eyeId = e.getId();
            watch = 0;
        }

        /** Acompanha o olho com o olhar até saber o rumo. */
        private void watchEye() {
            Entity e = level.getEntity(eyeId);
            stopMoving();
            if (e != null && e.isAlive() && ++watch < (phase == 4 ? 80 : READ_EYE)) {
                lookAt(e.position(), 25F);
                return;
            }
            eyeId = -1;
            BlockPos real = strongholdAt;
            if (real == null) return;
            double far = Math.sqrt(sqr(real.getX() - body.getX()) + sqr(real.getZ() - body.getZ()));
            String to = compass(yawTo(real.getX() - body.getX(), real.getZ() - body.getZ()));
            if (far < 40D) {
                think("o olho desceu: a fortaleza é aqui embaixo");
                phase = 5;
            } else {
                think("o olho foi pro " + to);
                if (phase == 4) { // ainda longe (o erro da conta foi grande): mais um pedaço e joga de novo
                    felt = real.offset(rng.nextInt(17) - 8, 0, rng.nextInt(17) - 8);
                    phase = 3;
                } else {
                    phase++;
                }
            }
        }
    }

    /**
     * Na sala do portal: põe um olho em cada moldura vazia (a que está ao alcance da mão, como o jogador), o jogo abre o
     * portal com a última, e ele pula dentro.
     */
    private final class EnterEnd implements Objective {
        int wait, jump;

        @Override
        public String name() {
            return litEndPortal() != null ? "entrando no portal do End" : "pondo os olhos no portal do End";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inEnd()) return true;
            BlockPos lit = litEndPortal();
            if (lit != null) {
                enter(lit);
                return null;
            }
            BlockPos next = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos f : endFrames()) {
                if (level.getBlockState(f).getValue(net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE)) continue;
                double d = body.getEyePosition().distanceToSqr(Vec3.atCenterOf(f)) + (gaveUp.contains(f.asLong()) ? 400D : 0D);
                if (d < bestD) {
                    bestD = d;
                    next = f;
                }
            }
            if (next == null) return false; // não achou a moldura (ou o portal quebrado): procura de novo
            ItemStack eye = inv.first(st -> st.is(Items.ENDER_EYE));
            if (eye.isEmpty()) {
                think("faltou olho do Ender pra completar o portal");
                stopMoving();
                lookAround();
                return null;
            }
            if (!inReach(next)) {
                think("indo até a moldura do portal");
                Boolean r = follow("moldura " + next.asLong(), mineGoal(next));
                // no bloco certo mas na beirada dele a mão ainda não alcança: um passinho (parado ali ele ficou 40 s)
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(next))) gaveUp.add(next.asLong());
                return null;
            }
            stopMoving();
            hold(eye);
            Vec3 top = Vec3.atBottomCenterOf(next).add(0D, 0.8D, 0D);
            lookAt(top, 40F);
            if (++wait < 4 || (!aimed(top, 14F) && wait < 30)) return null;
            wait = 0;
            think("pondo o olho na moldura");
            putEye(next, eye);
            return null;
        }

        /** O olho na moldura (o mesmo que o jogo faz quando o jogador clica): com a última, o portal abre. */
        private void putEye(BlockPos at, ItemStack eye) {
            BlockState st = level.getBlockState(at).setValue(net.minecraft.world.level.block.EndPortalFrameBlock.HAS_EYE, true);
            level.setBlock(at, st, 2);
            level.updateNeighbourForOutputSignal(at, Blocks.END_PORTAL_FRAME);
            level.levelEvent(1503, at, 0);
            body.swing(InteractionHand.MAIN_HAND, true);
            eye.shrink(1);
            save();
            var match = net.minecraft.world.level.block.EndPortalFrameBlock.getOrCreatePortalShape().find(level, at);
            if (match == null) return;
            BlockPos corner = match.getFrontTopLeft().offset(-3, 0, -3);
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) level.setBlock(corner.offset(i, 0, j), Blocks.END_PORTAL.defaultBlockState(), 2);
            }
            level.globalLevelEvent(1038, corner.offset(1, 0, 1), 0);
            think("o portal do End abriu");
        }

        /** Sobe na moldura e pula no meio (o portal leva na hora: não tem espera como o do Nether). */
        private void enter(BlockPos lit) {
            Vec3 c = Vec3.atBottomCenterOf(lit);
            // a moldura fica 2 blocos acima do chão da sala: do chão, pulando, ele batia nela pra sempre
            if (body.getY() < lit.getY() + 0.5D || Math.abs(c.x - body.getX()) > 3.2D || Math.abs(c.z - body.getZ()) > 3.2D) {
                List<BlockPos> frames = endFrames();
                Boolean r = follow("subir na moldura", new RunPath.Goal() {
                    @Override
                    public boolean done(BlockPos f) {
                        return frames.contains(f.below());
                    }

                    @Override
                    public double h(BlockPos f) {
                        return Math.max(0D, Math.sqrt(f.distSqr(lit.above())) - 3D) * 4.6D;
                    }
                });
                if (r == null) return;
                if (r == Boolean.FALSE) clearPath();
            }
            lookAt(c, 30F);
            if (body.onGround() && body.horizontalCollision && ++jump > 4) {
                jump = 0;
                body.getJumpControl().jump();
            }
            body.getMoveControl().setWantedPosition(c.x, c.y, c.z, WALK);
        }
    }

    /** O corpo encosta no portal do End aberto (o jogo leva quem encosta). */
    private boolean touchesEndPortal() {
        net.minecraft.world.phys.AABB b = body.getBoundingBox();
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ))) {
            if (level.getBlockState(p).is(Blocks.END_PORTAL)) return true;
        }
        return false;
    }

    /**
     * Pro End. O portal do jogo não leva o Lookout3D (o corpo dele não troca de dimensão sozinho: no teste ele atravessava o
     * portal e caía na lava embaixo, 20 vezes seguidas); como no do Nether, a travessia é feita aqui: chega na plataforma de
     * obsidiana, igual ao jogador.
     */
    private void travelToEnd() {
        if (!(level instanceof ServerLevel from)) return;
        ServerLevel end = from.getServer().getLevel(Level.END);
        if (end == null) return;
        stopMining();
        think("entrando no End");
        save(); // o inventário vai junto
        // a chegada fica carregada por 15 s, como o portal do Nether faz: sem ninguém lá ainda, ele chegava num pedaço de
        // mundo parado e congelava na plataforma até um jogador entrar
        BlockPos arrival = ServerLevel.END_SPAWN_POINT;
        end.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(arrival), 3, arrival);
        Entity moved = body.changeDimension(end);
        if (moved == null) {
            think("o portal do End não me levou");
            return;
        }
        undoom(moved);
        LOGGER.debug("[FroggyDude] Lookout3D jogando: chegou no End em {}", moved.blockPosition());
    }

    /** As molduras do portal desta sala (viu uma, vê o anel todo: as 12 ficam a até 4 blocos). */
    private List<BlockPos> endFrames() {
        List<BlockPos> out = new java.util.ArrayList<>();
        BlockPos one = senses.nearest(RunSenses.Kind.END_FRAME, level, body.getEyePosition(), p -> true);
        if (one == null) return out;
        for (BlockPos p : BlockPos.betweenClosed(one.offset(-5, 0, -5), one.offset(5, 0, 5))) {
            if (level.getBlockState(p).is(Blocks.END_PORTAL_FRAME)) out.add(p.immutable());
        }
        return out;
    }

    /** O meio do portal do End aceso desta sala (null = ainda não abriu). */
    @Nullable
    private BlockPos litEndPortal() {
        BlockPos one = senses.nearest(RunSenses.Kind.END_FRAME, level, body.getEyePosition(), p -> true);
        if (one == null) return null;
        BlockPos best = null;
        int most = -1;
        for (BlockPos p : BlockPos.betweenClosed(one.offset(-4, 0, -4), one.offset(4, 0, 4))) {
            if (!level.getBlockState(p).is(Blocks.END_PORTAL)) continue;
            int n = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (level.getBlockState(p.relative(d)).is(Blocks.END_PORTAL)) n++;
            if (n > most) {
                most = n;
                best = p.immutable();
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ (etapa 6) o dragão

    /** Está na luta do dragão, já no meio da ilha (a caçada muda de ritmo: {@code LookoutHunt}). */
    public boolean dragonFight() {
        return objective instanceof SlayDragon sd && sd.arrived && level instanceof ServerLevel sl && RunDragon.find(sl) != null;
    }

    /** No End atrás do dragão (já na luta ou ainda indo pro meio da ilha). */
    public boolean dragonHunt() {
        return objective instanceof SlayDragon && inEnd();
    }

    /** A hora do sapo: o dragão no ar, e já pousou uma vez desde a última briga com o sapo (senão ele não fazia mais nada). */
    public boolean dragonGap() {
        if (!dragonFight() || !(level instanceof ServerLevel sl) || !(objective instanceof SlayDragon sd)) return false;
        if (!sd.landed && age - sd.frogAt < 600) return false;
        EnderDragon d = RunDragon.find(sl);
        return d != null && !d.isDeadOrDying() && (RunDragon.in(d, EnderDragonPhase.HOLDING_PATTERN) || RunDragon.in(d, EnderDragonPhase.STRAFE_PLAYER)
                || RunDragon.in(d, EnderDragonPhase.LANDING_APPROACH) || RunDragon.in(d, EnderDragonPhase.TAKEOFF));
    }

    @Override
    public boolean dragonDead() {
        return level instanceof ServerLevel sl && inEnd() && RunDragon.dead(sl);
    }

    @Override
    public Objective slayDragon() {
        return new SlayDragon();
    }

    @Override
    public Objective leaveEnd() {
        return new LeaveEnd();
    }

    /** Onde ele fica (os pés), pra que lado, e a cama: o pé dela a 2 blocos e a cabeceira (que explode) a 3. */
    private record BedSpot(BlockPos stand, Direction dir, int up) {
        BlockPos cover() {
            return stand.relative(dir);
        }

        /** up = 1: em cima de um bloco (mais perto da cabeça do dragão: 65 de dano em vez de 50). */
        BlockPos foot() {
            return stand.relative(dir, 2).above(up);
        }

        BlockPos head() {
            return stand.relative(dir, 3).above(up);
        }
    }

    /**
     * O dragão: espera de longe ele pousar (descendo, ele roda em volta do pilar varrendo tudo com a cabeça e as asas), corre
     * até a cabeça dele e bate com a espada; quando falta pouco pros 50 de dano que fazem ele fugir (o jogo), explode uma
     * cama na cara dele e, se der tempo, outra enquanto ele levanta voo. Um bloco na frente segura a explosão. Com pouca vida,
     * vai direto nas camas. Os cristais ele deixa (LM: arco só se achar um).
     * (Medido nos testes de 28/12: só com camas, 2 por pouso dão 100 de dano; o dragão recupera uns 30 até voltar.)
     */
    private final class SlayDragon implements Objective {
        final RunDragon eyes = new RunDragon();
        @Nullable
        Trek trek;
        @Nullable
        BedSpot spot;
        /** A cama já posta no chão (a explosão espera a cabeça do dragão). */
        @Nullable
        BedSpot placed;
        /** O dragão já pousou depois da última briga com o sapo; e quando ela foi. */
        boolean landed = true;
        int frogAt;
        /** O dano mínimo da cama pra valer: 40; sem lugar assim, aceita 26. */
        double least = 40D;
        int sincePlaced, sinceBoom = 99, sinceAct, beds, cuts, dodge, wallTries, sinceUp = 99, noReach;
        /** Quanto ele já apanhou neste pouso (passou de 50, vai embora) e a vida dele no tick de antes. */
        float sat, lastLife = -1F;
        final Set<Long> eaten = new HashSet<>();
        /** O corpo do dragão pousado (cabeça, pescoço, tronco): quebra o bloco em que encosta (no teste, 5 camas em meio segundo). */
        List<net.minecraft.world.phys.AABB> flesh = List.of();

        private boolean touchesHim(BlockPos p) {
            if (eaten.contains(p.asLong())) return true;
            var cell = new net.minecraft.world.phys.AABB(p);
            for (var b : flesh) if (b.intersects(cell)) return true;
            return false;
        }
        /** A cama que ficou no lugar errado (o dragão pousou virado pra outro lado): busca de volta quando ele voar. */
        @Nullable
        BlockPos leftBed;
        @Nullable
        Vec3 dodgeTo;
        boolean arrived;

        @Override
        public String name() {
            return "o dragão (camas " + inv.count(st -> st.is(ItemTags.BEDS)) + ")";
        }

        /** Com a cama na mão ou no chão e o dragão em cima: nada de comer nem de olhar pro lado. */
        boolean busy() {
            EnderDragon d = level instanceof ServerLevel sl ? RunDragon.find(sl) : null;
            return arrived && d != null && (RunDragon.sitting(d) || RunDragon.in(d, EnderDragonPhase.LANDING) || sinceBoom < 30);
        }

        @Override
        @Nullable
        public Boolean tick() {
            wings = List.of();
            if (!inEnd() || !(level instanceof ServerLevel sl)) return false;
            EnderDragon d = RunDragon.find(sl);
            if (d == null && RunDragon.dead(sl)) return true;
            BlockPos perch = RunDragon.perch(sl);
            Vec3 mid = Vec3.atBottomCenterOf(perch);
            sincePlaced++;
            sinceBoom++;
            sinceAct++;
            if (verbose && d != null && !RunDragon.in(d, EnderDragonPhase.HOLDING_PATTERN) && !RunDragon.in(d, EnderDragonPhase.STRAFE_PLAYER)
                    && d.position().distanceToSqr(mid) < 40D * 40D) {
                Vec3 h = d.head.position().subtract(mid);
                System.out.println(String.format(java.util.Locale.ROOT, "[VOO] %d %s cabeça %.2f %.2f %.2f corpo a %.1f vida %.0f", age,
                        d.getPhaseManager().getCurrentPhase().getPhase(), h.x, h.y, h.z, d.position().distanceTo(mid), d.getHealth()));
            }
            if (verbose && sinceBoom <= 40 && sinceBoom % 4 == 0 && d != null) {
                System.out.println(String.format(java.util.Locale.ROOT, "[DRAGAO] %d +%d %s cabeça a %.1f, vida %.0f, cama %s", age, sinceBoom,
                        d.getPhaseManager().getCurrentPhase().getPhase(), d.head.position().distanceTo(body.position()), d.getHealth(), placed != null));
            }
            double far = Math.sqrt(sqr(mid.x - body.getX()) + sqr(mid.z - body.getZ()));
            if (far > 40D || trek != null) {
                arrived = false;
                if (trek == null) {
                    trek = new Trek(perch);
                    think("indo pro meio da ilha: uns " + Math.max(10, Math.round(far / 10D) * 10) + " blocos");
                }
                Boolean r = trek.tick(AWAY + 2D);
                if (r == null) return null;
                trek = null;
                if (r == Boolean.FALSE) {
                    rest = 20;
                    return false;
                }
            }
            if (d == null) { // ainda não apareceu (o jogo cria quando o meio da ilha carrega)
                think("procurando o dragão");
                lookAround();
                return null;
            }
            if (!arrived) {
                arrived = true;
                spot = null;
            }
            if (RunDragon.in(d, EnderDragonPhase.DYING) || d.isDeadOrDying()) {
                think("matei o dragão!");
                stopMoving();
                lookAt(d.position(), 20F);
                return null;
            }
            boolean sitting = RunDragon.sitting(d), leaving = RunDragon.in(d, EnderDragonPhase.TAKEOFF);
            if (placed != null && !(level.getBlockState(placed.head()).getBlock() instanceof net.minecraft.world.level.block.BedBlock)) {
                if (verbose) System.out.println("[DRAGAO] " + age + " a cama sumiu em " + placed.head().toShortString());
                eaten.add(placed.head().asLong()); // o corpo do dragão quebra o que encosta: ali não põe de novo
                placed = spot = null;
            }
            int left = inv.count(st -> st.is(ItemTags.BEDS));
            wings = sitting ? RunDragon.wings(d) : List.of();
            flesh = RunDragon.flesh(d);
            Vec3 head = d.head.position();
            if (sitting || leaving && sinceUp < 24 && head.distanceTo(body.position()) < 12D) {
                if (placed != null) return waitAndBlow(d, sitting);
                boolean strong = body.getHealth() > body.getMaxHealth() * 0.4F;
                if (sitting && hunter == null) landed = true;
                // a espada até perto dos 50: a cama fecha a conta e é a que manda ele embora
                // (não alcança em 2 s, no meio das crateras: vai de cama. No teste ele ficou 1 min embaixo da cabeça, sem bater)
                if (sitting && strong && sat < 42F && noReach < 40 || sitting && left == 0 && canSword()) return swordAt(d);
                if (left > 0 && (sitting || sinceUp < 10)) return putBed(d, head);
            }
            if (!sitting && !leaving) {
                sat = 0F;
                noReach = 0;
                eaten.clear(); // da próxima vez ele pousa virado pra outro lado
            }
            spot = null;
            if (placed != null) { // sobrou no chão: busca depois
                leftBed = placed.foot();
                placed = null;
            }
            if (dodging()) return null;
            if (!sitting && !leaving && !RunDragon.in(d, EnderDragonPhase.LANDING) && (collecting() || leftBed != null && fetchBed())) return null;
            return keepAway(d, perch, far);
        }

        /** O que corre sempre, até com ele preso num golpe do sapo: o dragão enxergando ele e a conta do que apanhou no pouso. */
        void dragonTick() {
            EnderDragon d = level instanceof ServerLevel sl && inEnd() ? RunDragon.find(sl) : null;
            if (d == null) return;
            if (RunDragon.in(d, EnderDragonPhase.DYING) || d.isDeadOrDying()) {
                com.froggydude.crossover.LookoutHunt.dragonDown();
                return;
            }
            // enquanto o sapo está em cima dele, o dragão fica no ar e não se cura (os dois juntos: a luta não acabava nunca)
            // o caminho passa por fora do sopro (senão ele entrava, saía, entrava de novo); com o dragão pousado, a cabeça vale o risco
            breath = RunDragon.sitting(d) || inBreath(body.blockPosition()) ? List.of() : clouds();
            eyes.see(d, body, arrived && hunter == null, rng);
            if (hunter != null && lastLife >= 0F && d.getHealth() > lastLife) d.setHealth(lastLife);
            if (lastLife >= 0F && d.getHealth() < lastLife) sat += lastLife - d.getHealth();
            lastLife = d.getHealth();
            sinceUp = RunDragon.in(d, EnderDragonPhase.TAKEOFF) ? sinceUp + 1 : 0;
        }

        /** Tem vida pra espada (ela custa uns 2 de vida por golpe; no teste ele parava com 64 e ficava olhando). */
        private boolean canSword() {
            return body.getHealth() > body.getMaxHealth() * 0.12F;
        }

        /** A que distância do pilar ele espera (a cabeça do dragão varre até uns 13 blocos em volta, descendo). */
        private static final double AWAY = 17D;

        /** Longe do pilar, olhando o dragão, até ele pousar. */
        @Nullable
        private Boolean keepAway(EnderDragon d, BlockPos perch, double far) {
            think(RunDragon.in(d, EnderDragonPhase.LANDING) ? "ele está descendo: esperando pousar" : "de longe, esperando o dragão pousar");
            if (far < AWAY - 1D) {
                Boolean r = follow("longe do pilar", new RunPath.Goal() {
                    @Override
                    public boolean done(BlockPos f) {
                        return h(f) <= 0D && !inBreath(f);
                    }

                    @Override
                    public double h(BlockPos f) {
                        return Math.max(0D, AWAY - Math.sqrt(sqr(f.getX() - perch.getX()) + sqr(f.getZ() - perch.getZ()))) * 4.6D;
                    }
                });
                if (r == null) return null;
                clearPath();
            }
            // (LM 28/12: "não tem pausa pra ficar parado olhando") o dragão voando ou descendo: corre em volta do pilar, de olho nele
            if (round == null || body.blockPosition().distManhattan(round) < 4 || ++roundTicks > 100) {
                double ang = Math.atan2(body.getZ() - perch.getZ(), body.getX() - perch.getX()) + (roundLeft ? 0.7D : -0.7D);
                round = perch.offset((int) Math.round(Math.cos(ang) * (AWAY + 2D)), 0, (int) Math.round(Math.sin(ang) * (AWAY + 2D)));
                roundTicks = 0;
                if (inBreath(round)) roundLeft = !roundLeft;
            }
            Boolean ran = follow("em volta " + round.asLong(), xzGoal(round, 2.5D));
            if (ran == Boolean.FALSE) roundLeft = !roundLeft; // tapado por ali: pro outro lado
            if (ran != null) round = null;
            soundLook = d.head.position();
            soundLookTicks = 3;
            return null;
        }

        @Nullable
        private BlockPos round;
        private int roundTicks;
        private boolean roundLeft;

        /** Vai pro lugar, põe o bloco na frente e a cama (ele está pousado, ou acabou de levantar voo). */
        @Nullable
        private Boolean putBed(EnderDragon d, Vec3 head) {
            if (spot == null || !works(spot) || RunDragon.blast(spot.head().getCenter(), head) < least) {
                BedSpot was = spot;
                least = 40D;
                spot = chooseSpot(head);
                if (spot == null) {
                    least = 26D;
                    spot = chooseSpot(head);
                }
                if (spot == null) { // nada: espada; e com pouca vida, corre em volta (parado olhando ele ficou 40 s)
                    if (RunDragon.sitting(d) && canSword()) return swordAt(d);
                    think("sem lugar pra cama perto da cabeça dele");
                    BlockPos perch = RunDragon.perch((ServerLevel) level);
                    return keepAway(d, perch, Math.sqrt(sqr(perch.getX() + 0.5D - body.getX()) + sqr(perch.getZ() + 0.5D - body.getZ())));
                }
                if (!spot.equals(was)) clearPath();
            }
            if (!body.blockPosition().equals(spot.stand())) {
                think("indo pôr a cama na cara do dragão");
                Boolean r = follow("cama " + spot.stand().asLong(), atGoal(spot.stand()));
                if (r == Boolean.FALSE) {
                    gaveUp.add(spot.stand().asLong());
                    spot = null;
                }
                if (r != Boolean.TRUE) return null;
            }
            stopMoving();
            Vec3 at = Vec3.atBottomCenterOf(spot.foot());
            lookAt(at, 60F);
            if (sinceAct < 2 || !aimed(at, 35F)) return null; // um clique a cada 2 ticks (o jogador rápido)
            ItemStack wall = throwaway();
            // a explosão de antes abriu um buraco: tampa embaixo da cama nova (a cama não fica no ar)
            if (free(spot.foot().below())) {
                hold(wall);
                sinceAct = 0;
                if (!place(spot.foot().below(), wall)) spot = null;
                return null;
            }
            if (level.getBlockState(spot.cover()).canBeReplaced() && !wall.isEmpty() && wallTries < 4) {
                wallTries++; // (não deu, ele põe a cama sem o bloco)
                sinceAct = 0;
                hold(wall);
                if (body.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(spot.cover()))) { // o corpo na beirada: um passo pra trás
                    moveTo(Vec3.atBottomCenterOf(spot.stand()), false);
                    return null;
                }
                place(spot.cover(), wall);
                return null;
            }
            ItemStack bed = inv.first(st -> st.is(ItemTags.BEDS));
            hold(bed);
            layBed(spot, bed);
            sinceAct = 0;
            placed = spot;
            sincePlaced = wallTries = 0;
            think("cama posta");
            return null;
        }

        /** A cama está no chão: explode quando a cabeça dele está em cima (e o último dano já passou). */
        @Nullable
        private Boolean waitAndBlow(EnderDragon d, boolean sitting) {
            Vec3 boom = placed.head().getCenter();
            double hit = RunDragon.blast(boom, d.head.position());
            if (!inReach(placed.head()) && !inReach(placed.foot())) { // a explosão de antes (ou o dragão) empurrou ele
                follow("cama " + placed.stand().asLong(), atGoal(placed.stand()));
                return null;
            }
            stopMoving();
            lookAt(boom, 60F);
            if (sincePlaced < 4) return null;
            if (sitting && hit < least - 6D) { // ele virou a cabeça: esta fica, põe outra no lugar certo
                leftBed = placed.foot();
                placed = null;
                spot = null;
                return null;
            }
            // (levantando voo cada tick ele está mais longe: vai a que der; e o jogo não conta dois danos iguais em meio segundo)
            if (hit < 10D || d.invulnerableTime > 10 && beds > 0 && sinceBoom < 12) return null;
            // com o bloco na frente a explosão não pega ele; sem o bloco e com pouca vida ele morria junto: larga a cama e vai de
            // espada (no teste ele ficou 50 s parado do lado da cama posta, com o dragão quase morto)
            if (body.getHealth() < body.getMaxHealth() * 0.15F && free(placed.cover())) {
                leftBed = placed.foot();
                placed = null;
                return sitting && canSword() ? swordAt(d) : null;
            }
            float before = d.getHealth(), mine = body.getHealth();
            blow(placed);
            eyes.hit();
            beds++;
            if (verbose) {
                System.out.println("[DRAGAO] " + age + " cama " + beds + ": dragão " + before + " -> " + d.getHealth() + " (conta " + (int) hit
                        + "), ele " + mine + " -> " + body.getHealth() + ", fase " + d.getPhaseManager().getCurrentPhase().getPhase());
            }
            think("cama " + beds + " explodiu na cara do dragão (" + Math.round(d.getHealth()) + " de vida)");
            placed = null;
            sinceBoom = 0;
            return null;
        }

        /** Chega na cabeça dele pousado e bate com a espada. */
        @Nullable
        private Boolean swordAt(EnderDragon d) {
            ItemStack weapon = inv.bestWeapon();
            hold(weapon);
            Vec3 head = d.head.getBoundingBox().getCenter();
            lookAt(head, 60F);
            think("batendo na cabeça do dragão");
            var bite = d.head.getBoundingBox();
            if (bite.distanceToSqr(body.getEyePosition()) > 2.9D * 2.9D) {
                if (bite.distanceToSqr(body.getEyePosition()) < 7D * 7D) noReach++; // (correndo até lá não conta)
                // pelo caminho de verdade (reto, ele parava na beira da cratera das camas)
                Boolean r = follow("cabeça do dragão " + BlockPos.containing(head).asLong(), new RunPath.Goal() {
                    @Override
                    public boolean done(BlockPos f) {
                        double out = Math.sqrt(sqr(f.getX() + 0.5D - head.x) + sqr(f.getZ() + 0.5D - head.z));
                        return out >= 1.9D && h(f) <= 0D && !underWings(f);
                    }

                    @Override
                    public double h(BlockPos f) {
                        return Math.max(0D, Math.sqrt(bite.distanceToSqr(new Vec3(f.getX() + 0.5D, f.getY() + 1.62D, f.getZ() + 0.5D))) - 2.5D) * 4.6D;
                    }
                });
                if (r == Boolean.FALSE) noReach += 10;
                if (r != null) chase(new Vec3(head.x, body.getY(), head.z), false); // já é ali: mais um passinho
                return null;
            }
            noReach = 0;
            clearPath();
            body.setSprinting(false);
            // o golpe crítico do jogador: pula quando a espada está quase pronta e bate caindo (1,5 x)
            if (attackWait == 5 && body.onGround() && headroom()) body.getJumpControl().jump();
            boolean rising = !body.onGround() && body.getDeltaMovement().y > 0D;
            if (attackWait > 0 || rising || !aimed(head, 30F)) return null;
            boolean crit = !body.onGround();
            body.swing(InteractionHand.MAIN_HAND, true);
            double dmg = weapon.isEmpty() ? 1D : 1D + weapon.getAttributeModifiers(EquipmentSlot.MAINHAND)
                    .get(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).stream()
                    .mapToDouble(net.minecraft.world.entity.ai.attributes.AttributeModifier::getAmount).sum();
            // o dragão só aceita dano de jogador ou de explosão: o golpe dele entra como explosão, com o dano da arma
            float before = d.getHealth();
            d.hurt(d.head, level.damageSources().explosion(body, body), (float) (crit ? dmg * 1.5D : dmg));
            if (crit && level instanceof ServerLevel sl) {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, head.x, head.y, head.z, 12, 0.4D, 0.4D, 0.4D, 0.3D);
                sl.playSound(null, body.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1F, 1F);
            }
            cuts++;
            if (verbose) System.out.println("[DRAGAO] " + age + " espada " + cuts + ": dragão " + before + " -> " + d.getHealth() + ", ele " + body.getHealth() + ", neste pouso " + sat);
            attackWait = RunCombat.cooldownOf(weapon);
            return null;
        }

        private boolean works(BedSpot s) {
            if (touchesHim(s.head()) || touchesHim(s.foot())) return false;
            return free(s.stand()) && free(s.stand().above()) && !free(s.stand().below())
                    && free(s.foot()) && free(s.head()) && (!free(s.foot().below()) || fillable(s.foot().below()));
        }

        /** Dá pra pôr um bloco ali (encostado em outro), e ele tem bloco. */
        private boolean fillable(BlockPos p) {
            if (throwawayCount() < 2) return false;
            for (Direction dir : Direction.values()) if (dir != Direction.UP && !free(p.relative(dir))) return true;
            return false;
        }

        private List<net.minecraft.world.entity.AreaEffectCloud> clouds() {
            return level.getEntitiesOfClass(net.minecraft.world.entity.AreaEffectCloud.class, body.getBoundingBox().inflate(16D, 5D, 16D));
        }

        /** A poça roxa do dragão em cima desse lugar. */
        private boolean inBreath(BlockPos p) {
            for (var c : clouds()) if (sqr(c.getX() - p.getX() - 0.5D) + sqr(c.getZ() - p.getZ() - 0.5D) < sqr(c.getRadius() + 0.8D)) return true;
            return false;
        }

        /** Busca de volta a cama que ficou no lugar errado. false = desistiu dela. */
        private boolean fetchBed() {
            if (!(level.getBlockState(leftBed).getBlock() instanceof net.minecraft.world.level.block.BedBlock) || gaveUp.contains(leftBed.asLong())) {
                leftBed = null;
                return false;
            }
            if (inBreath(leftBed)) return false;
            think("pegando de volta a cama que sobrou");
            if (!inReach(leftBed)) {
                Boolean r = follow("cama velha " + leftBed.asLong(), mineGoal(leftBed));
                if (r == Boolean.FALSE) gaveUp.add(leftBed.asLong());
                return true;
            }
            stopMoving();
            Boolean m = mine(leftBed);
            if (m == Boolean.TRUE) collect(leftBed, 60);
            else if (m == Boolean.FALSE) gaveUp.add(leftBed.asLong());
            return true;
        }

        private boolean free(BlockPos p) {
            BlockState st = level.getBlockState(p);
            return st.getFluidState().isEmpty() && (st.isAir() || st.canBeReplaced());
        }

        /** O melhor lugar em volta da cabeça dele: a cama que mais machuca, perto de onde ele está, fora da mordida. */
        @Nullable
        private BedSpot chooseSpot(Vec3 head) {
            BedSpot best = null;
            double bestScore = 0D;
            Vec3 me = body.position();
            BlockPos c = BlockPos.containing(head);
            for (BlockPos f : BlockPos.betweenClosed(c.offset(-6, -5, -6), c.offset(6, 0, 6))) {
                if (!free(f) || free(f.below()) || gaveUp.contains(f.asLong()) || underWings(f)) continue;
                double out = Math.sqrt(sqr(f.getX() + 0.5D - head.x) + sqr(f.getZ() + 0.5D - head.z));
                if (out < 2.2D) continue; // a cabeça dele machuca quem encosta
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    for (int up = 0; up <= 1; up++) {
                        BedSpot s = new BedSpot(f.immutable(), dir, up);
                        double hit = RunDragon.blast(s.head().getCenter(), head);
                        if (hit < least || !works(s)) continue;
                        double score = hit * 1.5D - Math.sqrt(me.distanceToSqr(Vec3.atBottomCenterOf(f))) * 6D - (free(s.foot().below()) ? 3D : 0D);
                        if (score > bestScore) {
                            bestScore = score;
                            best = s;
                        }
                    }
                }
            }
            return best;
        }

        /** Sai de cima do sopro roxo e da frente da bola de fogo do dragão. */
        private boolean dodging() {
            if (dodgeTo != null && --dodge > 0 && safeAhead(dodgeTo) && body.position().distanceToSqr(dodgeTo) > 1D) {
                moveTo(dodgeTo, true);
                return true;
            }
            dodgeTo = null;
            if (inBreath(body.blockPosition())) { // sai pelo caminho de verdade (reto, ele batia na parede da cratera e morria lá dentro)
                think("saindo do sopro do dragão");
                var all = clouds();
                Boolean r = follow("fora do sopro", new RunPath.Goal() {
                    @Override
                    public boolean done(BlockPos f) {
                        return h(f) <= 0D;
                    }

                    @Override
                    public double h(BlockPos f) {
                        double most = 0D;
                        for (var c : all) most = Math.max(most, c.getRadius() + 1.6D - Math.sqrt(sqr(c.getX() - f.getX() - 0.5D) + sqr(c.getZ() - f.getZ() - 0.5D)));
                        return most * 4.6D;
                    }
                });
                if (r == Boolean.TRUE) clearPath();
                return r != Boolean.FALSE;
            }
            Vec3 me = body.position();
            Vec3 bad = null;
            double reach = 0D;
            for (var ball : level.getEntitiesOfClass(net.minecraft.world.entity.projectile.DragonFireball.class, body.getBoundingBox().inflate(20D))) {
                Vec3 v = ball.getDeltaMovement();
                Vec3 to = me.subtract(ball.position());
                if (v.lengthSqr() < 1.0E-4D || to.normalize().dot(v.normalize()) < 0.9D) continue;
                bad = me.add(v.multiply(1D, 0D, 1D).normalize().yRot(rng.nextBoolean() ? 1.4F : -1.4F)); // pro lado, não pra trás
                reach = 5D;
            }
            if (bad == null) return false;
            Vec3 away = me.subtract(bad).multiply(1D, 0D, 1D);
            away = away.lengthSqr() < 0.01D ? new Vec3(1D, 0D, 0D) : away.normalize();
            for (float turn : new float[] {0F, 0.8F, -0.8F, 1.6F, -1.6F}) {
                Vec3 to = bad.add(away.yRot(turn).scale(reach + 1.5D));
                to = new Vec3(to.x, me.y, to.z);
                if (!safeSpot(to)) continue;
                dodgeTo = to;
                dodge = 40;
                clearPath();
                think("desviando do sopro do dragão");
                moveTo(to, true);
                return true;
            }
            return false;
        }
    }

    /** O vento das asas do dragão pousado: quem passa ali é jogado a 15 blocos (o jogo). Vazio = não tem dragão pousado. */
    private List<net.minecraft.world.phys.AABB> wings = List.of();

    /** As poças do sopro do dragão por perto, pro caminho passar por fora (vazio = não tem, ou ele já está dentro de uma). */
    private List<net.minecraft.world.entity.AreaEffectCloud> breath = List.of();

    private boolean nearBreath(BlockPos f) {
        for (var c : breath) if (!c.isRemoved() && sqr(c.getX() - f.getX() - 0.5D) + sqr(c.getZ() - f.getZ() - 0.5D) < sqr(c.getRadius() + 1.3D)) return true;
        return false;
    }

    private boolean underWings(BlockPos f) {
        if (wings.isEmpty()) return false;
        var me = new net.minecraft.world.phys.AABB(f.getX() + 0.1D, f.getY(), f.getZ() + 0.1D, f.getX() + 0.9D, f.getY() + 1.9D, f.getZ() + 0.9D);
        for (var w : wings) if (w.intersects(me)) return true;
        return false;
    }

    /** A cama no chão, como o jogador põe: o pé e a cabeceira pra frente. */
    private void layBed(BedSpot s, ItemStack bed) {
        if (!(bed.getItem() instanceof BlockItem bi)) return;
        var facing = BlockStateProperties.HORIZONTAL_FACING;
        var part = BlockStateProperties.BED_PART;
        BlockState st = bi.getBlock().defaultBlockState().setValue(facing, s.dir());
        level.setBlock(s.foot(), st.setValue(part, net.minecraft.world.level.block.state.properties.BedPart.FOOT), 3);
        level.setBlock(s.head(), st.setValue(part, net.minecraft.world.level.block.state.properties.BedPart.HEAD), 3);
        SoundType snd = st.getSoundType(level, s.foot(), body);
        level.playSound(null, s.foot(), snd.getPlaceSound(), SoundSource.BLOCKS, (snd.getVolume() + 1F) / 2F, snd.getPitch() * 0.8F);
        level.gameEvent(body, GameEvent.BLOCK_PLACE, s.foot());
        body.swing(InteractionHand.MAIN_HAND, true);
        bed.shrink(1);
        save();
    }

    /** Deitar na cama no End: ela explode (o mesmo que o jogo faz com o jogador). */
    private void blow(BedSpot s) {
        body.swing(InteractionHand.MAIN_HAND, true);
        level.removeBlock(s.head(), false);
        if (level.getBlockState(s.foot()).getBlock() instanceof net.minecraft.world.level.block.BedBlock) level.removeBlock(s.foot(), false);
        Vec3 c = s.head().getCenter();
        level.explode(null, level.damageSources().badRespawnPointExplosion(c), null, c, 5F, true, Level.ExplosionInteraction.BLOCK);
    }

    /** O dragão morreu e o portal de saída abriu no meio da ilha: pula dentro. */
    private final class LeaveEnd implements Objective {
        int jump;
        /** Mais baixo que o portal, medido com o pé no chão (no alto do pulo da torre ele largava o bloco na mão). */
        boolean low;

        @Override
        public String name() {
            return "indo pro portal de saída";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (!inEnd() || !(level instanceof ServerLevel sl)) return true;
            BlockPos perch = RunDragon.perch(sl), lit = null;
            double bestD = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(perch.offset(-3, -8, -3), perch.offset(3, 0, 3))) {
                if (!level.getBlockState(p).is(Blocks.END_PORTAL)) continue;
                double dd = p.distToCenterSqr(body.position());
                if (dd < bestD) {
                    bestD = dd;
                    lit = p.immutable();
                }
            }
            if (lit == null) {
                think("esperando o portal de saída abrir");
                if (body.distanceToSqr(Vec3.atCenterOf(perch)) > 20D * 20D) follow("meio da ilha", xzGoal(perch, 10D));
                else stopMoving();
                return null;
            }
            BlockPos to = lit;
            // reto pro portal só da altura dele pra cima: as camas cavam o chão em volta, a borda fica 2 blocos acima e o pulo
            // sobe 1 (no teste, morto o dragão, ele ficou 5 min pulando no buraco do lado do portal). Mais baixo, o caminho sobe
            if (body.onGround()) low = body.getY() < lit.getY() - 0.3D;
            if (low || body.position().distanceToSqr(Vec3.atCenterOf(lit)) > 2.6D * 2.6D) {
                Boolean r = follow("portal de saída " + lit.asLong(), nearGoal(lit.above(), 1.9D));
                if (r != Boolean.TRUE) return r;
            }
            Vec3 c = Vec3.atCenterOf(to);
            lookAt(c, 30F);
            if (body.onGround() && body.horizontalCollision && ++jump > 4) {
                jump = 0;
                body.getJumpControl().jump();
            }
            body.getMoveControl().setWantedPosition(c.x, c.y, c.z, WALK);
            return null;
        }
    }

    /** O portal de saída: pro começo do mundo normal, como o jogador depois dos créditos. */
    private void travelHome() {
        if (!(level instanceof ServerLevel from)) return;
        ServerLevel over = from.getServer().overworld();
        think("zerei o jogo!");
        save();
        BlockPos spawn = over.getSharedSpawnPos();
        over.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL, new net.minecraft.world.level.ChunkPos(spawn), 3, spawn);
        Entity moved = body.changeDimension(over);
        if (moved == null) {
            think("o portal de saída não me levou");
            return;
        }
        undoom(moved);
        LOGGER.debug("[FroggyDude] Lookout3D jogando: zerou, voltou pro mundo normal em {}", moved.blockPosition());
    }

    // ------------------------------------------------------------------ (etapa 4) juntar comida

    /** Os bichos que dão carne (o speedrunner mata o que passa perto: vaca, porco, ovelha, galinha, coelho). */
    private static boolean meatAnimal(Entity e) {
        return e instanceof net.minecraft.world.entity.animal.Cow || e instanceof net.minecraft.world.entity.animal.Pig
                || e instanceof net.minecraft.world.entity.animal.Sheep || e instanceof net.minecraft.world.entity.animal.Rabbit;
        // (a galinha não: a carne crua dela dá fome, ele nem pegaria)
    }

    /** O que ele tem de comida (a soma do quanto cada uma enche a barra). */
    private int foodStock() {
        int n = 0;
        for (ItemStack s : inv.items) {
            FoodProperties fp = s.isEdible() ? s.getFoodProperties(body) : null;
            if (fp != null && RunFood.score(s) > 0) n += fp.getNutrition() * s.getCount();
        }
        return n;
    }

    /** O bicho de carne que ele está vendo, perto (até max blocos), o mais perto (filhote não). */
    @Nullable
    private net.minecraft.world.entity.animal.Animal seenMeat(long now, double max) {
        net.minecraft.world.entity.animal.Animal best = null;
        double bestD = max * max;
        for (RunMemory.Creature c : memory.recent(now, 60)) {
            if (!c.animal || !c.seenWithin(now, 60) || !(level.getEntity(c.id) instanceof net.minecraft.world.entity.animal.Animal a)
                    || !a.isAlive() || a.isBaby() || !meatAnimal(a)) continue;
            Long ig = ignoreFoe.get(a.getId());
            if (ig != null && ig > now) continue;
            double d = body.distanceToSqr(a);
            if (d < bestD) {
                best = a;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * Comida (LM 17/12: "come como jogador"): com pouca comida no inventário, o bicho que passa perto vira almoço (o
     * speedrunner não sai caçando longe; mata o que aparece). Vai até ele, bate quando a espada recarregou (o bicho foge
     * correndo depois do primeiro golpe), pega a carne que cai.
     */
    private final class HuntFood implements Objective {
        int preyId = -1, t;
        double closest;

        @Override
        public String name() {
            return "pegando comida";
        }

        @Override
        public void giveUp() {
            if (preyId >= 0) ignoreFoe.put(preyId, level.getGameTime() + 600L);
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (fetchDrop(st -> (st.isEdible() && RunFood.score(st) > 0) || st.is(ItemTags.WOOL), "a carne") == null) return null;
            long now = level.getGameTime();
            net.minecraft.world.entity.animal.Animal a = preyId >= 0 && level.getEntity(preyId) instanceof net.minecraft.world.entity.animal.Animal p
                    && p.isAlive() ? p : null;
            if (a == null) {
                if (preyId >= 0) return true; // matou e pegou (um bicho por vez: o próximo, se passar perto, outra hora)
                // faltando lã pras camas, a ovelha primeiro (dá a lã e a carne)
                if (plan.wantsWool()) a = seenSheep(now, 20D);
                if (a == null) a = seenMeat(now, 20D);
                if (a == null) return true;
                preyId = a.getId();
                t = 0;
                closest = 1E9D;
                think((a instanceof net.minecraft.world.entity.animal.Sheep && plan.wantsWool() ? "pegando lã e comida: " : "pegando comida: ")
                        + RunSenses.nameOf(a));
            }
            double d = body.distanceTo(a);
            if (d < closest - 1D) {
                closest = d;
                t = 0;
            }
            if (++t > 160) { // 8 s sem chegar mais perto (do outro lado do rio, no barranco): deixa esse por 5 min
                ignoreFoe.put(a.getId(), now + 6000L);
                return false;
            }
            ItemStack weapon = inv.bestWeapon();
            hold(weapon);
            lookAt(a.getBoundingBox().getCenter(), 60F);
            if (d > 2.7D) {
                approach(a, d > 4D);
                return null;
            }
            if (attackWait == 0) strike(a, weapon);
            else body.setSprinting(false);
            return null;
        }
    }

    /** Com menos que isso de comida (a soma do quanto cada uma enche), ele pega o bicho que passa perto. */
    private static final int FOOD_ENOUGH = 16;

    // ------------------------------------------------------------------ etapa 4: as camas (lã de ovelha)

    @Override
    public Objective huntWool(int beds) {
        return new HuntWool(beds);
    }

    /** A ovelha com lã que ele está vendo (ou viu agora há pouco), até max blocos, a mais perto (filhote não). */
    @Nullable
    private net.minecraft.world.entity.animal.Sheep seenSheep(long now, double max) {
        net.minecraft.world.entity.animal.Sheep best = null;
        double bestD = max * max;
        // (a ovelha anda devagar: a que ele viu há 30 s ainda está ali perto; o rebanho que espalhou depois da primeira)
        for (RunMemory.Creature c : memory.recent(now, 600)) {
            if (!c.animal || !c.seenWithin(now, 600) || !(level.getEntity(c.id) instanceof net.minecraft.world.entity.animal.Sheep a)
                    || !a.isAlive() || a.isBaby() || a.isSheared()) continue;
            Long ig = ignoreFoe.get(a.getId());
            if (ig != null && ig > now) continue;
            double d = body.distanceToSqr(a);
            if (d < bestD) {
                best = a;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * O instinto da ovelha (como o da água e o da lava): a mais perto no pedaço de mundo carregado, até 128 blocos de lado
     * (a altura conta 3 vezes: morro acima é devagar). Ele sabe o rumo; achar e matar é com ele. No teste, andando às
     * cegas por planície com porco, ele levou 4 min numa rodada e na outra não juntou a lã em 7 min.
     */
    @Nullable
    private net.minecraft.world.entity.animal.Sheep sheepInstinct(long now) {
        net.minecraft.world.entity.animal.Sheep best = null;
        double bestD = 1E9D;
        for (var a : level.getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class, body.getBoundingBox().inflate(128D, 48D, 128D),
                sh -> sh.isAlive() && !sh.isSheared() && !sh.isBaby())) {
            Long ig = ignoreFoe.get(a.getId());
            if (ig != null && ig > now) continue;
            double dx = a.getX() - body.getX(), dz = a.getZ() - body.getZ();
            double d = Math.sqrt(dx * dx + dz * dz) + 3D * Math.abs(a.getY() - body.getY());
            if (d < bestD) {
                best = a;
                bestD = d;
            }
        }
        return best;
    }

    // o instinto da terra de ovelha (sem nenhuma carregada em volta): onde, e de onde ele sentiu
    @Nullable
    private BlockPos grassHint, grassHintFrom;
    private final Set<Long> grassSwept = new HashSet<>();

    /** Bioma onde nasce ovelha (a lista do próprio jogo: planície, floresta, taiga...; não no gelo, no deserto, no mar). */
    private static boolean sheepLand(net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> h) {
        for (var m : h.value().getMobSettings().getMobs(net.minecraft.world.entity.MobCategory.CREATURE).unwrap()) {
            if (m.type == net.minecraft.world.entity.EntityType.SHEEP) return true;
        }
        return false;
    }

    /**
     * A terra de ovelha mais perto (até 384 blocos), pelo bioma do jogo, de 32 em 32 blocos: milissegundos. Sente de novo
     * depois de andar 200 blocos. null = nenhum (ou já está num).
     */
    @Nullable
    private BlockPos grassInstinct() {
        if (!(level instanceof ServerLevel sl) || inNether()) return null;
        if (sheepLand(level.getBiome(body.blockPosition()))) return null;
        if (grassHintFrom != null && grassHintFrom.distSqr(body.blockPosition()) < 200D * 200D) return grassHint;
        grassHintFrom = body.blockPosition();
        grassHint = null;
        long t0 = System.nanoTime();
        try {
            var found = sl.findClosestBiome3d(LookoutRunner::sheepLand, body.blockPosition().atY(70), 384, 32, 1000);
            if (found != null) grassHint = found.getFirst().atY(body.getBlockY());
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a terra de ovelha", e);
        }
        if (verbose) System.out.println("[RUN] " + age + " a terra de ovelha mais perto fica em "
                + (grassHint == null ? "lugar nenhum perto" : grassHint.toShortString())
                + String.format(java.util.Locale.ROOT, " (busca: %.1f ms)", (System.nanoTime() - t0) / 1.0E6D));
        return grassHint;
    }

    /**
     * (LM 21/12: "Cama é prioridade"; 5 camas, a sorte em dobro: a ovelha dá 2 lãs) Junta a lã das camas como o
     * speedrunner: a ovelha que vê, vai e mata (a lã e a carne caem; ele pega). Sem ovelha à vista, o instinto dá o rumo da
     * mais perto; sem nenhuma carregada em volta, vai pra terra de ovelha mais perto e anda reto (abre mundo novo).
     */
    private final class HuntWool implements Objective {
        final int beds;
        int preyId = -1, t, look, hintId = -1, scanFor = -1;
        double closest;
        long feelAt;
        @Nullable
        Trek trek;
        @Nullable
        BlockPos roam, grassTo;
        @Nullable
        Float lastYaw;
        boolean told;

        HuntWool(int beds) {
            this.beds = beds;
        }

        @Override
        public String name() {
            return "juntando lã pras camas (" + Math.min(beds, inv.count(st -> st.is(ItemTags.BEDS)) + plan.woolSets()) + "/" + beds + ")";
        }

        @Override
        public void giveUp() {
            if (preyId >= 0) ignoreFoe.put(preyId, level.getGameTime() + 1200L);
            if (hintId >= 0) ignoreFoe.put(hintId, level.getGameTime() + 1200L); // a do instinto também: senão voltava pra mesma
            preyId = hintId = scanFor = -1;
            trek = null;
            roam = grassTo = null;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (fetchDrop(st -> st.is(ItemTags.WOOL) || (st.isEdible() && RunFood.score(st) > 0), "a lã") == null) return null;
            if (inv.count(st -> st.is(ItemTags.BEDS)) + plan.woolSets() >= beds) {
                think("tenho lã pras " + beds + " camas");
                return true;
            }
            long now = level.getGameTime();
            if (verbose && age % 400 == 0) { // TESTE: tem ovelha perto e ele não vê, ou não tem?
                var all = level.getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class, body.getBoundingBox().inflate(96D, 32D, 96D),
                        sh -> sh.isAlive() && !sh.isSheared() && !sh.isBaby());
                double near = 1E9D;
                for (var sh : all) near = Math.min(near, body.distanceTo(sh));
                System.out.println("[RUN] " + age + " ovelhas: " + all.size() + " até 96 blocos" + (all.isEmpty() ? "" : String.format(
                        java.util.Locale.ROOT, ", a mais perto a %.0f", near)) + " | bioma aqui: "
                        + level.getBiome(body.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
            }
            net.minecraft.world.entity.animal.Sheep a = preyId >= 0 && level.getEntity(preyId) instanceof net.minecraft.world.entity.animal.Sheep p
                    && p.isAlive() && !p.isSheared() ? p : null;
            if (a == null) {
                preyId = -1;
                a = seenSheep(now, RunSenses.SEE_RANGE);
                if (a != null) {
                    preyId = a.getId();
                    t = 0;
                    closest = 1E9D;
                    think("vi uma ovelha: indo pegar a lã");
                }
            }
            if (a != null) {
                trek = null;
                roam = null;
                look = 0;
                scanFor = hintId = -1;
                double d = body.distanceTo(a);
                if (d < closest - 2D) { // chegando mais perto (o morro é devagar): o tempo recomeça
                    closest = d;
                    t = 0;
                }
                if (++t > 400) { // 20 s sem chegar mais perto (do outro lado do rio, sem caminho): deixa essa
                    ignoreFoe.put(a.getId(), now + 1200L);
                    preyId = -1;
                    return null;
                }
                ItemStack weapon = inv.bestWeapon();
                hold(weapon);
                lookAt(a.getBoundingBox().getCenter(), 60F);
                if (d > 2.7D) {
                    travelling = d > 12D;
                    try {
                        approach(a, d > 4D);
                    } finally {
                        travelling = false;
                    }
                    return null;
                }
                if (attackWait == 0) strike(a, weapon);
                else body.setSprinting(false);
                return null;
            }
            if (look > 0) {
                if (--look == 0 && scanFor >= 0) { // olhou em volta e não viu a do instinto (na caverna, atrás da parede): outra
                    ignoreFoe.put(scanFor, now + 1200L);
                    scanFor = -1;
                }
                think("olhando em volta: cadê a ovelha?");
                lookAround();
                return null;
            }
            // nenhuma à vista: o rumo da mais perto (o instinto)
            net.minecraft.world.entity.animal.Sheep far = hintId >= 0 && level.getEntity(hintId) instanceof net.minecraft.world.entity.animal.Sheep h
                    && h.isAlive() && !h.isSheared() ? h : null;
            if (far == null) {
                hintId = -1;
                if (now >= feelAt) { // uma vez por segundo (olha todas as criaturas carregadas em volta)
                    feelAt = now + 20L;
                    far = sheepInstinct(now);
                }
                if (far != null) {
                    hintId = far.getId();
                    trek = new Trek(far.blockPosition(), true);
                    double dx = far.getX() - body.getX(), dz = far.getZ() - body.getZ();
                    think("instinto: ovelha pro " + compass(yawTo(dx, dz)) + ", uns "
                            + Math.max(10, Math.round(Math.sqrt(dx * dx + dz * dz) / 10D) * 10) + " blocos");
                }
            }
            if (far != null) {
                roam = null;
                if (trek == null || trek.to.distSqr(far.blockPosition()) > 16 * 16) trek = new Trek(far.blockPosition(), true); // ela andou
                Boolean r = trek.tick(8D);
                if (r == null) return null;
                trek = null;
                hintId = -1;
                if (r == Boolean.FALSE) ignoreFoe.put(far.getId(), now + 1200L); // não chega nela: outra
                else { // chegou no lugar e não viu (atrás da moita, fora da vista): olha em volta
                    look = SCAN;
                    scanFor = far.getId();
                }
                return null;
            }
            // nenhuma carregada em volta: a terra de ovelha mais perto (decide entre um trecho e outro: na divisa do bioma ele
            // trocava de ideia a cada passo, parado no lugar)
            if (grassTo == null && roam == null) grassTo = grassInstinct();
            BlockPos grass = grassTo;
            if (grass != null) {
                if (trek == null || !trek.to.equals(grass)) {
                    trek = new Trek(grass, true);
                    double dx = grass.getX() - body.getX(), dz = grass.getZ() - body.getZ();
                    think("instinto: terra de ovelha pro " + compass(yawTo(dx, dz)) + ", uns "
                            + Math.max(10, Math.round(Math.sqrt(dx * dx + dz * dz) / 10D) * 10) + " blocos");
                    glanceWhileWalking();
                }
                Boolean r = trek.tick(8D);
                if (r == null) return null;
                // chegou (ou não chega lá): procura dali, sem voltar pra viagem (sente de novo só depois de andar 200 blocos)
                trek = null;
                grassTo = grassHint = null;
                return null;
            }
            if (!told) {
                told = true;
                think("procurando ovelha");
            }
            if (roam == null) {
                grassSwept.add(cell16(body.blockPosition()));
                double best = -1E9D;
                float bestYaw = 0F;
                for (int k = 0; k < 12; k++) {
                    float yaw = k * 30F + rng.nextFloat() * 10F;
                    Vec3 d = Vec3.directionFromRotation(0F, yaw);
                    BlockPos p = BlockPos.containing(body.getX() + d.x * 28D, body.getY(), body.getZ() + d.z * 28D);
                    double score = rng.nextDouble() * 2D;
                    if (!sheepLand(level.getBiome(p))) score -= 6D;
                    if (grassSwept.contains(cell16(p))) score -= 8D;
                    // segue reto: cada trecho abre mundo novo, e o instinto sente o que carregou (rondando em volta do mesmo
                    // campo sem ovelha ele não achava nunca)
                    if (lastYaw != null) score += 6D * Mth.cos((yaw - lastYaw) * Mth.DEG_TO_RAD);
                    if (score > best) {
                        best = score;
                        roam = p;
                        bestYaw = yaw;
                    }
                }
                lastYaw = bestYaw;
                glanceWhileWalking();
            }
            Boolean r = follow("ovelha: rondando " + roam.asLong(), xzGoal(roam, 3D));
            if (r != null) {
                grassSwept.add(cell16(roam));
                roam = null;
            }
            return null;
        }
    }

    // ------------------------------------------------------------------ etapa 4: as pérolas do Ender

    @Override
    public Objective huntEndermen(int want) {
        return new HuntEndermen(want);
    }

    /** As casas de 16x16 da floresta por onde ele já passou varrendo (fica no cérebro: a caça que recomeça continua). */
    private final Set<Long> swept = new HashSet<>();
    /** Já chegou numa floresta distorcida boa (a caça que recomeça não viaja de novo). */
    private boolean forestReached;

    /** Está numa floresta distorcida de verdade (não um pedacinho): 6 dos 9 pontos em volta, de 16 em 16, são dela. */
    private boolean goodForestHere() {
        if (!inWarped(body.blockPosition())) return false;
        int n = 0;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) if (inWarped(body.blockPosition().offset(i * 16, 0, j * 16))) n++;
        }
        return n >= 6;
    }

    /** O enderman que ele escolheu caçar (o {@link #pickFoe} trata como briga, mesmo sem o enderman vir nele). */
    @Nullable
    private Mob prey;
    // a floresta distorcida (o "instinto"): onde, e se já procurou
    @Nullable
    private BlockPos warped;
    private boolean warpedLooked;

    /**
     * A floresta distorcida do Nether mais perto (é azul: o speedrunner reconhece de longe e sabe que os enderman nascem
     * lá aos montes). Busca pelo bioma do jogo (o do comando /locate biome), sem gerar o mundo: milissegundos.
     */
    @Nullable
    private BlockPos warpedForest() {
        if (warpedLooked || !(level instanceof ServerLevel sl) || !inNether()) return warped;
        warpedLooked = true;
        long t0 = System.nanoTime();
        try {
            // (LM 17/12: "pérolas mais rápidas") a mais perto era pequena, cheia de penhasco e colada na fortaleza: ele
            // vivia brigando com blaze e esqueleto e saía 1 pérola em 7 min. O speedrunner escolhe uma floresta grande e
            // longe da fortaleza: aqui, as florestas em volta (o bioma de 24 em 24 blocos, em dois andares), a maior
            // pela distância, longe da fortaleza
            BlockPos fort = fortressHint != null ? fortressHint
                    : sl.getServer().getWorldData().worldGenOptions().generateStructures() ? nearestFortress(sl, body.blockPosition()) : null;
            warped = bestWarpedForest(sl, body.blockPosition(), fort);
            if (warped == null) {
                var found = sl.findClosestBiome3d(h -> h.is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST),
                        body.blockPosition(), 768, 32, 64);
                if (found != null) warped = found.getFirst().atY(body.getBlockY());
            }
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a floresta distorcida", e);
        }
        if (verbose) System.out.println("[RUN] " + age + " a floresta distorcida (de verdade) fica em "
                + (warped == null ? "lugar nenhum perto" : warped.toShortString())
                + String.format(java.util.Locale.ROOT, " (busca: %.1f ms)", (System.nanoTime() - t0) / 1.0E6D));
        return warped;
    }

    /**
     * A melhor floresta distorcida em volta (até 384 blocos): o bioma do jogo amostrado de 24 em 24 blocos (no Nether ele
     * não muda com a altura), as manchas juntas (vizinhas), nota = tamanho / (1 + distância / 150), e a mancha com
     * o meio a menos de 80 blocos da fortaleza vale um quarto. Devolve o ponto da mancha mais perto do meio dela.
     */
    @Nullable
    static BlockPos bestWarpedForest(ServerLevel sl, BlockPos from, @Nullable BlockPos fortress) {
        final int step = 24, r = 16; // 33 x 33 pontos
        var source = sl.getChunkSource().getGenerator().getBiomeSource();
        var sampler = sl.getChunkSource().randomState().sampler();
        int n = 2 * r + 1;
        int[] yOf = new int[n * n];
        boolean[] warpedAt = new boolean[n * n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int x = from.getX() + (i - r) * step, z = from.getZ() + (j - r) * step;
                // (no Nether o bioma não muda com a altura: uma amostra basta; a altura guardada é a dele)
                if (source.getNoiseBiome(x >> 2, from.getY() >> 2, z >> 2, sampler).is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST)) {
                    warpedAt[i * n + j] = true;
                    yOf[i * n + j] = from.getY();
                }
            }
        }
        boolean[] seen = new boolean[n * n];
        BlockPos best = null;
        double bestScore = 0D;
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        List<Integer> blob = new java.util.ArrayList<>();
        for (int start = 0; start < n * n; start++) {
            if (!warpedAt[start] || seen[start]) continue;
            blob.clear();
            queue.add(start);
            seen[start] = true;
            double cx = 0D, cz = 0D;
            while (!queue.isEmpty()) {
                int c = queue.poll();
                blob.add(c);
                cx += c / n;
                cz += c % n;
                int ci = c / n, cj = c % n;
                int[][] nb = {{ci + 1, cj}, {ci - 1, cj}, {ci, cj + 1}, {ci, cj - 1}};
                for (int[] q : nb) {
                    if (q[0] < 0 || q[0] >= n || q[1] < 0 || q[1] >= n) continue;
                    int k = q[0] * n + q[1];
                    if (warpedAt[k] && !seen[k]) {
                        seen[k] = true;
                        queue.add(k);
                    }
                }
            }
            cx /= blob.size();
            cz /= blob.size();
            // o ponto da mancha mais perto do meio dela (o meio de uma mancha torta pode cair fora dela)
            int core = blob.get(0);
            double coreD = Double.MAX_VALUE;
            for (int c : blob) {
                double d = (c / n - cx) * (c / n - cx) + (c % n - cz) * (c % n - cz);
                if (d < coreD) {
                    coreD = d;
                    core = c;
                }
            }
            BlockPos at = new BlockPos(from.getX() + (core / n - r) * step, yOf[core], from.getZ() + (core % n - r) * step);
            double dist = Math.sqrt(at.distSqr(from.atY(at.getY())));
            double score = blob.size() / (1D + dist / 150D);
            if (fortress != null && Math.sqrt(at.distSqr(fortress.atY(at.getY()))) < 80D) score *= 0.25D;
            if (score > bestScore) {
                bestScore = score;
                best = at;
            }
        }
        return best;
    }

    private boolean inWarped(BlockPos p) {
        return level.getBiome(p).is(net.minecraft.world.level.biome.Biomes.WARPED_FOREST);
    }

    // (etapa 2) o instinto da água: o rio/mar/pântano mais perto, de onde ele sentiu, e se já foi lá
    @Nullable
    private BlockPos waterHint, waterHintFrom;
    private boolean waterHintDone;
    @Nullable
    private Trek waterTrek;

    /**
     * O rio, o mar, a praia ou o pântano mais perto (até 512 blocos), pelo bioma do jogo na altura do mar, de 48 em 48
     * blocos (uns 450 pontos: milissegundos). Sente de novo se andou mais de 300 blocos desde a última vez.
     */
    @Nullable
    private BlockPos waterInstinct() {
        if (!(level instanceof ServerLevel sl) || inNether()) return null;
        if (waterHintFrom != null && waterHintFrom.distSqr(body.blockPosition()) < 300D * 300D) return waterHintDone ? null : waterHint;
        waterHintFrom = body.blockPosition();
        waterHintDone = false;
        waterHint = null;
        long t0 = System.nanoTime();
        try {
            var found = sl.findClosestBiome3d(h -> h.is(net.minecraft.tags.BiomeTags.IS_RIVER) || h.is(net.minecraft.tags.BiomeTags.IS_OCEAN)
                    || h.is(net.minecraft.tags.BiomeTags.IS_BEACH) || h.is(net.minecraft.world.level.biome.Biomes.SWAMP)
                    || h.is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP), body.blockPosition().atY(62), 512, 48, 1000);
            if (found != null) waterHint = found.getFirst().atY(body.getBlockY());
        } catch (RuntimeException e) {
            LOGGER.warn("[FroggyDude] Lookout3D jogando: não deu pra sentir a água", e);
        }
        if (verbose) System.out.println("[RUN] " + age + " a água mais perto (de verdade) fica em "
                + (waterHint == null ? "lugar nenhum perto" : waterHint.toShortString())
                + String.format(java.util.Locale.ROOT, " (busca: %.1f ms)", (System.nanoTime() - t0) / 1.0E6D));
        return waterHint;
    }

    // (etapa 2) o instinto da lava: a lagoa que dá um portal, de onde ele sentiu, e a viagem até lá
    @Nullable
    private BlockPos lavaHint, lavaHintFrom;
    @Nullable
    private Trek lavaTrek;
    private boolean lavaClose, gravelClose;

    /**
     * O instinto da lava (como o da fortaleza e o da água: o speedrunner sabe onde a lava fica, na lagoa da superfície e nas
     * cavernas fundas perto do -55): a lagoa mais perto, até 128 blocos de lado, com pelo menos 10 fontes (o portal de
     * balde gasta 10) e uma aberta (com ar em cima, que dá pra chegar e ouvir). "Perto" conta o caminho: na superfície
     * andar é rápido e cavar pra baixo é lento (a lagoa rasa ganha da funda); embaixo da terra, os dois são cavar. Só nos
     * pedaços de mundo carregados; sente de novo depois de andar 160 blocos ou se largou a lagoa. null = nenhuma.
     */
    @Nullable
    private BlockPos lavaInstinct() {
        if (inNether()) return null;
        if (lavaHint != null && gaveUp.contains(lavaHint.asLong())) lavaHintFrom = null;
        if (lavaHintFrom != null && lavaHintFrom.distSqr(body.blockPosition()) < 160D * 160D) return lavaHint;
        if (lavaScan == null) lavaScan = new Scan(body.blockPosition(), underground() ? 1.1D : 4.4D);
        stepScan(lavaScan, st -> st.getFluidState().is(FluidTags.LAVA) && st.getFluidState().isSource(),
                p -> level.getBlockState(p.above()).isAir(), 10,
                // a lagoa ao céu aberto vale mais: na caverna apertada o portal empaca (abrir espaço, lava escondida)
                p -> level.canSeeSky(p.above()) ? 0D : 96D);
        if (!lavaScan.done) return null; // ainda sentindo (uns ticks)
        lavaHintFrom = lavaScan.c;
        lavaHint = lavaScan.best;
        if (verbose) System.out.println("[RUN] " + age + " a lava mais perto (instinto) fica em "
                + (lavaHint == null ? "lugar nenhum perto" : lavaHint.toShortString()) + lavaScan.report("fontes"));
        lavaScan = null;
        return lavaHint;
    }

    // (etapa 2) o instinto do cascalho: o seco mais perto, de onde ele sentiu, e a viagem até lá
    @Nullable
    private BlockPos gravelHint, gravelHintFrom;
    @Nullable
    private Trek gravelTrek;

    /**
     * O instinto do cascalho (o mesmo do da lava): o cascalho seco mais perto (sem água em cima, com uma face no ar: na
     * margem, no barranco, na parede da caverna), até 128 blocos de lado, contando o caminho. Sente de novo depois de
     * andar 96 blocos, ou se o cascalho de antes sumiu ou ele largou. null = nenhum.
     */
    @Nullable
    private BlockPos gravelInstinct() {
        if (inNether()) return null;
        if (gravelHint != null && (gaveUp.contains(gravelHint.asLong())
                || (level.isLoaded(gravelHint) && !level.getBlockState(gravelHint).is(Blocks.GRAVEL)))) gravelHintFrom = null;
        if (gravelHintFrom != null && gravelHintFrom.distSqr(body.blockPosition()) < 96D * 96D) return gravelHint;
        if (gravelScan == null) gravelScan = new Scan(body.blockPosition(), underground() ? 1.1D : 4.4D);
        stepScan(gravelScan, st -> st.is(Blocks.GRAVEL), this::dryGravel, 1, null);
        if (!gravelScan.done) return null; // ainda sentindo (uns ticks)
        gravelHintFrom = gravelScan.c;
        gravelHint = gravelScan.best;
        if (verbose) System.out.println("[RUN] " + age + " o cascalho seco mais perto (instinto) fica em "
                + (gravelHint == null ? "lugar nenhum perto" : gravelHint.toShortString()) + gravelScan.report("olhados"));
        gravelScan = null;
        return gravelHint;
    }

    /** Uma busca do instinto em andamento (de onde, até onde já olhou, o melhor até aqui). */
    private static final class Scan {
        final BlockPos c;
        final double vert;
        int ring, sec, seen, ticks;
        long nanos;
        boolean done;
        @Nullable
        BlockPos best;
        double bestCost = Double.MAX_VALUE;

        Scan(BlockPos c, double vert) {
            this.c = c.immutable();
            this.vert = vert;
        }

        String report(String what) {
            return String.format(java.util.Locale.ROOT, " (%d %s; busca: %.1f ms em %d ticks)", seen, what, nanos / 1.0E6D, ticks);
        }
    }

    @Nullable
    private Scan lavaScan, gravelScan;

    /** Quanto a busca do instinto pode gastar por tick: no celular, a busca inteira de uma vez era um engasgo. */
    private static final long SCAN_BUDGET_NS = 3_000_000L;

    /** Os pedaços de mundo até 8 de distância (128 blocos), do mais perto pro mais longe. */
    private static final int[][] RING8;

    static {
        java.util.List<int[]> l = new java.util.ArrayList<>();
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) l.add(new int[] {dx, dz});
        l.sort(java.util.Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
        RING8 = l.toArray(new int[0][]);
    }

    /**
     * A conta dos instintos: o bloco que passa no teste mais "perto" pelo caminho (de lado + altura x vert), entre os que
     * servem (open) e que ele não largou, nos pedaços carregados até 128 blocos, do mais perto pro mais longe. cluster =
     * quantos do tipo o pedaço 16x16x16 tem que ter (a lagoa de lava: 10). Rápido: pula o pedaço que não tem o bloco e o
     * que, de tão longe, não ganha do melhor que já achou; e para quando gastou o tempo do tick (continua no próximo).
     */
    private void stepScan(Scan sc, Predicate<BlockState> kind, Predicate<BlockPos> open, int cluster,
            @Nullable java.util.function.ToDoubleFunction<BlockPos> extra) {
        long t0 = System.nanoTime();
        sc.ticks++;
        BlockPos c = sc.c;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        try {
            for (; sc.ring < RING8.length; sc.ring++, sc.sec = 0) {
                int[] o = RING8[sc.ring];
                int cx = (c.getX() >> 4) + o[0], cz = (c.getZ() >> 4) + o[1];
                double hx = Math.max(0, Math.max((cx << 4) - c.getX(), c.getX() - ((cx << 4) + 15)));
                double hz = Math.max(0, Math.max((cz << 4) - c.getZ(), c.getZ() - ((cz << 4) + 15)));
                double hmin = Math.sqrt(hx * hx + hz * hz);
                if (hmin >= sc.bestCost) continue;
                net.minecraft.world.level.chunk.LevelChunk ch = level.getChunkSource().getChunkNow(cx, cz);
                if (ch == null) continue;
                for (; sc.sec < ch.getSectionsCount(); sc.sec++) {
                    if (System.nanoTime() - t0 > SCAN_BUDGET_NS) return; // o resto no próximo tick, deste pedaço em diante
                    int baseY = ch.getSectionYFromSectionIndex(sc.sec) << 4;
                    int vmin = c.getY() < baseY ? baseY - c.getY() : c.getY() > baseY + 15 ? c.getY() - baseY - 15 : 0;
                    if (hmin + vmin * sc.vert >= sc.bestCost) continue;
                    net.minecraft.world.level.chunk.LevelChunkSection sec = ch.getSection(sc.sec);
                    if (sec.hasOnlyAir() || !sec.maybeHas(kind)) continue;
                    int n = 0;
                    BlockPos here = null;
                    double hereCost = sc.bestCost;
                    for (int i = 0; i < 4096; i++) {
                        int x = i & 15, z = (i >> 4) & 15, y = i >> 8;
                        if (!kind.test(sec.getBlockState(x, y, z))) continue;
                        n++;
                        q.set((cx << 4) + x, baseY + y, (cz << 4) + z);
                        double dx = q.getX() - c.getX(), dz = q.getZ() - c.getZ();
                        double cost = Math.sqrt(dx * dx + dz * dz) + Math.abs(q.getY() - c.getY()) * sc.vert;
                        if (cost >= hereCost || gaveUp.contains(q.asLong()) || !open.test(q)) continue;
                        if (extra != null && (cost += extra.applyAsDouble(q)) >= hereCost) continue;
                        here = q.immutable();
                        hereCost = cost;
                    }
                    sc.seen += n;
                    if (n >= cluster && here != null) {
                        sc.best = here;
                        sc.bestCost = hereCost;
                    }
                }
            }
            sc.done = true;
        } finally {
            sc.nanos += System.nanoTime() - t0;
        }
    }

    /**
     * Larga o lugar inteiro (a lagoa de lava, o monte de cascalho) que não deu pra chegar: largando só um bloco, o
     * instinto mandava ele pro bloco do lado, na mesma lagoa, de novo e de novo.
     */
    private void giveUpAround(BlockPos c, int r, int ry, Predicate<BlockPos> what) {
        gaveUp.add(c.asLong());
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -ry, -r), c.offset(r, ry, r))) {
            if (level.isLoaded(q) && what.test(q)) gaveUp.add(q.asLong());
        }
    }

    /**
     * Larga a lagoa de lava inteira perto dali: segue a lava ligada (fonte ou escorrendo) a partir da mais perto (até 8
     * blocos), até 4000 blocos de lava. Com um raio fixo a lagoa grande sobrava do outro lado, e ele voltava pra ela.
     */
    private void giveUpPool(BlockPos near) {
        BlockPos start = null;
        double best = Double.MAX_VALUE;
        for (BlockPos q : BlockPos.betweenClosed(near.offset(-8, -6, -8), near.offset(8, 6, 8))) {
            if (!level.isLoaded(q) || !level.getFluidState(q).is(FluidTags.LAVA)) continue;
            double d = q.distSqr(near);
            if (d < best) {
                best = d;
                start = q.immutable();
            }
        }
        if (start == null) return;
        java.util.ArrayDeque<BlockPos> open = new java.util.ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        open.add(start);
        seen.add(start.asLong());
        while (!open.isEmpty() && seen.size() < 4000) {
            BlockPos p = open.poll();
            gaveUp.add(p.asLong());
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.contains(n.asLong()) || !level.isLoaded(n) || !level.getFluidState(n).is(FluidTags.LAVA)) continue;
                seen.add(n.asLong());
                open.add(n);
            }
        }
        if (verbose) System.out.println("[RUN] " + age + " larguei a lagoa de lava perto de " + near.toShortString() + " (" + seen.size() + " blocos)");
    }

    /** Quando ele prestou atenção na lava da última vez (de segundo em segundo). */
    private int lavaEarAt = -100;

    /**
     * Ouvir a lava: o "blop" e o chiado da lava aberta (com ar em cima) o jogador ouve uns 16 blocos através da pedra (o
     * jogo toca esse som só no cliente, por isso aqui é contado). A fonte de lava aberta mais perto até 16 blocos, que ele
     * não largou; null = não ouve nada. Os pedaços de mundo sem lava nenhuma ele pula (é rápido).
     */
    @Nullable
    private BlockPos hearLava() {
        if (age - lavaEarAt < 20) return null;
        lavaEarAt = age;
        final int r = 16;
        BlockPos c = body.blockPosition();
        BlockPos best = null;
        double bestD = r * r + 1D;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++) {
            for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
                net.minecraft.world.level.chunk.LevelChunk ch = level.getChunkSource().getChunkNow(cx, cz);
                if (ch == null) continue;
                for (int sy = (c.getY() - r) >> 4; sy <= (c.getY() + r) >> 4; sy++) {
                    int idx = ch.getSectionIndexFromSectionY(sy);
                    if (idx < 0 || idx >= ch.getSectionsCount()) continue;
                    net.minecraft.world.level.chunk.LevelChunkSection sec = ch.getSection(idx);
                    if (sec.hasOnlyAir() || !sec.maybeHas(s -> s.getFluidState().is(FluidTags.LAVA))) continue;
                    int x0 = Math.max(cx << 4, c.getX() - r), x1 = Math.min((cx << 4) + 15, c.getX() + r);
                    int y0 = Math.max(sy << 4, c.getY() - r), y1 = Math.min((sy << 4) + 15, c.getY() + r);
                    int z0 = Math.max(cz << 4, c.getZ() - r), z1 = Math.min((cz << 4) + 15, c.getZ() + r);
                    for (int x = x0; x <= x1; x++) {
                        for (int y = y0; y <= y1; y++) {
                            for (int z = z0; z <= z1; z++) {
                                double dx = x - c.getX(), dy = y - c.getY(), dz = z - c.getZ();
                                double d = dx * dx + dy * dy + dz * dz;
                                if (d >= bestD) continue;
                                net.minecraft.world.level.material.FluidState fs = sec.getFluidState(x & 15, y & 15, z & 15);
                                if (!fs.is(FluidTags.LAVA) || !fs.isSource()) continue;
                                q.set(x, y, z);
                                if (gaveUp.contains(q.asLong()) || !level.getBlockState(q.move(Direction.UP)).isAir()) continue;
                                best = new BlockPos(x, y, z);
                                bestD = d;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * O próximo trecho da beira da água que ele lembra (a água com terra do lado, a 10-64 blocos, num pedaço 16x16 onde
     * ainda não foi procurar), o mais perto. null = não lembra de beira nenhuma nova.
     */
    @Nullable
    private BlockPos shoreAhead(Set<Long> done) {
        BlockPos feet = body.blockPosition();
        done.add(cell16(feet));
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos w : senses.knownNear(RunSenses.Kind.WATER, feet, 64D)) {
            double d = w.distSqr(feet);
            if (d < 10D * 10D || d >= bestD || done.contains(cell16(w)) || !level.isLoaded(w)) continue;
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos n = w.relative(dir);
                if (level.isLoaded(n) && level.getFluidState(n).isEmpty()) {
                    best = w;
                    bestD = d;
                    break;
                }
            }
        }
        if (best != null) done.add(cell16(best));
        return best;
    }

    /**
     * Os enderman em volta dele que um PC com a configuração padrão teria na floresta distorcida (LM 17/12): contando só
     * os que servem, a até 40 blocos e no andar dele (o Nether é em andares; os de 30 blocos acima não contam).
     */
    private static final int ENDER_POP = 8, ENDER_MAX = 24;

    /**
     * (LM 17/12: "Nascer como no PC") Com a distância de simulação baixa (o celular, o teste), o jogo faz nascer bicho só
     * nos pedaços bem perto do jogador e o limite de monstros cai junto (com 4: uns 19 no lugar de 70): na floresta
     * distorcida ficavam 1 a 5 enderman em volta dele e as pérolas levavam 15 a 20 min. Aqui, caçando na floresta, até
     * ter 8 em 40 blocos no andar dele, do jeito que o jogo faria: no bioma da floresta, a 24 a 40 blocos dele, fora da
     * vista dele e longe de jogador, num chão que passa nas regras de nascer do próprio jogo (luz, bloco, espaço), e em
     * bando (na floresta distorcida o jogo faz nascer enderman de 4 em 4). Achar, encarar e matar continua com ele.
     *
     * <p>(etapa 4b, LM 21/12) No teste havia 13 enderman a até 64 blocos e ele não via nenhum por 90 s: estavam 20 a 30
     * blocos acima ou abaixo, ou atrás do morro e do fungo (o PC, com a distância de simulação inteira, tem dezenas, e
     * muitos à vista). Agora ele nasce primeiro onde dá pra ver de onde ele está (nada no meio; atrás dele, não na frente)
     * e no andar dele (até 6 acima ou abaixo).</p>
     */
    private void topUpEndermen() {
        if (!(level instanceof ServerLevel sl) || !sl.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)) return;
        if (sl.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
        int have = level.getEntitiesOfClass(EnderMan.class, body.getBoundingBox().inflate(40D, 8D, 40D)).size();
        if (have >= ENDER_POP) return;
        // (o celular) os que ficaram pra trás em outro andar não somem sozinhos: no total, até 24 em volta (no teste, uns 13 o
        // próprio jogo já põe nos outros andares: com menos que isso ele pararia de achar)
        if (level.getEntitiesOfClass(EnderMan.class, body.getBoundingBox().inflate(64D, 32D, 64D)).size() >= ENDER_MAX) return;
        Vec3 eye = body.getEyePosition();
        for (int tries = 0; tries < 24; tries++) {
            boolean open = tries < 16; // primeiro, só onde ele veria (virando); depois, qualquer lugar do andar dele
            double ang = rng.nextDouble() * Math.PI * 2D, dist = 24D + rng.nextDouble() * 16D;
            BlockPos lead = enderSpot(sl, Mth.floor(body.getX() + Math.cos(ang) * dist), Mth.floor(body.getZ() + Math.sin(ang) * dist), open, eye);
            if (lead == null || !spawnEnderman(sl, lead)) continue;
            int pack = 1, want = Math.min(4, ENDER_POP - have);
            // o bando: em volta do primeiro (o jogo espalha uns 5 blocos pra cada lado)
            for (int k = 0; k < 12 && pack < want; k++) {
                BlockPos q = enderSpot(sl, lead.getX() + rng.nextInt(11) - 5, lead.getZ() + rng.nextInt(11) - 5, false, eye);
                if (q != null && q.distSqr(body.blockPosition()) >= 24 * 24 && spawnEnderman(sl, q)) pack++;
            }
            if (verbose) System.out.println("[RUN] " + age + " nasceram " + pack + " enderman (como no PC) em " + lead.toShortString()
                    + " (tinha " + have + (open ? ", à vista virando" : "") + ")");
            return;
        }
    }

    /**
     * Um lugar pra nascer enderman na coluna (x, z): no andar dele (até 6 acima ou abaixo), nas regras do jogo, no bioma da
     * floresta, num pedaço que roda, longe de jogador, fora da vista dele. open: e de onde ele veria virando (nada no meio).
     */
    @Nullable
    private BlockPos enderSpot(ServerLevel sl, int x, int z, boolean open, Vec3 eye) {
        if (!level.isLoaded(new BlockPos(x, body.getBlockY(), z))) return null;
        BlockPos spot = null;
        for (int dy = 0; dy <= 6 && spot == null; dy++) {
            for (int sign : new int[] {1, -1}) {
                BlockPos p = new BlockPos(x, body.getBlockY() + dy * sign, z);
                if (!net.minecraft.world.entity.SpawnPlacements.checkSpawnRules(net.minecraft.world.entity.EntityType.ENDERMAN, sl,
                        net.minecraft.world.entity.MobSpawnType.NATURAL, p, sl.getRandom())) continue;
                if (!sl.noCollision(net.minecraft.world.entity.EntityType.ENDERMAN.getAABB(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D))) continue;
                if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) continue;
                spot = p;
                break;
            }
        }
        if (spot == null || !inWarped(spot) || !sl.isPositionEntityTicking(spot)) return null; // (pedaço parado: congelado)
        Vec3 at = Vec3.atBottomCenterOf(spot);
        if (sl.getNearestPlayer(at.x, at.y, at.z, 24D, false) != null) return null; // perto de jogador o jogo não faz nascer
        // fora da vista dele (nascer na frente dele não é o jogo; atrás da árvore, sim). Primeiro, onde ele veria virando
        // (atrás dele, sem nada no meio: o PC teria muitos assim)
        boolean clearLine = level.clip(new ClipContext(eye, at.add(0D, 1.5D, 0D), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, body))
                .getType() == HitResult.Type.MISS;
        boolean front = RunSenses.inView(eye, body.getYHeadRot(), body.getXRot(), at.add(0D, 1.5D, 0D));
        if (front && clearLine) return null;
        if (open && (front || !clearLine)) return null;
        return spot;
    }

    private boolean spawnEnderman(ServerLevel sl, BlockPos spot) {
        EnderMan e = net.minecraft.world.entity.EntityType.ENDERMAN.create(sl);
        if (e == null) return false;
        e.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, rng.nextFloat() * 360F, 0F);
        if (!e.checkSpawnObstruction(sl)) {
            e.discard();
            return false;
        }
        e.finalizeSpawn(sl, sl.getCurrentDifficultyAt(spot), net.minecraft.world.entity.MobSpawnType.NATURAL, null, null);
        sl.addFreshEntity(e);
        return true;
    }

    /** O enderman que ele ouviu (o "vwoop" e o grunhido se ouvem atrás da árvore) nos últimos 10 s, o mais perto. */
    @Nullable
    private RunMemory.Creature heardEnderman(long now) {
        RunMemory.Creature best = null;
        double bestD = 40D * 40D;
        for (RunMemory.Creature c : memory.recent(now, 200)) {
            if (!c.heardWithin(now, 200) || c.pos == null || !(level.getEntity(c.id) instanceof EnderMan e) || !e.isAlive()) continue;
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

    /** O enderman bravo com ele (que ele encarou ou acertou), vivo e a até 48 blocos: o que vem primeiro. */
    @Nullable
    private EnderMan angryEnderman() {
        EnderMan best = null;
        double bestD = 48D * 48D;
        for (EnderMan e : level.getEntitiesOfClass(EnderMan.class, body.getBoundingBox().inflate(48D, 24D, 48D))) {
            if (!e.isAlive() || e.getTarget() != body) continue;
            Long ig = ignoreFoe.get(e.getId()); // (o que ele já viu que não alcança: outro, senão ficava preso nesse)
            if (ig != null && ig > level.getGameTime()) continue;
            double d = body.distanceToSqr(e);
            if (d < bestD) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * O enderman bravo com o jogador longe (mais de 16 blocos) se teleporta pra perto dele: o jogo faz isso só com jogador
     * (EndermanLookForPlayerGoal); o Lookout3D aqui joga como jogador. A mesma conta do jogo (16 blocos pro lado dele, com
     * um pouco de sorte de lado e de altura; cai num chão firme, nunca na água) e o mesmo som.
     */
    private boolean enderTowardMe(EnderMan e) {
        Vec3 v = new Vec3(e.getX() - body.getX(), e.getY(0.5D) - body.getEyeY(), e.getZ() - body.getZ()).normalize();
        var r = e.getRandom();
        double x = e.getX() + (r.nextDouble() - 0.5D) * 8D - v.x * 16D;
        double y = e.getY() + (r.nextInt(16) - 8) - v.y * 16D;
        double z = e.getZ() + (r.nextDouble() - 0.5D) * 8D - v.z * 16D;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, y, z);
        if (!level.isLoaded(m)) return false;
        while (m.getY() > level.getMinBuildHeight() && !level.getBlockState(m).blocksMotion()) m.move(Direction.DOWN);
        BlockState st = level.getBlockState(m);
        if (!st.blocksMotion() || st.getFluidState().is(FluidTags.WATER)) return false;
        Vec3 from = e.position();
        if (!e.randomTeleport(x, y, z, true)) return false;
        level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(e));
        if (!e.isSilent()) {
            level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, e.getSoundSource(), 1F, 1F);
            e.playSound(SoundEvents.ENDERMAN_TELEPORT, 1F, 1F);
        }
        return true;
    }

    /** O enderman que ele está vendo (ou viu agora há pouco), o mais perto. */
    @Nullable
    private EnderMan seenEnderman(long now) {
        EnderMan best = null;
        double bestD = 48D * 48D;
        for (RunMemory.Creature c : memory.recent(now, 100)) {
            if (!c.seenWithin(now, 100) || !(level.getEntity(c.id) instanceof EnderMan e) || !e.isAlive()) continue;
            Long ig = ignoreFoe.get(e.getId());
            if (ig != null && ig > now) continue;
            double d = body.distanceToSqr(e);
            if (d < bestD) {
                best = e;
                bestD = d;
            }
        }
        return best;
    }

    /**
     * Anda pra longe em trechos de 32 blocos (o caminho de uma vez só não acha: longe demais pro A*), mirando o lugar e
     * desviando 45, 90, 135 graus quando um trecho não dá (parede, lago de lava), olhando em volta andando a cada 3.
     */
    private final class Trek {
        final BlockPos to;
        /** Por cima da terra (a fortaleza do End, as ovelhas): contorna o buraco e, se caiu numa caverna, sobe antes de seguir. */
        final boolean onTop;
        @Nullable
        BlockPos leg;
        int legs, legFails, climb = Integer.MIN_VALUE, climbFails;

        Trek(BlockPos to) {
            this(to, false);
        }

        Trek(BlockPos to, boolean onTop) {
            this.to = to.immutable();
            this.onTop = onTop;
        }

        /** Caiu numa caverna no meio da viagem: pra fora primeiro. true = ainda subindo. */
        private boolean climbing() {
            if (climb == Integer.MIN_VALUE) {
                if (climbFails >= 2 || !body.onGround() || !inCave(body.blockPosition())) return false;
                climb = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, body.getBlockX(), body.getBlockZ());
                leg = null;
                think("caí numa caverna: subindo pra seguir por cima");
            }
            Boolean r = follow("sair da caverna " + climb, outGoal(climb));
            if (r == null) return true;
            climbFails = r == Boolean.TRUE ? 0 : climbFails + 1; // não sobe daqui: depois de 2 vezes, segue por baixo mesmo
            climb = Integer.MIN_VALUE;
            return false;
        }

        /** null = andando; TRUE = chegou (a menos de near blocos de lado); FALSE = não tem como. */
        @Nullable
        Boolean tick(double near) {
            double dx = to.getX() + 0.5D - body.getX(), dz = to.getZ() + 0.5D - body.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist < near) return Boolean.TRUE;
            if (inNether() && restocking() == null) return null;
            if (onTop && climbing()) return null;
            if (leg == null && onTop && legFails == 0) leg = scout(to);
            if (leg == null) {
                float yaw = yawTo(dx, dz);
                if (legFails > 0) yaw += (legFails % 2 == 1 ? 1F : -1F) * 45F * ((legFails + 1) / 2);
                yaw += (rng.nextFloat() - 0.5F) * 10F;
                double len = Math.min(32D, dist);
                Vec3 d = Vec3.directionFromRotation(0F, yaw);
                leg = legFails == 0 && dist <= 32D ? to : BlockPos.containing(body.getX() + d.x * len, body.getY(), body.getZ() + d.z * len);
            }
            travelling = true;
            overland = onTop && climbFails < 2;
            Boolean r;
            try {
                r = follow("trecho " + leg.asLong(), xzGoal(leg, 3D));
            } finally {
                travelling = overland = false;
            }
            stride(onTop && climbFails < 2);
            if (r == null && inNether() && pathRunsOut() && gatherFirst(blocksToGather(xzGoal(leg, 3D), leg))) return null;
            if (r != null) {
                legFails = r == Boolean.FALSE ? legFails + 1 : 0;
                leg = null;
                if (legFails > 8) return Boolean.FALSE;
                if (++legs % 3 == 0) glanceWhileWalking();
            }
            return null;
        }
    }

    /** O tamanho do quadradinho do relevo que ele olha de longe, até onde olha, e o tamanho de cada trecho. */
    private static final int CELL = 4, SCOUT = 24, LEG = 40;

    /**
     * Olha o relevo em volta (até uns 96 blocos, o que está carregado: o jogador vê o morro de longe) e escolhe por onde ir:
     * contorna montanha e lago em vez de passar reto por cima. Devolve o próximo ponto, a uns 32 blocos por esse caminho.
     * (LM 22/12: "Acelera a viagem": na corrida inteira ele subiu até a altura 159 e levou 16 min em 1.960 blocos.)
     * null = não deu pra ver (vai reto, como antes).
     */
    @Nullable
    private BlockPos scout(BlockPos to) {
        int n = SCOUT * 2 + 1, cx = body.getBlockX(), cz = body.getBlockZ();
        int[] high = new int[n * n];
        byte[] kind = new byte[n * n]; // 0 = não carregado, 1 = terra, 2 = mata, 3 = água, 4 = lava
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int x = cx + (i - SCOUT) * CELL, z = cz + (j - SCOUT) * CELL, k = i * n + j;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int h = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                int leaves = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
                var fluid = level.getFluidState(new BlockPos(x, h - 1, z));
                high[k] = h;
                kind[k] = (byte) (fluid.is(FluidTags.LAVA) ? 4 : fluid.is(FluidTags.WATER) ? 3 : leaves > h + 1 ? 2 : 1);
            }
        }
        int start = SCOUT * n + SCOUT;
        if (kind[start] == 0) return null;
        high[start] = body.getBlockY();
        double[] g = new double[n * n];
        int[] from = new int[n * n];
        java.util.Arrays.fill(g, Double.MAX_VALUE);
        java.util.PriorityQueue<double[]> open = new java.util.PriorityQueue<>((a, b) -> Double.compare(a[0], b[0]));
        g[start] = 0D;
        from[start] = -1;
        open.add(new double[] {0D, start});
        int best = -1;
        double bestScore = Double.MAX_VALUE;
        while (!open.isEmpty()) {
            double[] o = open.poll();
            int k = (int) o[1], i = k / n, j = k % n;
            if (o[0] > g[k]) continue;
            // o que falta em linha reta daqui, no passo médio dele (5 ticks por bloco): vale o melhor total
            double left = Math.sqrt(sqr(to.getX() - (cx + (i - SCOUT) * CELL)) + sqr(to.getZ() - (cz + (j - SCOUT) * CELL)));
            double score = g[k] + left * 5.5D;
            // só vale a beira do que ele vê (ou o destino): no meio, um pedaço de mata custava igual ao que faltava e ele
            // escolhia um ponto a 5 blocos dali, parando pra pensar de novo
            boolean rim = i == 0 || j == 0 || i == n - 1 || j == n - 1 || left < CELL * 2D || kind[k - n] == 0 || kind[k + n] == 0
                    || kind[k - 1] == 0 || kind[k + 1] == 0;
            if (rim && score < bestScore - 1.0E-6D) {
                bestScore = score;
                best = k;
            }
            for (int di = -1; di <= 1; di++) {
                for (int dj = -1; dj <= 1; dj++) {
                    int a = i + di, b = j + dj;
                    if (di == 0 && dj == 0 || a < 0 || b < 0 || a >= n || b >= n) continue;
                    int m = a * n + b;
                    if (kind[m] == 0 || kind[m] == 4) continue;
                    double len = (di != 0 && dj != 0 ? 1.414D : 1D) * CELL;
                    int dh = high[m] - high[k];
                    double c = len * (kind[m] == 3 ? 6.5D : kind[m] == 2 ? 5.2D : 4.2D); // (medido: ticks por bloco)
                    if (dh > 0) c += dh * (dh > len ? 26D : longStride ? 1.5D : 7D); // paredão: escada, torre ou cavar
                    else c += Math.min(-dh, 20) * 1.5D;
                    if (dh < -20) c += 200D; // (ele cai até 20 sem se machucar)
                    if (g[k] + c < g[m]) {
                        g[m] = g[k] + c;
                        from[m] = k;
                        open.add(new double[] {g[m], m});
                    }
                }
            }
        }
        if (best < 0 || best == start) return null;
        // volta pelo caminho até o ponto a uns 32 blocos daqui
        int at = best;
        java.util.ArrayDeque<Integer> way = new java.util.ArrayDeque<>();
        for (int k = best; k >= 0; k = from[k]) way.addFirst(k);
        double len = 0D;
        int last = start;
        for (int k : way) {
            len += Math.sqrt(sqr(k / n - last / n) + sqr(k % n - last % n)) * CELL;
            last = k;
            at = k;
            if (len >= LEG) break;
        }
        if (at == best && Math.sqrt(sqr(to.getX() - body.getX()) + sqr(to.getZ() - body.getZ())) < LEG) return null; // já é ali
        BlockPos p = new BlockPos(cx + (at / n - SCOUT) * CELL, high[at], cz + (at % n - SCOUT) * CELL);
        if (verbose) System.out.println("[RUN] " + age + String.format(java.util.Locale.ROOT, " relevo: vou por %s (%.1f ms)", p.toShortString(), (System.nanoTime() - t0) / 1.0E6D));
        return p;
    }

    /**
     * (etapa 4, LM 17/12: "a reta final") Caça enderman até ter as pérolas (cada um solta 0 ou 1). No Nether vai pra
     * floresta distorcida (o instinto diz o rumo; ela é azul, dá pra ver de longe); lá anda olhando em volta e vai pra cima
     * do enderman que vê. A briga é no {@link #fight()}: bate quando a espada recarregou e, entre um golpe e outro, fica de
     * escudo levantado (o enderman bate forte). Enderman não foge da espada (só da flecha).
     */
    private final class HuntEndermen implements Objective {
        final int want;
        @Nullable
        Trek trek;
        @Nullable
        BlockPos roam;
        int roams, heardId = -1, stare, staredAt = -1, waitStare, lowWait;
        float roamYaw;
        @Nullable
        Float lastRoamYaw;
        boolean told;

        HuntEndermen(int want) {
            this.want = want;
        }

        @Override
        public String name() {
            return "caçando enderman (pérolas " + inv.count(Items.ENDER_PEARL) + "/" + want + ")";
        }

        @Override
        public void giveUp() {
            roam = null;
            trek = null;
            prey = null;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (inv.count(Items.ENDER_PEARL) >= want) {
                prey = null;
                think("tenho as " + want + " pérolas do Ender");
                return true;
            }
            if (fetchDrop(st -> st.is(Items.ENDER_PEARL), "a pérola do Ender") == null) return null;
            long now = level.getGameTime();
            if (age % 60 == 0 && inNether() && (forestReached || inWarped(body.blockPosition()))) topUpEndermen();
            if (verbose && age % 400 == 0) { // TESTE: quantos enderman existem perto (nascendo pouco ou ele não vendo?)
                var all = level.getEntitiesOfClass(EnderMan.class, body.getBoundingBox().inflate(64D, 32D, 64D));
                int near = 0, seen = 0;
                Vec3 eye = body.getEyePosition();
                for (EnderMan en : all) {
                    if (body.distanceTo(en) < 40D) {
                        near++;
                        Vec3 c = en.position().add(0D, en.getBbHeight() * 0.6D, 0D);
                        boolean view = RunSenses.inView(eye, body.getYHeadRot(), body.getXRot(), c);
                        boolean clear = RunSenses.visible(level, eye, en, c, body);
                        System.out.println(String.format(java.util.Locale.ROOT, "[RUN]     enderman a %.0f (dy %.0f) na-vista=%s livre=%s",
                                body.distanceTo(en), en.getY() - body.getY(), view, clear));
                    }
                    RunMemory.Creature c = memory.get(en.getId());
                    if (c != null && c.seenWithin(now, 400)) seen++;
                }
                System.out.println("[RUN] " + age + " enderman: " + all.size() + " até 64 blocos, " + near + " até 40, vistos " + seen
                        + " | bioma aqui: " + level.getBiome(body.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
            }
            // vida baixa e comida no inventário: não puxa outra briga; come antes (o comer só começa sem briga perto)
            if (body.getHealth() >= body.getMaxHealth() * 0.45F) lowWait = 0;
            // (6 s sem conseguir comer: a briga perto, a comida que o corpo não come: segue caçando de escudo)
            if (body.getHealth() < body.getMaxHealth() * 0.45F && foodStock() > 0 && food.food() < 20 && ++lowWait < 120) {
                prey = null;
                stopMoving();
                think("vida baixa (" + Math.round(body.getHealth()) + "): comendo antes de caçar mais");
                return null;
            }
            // o que ele já encarou e está bravo com ele vem primeiro (não troca por outro mais perto no meio do caminho)
            EnderMan e = angryEnderman();
            if (e == null) e = seenEnderman(now);
            if (e != null) {
                prey = e;
                // o truque do speedrunner: encara o enderman (meio segundo olhando a cabeça dele) e ele fica bravo e vem
                // (o jogo faz isso só com jogador; o Lookout3D aqui joga como jogador). Depois de encarar, espera ele vir
                // de escudo na mão; o fight() cuida quando ele chega
                double d = body.distanceTo(e);
                if (e.getTarget() != body && d > 5D && d < 40D && staredAt != e.getId() && body.hasLineOfSight(e)) {
                    stopMoving();
                    lookAt(e.getEyePosition(), 40F);
                    if (aimed(e.getEyePosition(), 8F) && ++stare >= 10) {
                        e.setBeingStaredAt(); // o grito do enderman encarado (o som do jogo)
                        e.setTarget(body);
                        staredAt = e.getId();
                        stare = 0;
                        waitStare = 0;
                        think("encarei o enderman: ele vem");
                    } else {
                        think("encarando o enderman");
                    }
                    return null;
                }
                // bravo, vindo: espera olhando pra ele. Longe (mais de 16 blocos), ele se teleporta pra perto a cada 1,5 s, como o
                // jogo faz com o jogador (o Nether é em andares: andando ele não chegava, e o Lookout3D descia 30 blocos atrás).
                // Não veio em 6 s: vai até ele
                if (e.getTarget() == body && waitStare++ < 120) {
                    stopMoving();
                    lookAt(e.getEyePosition(), 30F);
                    if (d > 16D && waitStare % 30 == 0 && enderTowardMe(e) && verbose) {
                        System.out.println("[RUN] " + age + String.format(java.util.Locale.ROOT, " o enderman bravo se teleportou pra perto (%.0f -> %.0f blocos)",
                                d, body.distanceTo(e)));
                    }
                    return null;
                }
                // visto há pouco (sumiu atrás do fungo), ou não veio: vai até onde ele está
                think(e.getY() < body.getY() - 5D ? "vi um enderman lá embaixo: descendo atrás dele" : "vi um enderman: indo até ele");
                travelling = body.distanceTo(e) > 12D;
                Boolean r;
                try {
                    r = follow("enderman " + e.getId(), nearGoal(e.blockPosition(), 2.5D));
                } finally {
                    travelling = false;
                }
                if (r == Boolean.FALSE) ignoreFoe.put(e.getId(), now + 400L);
                if (r != null) clearPath(); // ele anda: o próximo caminho sai de onde ele está agora
                return null;
            }
            prey = null;
            // ouviu um: vai pro lado do barulho (o mesmo até chegar)
            RunMemory.Creature heard = heardId >= 0 ? memory.get(heardId) : null;
            if (heard == null || !heard.heardWithin(now, 200) || !(level.getEntity(heard.id) instanceof EnderMan he) || !he.isAlive()) {
                heard = heardEnderman(now);
                heardId = heard == null ? -1 : heard.id;
            }
            if (heard != null && heard.pos != null) {
                BlockPos at = BlockPos.containing(heard.pos);
                // (LM 17/12: "desce atrás pelo som") o Nether é em andares: os enderman ficavam 20 a 30 blocos abaixo dele
                // (o teste contou 2 a 4 a menos de 40 blocos e ele não via nenhum). Ouviu lá embaixo: desce até o andar do
                // barulho (o caminho longo, cavando escada se precisar)
                boolean below = heard.pos.y < body.getY() - 5D;
                think(below ? "ouvi um enderman lá embaixo: descendo atrás dele" : "ouvi um enderman: indo pro lado do barulho");
                travelling = true;
                Boolean r;
                try {
                    r = follow("ouvi enderman " + heard.id, nearGoal(at, 5D));
                } finally {
                    travelling = false;
                }
                if (r != null) {
                    // chegou onde ouviu e não viu (atrás do fungo, no alto) ou não tem caminho: esse fica pra depois (senão
                    // ele "chegava" ali de novo a cada tick, parado); olha pra lá andando
                    ignoreFoe.put(heard.id, now + (r == Boolean.FALSE ? 400L : 200L));
                    heardId = -1;
                    clearPath();
                    glanceWhileWalking();
                }
                return null;
            }
            // procura: no Nether, a floresta distorcida; no mundo normal, anda (de noite eles aparecem)
            BlockPos forest = inNether() ? warpedForest() : null;
            // vai até a floresta escolhida (não para no pedacinho de floresta do caminho). Não vai se já chegou numa (a caça que
            // recomeça não volta pro meio dela) nem se já está numa floresta boa (a maior lá longe não vale largar essa)
            double toForest = forest == null ? 0D : Math.sqrt(forest.distSqr(body.blockPosition().atY(forest.getY())));
            if (forest != null && !forestReached && (toForest <= 24D || goodForestHere())) forestReached = true;
            if (forestReached) roams = Math.max(roams, 1);
            if (forest != null && toForest > 24D && roams == 0) {
                if (trek == null) {
                    trek = new Trek(forest);
                    double dx = forest.getX() - body.getX(), dz = forest.getZ() - body.getZ();
                    think("instinto: a floresta azul (distorcida) fica pro " + compass(yawTo(dx, dz)) + ", uns "
                            + Math.max(10, Math.round(Math.sqrt(dx * dx + dz * dz) / 10D) * 10) + " blocos");
                    glanceWhileWalking();
                }
                Boolean r = trek.tick(6D);
                if (r != null) { // chegou na beira dela (ou não chega lá): procura dali, sem recomeçar a viagem
                    trek = null;
                    roams = 1;
                    forestReached = true;
                }
                return null;
            }
            trek = null;
            if (!told) {
                told = true;
                think(inNether() && forest != null ? "cheguei na floresta distorcida: procurando enderman" : "procurando enderman");
            }
            if (roam == null) {
                // varre a floresta como o jogador: um trecho de 28 blocos pro lado que ele ainda não viu (a casa de 16x16
                // por onde passou vale menos), dentro da floresta, sem voltar pelo mesmo caminho; olha em volta andando.
                // (Sorteando 20 blocos pra um lado qualquer ele voltava muito pelo mesmo lugar: no teste, 10 a 13 enderman
                // a até 64 blocos e 2 min sem achar nenhum)
                swept.add(cell16(body.blockPosition()));
                double best = -1E9D;
                for (int k = 0; k < 12; k++) {
                    float yaw = k * 30F + rng.nextFloat() * 10F;
                    Vec3 d = Vec3.directionFromRotation(0F, yaw);
                    BlockPos p = BlockPos.containing(body.getX() + d.x * 28D, body.getY(), body.getZ() + d.z * 28D);
                    double score = rng.nextDouble() * 2D;
                    if (forest != null && !inWarped(p)) score -= 20D;
                    if (swept.contains(cell16(p))) score -= 8D;
                    BlockPos mid = BlockPos.containing(body.getX() + d.x * 14D, body.getY(), body.getZ() + d.z * 14D);
                    if (swept.contains(cell16(mid))) score -= 4D;
                    if (lastRoamYaw != null && Math.abs(Mth.wrapDegrees(yaw - lastRoamYaw - 180F)) < 40F) score -= 6D; // não volta
                    if (score > best) {
                        best = score;
                        roam = p;
                        roamYaw = yaw;
                    }
                }
                lastRoamYaw = roamYaw;
                glanceWhileWalking();
                roams++;
            }
            Boolean r = follow("rondando " + roam.asLong(), xzGoal(roam, 3D));
            if (r != null) {
                swept.add(cell16(roam));
                roam = null;
            }
            if (age % 40 == 0) swept.add(cell16(body.blockPosition()));
            return null;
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
     * No Nether, com menos de 16 blocos pra ponte e pra torre (40 se já faltou no meio de uma): quebra o netherrack do lado
     * (a parede, o teto e o chão em volta, nunca o que ele pisa nem o que tampa lava) e pega, como o speedrunner faz no
     * caminho. true = pegando agora.
     */
    private boolean stockBlocks() {
        // começa a pegar com menos de 12 e só para quando tem o que quer (com o alvo em 40, cada bloco que ele punha na
        // ponte já fazia ele parar pra pegar outro)
        int have = throwawayCount();
        if (!inNether() || have >= (stocking ? stockWant : Math.min(12, stockWant))) {
            stockAt = null;
            stocking = false;
            return false;
        }
        stocking = true;
        if (stockAt != null && !isRack(level.getBlockState(stockAt))) stockAt = null;
        if (stockAt == null) {
            if (stockWait > 0) {
                stockWait--;
                return false;
            }
            BlockPos feet = body.blockPosition();
            double best = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(feet.offset(-2, -1, -2), feet.offset(2, 2, 2))) {
                if (!inReach(p) || gaveUp.contains(p.asLong()) || !rackToTake(p, feet)) continue;
                double d = body.getEyePosition().distanceToSqr(Vec3.atCenterOf(p));
                if (!beside(p, feet)) { // só o encostado cai no pé dele; o mais longe (ou o do chão) ele tem que ir buscar
                    if (restock && !rackFromFloor) continue; // (enchendo o bolso: vai pra outro lugar com parede encostada, que é mais rápido)
                    d += 30D;
                }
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
            collect(stockAt, 40); // netherrack tem em todo lado: se o item caiu longe, pega outro
            stockAt = null;
        } else if (m == Boolean.FALSE) {
            gaveUp.add(stockAt.asLong());
            stockAt = null;
        }
        return true;
    }

    /** Os blocos que ele pôs no Nether (a ponte, a escada): não come o próprio caminho pra encher o bolso. */
    private final Set<Long> myBridge = new HashSet<>();

    /**
     * Quantos blocos juntar antes de ir até lá (0 = o que ele tem dá): conta o caminho como se tivesse bloco de sobra. Sem
     * isto ele saía com 40 pra uma escada de 57, ficava sem no meio, descia comendo os degraus e subia de novo (3 vezes no
     * teste, 22/12).
     */
    private int blocksToGather(RunPath.Goal goal, BlockPos to) {
        int have = throwawayCount();
        if (have >= MOST_BLOCKS) return 0;
        BlockPos end = pathStart(body.blockPosition());
        RunPath all = RunPath.find(level, end, goal, plenty, 6000, 6D);
        int n = 0;
        if (all != null) {
            for (RunPath.Step st : all.steps) {
                if (st.kind() == RunPath.PILLAR || st.kind() == RunPath.BRIDGE) n++;
                end = st.feet();
            }
        }
        if (all == null || !all.complete) { // o resto que a conta não alcançou: a subida e metade da distância
            n += Math.max(0, to.getY() - end.getY()) + (int) (0.5D * Math.sqrt(sqr(to.getX() - end.getX()) + sqr(to.getZ() - end.getZ())));
        }
        if (verbose) System.out.println("[RUN] " + age + " o caminho até " + to.toShortString() + " gasta " + n + " blocos (tenho " + have + ")");
        if (n + 4 <= have) return 0;
        // já que vai parar, enche o bolso: juntando só o que faltava, cada pedaço mais alto que ele via da fortaleza era
        // outra viagem de volta (3 no teste, 2 min)
        return n > 10 ? MOST_BLOCKS : n + 10;
    }

    /** O que ele junta de uma vez quando o caminho pede muito bloco (o speedrunner leva uma pilha e pouco). */
    private static final int MOST_BLOCKS = 72;

    /** O caminho de agora gasta tudo o que ele tem e não chega (a ponte que acaba no meio do lago de lava). */
    private boolean pathRunsOut() {
        if (path == null || path.complete) return false;
        int n = 0;
        for (int i = pathStep; i < path.steps.size(); i++) {
            int k = path.steps.get(i).kind();
            if (k == RunPath.PILLAR || k == RunPath.BRIDGE) n++;
        }
        return n > 0 && n >= throwawayCount() - 1;
    }

    /** Quantos blocos ele quer ter pra ponte no Nether (sobe se já ficou sem no meio de uma). */
    private int stockWant = 16;
    /** Está enchendo o bolso agora (para só com {@link #stockWant}). */
    private boolean stocking;

    /** O que tem de monte no Nether e vira ponte (o nílio quebrado vira netherrack). */
    private static boolean isRack(BlockState st) {
        return st.is(Blocks.NETHERRACK) || st.is(Blocks.CRIMSON_NYLIUM) || st.is(Blocks.WARPED_NYLIUM) || st.is(Blocks.BLACKSTONE) || st.is(Blocks.BASALT);
    }

    /** Netherrack que dá pra pegar de pé em feet: não o que ele pisa, sem lava encostada; o do chão, só com chão embaixo. */
    private boolean rackToTake(BlockPos p, BlockPos feet) {
        if (!level.isLoaded(p) || !isRack(level.getBlockState(p)) || myBridge.contains(p.asLong())) return false;
        for (Direction d : Direction.values()) if (level.getFluidState(p.relative(d)).is(FluidTags.LAVA)) return false;
        if (p.getY() >= feet.getY()) return true;
        if (p.getX() == feet.getX() && p.getZ() == feet.getZ()) return false;
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getBlockState(p.above()).isAir();
    }

    /** Encostado nele, do chão pra cima (o item cai no alcance do pé, sem andar). */
    private static boolean beside(BlockPos p, BlockPos feet) {
        return p.getY() >= feet.getY() && Math.abs(p.getX() - feet.getX()) <= 1 && Math.abs(p.getZ() - feet.getZ()) <= 1;
    }

    /** Foi (ou está indo) encher o bolso de netherrack, longe do que estava fazendo. */
    private boolean restock;
    /** Não achou parede encostada em lugar nenhum: vale também o netherrack do chão (a ilha chata no meio da lava). */
    private boolean rackFromFloor;
    /** Até quando ele nem tenta buscar bloco (procurou e não tem de onde tirar). */
    private long noRack;

    /** Junta isso de bloco antes de seguir (0 = não precisa). */
    private boolean gatherFirst(int want) {
        if (want <= throwawayCount() || level.getGameTime() < noRack) return false;
        stockWant = want;
        stocking = restock = true;
        clearPath();
        stopMoving();
        return true;
    }

    /**
     * O bolso de blocos no Nether: pega o netherrack do lado quando está com pouco e, se ficou sem no meio da ponte, volta
     * pelo caminho até onde tem e enche. null = pegando (ou indo); TRUE = pode seguir; FALSE = não tem de onde tirar.
     */
    @Nullable
    private Boolean restocking() {
        if (!inNether()) return true;
        if (collecting() || stockBlocks()) return null;
        if (!restock) return true;
        if (throwawayCount() >= stockWant) {
            restock = rackFromFloor = false;
            clearPath();
            return null;
        }
        think("sem bloco pra ponte (tenho " + throwawayCount() + "): voltando pra pegar mais");
        stockWait = 0;
        Boolean r = follow((rackFromFloor ? "chão " : "netherrack ") + throwawayCount() / 8, rackGoal());
        if (r != Boolean.FALSE) return null;
        if (!rackFromFloor) {
            rackFromFloor = true;
            return null;
        }
        restock = rackFromFloor = false;
        noRack = level.getGameTime() + 600L;
        return false;
    }

    /** O lugar mais perto (andando) com pelo menos 3 netherracks encostados pra pegar. */
    private RunPath.Goal rackGoal() {
        return new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                int n = 0;
                for (BlockPos p : BlockPos.betweenClosed(f.offset(-2, -1, -2), f.offset(2, 2, 2))) if ((rackFromFloor || beside(p, f)) && !gaveUp.contains(p.asLong()) && rackToTake(p, f) && ++n >= 3) return true;
                return false;
            }

            @Override
            public double h(BlockPos f) {
                return 0D; // sem rumo: o mais perto de verdade
            }
        };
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
        int legs, legFails, seek, misses, brickFails, aimTicks;
        /** O pedaço da fortaleza pra onde ele está indo agora; e o último pra onde ele já contou os blocos do caminho. */
        @Nullable
        BlockPos aim, counted;

        GoFortress() {
            restock = false; // começando a viagem (de novo): conta os blocos de novo
        }

        /** Até quando ele não insiste nos tijolos que vê. */
        long brickBan;

        @Override
        public String name() {
            return "indo pra fortaleza do Nether";
        }

        @Override
        public void giveUp() {
            restock = false;
            leg = null;
            legFails++;
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (!inNether()) return false;
            if (collecting()) return null;
            if (atFortress()) {
                restock = false;
                think("cheguei na fortaleza do Nether");
                return true;
            }
            Boolean got = restocking();
            if (got == Boolean.FALSE) brickBan = level.getGameTime() + 600L;
            if (got != Boolean.TRUE) return null;
            // o alvo fica o mesmo por uns 2 s (cada tijolo novo que ele via trocava o rumo)
            if (level.getGameTime() < brickBan) aim = null;
            else if (aim == null || gaveUp.contains(aim.asLong()) || --aimTicks <= 0) {
                aim = fortressBrick();
                aimTicks = 40;
            }
            BlockPos brick = aim;
            if (brick != null) {
                think("vi a fortaleza (" + brick.toShortString() + "): indo lá");
                RunPath.Goal to = nearGoal(brick, 2D);
                if (!brick.equals(counted) && body.onGround() && brick.distSqr(body.blockPosition()) < 72 * 72) {
                    counted = brick;
                    if (gatherFirst(blocksToGather(to, brick))) return null;
                }
                Boolean r = follow("fortaleza " + brick.asLong(), to);
                if (r == null && pathRunsOut() && gatherFirst(blocksToGather(to, brick))) return null;
                if (r != null) aim = null;
                if (r == Boolean.TRUE) {
                    brickFails = 0;
                    if (!atFortress()) gaveUp.add(brick.asLong()); // era o pilar: agora o tijolo mais alto que ele vê dali
                }
                if (r == Boolean.FALSE) {
                    // (na corrida inteira: sem bloco no meio da ponte, ele tentava os 200 tijolos que via, um por um, parado)
                    if (throwawayCount() < 6) {
                        restock = true;
                        stockWant = Math.max(stockWant, 32);
                        clearPath();
                    } else {
                        gaveUp.add(brick.asLong());
                        if (++brickFails >= 3) { // daqui não chega nela: tenta por outro lado uns 20 s
                            brickFails = 0;
                            brickBan = level.getGameTime() + 400L;
                            legFails = 1;
                        }
                    }
                }
                return null;
            }
            // olha em volta no começo e a cada 2 trechos (a fortaleza aparece de longe, do outro lado do lago de lava)
            if (seek < SCAN) { // olha em volta andando pro próximo trecho
                if (seek == 0) think("olhando em volta procurando a fortaleza");
                seek = SCAN;
                glanceWhileWalking();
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
                RunPath.Goal to = xzGoal(leg, 3D);
                r = follow("trecho " + leg.asLong(), to);
                if (r == null && pathRunsOut() && gatherFirst(blocksToGather(to, leg))) return null;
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
        int seek, waited, nothingNew, heardId = -1, legs, chasing = -1, chaseTicks;
        /** Os golpes dados até a última vez que ele olhou (bateu num blaze: a gaiola está funcionando). */
        int hitsThen;
        /** Até quando ele não tenta ir reto pra gaiola do instinto (o caminho não deu). */
        long throneBan;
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
            // ainda longe da gaiola: o blaze solto só se está logo ali, na mesma altura (os que ficam voando longe levavam ele
            // de um lado pro outro da ponte: 2 min sem vara nenhuma, 22/12). A gaiola é que dá as varas
            BlockPos throne = restSpawnersAll() ? null : throneFelt();
            boolean toThrone = throne != null && sqr(throne.getX() - body.getX()) + sqr(throne.getZ() - body.getZ()) > 28D * 28D;
            Mob blaze = seenBlaze(now);
            if (blaze != null && toThrone && (body.distanceTo(blaze) > 12D || Math.abs(blaze.getY() - body.getY()) > 4D)) blaze = null;
            if (blaze != null && strays(blaze)) blaze = null;
            if (blaze != null) {
                waited = 0;
                think("vi um blaze: indo até ele");
                if (chasing != blaze.getId()) {
                    chasing = blaze.getId();
                    chaseTicks = 0;
                }
                Boolean r = follow("blaze " + blaze.getId(), nearGoal(blaze.blockPosition(), 3D));
                // sem caminho, chegou embaixo dele e a briga não pegou, ou 15 s atrás do mesmo: deixa esse
                if (r != null || ++chaseTicks > 300) ignoreFoe.put(blaze.getId(), now + 400L);
                return null;
            }
            // ouviu um blaze (a respiração dele se ouve de longe, atrás da parede): vai pro lado do barulho (o mesmo blaze
            // até chegar: com vários blazes fazendo barulho ele não fica trocando de rumo a cada passo)
            RunMemory.Creature heard = heardId >= 0 ? memory.get(heardId) : null;
            if (heard == null || !heard.heardWithin(now, 200) || !(level.getEntity(heard.id) instanceof Blaze hb) || !hb.isAlive()) {
                heard = heardBlaze(now);
                heardId = heard == null ? -1 : heard.id;
            }
            if (heard != null && heard.pos != null && !toThrone
                    && !(level.getEntity(heard.id) instanceof Mob hm && strays(hm))) {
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
                if (hits != hitsThen) { // brigou com o que nasceu: conta de novo até a próxima leva
                    hitsThen = hits;
                    waited = 0;
                }
                if (waited++ == 0) think("na gaiola do blaze: esperando eles nascerem");
                if (waited % 100 < 70) lookAround();
                else lookAt(c, 20F);
                // 45 s sem nascer nada (entre uma leva e outra a gaiola demora de 10 a 40 s, e só com um jogador a até 16 blocos):
                // procura blaze solto pela fortaleza e volta pra gaiola daqui a 1 min
                if (waited > 900) {
                    restSpawner.put(spawner.asLong(), now + 1200L);
                    waited = 0;
                    atSpawner = null;
                    think("a gaiola não soltou blaze: andando pela fortaleza");
                }
                return null;
            }
            // vai até a gaiola do instinto de verdade (corredor, ponte, e onde falta ponte ele faz). Só escolhendo chão que já
            // viu, ele rondava os mesmos corredores. E vai ATÉ ela: parando a 14 blocos, a regra de baixo mandava ele pro outro
            // lado, ele se afastava 1 bloco e voltava, 3 min nisso em cima da gaiola (na corrida inteira, 22/12)
            if (throne != null && now >= throneBan) {
                think("indo pro lado da gaiola do blaze (o instinto)");
                Boolean r;
                travelling = true;
                try {
                    r = follow("gaiola do instinto", nearGoal(throne, 5D));
                } finally {
                    travelling = false;
                }
                // chegou e não viu nada (o instinto erra uns 8 blocos), ou não deu por aqui: olha em volta, anda pela fortaleza um
                // tempo e tenta de novo
                if (r != null) {
                    throneBan = now + (r ? 1200L : 600L);
                    seek = 0;
                }
                return null;
            }
            // anda pela fortaleza: um chão de tijolo que ainda não visitou, e olha em volta a cada duas paradas
            if (seek < SCAN) { // olha em volta andando pro próximo trecho
                if (seek == 0) think("olhando em volta procurando blaze");
                seek = SCAN;
                glanceWhileWalking();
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
                restock = false;
                visited.add(cell(walkTo));
            }
            Boolean r = follow("fortaleza " + walkTo.asLong(), walkFlat ? xzGoal(walkTo, 3D) : nearGoal(walkTo, 2D));
            if (r != null) {
                if (r == Boolean.FALSE) gaveUp.add(walkTo.asLong());
                walkTo = null;
                seek = ++legs % 2 == 0 ? 0 : SCAN; // olha em volta a cada dois trechos, não em toda parada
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
    /** De onde o caminho foi pensado nos últimos 10 s (quantas vezes do mesmo bloco). */
    private final java.util.Map<Long, Integer> loopStarts = new java.util.HashMap<>();
    private long loopSince;

    /** O último tick em que ele estava na água (boiando, o corpo sai e entra dela sem parar). */
    private int wetAge = -100;

    /** Boiando: sem chão, na água ou saindo dela no sobe e desce (o mod dele faz ele pular sem parar na água). */
    private boolean floating() {
        return !body.onGround() && (body.isInWater() || age - wetAge < 15);
    }

    /**
     * De onde o caminho sai: boiando, o corpo sobe até o bloco de ar em cima da água, e o caminho saía dali como se ele
     * estivesse de pé ("pula 1 pra margem", sem chão pra pular: ele ficava preso na beira do lago). Sai da água embaixo.
     */
    private BlockPos pathStart(BlockPos feet) {
        if (floating() && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.below()).is(FluidTags.WATER)) return feet.below();
        return feet;
    }

    private Boolean follow(Object key, RunPath.Goal goal) {
        BlockPos feet = body.blockPosition();
        if (!key.equals(pathKey)) {
            clearPath();
            pathKey = key;
        }
        if (path == null) {
            if (goal.done(feet) || goal.done(pathStart(feet))) return true;
            // andando em círculo: o caminho de novo do mesmo bloco 6 vezes em 10 s (sobe de torre e o caminho seguinte desce,
            // ou dois caminhos que se desfazem): conta como "não deu", e quem pediu tenta outra coisa (no teste ele ficou
            // 2 min subindo e descendo do lado da moldura do portal)
            if (level.getGameTime() - loopSince > 200L) {
                loopStarts.clear();
                loopSince = level.getGameTime();
            }
            // (na briga o bicho anda: não é círculo; conta por objetivo e bloco)
            if (!fighting && loopStarts.merge(feet.asLong() * 31L + key.hashCode(), 1, Integer::sum) >= 6) {
                loopStarts.clear();
                if (verbose) System.out.println("[RUN] " + age + " andando em círculo em " + feet.toShortString() + ": desisto desse caminho");
                return Boolean.FALSE;
            }
            BlockPos from = pathStart(feet);
            path = travelling ? RunPath.find(level, from, goal, costs, 8000, 1.5D) : RunPath.find(level, from, goal, costs, 5000);
            pathStep = 0;
            stepTicks = 0;
            stepBest = Float.MAX_VALUE;
            if (verbose) {
                System.out.println("[RUN] " + age + " caminho de " + from.toShortString() + ": "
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
        // fora do caminho (o empurrão da briga, o golpe, a queda): pensa de novo daqui; ir reto pro próximo ponto cortava
        // o vazio e ele caía da ponte
        if (offPath(st)) {
            path = null;
            stopMoving();
            return ++replans > 6 ? Boolean.FALSE : null;
        }
        Boolean r = doStep(st);
        if (verbose) clockStep(st, r == Boolean.TRUE);
        if (mining != null) stepTicks = 0; // quebrando o que está no caminho: não é travar
        if (st.kind() == RunPath.DROP && !body.onGround()) stepTicks = 0; // caindo do barranco (até 20): também não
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

    /** TESTE: quanto tempo cada tipo de passo leva na viagem ({vezes, ticks} por tipo). */
    private final Map<String, int[]> stepClock = new java.util.TreeMap<>();
    private boolean stepDug, stepWet;
    private int stepLeaves;

    private void clockStep(RunPath.Step st, boolean done) {
        if (!overland) return;
        if (mining != null) stepDug = true;
        if (body.isInWater()) stepWet = true;
        if (level.getBlockState(st.feet()).is(net.minecraft.tags.BlockTags.LEAVES) || level.getBlockState(st.feet().below()).is(net.minecraft.tags.BlockTags.LEAVES)) stepLeaves = 1;
        String k = kindName(st.kind()) + (stepWet ? " na água" : "") + (stepDug ? " cavando" : "") + (stepLeaves > 0 ? " folha" : "");
        int[] c = stepClock.computeIfAbsent("~", x -> new int[2]);
        c[1]++;
        if (done) {
            int[] v = stepClock.computeIfAbsent(k, x -> new int[2]);
            v[0]++;
            v[1] += c[1];
            c[1] = 0;
            stepDug = stepWet = false;
            stepLeaves = 0;
        }
        if (age % 1000 == 0) printClock();
    }

    private void printClock() {
        StringBuilder sb = new StringBuilder("[RUN] " + age + " RELOGIO");
        stepClock.forEach((k, v) -> sb.append(" | ").append(k).append(": ").append(v[0]).append("x ").append(v[1]).append("t"));
        System.out.println(sb);
    }

    /** Longe dos dois pontos do passo (de onde sai e pra onde vai): saiu do caminho. */
    private boolean offPath(RunPath.Step st) {
        if (!body.onGround() || body.isInWater()) return false; // no ar do pulo, nadando: ainda não dá pra saber
        Vec3 p = body.position();
        Vec3 a = Vec3.atBottomCenterOf(st.from()), b = Vec3.atBottomCenterOf(st.feet());
        double da = Math.sqrt(sqr(p.x - a.x) + sqr(p.z - a.z)), db = Math.sqrt(sqr(p.x - b.x) + sqr(p.z - b.z));
        boolean far = Math.min(da, db) > 1.6D && (st.kind() != RunPath.WALK || !onWalkLine());
        boolean fell = p.y < Math.min(a.y, b.y) - 2.5D;
        return far || fell;
    }

    /** Andando reto pra um ponto mais à frente (o atalho da reta), ele passa longe do passo de agora: está na reta? */
    private boolean onWalkLine() {
        if (path == null) return false;
        int far = Math.min(path.steps.size() - 1, pathStep + 6);
        BlockPos feet = body.blockPosition();
        for (int k = pathStep; k <= far; k++) {
            if (path.steps.get(k).feet().distManhattan(feet) <= 1) return true;
        }
        return false;
    }

    /** Travou sem chegar mais perto: um pulo (se está no chão) e um passinho pro lado, como o jogador faz. */
    private void wiggle(RunPath.Step st) {
        if (stepTicks == 30 && body.onGround() && headroom()) body.getJumpControl().jump();
        float side = (age / 8) % 2 == 0 ? 0.7F : -0.7F;
        // o passinho pro lado (e um pouco pra frente) só se tem chão lá: na beira da ponte, o lado é o vazio
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        Vec3 to = body.position().add(Mth.cos(yaw) * side * 1.3D - Mth.sin(yaw) * 0.5D, 0D, Mth.sin(yaw) * side * 1.3D + Mth.cos(yaw) * 0.5D);
        if (safeSpot(to)) {
            body.getMoveControl().strafe(0.4F, side);
            strafed = true;
        }
    }

    /** Pediu o passinho de lado neste tick (o {@link #endStrafe} não apaga). */
    private boolean strafed;

    /**
     * O "pro lado" só vale no tick em que ele pede. O jogo, no comando de andar (MoveControl, MOVE_TO), zera só o "pra
     * frente": o "pro lado" do passinho (o strafe, quando ele trava) ficava e sumia 2% por tick. Por uns segundos depois
     * de destravar ele escorregava de lado, até pra fora da ponte, mesmo freado na beira (achado no rastro de uma queda:
     * velocidade zerada e ele andando 6 cm por tick pro buraco).
     */
    void endStrafe() {
        endStride();
        if (!strafed) body.setXxa(0F);
        strafed = false;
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
        boolean tight = (s.kind() == RunPath.WALK || s.kind() == RunPath.UP || s.kind() == RunPath.DOWN)
                && (edge(body.blockPosition()) || edge(to));
        if (s.kind() == RunPath.WALK && !tight) { // no estreito: de bloco em bloco (a reta comprida cortava a quina)
            int far = straightReach();
            if (far > pathStep) goTo = Vec3.atBottomCenterOf(path.steps.get(far).feet());
        }
        if (overland && !tight && goTo == target && flowStep(s)) goTo = Vec3.atBottomCenterOf(path.steps.get(flowReach()).feet());
        double runX = goTo.x - body.getX(), runZ = goTo.z - body.getZ();
        double run = Math.sqrt(runX * runX + runZ * runZ);
        // a reta termina na beira (a ponte da fortaleza, o barranco): chega andando, sem o embalo da corrida e do pulo
        // (o embalo levava ele um bloco além do fim da reta)
        boolean edge = run > 1.0E-3D && !safeSpot(goTo.add(runX / run * 1.1D, 0D, runZ / run * 1.1D));
        // lugar estreito (a ponte de 1 bloco que ele mesmo fez, a mureta): vazio do lado = anda, sem correr nem pular
        // (correndo e pulando ele escorregava de lado e caía no mar de lava)
        boolean narrow = tight;
        // corre nas retas e no morro (o degrau de subir ou descer 1, sem nada pra cavar, não quebra a corrida: o jogador
        // corre pulando o morro; só corria no plano e no morro andava a 2 blocos/s) e continua correndo no ar do pulo;
        // pára de correr se bateu em algo andando no plano, como o jogador (no degrau a batida é o pulo subindo)
        boolean flowKind = s.kind() == RunPath.WALK || s.kind() == RunPath.UP || s.kind() == RunPath.DOWN;
        double ahead = flowKind ? runAhead() : 0D;
        boolean sprint = flowKind && !body.isInWater() && !narrow && (s.kind() != RunPath.WALK || !body.horizontalCollision)
                && (Math.max(run, ahead) >= (edge ? 4.5D : 2.5D) || (body.isSprinting() && !body.onGround()));
        if (narrow) { // devagar no estreito (menos embalo pro lado)
            body.setSprinting(false);
            body.getMoveControl().setWantedPosition(goTo.x, goTo.y, goTo.z, WALK * 0.6D);
        } else {
            moveTo(goTo, sprint);
        }
        lookAhead(goTo, s.kind());
        double dx = body.getX() - target.x, dz = body.getZ() - target.z;
        double flat = dx * dx + dz * dz;
        // o degrau: correndo, pula mais cedo (o embalo leva ele pra cima sem bater na quina e frear)
        // (só se ainda está embaixo: já em cima, ele pulava de novo a cada vez que tocava o chão e "travava" no degrau)
        if (s.kind() == RunPath.UP && flat < (body.isSprinting() ? 2.6D : 1.4D) && body.onGround() && strideFor == 0
                && body.getY() < to.getY() - 0.3D) body.getJumpControl().jump();
        // na água, saindo pra margem: segura o espaço (nada pra cima) até o corpo passar da beira; boiando baixo, ele
        // batia na margem sem o impulso de subir e "travava" (no teste, várias vezes na beira do lago)
        if (s.kind() == RunPath.UP && flat < 2.2D && body.isInWater()) body.getJumpControl().jump();
        // corre pulando nas retas (o jogador acelera assim: o pulo correndo empurra pra frente)
        if (sprint && s.kind() == RunPath.WALK && run >= (edge ? 5.5D : 2.8D) && body.onGround() && hopWait == 0 && headroom()) {
            body.getJumpControl().jump();
            hopWait = 3;
            hops++;
        }
        // boiando ele fica mais alto que o bloco da água (até ~0,7): na água a altura conta com folga
        boolean levelOk = body.isInWater() ? Math.abs(body.getY() - to.getY()) < 1.0D
                : Math.abs(body.getY() - to.getY()) < 0.6D && body.onGround();
        // chegou: no meio de degraus seguidos sem nada pra cavar, perto do meio do bloco já vale (exigindo o meio exato
        // ele freava em cada degrau); antes de cavar, da torre, da ponte e no fim do caminho, o meio exato
        boolean flowing = !narrow && path != null && pathStep + 1 < path.steps.size() && flowStep(path.steps.get(pathStep + 1));
        if (flat < (s.kind() == RunPath.WALK || flowing ? 0.3D : 0.12D) && levelOk) return true;
        // de pé no bloco certo, na altura certa (subiu o degrau e parou na beira dele): chegou
        if ((s.kind() == RunPath.UP || s.kind() == RunPath.DOWN) && levelOk && flat < 0.5D && body.blockPosition().equals(to)) return true;
        // sem chegar mais perto por muito tempo = travou
        if (flat < stepBest - 0.01F) {
            stepBest = (float) flat;
            stepTicks = Math.min(stepTicks, 20);
        }
        return null;
    }

    /** Quanto do caminho daqui pra frente (até 4 passos) dá pra fazer embalado: andar, subir ou descer 1, sem cavar nem água. */
    private double runAhead() {
        if (path == null) return 0D;
        double len = 0D;
        Vec3 prev = body.position();
        for (int k = pathStep, end = Math.min(path.steps.size(), pathStep + 4); k < end; k++) {
            RunPath.Step s = path.steps.get(k);
            if (!flowStep(s) || edge(s.feet())) break; // (o estreito, a beira: ali ele chega andando)
            Vec3 c = Vec3.atBottomCenterOf(s.feet());
            len += Math.sqrt(sqr(c.x - prev.x) + sqr(c.z - prev.z));
            prev = c;
        }
        return len;
    }

    /** Um passo de andar, subir ou descer 1 sem nada pra cavar e fora da água (dá pra fazer correndo). */
    private boolean flowStep(RunPath.Step s) {
        if (s.kind() != RunPath.WALK && s.kind() != RunPath.UP && s.kind() != RunPath.DOWN) return false;
        if (!level.getFluidState(s.feet()).isEmpty()) return false;
        for (BlockPos b : toClear(s)) {
            if (!RunPath.passable(level, b, level.getBlockState(b))) return false;
        }
        return true;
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

    /**
     * No embalo da viagem ele passa do degrau (descendo, cai um bloco adiante): já está num passo mais à frente, segue dali.
     * (Voltando pra pisar no meio de cada um, descer custava o mesmo que subir: 11 ticks por degrau, medido em 22/12.)
     */
    private boolean skipFlowing() {
        int max = Math.min(path.steps.size() - 1, pathStep + 6), to = -1;
        Vec3 p = body.position();
        for (int k = pathStep; k <= max; k++) {
            RunPath.Step s = path.steps.get(k);
            if (!flowStep(s)) break;
            if (k == pathStep) continue;
            Vec3 c = Vec3.atBottomCenterOf(s.feet());
            double dy = p.y - c.y;
            if (sqr(p.x - c.x) + sqr(p.z - c.z) < 0.75D * 0.75D && dy > -0.2D && dy < (body.onGround() ? 0.6D : 1.3D)) to = k;
        }
        if (to < 0) return false;
        pathStep = to;
        stepTicks = 0;
        stepBest = Float.MAX_VALUE;
        return true;
    }

    /** Até onde dá pra mirar sem mudar de direção, em degraus seguidos (até 3 passos): ele não freia em cada um. */
    private int flowReach() {
        RunPath.Step a = path.steps.get(pathStep);
        int dx = a.feet().getX() - a.from().getX(), dz = a.feet().getZ() - a.from().getZ(), best = pathStep;
        for (int k = pathStep + 1, max = Math.min(path.steps.size() - 1, pathStep + 2); k <= max; k++) {
            RunPath.Step s = path.steps.get(k);
            if (!flowStep(s) || s.feet().getX() - s.from().getX() != dx || s.feet().getZ() - s.from().getZ() != dz) break;
            best = k;
        }
        return best;
    }

    /** Andando reto ele passa por cima dos nós do meio: chegou num mais à frente, pula pra ele. */
    private void skipAhead() {
        if (path == null) return;
        if (overland && skipFlowing()) return;
        if (path.steps.get(pathStep).kind() != RunPath.WALK) return;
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
        // (na viagem, atravessando um lago, nada correndo, como o jogador: o jogo freia menos quem corre na água. Sem isto ele
        // ia a 1,9 bloco/s, e o lago custava mais que o morro)
        boolean run = (sprint || overland && body.isInWater()) && food.canSprint(); // com a barra de comida em 6 ou menos, o jogador não corre
        body.setSprinting(run);
        double speed = run ? SPRINT : WALK;
        // nadando (lava, água): o jogo move a criatura com a velocidade dela como "força do botão" (uns 0,3) e o jogador
        // com o botão inteiro (1): na lava ele ia 4 vezes mais devagar que o jogador (0,2 bloco/s; o jogador, 0,8). Aqui,
        // o botão inteiro, como o jogador
        if (body.isInLava() || body.isInWater()) {
            double attr = body.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (attr > 1.0E-3D) speed = Math.max(speed, 0.98D / attr);
        } else if (run && !body.onGround()) {
            // no ar (o pulo da corrida, o degrau, a queda) é a mesma coisa: o jogo empurra a criatura com 0,02 x "força do
            // botão" (uns 0,36) e o jogador com 0,02 x 1. No ar ele quase não se mexia e perdia o embalo a cada pulo: no
            // morro, onde vive no ar, andava a 2-4 blocos/s. Aqui, o botão inteiro no ar, como o jogador (no chão, igual);
            // só correndo (na beira, na ponte e andando ele chega sem embalo, como antes)
            double attr = body.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            if (attr > 1.0E-3D) speed = Math.max(speed, 0.98D / attr);
        }
        body.getMoveControl().setWantedPosition(p.x, p.y, p.z, speed);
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
        if (threatTicks > 0 && threatLook != null) { // de escudo pro blaze que vai atirar (andando)
            threatTicks--;
            lookAt(threatLook, 45F);
            return;
        }
        if (soundLookTicks > 0 && soundLook != null) { // virou a cabeça pro barulho (andando)
            lookAt(soundLook, 35F);
            soundLooked = true;
            return;
        }
        if (glance > 0) { // olhando em volta andando: a cabeça vai pra um lado, pro outro e volta pra frente
            float t = (SCAN - glance) / (float) SCAN;
            float off = (glanceWide ? 70F : 45F) * Mth.sin(t * Mth.TWO_PI) * Mth.DEG_TO_RAD;
            glance--;
            double ca = Math.cos(off), sa = Math.sin(off);
            double rx = dx * ca - dz * sa, rz = dx * sa + dz * ca;
            // nos lados, olha também pra baixo (o Nether é em andares: o enderman lá embaixo, o caminho da beira)
            double down = 0.2D + 2.5D * Math.abs(Mth.sin(t * Mth.TWO_PI));
            lookAt(new Vec3(eye.x + rx / len * 6D, eye.y - down, eye.z + rz / len * 6D), 30F);
            return;
        }
        lookAt(new Vec3(eye.x + dx / len * 4D, eye.y + drop, eye.z + dz / len * 4D), 20F);
    }

    /** Quantos usos ainda tem a melhor picareta dele (0 = nenhuma). */
    private int pickLeft() {
        int best = 0;
        for (ItemStack st : inv.items) {
            if (st.getItem() instanceof net.minecraft.world.item.PickaxeItem) best = Math.max(best, st.getMaxDamage() - st.getDamageValue());
        }
        return best;
    }

    /** A tela de fabricar ainda está aberta (fez uma coisa agora há pouco e não saiu do lugar). */
    private boolean guiOpen() {
        return age <= guiUntil;
    }

    /** Acabou de fabricar: a tela fica aberta mais um pouco (o próximo passo do plano pode ser fabricar de novo). */
    private void keepGui(@Nullable BlockPos atTable) {
        guiUntil = age + 6;
        guiTable = atTable == null ? null : atTable.immutable();
    }

    /**
     * Olha em volta andando (LM 17/12: "ele pensa demais parado"): em vez de parar pra olhar, segue o caminho e vira a
     * cabeça pra um lado e pro outro (o jogador mexe a câmera e continua segurando o W). Quem usa: o {@link #lookAhead}.
     */
    private void glanceWhileWalking() {
        if (glance > 0) return;
        glance = SCAN;
        glanceWide = ++scans % 3 == 0;
    }

    /**
     * Olha em volta como o jogador (LM 17/12: "ele dá umas voltinhas... pula, olha em volta daí começa de novo"): antes
     * ele girava a cabeça 360 graus em 3 s a cada parada. Agora vira a cabeça pra um lado (uns 80 graus), passa pro outro
     * e volta pra frente, devagar no começo e no fim; uma vez a cada três a olhada é larga e pega o que está atrás.
     */
    private void lookAround() {
        stopMoving();
        why = "olhar:" + why;
        if (scanTicks <= 0) {
            scanFrom = body.getYHeadRot();
            scanTicks = SCAN;
            scanWide = ++scans % 3 == 0;
        }
        float t = (SCAN - scanTicks) / (float) SCAN;
        float yaw = scanFrom + (scanWide ? 150F : 80F) * Mth.sin(t * Mth.TWO_PI);
        scanTicks--;
        Vec3 dir = Vec3.directionFromRotation(8F, yaw);
        lookAt(body.getEyePosition().add(dir.scale(8D)), 30F);
    }

    /** Uma olhada em volta (ticks). */
    private static final int SCAN = 50;
    private int scans;
    private boolean scanWide;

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
        if (Math.abs(Mth.wrapDegrees(yaw - body.getYHeadRot())) < tol && Math.abs(pitch - body.getXRot()) < tol) return true;
        // quase reto pra baixo ou pra cima (a água embaixo dele, boiando): o giro de lado não quer dizer nada (um passinho
        // muda 90 graus) e ele nunca estava "mirado"; vale o ângulo de verdade entre o olhar e o alvo
        Vec3 dir = new Vec3(dx, dy, dz).normalize();
        return Vec3.directionFromRotation(body.getXRot(), body.getYHeadRot()).dot(dir) > Mth.cos(tol * Mth.DEG_TO_RAD);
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
            // indo buscar bloco ele não gasta bloco: fazia uma ponte até o netherrack do outro lado e voltava com menos do que
            // tinha (23 viraram 9). Só uns poucos, pra sair de onde está
            return restock ? Math.min(3, throwawayCount()) : throwawayCount();
        }

        /**
         * O corpo do Lookout3D não toma dano de queda (do mod dele, como não queimar na lava): ele pula do barranco de
         * até 20 blocos, como o speedrunner que cai com o balde d'água. No teste ele ouvia a lava de um barranco 20 blocos
         * acima, numa caverna enorme, e não tinha caminho pra descer (cair, só 3).
         */
        @Override
        public int maxDrop() {
            return 20;
        }

        @Override
        public boolean diagonal() {
            return overland;
        }

        @Override
        public double climb() {
            return overland ? (longStride ? 1.5D : 6.5D) : 2D; // (medido: subir 1 leva uns 11 ticks, o passo no plano 4)
        }

        @Override
        public double extra(BlockPos feet) {
            return overland && inCave(feet) ? 14D : 0D;
        }

        @Override
        public boolean avoid(BlockPos feet) {
            if (underWings(feet) || nearBreath(feet)) return true;
            Long until = avoidUntil.get(feet.asLong());
            return until != null && until > level.getGameTime();
        }
    };
    /** As mesmas contas, com bloco de sobra (pra saber quantos o caminho gasta). */
    private final RunPath.Costs plenty = new RunPath.Costs() {
        @Override
        public double breakTicks(BlockPos pos, BlockState st) {
            return costs.breakTicks(pos, st);
        }

        @Override
        public int blocks() {
            return 999;
        }

        @Override
        public int maxDrop() {
            return costs.maxDrop();
        }

        @Override
        public boolean avoid(BlockPos feet) {
            return costs.avoid(feet);
        }
    };
    /** A viagem longa (o caminho até a fortaleza): busca gulosa e cavar custando mais. */
    private boolean travelling;
    /**
     * A viagem por cima da terra: cada passo dentro de caverna custa mais. (Na corrida inteira de 22/12, a 1.300 blocos da
     * fortaleza do End, ele pulou num buraco de 16 blocos, que pra ele não machuca, e gastou o resto da corrida por baixo.)
     */
    private boolean overland;
    /**
     * O passo largo do corpo dele: no mod dele, o Lookout3D sobe 1 bloco andando, sem pular (aqui ele sobe pulando, como o
     * jogador). Só na viagem por cima da terra (LM 28/12: "Pode sim"); desligado, vale o pulo.
     */
    public static boolean longStride = true;
    private int strideFor;

    /** Liga o passo largo por uns ticks (quem viaja pede a cada tick; parou de pedir, volta ao normal). */
    private void stride(boolean on) {
        if (!longStride || !on) return;
        strideFor = 3;
        if (body.maxUpStep() < 1F) body.setMaxUpStep(1.1F);
    }

    private void endStride() {
        if (strideFor > 0 && --strideFor == 0) body.setMaxUpStep(0.6F);
    }

    /**
     * Dentro de uma caverna (ou túnel): nenhuma luz do céu chega e tem terra em cima. Debaixo de um barranco ou da copa de uma
     * árvore a luz ainda chega: não é caverna.
     */
    private boolean inCave(BlockPos feet) {
        return level.getBrightness(net.minecraft.world.level.LightLayer.SKY, feet) <= 2
                && feet.getY() < level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ()) - 3;
    }

    /** Onde ele travou agora há pouco (o caminho novo passa por outro lado por 30 s). */
    private final Map<Long, Long> avoidUntil = new HashMap<>();

    /** Um bloco qualquer pra pôr embaixo (terra, pedregulho...), como o jogador guarda. */
    private ItemStack throwaway() {
        // a pedra por último: ela vira picareta, o netherrack não
        ItemStack s = inv.first(x -> isThrowaway(x) && !x.is(net.minecraft.tags.ItemTags.STONE_TOOL_MATERIALS));
        return s.isEmpty() ? inv.first(LookoutRunner::isThrowaway) : s;
    }

    /** Quantos blocos ele pode gastar (no Nether, 3 pedras ficam guardadas pra outra picareta). */
    private int throwawayCount() {
        int n = inv.count(LookoutRunner::isThrowaway);
        return inNether() ? n - Math.min(3, inv.count(s -> s.is(net.minecraft.tags.ItemTags.STONE_TOOL_MATERIALS))) : n;
    }

    private static boolean isThrowaway(ItemStack s) {
        return s.is(Items.DIRT) || s.is(Items.COBBLESTONE) || s.is(Items.COBBLED_DEEPSLATE) || s.is(Items.NETHERRACK)
                || s.is(Items.GRANITE) || s.is(Items.DIORITE) || s.is(Items.ANDESITE) || s.is(Items.BLACKSTONE)
                || s.is(Items.BASALT) || s.is(Items.TUFF) || s.is(Items.SMOOTH_BASALT) || s.is(Items.STONE)
                || s.is(Items.SOUL_SOIL) || s.is(Items.END_STONE) || s.is(Items.NETHER_BRICKS)
                || s.is(Items.CRIMSON_NYLIUM) || s.is(Items.WARPED_NYLIUM) || s.is(Items.NETHER_WART_BLOCK) || s.is(Items.WARPED_WART_BLOCK);
        // (na corrida inteira ele ficou preso no meio de uma ponte com 13 tufos no bolso: não contava como bloco; em outra,
        // a 6 blocos do portal de volta, com 40 tijolos do Nether)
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
        // cavando na água (a que ele derramou pro portal, o rio): sem chão o jogo divide por 5, cabeça na água por mais 5
        // (no teste: 15 s e 85 s numa pedra de meio segundo). O mod do Lookout3D faz ele boiar (pula sem parar na água);
        // na água rasa (1 bloco) ele agacha e afunda, como o shift do jogador, e cava de pé no fundo; na funda, nada pra
        // cima. Antes de mirar: no sobe e desce a mira trocava de bloco e a quebra recomeçava do zero, sem fim
        if (floating()) {
            BlockPos w = pathStart(body.blockPosition());
            boolean shallow = level.getFluidState(w).is(FluidTags.WATER) && !level.getFluidState(w.below()).is(FluidTags.WATER)
                    && !level.getFluidState(w.above()).is(FluidTags.WATER);
            if (shallow) {
                Vec3 v = body.getDeltaMovement();
                body.setDeltaMovement(v.x, Math.min(v.y, -0.12D), v.z);
                sneak(4);
            } else if (body.isInWater()) {
                body.getJumpControl().jump();
            }
        }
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
        if (!tool.isEmpty() && tool.isDamageableItem()) {
            boolean pick = tool.getItem() instanceof net.minecraft.world.item.PickaxeItem;
            tool.hurtAndBreak(1, body, e -> { });
            if (tool.isEmpty()) {
                level.playSound(null, body.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 0.8F, 1F);
                if (pick) pickBroke = true;
            }
        }
        mining = null;
        progress = 0F;
        blocksBroken++;
        food.exhaust(0.005F);
        lastBroke = pos.immutable();
        lastBrokeAge = age;
        lastBrokeWhy = why + " " + (objective == null ? "-" : objective.getClass().getSimpleName());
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
        if (inNether()) {
            if (myBridge.size() > 600) myBridge.clear();
            myBridge.add(pos.asLong());
        }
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
                // (na água não: o cascalho que ele põe pra quebrar de novo soltava o item boiando, e ele esperava 7 s)
                if (level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty()
                        && RunPath.standable(level, p.below(), level.getBlockState(p.below()))
                        && body.getEyePosition().distanceTo(Vec3.atCenterOf(p)) <= REACH) {
                    return p;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ pegar o que caiu

    private static final int COLLECT_TICKS = 140;

    /** A picareta quebrou agora há pouco (ele decide se faz outra). */
    private boolean pickBroke;

    /** O item que caiu no pé dele e que o jogo ainda não deixa pegar (ele não sai de perto antes). */
    private int pendingPick = -1;

    /** O item está no alcance de pegar (o mesmo do jogador: 1 bloco em volta, meio bloco pra cima e pra baixo). */
    private boolean inPickup(ItemEntity it) {
        return body.getBoundingBox().inflate(1.0D, 0.5D, 1.0D).intersects(it.getBoundingBox());
    }

    /**
     * Vai sair andando mas o item que caiu no pé dele ainda não pode ser pego: espera esse pouquinho (senão ele larga o
     * bloco pra trás). true = esperando.
     */
    private boolean waitPending() {
        if (pendingPick < 0) return false;
        if (level.getEntity(pendingPick) instanceof ItemEntity it && it.isAlive() && inPickup(it) && it.hasPickUpDelay()) {
            stopMoving();
            return true;
        }
        pendingPick = -1;
        return false;
    }

    private void collect(BlockPos at) {
        collect(at, COLLECT_TICKS);
    }

    /** ticks: até quando vale a pena ir atrás do que caiu. */
    private void collect(BlockPos at, int ticks) {
        collectAt = at.immutable();
        collectTicks = collectMax = ticks;
    }

    private int collectMax = COLLECT_TICKS;

    /**
     * Vai pegar o que caiu do bloco que ele quebrou (até 7 s): no mesmo nível e perto, anda reto até lá; se caiu num
     * buraco ou num degrau, vai pelo caminho (desce, sobe). true = ainda pegando.
     */
    private boolean collecting() {
        if (collectTicks <= 0 || collectAt == null) return false;
        collectTicks--;
        ItemEntity best = null, atFeet = null;
        double bestD = Double.MAX_VALUE;
        for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(collectAt).inflate(6D))) {
            if (!it.isAlive()) continue;
            if (inPickup(it)) { // no pé: o jogo pega sozinho
                atFeet = it;
                continue;
            }
            double d = it.distanceToSqr(body);
            if (d < bestD && d < 14D * 14D) {
                best = it;
                bestD = d;
            }
        }
        // tudo o que caiu já está no pé dele: o jogo pega quando puder (meio segundo depois de cair); ele segue pro
        // próximo bloco em vez de ficar parado esperando (LM 17/12: "ele pensa demais parado")
        if (best == null && atFeet != null) {
            pendingPick = atFeet.getId();
            collectTicks = 0;
            return false;
        }
        if (best == null) {
            if (collectTicks < collectMax - 15) {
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
        // perto e no mesmo nível: reto, se a linha (na altura do joelho e da cabeça) está livre. O tronco que caiu do
        // outro lado da árvore: reto ele empurrava a árvore 15 s parado; aí vai pelo caminho, contornando
        if (Math.sqrt(fdx * fdx + fdz * fdz) < 3D && Math.abs(ip.y - body.getY()) < 0.45D && lineFree(ip)) {
            moveTo(ip, false);
            return null;
        }
        Boolean r = follow("item " + it.getId(), pickupGoal(ip));
        if (r == Boolean.TRUE) moveTo(ip, false); // chegou do lado: pisa em cima
        return r;
    }

    /**
     * Andando reto até lá não bate em nada (na altura do joelho e do peito), com a largura do corpo: só pela linha do
     * meio, ele raspava o ombro na quina e ficava 7 s empurrando a parede (pegando netherrack, 22/12).
     */
    private boolean lineFree(Vec3 to) {
        double dx = to.x - body.getX(), dz = to.z - body.getZ(), len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.05D) return true;
        double sx = -dz / len * 0.28D, sz = dx / len * 0.28D;
        for (double h : new double[] {0.4D, 1.3D}) {
            for (int side = -1; side <= 1; side++) {
                Vec3 from = body.position().add(sx * side, h, sz * side);
                Vec3 end = new Vec3(to.x + sx * side, body.getY() + h, to.z + sz * side);
                if (level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getType()
                        != HitResult.Type.MISS) return false;
            }
        }
        return true;
    }

    /**
     * O que ele quebrou e ficou no chão (caiu no buraco do tronco, rolou no barranco, parou na copa): o jogador volta e
     * pega antes de quebrar outro. null = indo buscar; true = não tem nada largado por perto (ou desistiu dele).
     */
    @Nullable
    private Boolean fetchDrop(Predicate<ItemStack> what, String label) {
        if (waitPending()) return null; // o que caiu no pé ainda não pode ser pego: espera esse pouquinho
        ItemEntity it = dropId >= 0 && level.getEntity(dropId) instanceof ItemEntity e && e.isAlive() ? e : null;
        if (it == null) {
            dropId = -1;
            double bestD = 12D * 12D;
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(12D, 6D, 12D))) {
                if (!e.isAlive() || !what.test(e.getItem()) || lostDrops.contains(e.getId())) continue;
                if (inPickup(e) && e.hasPickUpDelay()) { // já está no pé: o jogo pega sozinho; espera (não sai andando)
                    pendingPick = e.getId();
                    continue;
                }
                double d = e.distanceToSqr(body);
                if (d < bestD) {
                    bestD = d;
                    it = e;
                }
            }
            if (it == null) return waitPending() ? null : Boolean.TRUE;
            if (lostDrops.size() > 64) lostDrops.clear();
            dropId = it.getId();
            dropTicks = 0;
            dropFromY = body.getY();
            clearPath();
            think("pegando " + label + " que ficou no chão em " + it.blockPosition().toShortString());
        }
        // coisa barata (lã, carne) que caiu fundo (o buraco, a caverna embaixo do rio): deixa; outra ovelha sai mais barato
        // (no teste ele cavou 12 blocos atrás de 2 lãs: 30 s)
        boolean deep = it.getY() < dropFromY - 4D && (it.getItem().is(ItemTags.WOOL) || it.getItem().isEdible());
        Boolean r = deep || ++dropTicks > 300 ? Boolean.FALSE : goGet(it);
        if (r != Boolean.FALSE) return null;
        if (verbose) System.out.println("[RUN] " + age + " desisti do que caiu em " + it.blockPosition().toShortString()
                + (deep ? " (caiu fundo)" : dropTicks > 300 ? " (tempo)" : " (sem caminho)"));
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
            if (m instanceof EnderDragon) continue; // esse tem plano próprio (SlayDragon)
            if (m instanceof FroggydudeEntity || m.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("lookout")) {
                continue;
            }
            double d = body.distanceTo(m);
            boolean coming = m.getTarget() == body || (recent && m == hurtBy);
            if (m instanceof EnderMan && !coming && m != prey) continue; // enderman: não olha, não mexe (menos o que ele caça)
            // blaze fora da caça de vara: o speedrunner não para pra brigar com o que voa longe (no teste: 1 min e meio
            // brigando com blaze, já com as varas); segue andando e aguenta a bola de fogo. Colado nele, bate
            if (m instanceof Blaze && !(objective instanceof HuntBlazes) && d > 3.5D) continue;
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
            if (!(m instanceof Creeper && d < 8D || fuse && d < 10D || coming && d < 14D || close || m == prey && d < 16D)) continue;
            if (d < bestD) {
                best = m;
                bestD = d;
            }
        }
        if (best == null && recent && hurtBy instanceof Mob hm && hm.isAlive() && body.distanceTo(hm) < 16D
                && !(hm instanceof FroggydudeEntity) && !(hm instanceof EnderDragon) && !(hm instanceof Blaze && !(objective instanceof HuntBlazes) && body.distanceTo(hm) > 3.5D)) {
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
            attendSerious = serious;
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
            // o blaze que ele não persegue (fora da caça de vara) mas que vai atirar nele: escudo levantado, virado pra ele,
            // e segue andando (o jogador faz assim; sem isso ele tomava bola de fogo atrás de bola de fogo)
            Blaze shooter = shield.isEmpty() ? null : threateningBlaze();
            if (shooter != null) {
                raiseShield();
                threatLook = shooter.getBoundingBox().getCenter();
                threatTicks = 3;
                return false;
            }
            // baixa o escudo (a mão esquerda); comendo (a direita), segue comendo
            if (body.isUsingItem() && body.getUsedItemHand() == InteractionHand.OFF_HAND) body.stopUsingItem();
            return false;
        }
        // só no começo da briga: a cerca (ou a parede) que o caminho até o monstro quebra tem que chegar no fim; parando a cada
        // tick ele ficava recomeçando a mesma cerca pra sempre, com o blaze do outro lado (22/12)
        if (!fighting) stopMining();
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
        // o enderman bate forte (7): entre um golpe e outro, perto dele, escudo levantado (o jogador faz assim)
        else if (m instanceof EnderMan && !shield.isEmpty() && d < 4D && attackWait > 3) raiseShield();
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
        if (r == Boolean.FALSE) {
            chase(m.position(), false);
            // nem caminho tem (o esqueleto do outro lado do buraco): deixa de lado em 2 s, não em 10 (LM 17/12: "ele
            // pensa demais parado"; no teste ele ficava 12 s parado "indo pra cima" de quem não dava pra alcançar)
            foeStall = Math.max(foeStall, 160);
        } else if (pathStep > before) foeStall = Math.min(foeStall, 60); // contornando: andar no caminho também é chegar
    }

    /** O golpe: abaixa o escudo, o braço, o dano da arma (correndo, o golpe empurra) e a recarga da arma. */
    private void strike(Mob m, ItemStack weapon) {
        stopMining();
        if (body.isUsingItem()) body.stopUsingItem();
        body.swing(InteractionHand.MAIN_HAND, true);
        body.doHurtTarget(m);
        hits++;
        food.exhaust(0.1F); // bater dá fome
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
        if (strays(m)) { // voou pra fora: espera ele voltar, plantado na gaiola (o escudo já está levantado se ele atira)
            body.setSprinting(false);
            stopMoving();
        } else if (flat > 1.6D) {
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

    /**
     * Caçando na gaiola, esse blaze está longe dela: não vale ir atrás. Atrás de um que voou pra fora ele caía da ponte e
     * levava 35 s pra subir de volta (22/12); o blaze volta sozinho, e nascem outros do lado.
     */
    private boolean strays(Mob m) {
        if (!(objective instanceof HuntBlazes)) return false;
        BlockPos cage = senses.nearest(RunSenses.Kind.SPAWNER, level, body.getEyePosition(),
                p -> p.distSqr(body.blockPosition()) <= 8 * 8 && restSpawner.getOrDefault(p.asLong(), Long.MIN_VALUE) < level.getGameTime());
        return cage != null && m.distanceToSqr(Vec3.atCenterOf(cage)) > 7D * 7D;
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
        // (na viagem por cima da terra a beira do barranco não assusta: ele não se machuca caindo, e andando devagar em cada uma
        // o morro inteiro virava ponte estreita)
        for (int k = 0, deep = overland ? 10 : 5; k < deep; k++) {
            BlockState st = level.getBlockState(q);
            if (st.getFluidState().is(FluidTags.LAVA) || st.is(Blocks.FIRE) && !inEnd() || st.is(Blocks.SOUL_FIRE) || st.is(Blocks.MAGMA_BLOCK)) {
                return false;
            }
            if (!st.getFluidState().isEmpty() || !st.getCollisionShape(level, q).isEmpty()) return true; // parede, chão, água
            q.move(Direction.DOWN);
        }
        return false; // mais de 3 blocos de queda: a beira
    }

    /** O blaze a até 24 blocos que está mirando nele (ou acabou de acertar) e vai atirar (ele "acende"). */
    @Nullable
    private Blaze threateningBlaze() {
        LivingEntity hurtBy = body.getLastHurtByMob();
        boolean recent = body.tickCount - body.getLastHurtByMobTimestamp() < 60;
        Blaze best = null;
        double bestD = 24D * 24D;
        for (Blaze b : level.getEntitiesOfClass(Blaze.class, body.getBoundingBox().inflate(24D))) {
            if (!b.isAlive() || !b.isOnFire() || !(b.getTarget() == body || recent && hurtBy == b)) continue;
            double d = b.distanceToSqr(body);
            if (d < bestD) {
                best = b;
                bestD = d;
            }
        }
        return best;
    }

    @Nullable
    private Vec3 threatLook;
    private int threatTicks;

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
        if (safeSpot(body.position().add(Mth.sin(r) * 1.1D, 0D, -Mth.cos(r) * 1.1D))) {
            body.getMoveControl().strafe(-0.6F, 0F);
            strafed = true;
        }
    }

    // ------------------------------------------------------------------ a caçada: fugir do FroggyDude

    @Nullable
    private LivingEntity hunter;
    /** Fugindo dele agora; de onde ele vinha quando pensou o caminho; há quanto tempo corre por esse caminho. */
    private boolean evading;
    @Nullable
    private Vec3 evadeFrom;
    private int evadeTicks;

    /** (LookoutHunt) Quem está caçando ele agora (null = ninguém: volta a jogar). */
    public void hunted(@Nullable LivingEntity h) {
        hunter = h;
        if (objective instanceof SlayDragon sd) {
            sd.landed = false;
            sd.frogAt = age;
            if (h == null) sd.eyes.frogGone();
        }
    }

    /**
     * Corre do FroggyDude: percebeu ele (viu, ouviu, apanhou, ou ele está a menos de 9 blocos) a menos de 24, corre por um
     * caminho de verdade (contornando, pulando, sem cair na lava) até abrir 34; só aí volta pro que estava fazendo. O
     * que ele estava cavando ou comendo fica pra depois.
     */
    private boolean evade(long now) {
        boolean on = hunter != null && hunter.isAlive() && hunter.level() == level;
        double d = on ? body.distanceTo(hunter) : 1E9D;
        if (on && !evading) {
            RunMemory.Creature c = memory.get(hunter.getId());
            boolean knows = d < 9D || c != null && (c.seenWithin(now, 40) || c.heardWithin(now, 40)) || body.getLastHurtByMob() == hunter;
            on = knows && d < 24D;
        }
        if (!on || d > 34D) {
            if (evading) {
                evading = false;
                clearPath();
                stopMining();
                if (objective != null) think("despistei: voltando pra " + objective.name());
            }
            return false;
        }
        if (!evading) {
            evading = true;
            evadeFrom = null;
            stopMining();
            if (body.isUsingItem()) body.stopUsingItem();
            think("o FroggyDude! corre");
        }
        // pensa de novo quando ele mudou de lado ou o caminho acabou
        // (quebrando um bloco do caminho, termina: na mão a pedra leva 7 s, e pensando de novo a cada 3 ela recomeçava do zero)
        boolean digging = mining != null && progress > 0F && evadeTicks < 400;
        evadeTicks++;
        if (evadeFrom == null || !digging && (evadeTicks > 60 || evadeFrom.distanceToSqr(hunter.position()) > 9D * 9D)) {
            evadeFrom = hunter.position();
            evadeTicks = 0;
            clearPath();
        }
        Vec3 from = evadeFrom;
        boolean round = dragonFight();
        RunPath.Goal away = new RunPath.Goal() {
            @Override
            public boolean done(BlockPos f) {
                return h(f) <= 0D;
            }

            @Override
            public double h(BlockPos f) {
                double dx = f.getX() + 0.5D - from.x, dz = f.getZ() + 0.5D - from.z, d = Math.sqrt(dx * dx + dz * dz);
                if (round) { // na luta do dragão: foge em volta do pilar, sem largar a ilha
                    double c = Math.sqrt(sqr(f.getX()) + sqr(f.getZ()));
                    return (Math.max(0D, 16D - d) + Math.max(0D, c - 32D) + Math.max(0D, 13D - c)) * 4.6D;
                }
                return Math.max(0D, 38D - d) * 4.6D;
            }
        };
        travelling = true;
        Boolean r;
        try {
            r = follow("fuga " + BlockPos.containing(from).asLong(), away);
        } finally {
            travelling = false;
        }
        if (r != null) evadeFrom = null;
        if (r == Boolean.FALSE && hunter instanceof Mob m) flee(m); // sem caminho (encurralado): pro lado contrário
        // um monstro tapando a passagem (o zumbi no túnel): bate correndo, como o jogador. Só empurrando, ele ficou 7 s preso
        // num zumbi com 38 de vida e morreu (22/12)
        Mob block = attackWait == 0 ? blockingFoe() : null;
        if (block != null) {
            ItemStack weapon = inv.bestWeapon();
            hold(weapon);
            lookAt(block.getEyePosition(), 60F);
            if (aimed(block.getEyePosition(), 45F)) strike(block, weapon);
        }
        return true;
    }

    /** Um monstro colado nele que quer pegar ele (menos o sapo e o creeper: esse, longe). null = passagem livre. */
    @Nullable
    private Mob blockingFoe() {
        Mob best = null;
        double bestD = 2.6D;
        for (Mob m : level.getEntitiesOfClass(Mob.class, body.getBoundingBox().inflate(2.2D))) {
            if (m == body || m == hunter || !m.isAlive() || m.getTarget() != body || m instanceof Creeper || m instanceof FroggydudeEntity) continue;
            double d = body.distanceTo(m);
            if (d < bestD && body.hasLineOfSight(m)) {
                best = m;
                bestD = d;
            }
        }
        return best;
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
