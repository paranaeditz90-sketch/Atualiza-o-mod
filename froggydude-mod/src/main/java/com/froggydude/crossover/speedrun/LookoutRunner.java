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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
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
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutRunner {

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
        if (tag.getBoolean("On") && !RUNNERS.containsKey(m.getUUID())) {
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

    // ------------------------------------------------------------------ estado

    final Mob body;
    final Level level;
    final RunInventory inv = new RunInventory();
    final RunSenses senses = new RunSenses();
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
    // a mesa de trabalho que ele pôs no chão
    @Nullable
    BlockPos table;
    private final Set<Long> gaveUp = new HashSet<>();
    // juntar o que caiu
    @Nullable
    private BlockPos collectAt;
    private int collectTicks;
    // luta
    @Nullable
    private Mob foe;
    private int attackWait, backOff;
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
        if (tag.contains("Table")) table = BlockPos.of(tag.getLong("Table"));
        oldStep = body.maxUpStep();
        body.setMaxUpStep(0.6F); // degrau de 1 bloco: só pulando, como o jogador (o dele sobe 1,1 andando)
        save();
        think("começando: vou zerar o jogo");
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
        if (table != null) tag.putLong("Table", table.asLong());
        body.getPersistentData().put(SAVE_KEY, tag);
    }

    public String thought() {
        return thought;
    }

    /** "pensando: ... | fazendo: ... | inventário: {...}" (o comando e o teste). */
    public String describe() {
        return "pensando: " + thought + " | objetivo: " + (objective == null ? "-" : objective.name())
                + " | inventário: " + inv.summary() + " | pulos correndo=" + hops + " quebrou=" + blocksBroken
                + " pôs agachado=" + sneakPlaces + " golpes=" + hits;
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
        senses.look(body, path != null ? 6 : 10, 40D);
        if (fight()) {
            fighting = true;
            return;
        }
        if (fighting) { // acabou a briga: volta pro que estava fazendo, pensando o caminho de novo daqui
            fighting = false;
            clearPath();
            if (objective != null) think("voltando: " + objective.name());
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
        Boolean r = objective.tick();
        if (r != null) {
            if (!r && verbose) System.out.println("[RUN] " + age + " não deu: " + objective.name());
            objective = null;
            clearPath();
            stopMining();
            pause = 6 + rng.nextInt(10); // o tempo de "pensar" entre uma coisa e outra
        }
    }

    // ------------------------------------------------------------------ o que fazer agora

    private interface Objective {
        String name();

        /** null = continua; true = feito; false = não deu (ele pensa de novo). */
        @Nullable
        Boolean tick();
    }

    private Objective decide() {
        int logs = inv.count(s -> s.is(ItemTags.LOGS));
        int planks = inv.count(s -> s.is(ItemTags.PLANKS));
        int sticks = inv.count(Items.STICK);
        int stone = inv.count(s -> s.is(ItemTags.STONE_TOOL_MATERIALS));
        boolean stonePick = inv.count(Items.STONE_PICKAXE) > 0;
        boolean woodPick = stonePick || inv.count(Items.WOODEN_PICKAXE) > 0;
        boolean tableItem = inv.count(Items.CRAFTING_TABLE) > 0;
        if (table != null && level.isLoaded(table) && !level.getBlockState(table).is(Blocks.CRAFTING_TABLE)) table = null;
        boolean tableNear = table != null && body.distanceToSqr(Vec3.atCenterOf(table)) < 20D * 20D;
        if (!woodPick) {
            int needPlanks = 3 + (sticks >= 4 ? 0 : 2) + (tableItem || tableNear ? 0 : 4);
            int wantLogs = Math.max(1, (needPlanks + 4 - planks + 3) / 4);
            if (logs * 4 + planks < needPlanks + 4) {
                return new Gather(RunSenses.Kind.LOG, "madeira", s -> s.is(ItemTags.LOGS), logs + wantLogs);
            }
            if (planks < needPlanks) return new CraftInHands("tábuas", s -> s.is(ItemTags.PLANKS), needPlanks);
            if (sticks < 4) return new CraftInHands("gravetos", s -> s.is(Items.STICK), 4);
            if (!tableItem && !tableNear) return new CraftInHands("a mesa de trabalho", s -> s.is(Items.CRAFTING_TABLE), 1);
            return new CraftAtTable("a picareta de madeira", s -> s.is(Items.WOODEN_PICKAXE));
        }
        if (!stonePick) {
            if (tableNear && !tableItem) return new PickUpTable();
            if (stone < 3) return new Gather(RunSenses.Kind.STONE, "pedra", s -> s.is(ItemTags.STONE_TOOL_MATERIALS), 3);
            if (sticks < 2) {
                if (planks < 2 && logs > 0) return new CraftInHands("tábuas", s -> s.is(ItemTags.PLANKS), 2);
                if (planks < 2) return new Gather(RunSenses.Kind.LOG, "madeira", s -> s.is(ItemTags.LOGS), 1);
                return new CraftInHands("gravetos", s -> s.is(Items.STICK), 2);
            }
            if (!tableItem && !tableNear) { // a mesa ficou longe: o jogador faz outra se tiver madeira
                if (planks < 4 && logs > 0) return new CraftInHands("tábuas", s -> s.is(ItemTags.PLANKS), 4);
                if (planks < 4) return new Gather(RunSenses.Kind.LOG, "madeira", s -> s.is(ItemTags.LOGS), 1);
                return new CraftInHands("a mesa de trabalho", s -> s.is(Items.CRAFTING_TABLE), 1);
            }
            return new CraftAtTable("a picareta de pedra", s -> s.is(Items.STONE_PICKAXE));
        }
        if (tableNear && !tableItem) return new PickUpTable();
        return new Idle("fase 1 pronta (picareta de pedra na mão)");
    }

    /** Junta N de um material: acha (o que viu), vai até onde a mão alcança, quebra, junta o que caiu. */
    private final class Gather implements Objective {
        final RunSenses.Kind kind;
        final String what;
        final Predicate<ItemStack> counted;
        final int want;
        @Nullable
        BlockPos target;
        int seek;
        @Nullable
        BlockPos explore;
        int digY = Integer.MIN_VALUE, digs;
        @Nullable
        BlockPos digFrom;

        Gather(RunSenses.Kind kind, String what, Predicate<ItemStack> counted, int want) {
            this.kind = kind;
            this.what = what;
            this.counted = counted;
            this.want = want;
        }

        @Override
        public String name() {
            return "pegando " + what + " (" + inv.count(counted) + "/" + want + ")";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (inv.count(counted) >= want) return true;
            if (target != null && RunSenses.classify(level.getBlockState(target)) != kind) {
                target = null;
                clearPath();
            }
            if (target == null) {
                BlockPos feet = body.blockPosition();
                target = senses.nearest(kind, level, body.getEyePosition(),
                        p -> !gaveUp.contains(p.asLong()) && !p.equals(feet.below()) && p.getY() <= feet.getY() + 6);
                if (target != null) {
                    think("vi " + what + " em " + target.toShortString() + ": indo pegar");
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
                    gaveUp.add(target.asLong());
                    target = null;
                    clearPath();
                }
                return null;
            }
            stopMoving();
            Boolean m = mine(target);
            if (m == Boolean.TRUE) {
                senses.forget(target);
                collect(target);
                target = null;
            } else if (m == Boolean.FALSE) {
                gaveUp.add(target.asLong());
                target = null;
            }
            return null;
        }

        /** Não viu nada: olha em volta; depois anda pra procurar (pedra: cava em escada pra baixo). */
        @Nullable
        private Boolean search() {
            if (seek < 60) {
                if (seek == 0) think("procurando " + what + ": olhando em volta");
                seek++;
                lookAround();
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
                float yaw = body.getYRot() + (rng.nextFloat() - 0.5F) * 140F;
                Vec3 d = Vec3.directionFromRotation(0F, yaw);
                explore = BlockPos.containing(body.getX() + d.x * 28D, body.getY(), body.getZ() + d.z * 28D);
                think("andando pra procurar " + what);
            }
            Boolean r = follow(explore, xzGoal(explore, 3D));
            if (r != null) {
                explore = null;
                seek = 0;
            }
            return null;
        }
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

    /** Fabricar na mesa (3x3): põe a mesa no chão se precisar (agachado), vai até ela, "abre" e faz. */
    private final class CraftAtTable implements Objective {
        final String what;
        final Predicate<ItemStack> result;
        int t, fails, moves;
        @Nullable
        BlockPos spot, room;
        final Set<Long> badSpots = new HashSet<>();

        CraftAtTable(String what, Predicate<ItemStack> result) {
            this.what = what;
            this.result = result;
        }

        @Override
        public String name() {
            return "fazendo " + what + " na mesa";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (inv.count(result) > 0) return true;
            if (table != null && level.isLoaded(table) && !level.getBlockState(table).is(Blocks.CRAFTING_TABLE)) table = null;
            // a mesa que ele deixou está longe e ele tem outra: põe a nova aqui
            if (table != null && body.distanceToSqr(Vec3.atCenterOf(table)) > 20D * 20D && inv.count(Items.CRAFTING_TABLE) > 0) {
                table = null;
            }
            if (table == null) {
                ItemStack tb = inv.first(s -> s.is(Items.CRAFTING_TABLE));
                if (tb.isEmpty()) return false;
                if (spot == null) spot = tableSpot(badSpots);
                if (spot == null) {
                    // sem chão livre do lado (em cima do toco, no meio das folhas, num buraco): vai pra um lugar aberto
                    if (room == null) {
                        if (++moves > 3) return false;
                        room = openGround();
                        if (room == null) return false;
                        think("sem lugar pra mesa aqui: indo pra um chão livre");
                    }
                    Boolean r = follow("lugar pra mesa " + room.asLong(), atGoal(room));
                    if (r != null) room = null;
                    return null;
                }
                stopMoving();
                hold(tb);
                sneak(16);
                Vec3 aim = Vec3.atBottomCenterOf(spot);
                lookAt(aim, 40F);
                if (!aimed(aim, 15F) || ++t < 6) return null;
                if (place(spot, tb)) {
                    table = spot.immutable();
                    think("pus a mesa de trabalho no chão");
                } else { // não coube ali (alguém em cima, o próprio corpo): tenta outro lugar; 4 vezes e desiste
                    badSpots.add(spot.asLong());
                    spot = null;
                    if (++fails >= 4) return false;
                }
                t = 0;
                return null;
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

    /** Quebra a mesa e leva junto (o speedrunner faz isso pra não fazer outra). */
    private final class PickUpTable implements Objective {
        @Override
        public String name() {
            return "pegando a mesa de volta";
        }

        @Override
        @Nullable
        public Boolean tick() {
            if (collecting()) return null;
            if (table == null || (level.isLoaded(table) && !level.getBlockState(table).is(Blocks.CRAFTING_TABLE))) {
                table = null;
                return true;
            }
            if (!inReach(table)) {
                Boolean r = follow(table, mineGoal(table));
                if (r == Boolean.FALSE || (r == Boolean.TRUE && nudgeToward(table))) {
                    table = null; // não dá pra chegar: deixa ela lá
                    return false;
                }
                return null;
            }
            stopMoving();
            BlockPos t = table;
            Boolean m = mine(t);
            if (m == Boolean.TRUE) {
                table = null;
                collect(t);
            }
            return m == Boolean.FALSE ? Boolean.FALSE : null;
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
            hold(inv.first(s -> s.is(Items.STONE_PICKAXE)));
            if (t % 80 < 60) lookAround();
            else stopMoving();
            return ++t > 240 ? Boolean.TRUE : null;
        }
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
            path = RunPath.find(level, feet, goal, costs, 3000);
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
        } else if (r == Boolean.FALSE || ++stepTicks > 140) {
            if (verbose) {
                System.out.println("[RUN] " + age + " travou no passo " + pathStep + " (" + kindName(st.kind()) + " pra "
                        + st.feet().toShortString() + ") em " + String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f",
                        body.getX(), body.getY(), body.getZ()) + (r == Boolean.FALSE ? " (não deu)" : " (tempo)"));
            }
            path = null; // trava: pensa o caminho de novo daqui
            stopMoving();
            if (++replans > 6) return false;
        }
        return null;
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
        // corre nas retas (e continua correndo no ar do pulo); pára de correr se bateu em algo, como o jogador
        boolean sprint = s.kind() == RunPath.WALK && !body.isInWater() && !body.horizontalCollision
                && (run >= 2.5D || (body.isSprinting() && !body.onGround()));
        moveTo(goTo, sprint);
        lookAhead(goTo, s.kind());
        double dx = body.getX() - target.x, dz = body.getZ() - target.z;
        double flat = dx * dx + dz * dz;
        if (s.kind() == RunPath.UP && flat < 1.4D && body.onGround()) body.getJumpControl().jump();
        // corre pulando nas retas (o jogador acelera assim: o pulo correndo empurra pra frente)
        if (sprint && run >= 2.8D && body.onGround() && hopWait == 0 && headroom()) {
            body.getJumpControl().jump();
            hopWait = 3;
            hops++;
        }
        boolean levelOk = Math.abs(body.getY() - to.getY()) < 0.6D && (body.onGround() || body.isInWater());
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
        return switch (s.kind()) {
            case RunPath.WALK -> new BlockPos[] {to.above(), to};
            case RunPath.UP -> new BlockPos[] {s.from().above(2), to.above(), to};
            case RunPath.DOWN -> new BlockPos[] {to.above(2), to.above(), to};
            case RunPath.PILLAR -> new BlockPos[] {s.from().above(2)};
            default -> new BlockPos[0];
        };
    }

    /** Sobe um bloco pondo bloco embaixo de si: agacha, pula e, lá em cima, põe o bloco onde estava. */
    @Nullable
    private Boolean pillar(BlockPos from) {
        ItemStack block = throwaway();
        if (block.isEmpty()) return false;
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
            case RunPath.DROP -> -2.8D;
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
            return ticks > 300D ? RunPath.INF : ticks;
        }

        @Override
        public boolean canPillar() {
            return !throwaway().isEmpty();
        }
    };

    /** Um bloco qualquer pra pôr embaixo (terra, pedregulho...), como o jogador guarda. */
    private ItemStack throwaway() {
        return inv.first(s -> s.is(Items.DIRT) || s.is(Items.COBBLESTONE) || s.is(Items.COBBLED_DEEPSLATE)
                || s.is(Items.NETHERRACK) || s.is(Items.GRANITE) || s.is(Items.DIORITE) || s.is(Items.ANDESITE));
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
                    || eye.distanceTo(Vec3.atCenterOf(ob)) > REACH) return false;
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
        lookAt(best.position().add(0D, 0.2D, 0D), 25F);
        Vec3 ip = best.position();
        double fdx = ip.x - body.getX(), fdz = ip.z - body.getZ();
        double flat = Math.sqrt(fdx * fdx + fdz * fdz);
        if (flat < 3D && Math.abs(ip.y - body.getY()) < 0.45D) {
            moveTo(ip, false);
            return true;
        }
        Boolean r = follow("item " + best.getId(), pickupGoal(ip));
        if (r == Boolean.TRUE) moveTo(ip, false); // chegou do lado: pisa em cima
        else if (r == Boolean.FALSE) collectTicks = 0;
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
            boolean hunts = m instanceof Creeper || m instanceof Zombie || m instanceof AbstractSkeleton || m instanceof Witch
                    || (m instanceof Spider && dark);
            if (hunts && m.hasLineOfSight(body)) m.setTarget(body);
        }
    }

    @Nullable
    private Mob pickFoe() {
        LivingEntity hurtBy = body.getLastHurtByMob();
        boolean recent = hurtBy != null && body.tickCount - body.getLastHurtByMobTimestamp() < 120;
        Mob best = null;
        double bestD = Double.MAX_VALUE;
        for (Mob m : RunSenses.threats(body, 14D)) {
            if (m instanceof FroggydudeEntity || m.getClass().getName().toLowerCase(java.util.Locale.ROOT).contains("lookout")) {
                continue;
            }
            double d = body.distanceTo(m);
            boolean coming = m.getTarget() == body || (recent && m == hurtBy);
            if (m instanceof EnderMan && !coming) continue; // enderman: não olha, não mexe
            if (!(m instanceof Creeper && d < 8D || coming && d < 14D || d < 3.5D)) continue;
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
        ItemStack weapon = inv.bestWeapon();
        hold(weapon);
        lookAt(m.getEyePosition(), 60F);
        if (creeper && ((Creeper) m).getSwellDir() > 0 && d < 5.5D) {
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
                moveTo(m.position(), d > 5D);
            }
            think((creeper ? "creeper perto: " : "monstro: ") + "indo pra cima com " + (weapon.isEmpty() ? "a mão" : weapon.getHoverName().getString()));
            return true;
        }
        if (attackWait > 0) {
            if (creeper) stepBack(m);
            else body.setSprinting(false);
            return true;
        }
        if (body.isUsingItem()) body.stopUsingItem();
        body.swing(InteractionHand.MAIN_HAND, true);
        body.doHurtTarget(m);
        hits++;
        float yaw = body.getYRot() * Mth.DEG_TO_RAD;
        if (body.isSprinting() || creeper) m.knockback(0.5D, Mth.sin(yaw), -Mth.cos(yaw)); // o golpe correndo empurra
        attackWait = RunCombat.cooldownOf(weapon);
        if (creeper) {
            backOff = 10;
            think("creeper: bati e estou recuando");
        } else {
            think("lutando com " + m.getName().getString());
        }
        return true;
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
        body.getMoveControl().strafe(-0.6F, 0F);
    }

    /** Foge correndo e pulando, pro lado contrário. */
    private void flee(Mob m) {
        Vec3 away = body.position().subtract(m.position()).multiply(1D, 0D, 1D);
        if (away.lengthSqr() < 1.0E-4D) away = new Vec3(1D, 0D, 0D);
        Vec3 to = body.position().add(away.normalize().scale(8D));
        moveTo(to, true);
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
