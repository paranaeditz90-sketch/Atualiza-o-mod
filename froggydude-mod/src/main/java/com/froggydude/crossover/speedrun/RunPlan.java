/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TieredItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * (v0.7.108, LM 16/12: "decisões autônomas e tarefas, planos"; "continue com o progresso de IA. Desde ir até o nether
 * até achar a fortaleza e por fim o the end matar o ender dragon") O plano do Lookout3D: em vez de uma lista fixa, ele
 * sabe do que cada coisa precisa (a picareta de ferro precisa de 3 barras e 2 gravetos e da mesa; a barra precisa de
 * ferro bruto fundido na fornalha com combustível; o ferro bruto precisa de minério e de picareta de pedra...) e, a cada
 * decisão, desce dessa árvore até o primeiro passo que dá pra fazer agora, guardando de cabeça o que já tem reservado
 * pra cada uso. O caminho (da meta até o passo) aparece no pensamento ("plano: picareta de ferro > barra de ferro 3 >
 * ferro bruto 3").
 *
 * <p>As metas vão até a etapa 4: o ferro (balde e escudo; sem picareta e espada de ferro, como o speedrunner), o portal
 * de balde (o segundo balde, o isqueiro, o balde de água, o portal aceso com lava + água, e entrar no Nether), a fortaleza
 * do Nether (achar pelo instinto e caçar blaze até ter as varas) e as pérolas e os olhos do Ender. As próximas (a
 * fortaleza do End, o dragão) entram aqui como coisas novas na árvore.</p>
 */
final class RunPlan {

    /** O que ele sabe conseguir. */
    enum Thing {
        LOG("madeira"),
        PLANKS("tábuas"),
        STICK("gravetos"),
        TABLE("mesa de trabalho"),
        WOOD_PICK("picareta de madeira"),
        COBBLE("pedra"),
        STONE_PICK("picareta de pedra"),
        STONE_SWORD("espada de pedra"),
        FURNACE("fornalha"),
        COAL("carvão"),
        RAW_IRON("ferro bruto"),
        IRON("barra de ferro"),
        IRON_PICK("picareta de ferro"),
        IRON_SWORD("espada de ferro"),
        SHIELD("escudo"),
        BUCKET("balde"),
        // etapa 2: o portal do Nether (de balde: lava + água = obsidiana)
        BUCKET2("o segundo balde"),
        FLINT("sílex"),
        FLINT_STEEL("isqueiro"),
        WATER_BUCKET("balde de água"),
        PORTAL("portal do Nether"),
        NETHER("o Nether"),
        // etapa 3: a fortaleza do Nether e as varas de blaze
        FORTRESS("a fortaleza do Nether"),
        BLAZE_ROD("varas de blaze"),
        // etapa 4: as pérolas do Ender (caçando enderman) e os olhos do Ender (pó de blaze + pérola)
        PEARL("pérolas do Ender"),
        POWDER("pó de blaze"),
        EYE("olhos do Ender"),
        // (LM 21/12) e de volta pro mundo normal pelo portal por onde chegou (lá ficam a fortaleza do End e as ovelhas)
        OVERWORLD("de volta ao mundo normal"),
        // (LM 21/12: "Cama é prioridade"; 5 camas) as camas pro dragão: lã de ovelha (3 da mesma cor) + 3 tábuas, na mesa
        WOOL("lã"),
        BED("camas"),
        // (etapa 4c) os olhos jogados mostram onde fica a fortaleza do End; os outros completam o portal
        STRONGHOLD("a fortaleza do End"),
        END("o End"),
        // (etapa 6) o dragão, com as camas; e o portal de saída que ele abre
        DRAGON("o dragão"),
        FINISH("zerar o jogo");

        final String label;

        Thing(String label) {
            this.label = label;
        }
    }

    /**
     * As metas, em ordem: a etapa 1 (o começo de uma speedrun até o ferro), a 2 (o portal de balde e entrar no Nether) e
     * a 3 (a fortaleza do Nether e as varas de blaze).
     */
    static final Thing[] GOALS = {Thing.WOOD_PICK, Thing.STONE_PICK, Thing.STONE_SWORD, Thing.BUCKET, Thing.SHIELD,
            Thing.BUCKET2, Thing.FLINT_STEEL, Thing.WATER_BUCKET, Thing.PORTAL, Thing.NETHER,
            Thing.FORTRESS, Thing.BLAZE_ROD,
            Thing.PEARL, Thing.EYE, Thing.OVERWORLD, Thing.BED, Thing.STRONGHOLD, Thing.END, Thing.DRAGON, Thing.FINISH};
    /**
     * Onde começa cada etapa em {@link #GOALS} (a 2 começa no segundo balde; a 3, na fortaleza; a 4, nas pérolas; a 5, na
     * fortaleza do End; a 6, no dragão).
     * (v0.7.111, LM 17/12: "Um lookout3d fazendo Speedrun de verdade. Rápido") sem a picareta e a espada de ferro: o
     * speedrunner não faz (a de pedra dá conta, e quebrou ele faz outra); são 5 barras a menos pra minerar e fundir.
     */
    private static final int STAGE2 = 5, STAGE3 = 10, STAGE4 = 12, STAGE5 = 16, STAGE6 = 18;
    /** As varas de blaze que a etapa junta (14 olhos do Ender = 14 pós = 7 varas). */
    static final int RODS = 7;
    /**
     * Os olhos do Ender (e as pérolas pra eles): a moldura do portal do End tem 12 lugares (às vezes já vem algum olho
     * nela) e cada olho jogado pra achar a fortaleza pode quebrar (1 em 5): 12 da moldura e 2 pra perder jogando.
     */
    static final int EYES = 14;
    /**
     * As camas pro dragão (LM 21/12: 5): com ele pousado no portal, 4 bem colocadas costumam matar; a quinta é a reserva
     * pra um erro de posição. Cada uma: 3 lãs da mesma cor (a ovelha que ele mata dá 2, a sorte em dobro) e 3 tábuas.
     */
    static final int BEDS = 5;

    /**
     * Barras de ferro que as duas etapas usam (dois baldes 6, escudo 1, isqueiro 1): funde tudo de uma vez, como o
     * speedrunner (não volta na fornalha). Era 13, com a picareta e a espada de ferro.
     */
    static final int IRON_TOTAL = 8;
    /**
     * O jogador junta material de uma vez, não um pouco pra cada coisa: troncos pra etapa (6 = 24 tábuas: mesa,
     * gravetos, escudo, combustível) e pedra (13 = picareta, espada e fornalha, com sobra).
     */
    static final int LOG_BULK = 8, COBBLE_BULK = 14;

    /** Quem faz as coisas (o cérebro dá os objetivos de verdade). */
    interface Doer {
        RunInventory items();

        LookoutRunner.Objective gather(RunSenses.Kind kind, String what, Predicate<ItemStack> counted, int want);

        LookoutRunner.Objective craftHands(String what, Predicate<ItemStack> result, int want);

        LookoutRunner.Objective craftTable(String what, Predicate<ItemStack> result, int want);

        LookoutRunner.Objective smelt(String what, Predicate<ItemStack> input, Predicate<ItemStack> output, int want);

        boolean tableNear();

        /** O tempo do jogo (ticks). */
        long now();

        boolean furnaceNear();

        /** Viu minério de carvão por perto (vale a pena minerar pra queimar). */
        boolean coalKnown();

        /** Quanto disso está na fornalha perto (na entrada ou pronto pra tirar). */
        int inFurnace(Predicate<ItemStack> what);

        /** Acha (só acha: anda, olha, cava túnel) um lugar com isso (a lava, a água). */
        LookoutRunner.Objective find(RunSenses.Kind kind, String what);

        /** Lembra de onde tem (uma fonte de água ou de lava que ainda está lá). */
        boolean knows(RunSenses.Kind kind);

        LookoutRunner.Objective fillBucket(boolean lava);

        LookoutRunner.Objective buildPortal();

        LookoutRunner.Objective enterPortal();

        /** Volta pro mundo normal pelo portal do Nether por onde chegou. */
        LookoutRunner.Objective returnPortal();

        /** O portal que ele fez está aceso (nesta dimensão). */
        boolean portalLit();

        /** A moldura de obsidiana do portal está pronta (só falta acender). */
        boolean portalFramed();

        /** Procurou cascalho seco na superfície e não achou (a margem daqui é toda funda): deixa o sílex pra caverna. */
        boolean gravelHopeless();

        boolean inNether();

        /** Está na fortaleza do Nether (viu os tijolos dela aqui perto). */
        boolean atFortress();

        LookoutRunner.Objective goFortress();

        LookoutRunner.Objective huntBlazes(int want);

        /** Caça enderman (a floresta distorcida do Nether, onde eles nascem aos montes) até ter essas pérolas. */
        LookoutRunner.Objective huntEndermen(int want);

        /** Caça ovelha até ter lã pra essas camas (contando as que já tem). */
        LookoutRunner.Objective huntWool(int beds);

        /** Está na sala do portal do End (viu a moldura aqui perto). */
        boolean atEndPortal();

        boolean inEnd();

        /** Joga os olhos, vai pra onde eles apontam e cava até a sala do portal do End. */
        LookoutRunner.Objective findStronghold();

        /** Completa a moldura com os olhos e entra. */
        LookoutRunner.Objective enterEnd();

        /** O dragão deste mundo já morreu. */
        boolean dragonDead();

        /** Espera o dragão pousar e explode as camas na cabeça dele. */
        LookoutRunner.Objective slayDragon();

        /** Entra no portal de saída. */
        LookoutRunner.Objective leaveEnd();
    }

    private final Doer doer;
    private final Map<Thing, Integer> avail = new EnumMap<>(Thing.class);
    /**
     * As metas que ele já conquistou e que ficam conquistadas: a ferramenta que quebrou de tanto usar (o speedrunner não
     * volta pra minerar ferro porque a picareta de ferro quebrou; ter ALGUMA picareta continua obrigatório: a de madeira
     * serve), a fortaleza que ele já achou (correndo atrás de um blaze ele sai de perto dela), as varas de blaze (viram
     * pó pros olhos do Ender).
     */
    private final java.util.EnumSet<Thing> achieved = java.util.EnumSet.noneOf(Thing.class);
    private static final java.util.EnumSet<Thing> KEEP = java.util.EnumSet.of(Thing.STONE_PICK, Thing.STONE_SWORD,
            Thing.IRON_PICK, Thing.IRON_SWORD, Thing.SHIELD, Thing.FORTRESS, Thing.BLAZE_ROD, Thing.PEARL, Thing.EYE,
            Thing.OVERWORLD, Thing.BED, Thing.END, Thing.DRAGON, Thing.FINISH);
    private final List<String> path = new ArrayList<>();
    private String text = "";

    RunPlan(Doer doer) {
        this.doer = doer;
    }

    /** "picareta de ferro > barra de ferro 3 > ferro bruto 3" (o caminho do último plano). */
    String text() {
        return text;
    }

    /** O próximo passo pra primeira meta que falta (null = a etapa está pronta). */
    @Nullable
    LookoutRunner.Objective next() {
        for (int i = 0; i < GOALS.length; i++) {
            Thing goal = GOALS[i];
            if (achieved.contains(goal) || owned(goal) || !needed(i)) continue;
            LookoutRunner.Objective pick = freshPick(goal);
            if (pick != null) return pick;
            snapshot();
            path.clear();
            path.add(goal.label);
            LookoutRunner.Objective o = produce(goal, goalCount(goal));
            text = String.join(" > ", path);
            if (o != null) return o;
        }
        text = "pronto: " + GOALS[GOALS.length - 1].label;
        return null;
    }

    /** Quantos blocos as picaretas (de pedra ou melhor) ainda aguentam pra ele entrar no Nether (uma nova: 131). */
    private static final int NETHER_PICK_LIFE = 140;

    /**
     * Outra picareta de pedra com o que já tem no bolso (3 pedras, 2 gravetos, a mesa): quando a dele quebrou, ou antes de
     * fazer o portal e de sair pra fortaleza do End, se a que tem está no fim. O speedrunner não entra no Nether com a picareta gasta. (Na corrida
     * inteira ela quebrou no mundo normal e ele entrou lá só com a de madeira, com 40 pedras no bolso; no teste da
     * fortaleza ela quebrou no meio do túnel e ele seguiu no soco, 4 s por bloco.) null = não precisa ou não dá.
     */
    @Nullable
    private LookoutRunner.Objective freshPick(Thing goal) {
        if (!achieved.contains(Thing.STONE_PICK) || doer.now() < noPickUntil) return null; // ainda no começo: a árvore cuida
        // antes de sair pra fortaleza do End ele se prepara de verdade, indo buscar o que faltar (na corrida inteira ele voltou
        // do Nether só com a de madeira, ela quebrou na descida e ele cavou o resto no soco, 7 s por bloco)
        boolean pack = goal == Thing.STRONGHOLD && !onTheWay;
        if (pickLife() >= (pack || goal == Thing.PORTAL ? NETHER_PICK_LIFE : 1) || !pack && !pickInPocket()) return null;
        snapshot();
        path.clear();
        path.add("outra picareta");
        int have = doer.items().count(exact(Items.STONE_PICKAXE));
        LookoutRunner.Objective o;
        if ((o = needTable()) == null && (o = produce(Thing.COBBLE, 3)) == null && (o = produce(Thing.STICK, 2)) == null) {
            o = doer.craftTable("outra picareta de pedra", exact(Items.STONE_PICKAXE), have + 1);
        }
        text = String.join(" > ", path);
        return o;
    }

    /** Até quando não adianta tentar outra picareta (não teve lugar pra mesa). */
    private long noPickUntil;

    /** Já saiu pra fortaleza do End (dali em diante, outra picareta só com o que tem no bolso: não volta pra buscar madeira). */
    private boolean onTheWay;

    void noPickUntil(long t) {
        noPickUntil = t;
    }

    /** Quantos blocos as picaretas de pedra ou melhor ainda quebram. */
    private int pickLife() {
        int life = 0;
        for (ItemStack s : doer.items().items) {
            if (!s.isEmpty() && item(Thing.STONE_PICK).test(s)) life += s.getMaxDamage() - s.getDamageValue();
        }
        return life;
    }

    /** Dá pra fazer uma picareta de pedra agora, sem sair pra buscar nada. */
    boolean pickInPocket() {
        RunInventory in = doer.items();
        int planks = in.count(item(Thing.PLANKS)) + 4 * in.count(item(Thing.LOG));
        if (!doer.tableNear() && in.count(item(Thing.TABLE)) == 0) planks -= 4;
        if (in.count(item(Thing.STICK)) < 2) planks -= 2;
        return planks >= 0 && in.count(item(Thing.COBBLE)) >= 3;
    }

    /**
     * Quantos a meta pede (1 pra quase tudo). As pérolas: as que faltam pros olhos (com 2 pérolas na mão ele parava de
     * caçar pra fazer 1 olho, e assim por diante; o speedrunner junta todas e faz os olhos de uma vez).
     */
    private int goalCount(Thing goal) {
        return switch (goal) {
            case PEARL -> Math.max(1, EYES - doer.items().count(item(Thing.EYE)));
            case EYE -> EYES;
            case BLAZE_ROD -> RODS;
            case BED -> BEDS;
            default -> 1;
        };
    }

    /** O que falta ("picareta de ferro, balde, espada de ferro, escudo"). */
    String missing() {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < GOALS.length; i++) {
            if (!achieved.contains(GOALS[i]) && !owned(GOALS[i]) && needed(i)) out.add(GOALS[i].label);
        }
        return out.isEmpty() ? "nada" : String.join(", ", out);
    }

    /**
     * Em que etapa ele está: 1 (ferro), 2 (portal), 3 (fortaleza e blazes), 4 (pérolas, olhos, a volta e as camas),
     * 5 (a fortaleza do End e entrar nele), 6 (o dragão); 7 = fez tudo o que sabe.
     */
    int stage() {
        for (int i = 0; i < GOALS.length; i++) {
            if (!achieved.contains(GOALS[i]) && !owned(GOALS[i]) && needed(i)) {
                return i < STAGE2 ? 1 : i < STAGE3 ? 2 : i < STAGE4 ? 3 : i < STAGE5 ? 4 : i < STAGE6 ? 5 : 6;
            }
        }
        return 7;
    }

    /**
     * Essa meta ainda importa? No Nether, as do mundo normal não (sem árvore lá: se o escudo quebrar, segue sem); com o
     * portal aceso, o que era só pra fazer o portal (balde de água, isqueiro) também não.
     */
    private boolean needed(int i) {
        if (achieved.contains(Thing.FINISH)) return false; // zerou: não recomeça
        if (doer.inEnd()) return i >= STAGE6 - 1; // não tem volta
        if (doer.inNether()) return i >= STAGE3 - 1; // o Nether e o que vem depois
        // de volta com os olhos do Ender: o Nether ficou pra trás (o portal aceso aqui não chama ele de volta pra lá)
        if (achieved.contains(Thing.EYE)) return i >= STAGE4;
        if (doer.portalLit()) return i >= STAGE3 - 2; // o portal aceso: entrar (e o resto do Nether)
        return true;
    }

    // ------------------------------------------------------------------ o que ele tem

    static Predicate<ItemStack> item(Thing t) {
        return switch (t) {
            case LOG -> s -> s.is(ItemTags.LOGS);
            case PLANKS -> s -> s.is(ItemTags.PLANKS);
            case STICK -> s -> s.is(Items.STICK);
            case TABLE -> s -> s.is(Items.CRAFTING_TABLE);
            case COBBLE -> s -> s.is(ItemTags.STONE_TOOL_MATERIALS);
            case FURNACE -> s -> s.is(Items.FURNACE);
            case COAL -> s -> s.is(Items.COAL) || s.is(Items.CHARCOAL);
            case RAW_IRON -> s -> s.is(Items.RAW_IRON);
            case IRON -> s -> s.is(Items.IRON_INGOT);
            case WOOD_PICK -> tool(PickaxeItem.class, Tiers.WOOD);
            case STONE_PICK -> tool(PickaxeItem.class, Tiers.STONE);
            case IRON_PICK -> tool(PickaxeItem.class, Tiers.IRON);
            case STONE_SWORD -> tool(SwordItem.class, Tiers.STONE);
            case IRON_SWORD -> tool(SwordItem.class, Tiers.IRON);
            case SHIELD -> s -> s.is(Items.SHIELD);
            case BUCKET, BUCKET2 -> s -> s.is(Items.BUCKET) || s.is(Items.WATER_BUCKET) || s.is(Items.LAVA_BUCKET);
            case FLINT -> s -> s.is(Items.FLINT);
            case FLINT_STEEL -> s -> s.is(Items.FLINT_AND_STEEL);
            case WATER_BUCKET -> s -> s.is(Items.WATER_BUCKET);
            case PORTAL, NETHER, FORTRESS, OVERWORLD, STRONGHOLD, END, DRAGON, FINISH -> s -> false;
            case BLAZE_ROD -> s -> s.is(Items.BLAZE_ROD);
            case PEARL -> s -> s.is(Items.ENDER_PEARL);
            case POWDER -> s -> s.is(Items.BLAZE_POWDER);
            case EYE -> s -> s.is(Items.ENDER_EYE);
            case WOOL -> s -> s.is(ItemTags.WOOL);
            case BED -> s -> s.is(ItemTags.BEDS);
        };
    }

    /** A ferramenta desse tipo, desse nível ou melhor (a de diamante serve onde pede a de pedra). */
    private static Predicate<ItemStack> tool(Class<? extends Item> kind, Tiers min) {
        return s -> kind.isInstance(s.getItem()) && s.getItem() instanceof TieredItem ti
                && ti.getTier().getLevel() >= min.getLevel() && (ti.getTier() != Tiers.GOLD || min == Tiers.WOOD);
    }

    /** A ferramenta exata (o que a receita faz). */
    private static Predicate<ItemStack> exact(Item it) {
        return s -> s.is(it);
    }

    /** Ainda no começo (a etapa 1: o escudo não saiu): junta madeira e pedra em quantidade. */
    boolean early() {
        return !achieved.contains(Thing.SHIELD) && !owned(Thing.SHIELD);
    }

    /** O que já conquistou (pra salvar na criatura). */
    int[] done() {
        return achieved.stream().mapToInt(Enum::ordinal).toArray();
    }

    /** TESTE: as metas das etapas antes desta ficam conquistadas (o teste que começa no meio do jogo). */
    void doneUpTo(int stage) {
        int end = stage <= 2 ? STAGE2 : stage == 3 ? STAGE3 : stage == 4 ? STAGE4 : stage == 5 ? STAGE5 : stage == 6 ? STAGE6 : GOALS.length;
        for (int i = 0; i < end; i++) achieved.add(GOALS[i]);
    }

    void loadDone(int[] ords) {
        for (int o : ords) if (o >= 0 && o < Thing.values().length) achieved.add(Thing.values()[o]);
    }

    private boolean owned(Thing t) {
        boolean has = has(t);
        if (has && KEEP.contains(t)) achieved.add(t);
        return has;
    }

    private boolean has(Thing t) {
        return switch (t) {
            case BUCKET2 -> doer.items().count(item(t)) >= 2;
            case PORTAL -> doer.portalLit() || doer.inNether();
            case NETHER -> doer.inNether();
            case FORTRESS -> doer.atFortress();
            case BLAZE_ROD -> doer.items().count(item(t)) >= RODS;
            // as pérolas que já viraram olho contam
            case PEARL -> doer.items().count(item(t)) + doer.items().count(item(Thing.EYE)) >= EYES;
            case EYE -> doer.items().count(item(t)) >= EYES;
            case OVERWORLD -> !doer.inNether() && achieved.contains(Thing.EYE);
            case BED -> doer.items().count(item(t)) >= BEDS;
            case STRONGHOLD -> doer.atEndPortal();
            case END -> doer.inEnd();
            case DRAGON -> doer.inEnd() && doer.dragonDead();
            case FINISH -> achieved.contains(Thing.DRAGON) && !doer.inEnd();
            default -> doer.items().count(item(t)) > 0;
        };
    }

    private void snapshot() {
        avail.clear();
        for (Thing t : Thing.values()) avail.put(t, doer.items().count(item(t)));
        // o primeiro balde é o da meta "balde"; o segundo é o outro
        avail.put(Thing.BUCKET2, Math.max(0, avail.get(Thing.BUCKET2) - 1));
        // o ferro que já está na fornalha (fundindo, ou pronto pra tirar) conta: a fundição só não acabou (a fogueira
        // apagou, o vigia largou): ele volta lá e termina, em vez de descer pra minerar tudo de novo
        avail.put(Thing.RAW_IRON, avail.get(Thing.RAW_IRON) + doer.inFurnace(item(Thing.RAW_IRON)) + doer.inFurnace(item(Thing.IRON)));
    }

    // ------------------------------------------------------------------ a árvore

    /**
     * Precisa de n disso (além do que já foi reservado nesta conta): se tem, reserva; se não, desce até o primeiro passo
     * que dá pra fazer. null = já tem (reservado).
     */
    @Nullable
    private LookoutRunner.Objective produce(Thing t, int n) {
        int have = avail.getOrDefault(t, 0);
        if (have >= n) {
            avail.put(t, have - n);
            return null;
        }
        int missing = n - have;
        avail.put(t, 0);
        if (path.size() < 7 && (path.isEmpty() || !path.get(path.size() - 1).startsWith(t.label))) {
            path.add(t.label + (missing > 1 ? " " + missing : ""));
        }
        int want = doer.items().count(item(t)) + missing;
        LookoutRunner.Objective o;
        switch (t) {
            case LOG: // já que vai cortar árvore, corta o bastante pra etapa (mesa, gravetos, escudo, combustível); depois da
                // etapa 1, só o que precisa (as tábuas das camas são 4 troncos, não 8)
                return doer.gather(RunSenses.Kind.LOG, "madeira", item(t), early() ? Math.max(want, LOG_BULK) : want);
            case PLANKS: {
                if ((o = produce(Thing.LOG, ceil(missing, 4))) != null) return o;
                // no começo, as tábuas da mesa, da picareta e dos gravetos de uma vez (antes fazia 4, a mesa, e depois
                // abria o inventário de novo pra fazer mais: LM 17/12, "ele pensa demais parado")
                int bulk = owned(Thing.WOOD_PICK) || achieved.contains(Thing.WOOD_PICK) ? 0 : 9;
                int can = doer.items().count(item(Thing.LOG)) * 4 + doer.items().count(item(t));
                return doer.craftHands("tábuas", item(t), Math.max(want, Math.min(bulk, can)));
            }
            case STICK:
                if ((o = produce(Thing.PLANKS, ceil(missing, 4) * 2)) != null) return o;
                return doer.craftHands("gravetos", item(t), want);
            case TABLE:
                if ((o = produce(Thing.PLANKS, 4)) != null) return o;
                return doer.craftHands("a mesa de trabalho", item(t), want);
            case WOOD_PICK:
                // sem picareta nenhuma (a de pedra quebrou de tanto cavar) e com pedra no bolso: faz logo a de pedra
                if (avail.getOrDefault(Thing.COBBLE, 0) >= 3 && achieved.contains(Thing.STONE_PICK)) {
                    if ((o = needTable()) != null || (o = produce(Thing.COBBLE, 3)) != null || (o = produce(Thing.STICK, 2)) != null) {
                        return o;
                    }
                    return doer.craftTable("a picareta de pedra", exact(Items.STONE_PICKAXE), 1);
                }
                if ((o = needTable()) != null || (o = produce(Thing.PLANKS, 3)) != null || (o = produce(Thing.STICK, 2)) != null) {
                    return o;
                }
                return doer.craftTable("a picareta de madeira", exact(Items.WOODEN_PICKAXE), 1);
            case COBBLE: // já que vai quebrar pedra, quebra o da etapa (picareta, espada, fornalha)
                if ((o = needTool(Thing.WOOD_PICK)) != null) return o;
                return doer.gather(RunSenses.Kind.STONE, "pedra", item(t), Math.max(want, COBBLE_BULK));
            case STONE_PICK:
                if ((o = needTable()) != null || (o = produce(Thing.COBBLE, 3)) != null || (o = produce(Thing.STICK, 2)) != null) {
                    return o;
                }
                return doer.craftTable("a picareta de pedra", exact(Items.STONE_PICKAXE), 1);
            case STONE_SWORD:
                if ((o = needTable()) != null || (o = produce(Thing.COBBLE, 2)) != null || (o = produce(Thing.STICK, 1)) != null) {
                    return o;
                }
                return doer.craftTable("a espada de pedra", exact(Items.STONE_SWORD), 1);
            case FURNACE:
                if ((o = needTable()) != null || (o = produce(Thing.COBBLE, 8)) != null) return o;
                return doer.craftTable("a fornalha", item(t), want);
            case COAL:
                if ((o = needTool(Thing.WOOD_PICK)) != null) return o;
                return doer.gather(RunSenses.Kind.COAL, "carvão", item(t), want);
            case RAW_IRON:
                if ((o = needTool(Thing.STONE_PICK)) != null) return o;
                return doer.gather(RunSenses.Kind.IRON, "ferro", item(t), want);
            case IRON: {
                // funde o ferro da etapa inteira de uma vez (o jogador não volta na fornalha pra cada ferramenta); a
                // fornalha e o combustível ele prepara antes de descer pra minerar (lá embaixo não tem árvore)
                int batch = Math.max(missing, IRON_TOTAL - ironUsedSoFar());
                if ((o = needFuel(batch)) != null || (o = needFurnace()) != null) return o;
                if ((o = produce(Thing.RAW_IRON, batch)) != null) return o;
                return doer.smelt("ferro", item(Thing.RAW_IRON), item(t), doer.items().count(item(t)) + batch);
            }
            case IRON_PICK:
                if ((o = needTable()) != null || (o = produce(Thing.IRON, 3)) != null || (o = produce(Thing.STICK, 2)) != null) {
                    return o;
                }
                return doer.craftTable("a picareta de ferro", exact(Items.IRON_PICKAXE), 1);
            case IRON_SWORD:
                if ((o = needTable()) != null || (o = produce(Thing.IRON, 2)) != null || (o = produce(Thing.STICK, 1)) != null) {
                    return o;
                }
                return doer.craftTable("a espada de ferro", exact(Items.IRON_SWORD), 1);
            case SHIELD:
                if ((o = needTable()) != null || (o = produce(Thing.IRON, 1)) != null || (o = produce(Thing.PLANKS, 6)) != null) {
                    return o;
                }
                return doer.craftTable("o escudo", item(t), 1);
            case BUCKET:
                if ((o = needTable()) != null || (o = produce(Thing.IRON, 3)) != null) return o;
                return doer.craftTable("o balde", exact(Items.BUCKET), 1);
            case BUCKET2: // um pra água, outro pra lava (o portal de balde)
                if ((o = needTable()) != null || (o = produce(Thing.IRON, 3)) != null) return o;
                return doer.craftTable("o segundo balde", exact(Items.BUCKET), doer.items().count(exact(Items.BUCKET)) + 1);
            case FLINT: // cascalho: quebra até cair um sílex (o cascalho que cai ele põe no chão e quebra de novo)
                return doer.gather(RunSenses.Kind.GRAVEL, "sílex", item(t), want);
            case FLINT_STEEL:
                if ((o = produce(Thing.IRON, 1)) != null) return o;
                // sem sílex e sem cascalho à vista: a água primeiro (o speedrunner acha o cascalho na margem do rio e do lago,
                // onde enche o balde; cavando túnel às cegas atrás de cascalho ele levou mais de 3 min no teste)
                if (doer.items().count(item(Thing.FLINT)) == 0 && !doer.knows(RunSenses.Kind.GRAVEL) && !doer.inNether()
                        && !owned(Thing.WATER_BUCKET) && doer.items().count(exact(Items.BUCKET)) > 0
                        && (o = produce(Thing.WATER_BUCKET, 1)) != null) {
                    return o;
                }
                // a margem daqui não tem cascalho seco: o isqueiro fica pra depois (a lava e a moldura primeiro; na caverna
                // indo pra lava tem cascalho, e ele volta pra cá assim que vê um, ou quando a moldura ficar pronta)
                if (doer.items().count(item(Thing.FLINT)) == 0 && !doer.knows(RunSenses.Kind.GRAVEL) && doer.gravelHopeless()
                        && !doer.portalFramed()) {
                    return null;
                }
                if ((o = produce(Thing.FLINT, 1)) != null) return o;
                return doer.craftHands("o isqueiro", item(t), 1);
            case WATER_BUCKET:
                if (doer.items().count(exact(Items.BUCKET)) == 0 && (o = produce(Thing.BUCKET, 1)) != null) return o;
                if (!doer.knows(RunSenses.Kind.WATER)) return doer.find(RunSenses.Kind.WATER, "água");
                return doer.fillBucket(false);
            case PORTAL:
                if (!doer.knows(RunSenses.Kind.LAVA)) return doer.find(RunSenses.Kind.LAVA, "lava");
                return doer.buildPortal();
            case NETHER:
                if (!owned(Thing.PORTAL) && (o = produce(Thing.PORTAL, 1)) != null) return o;
                return doer.enterPortal();
            case FORTRESS:
                return doer.goFortress();
            case BLAZE_ROD: // na fortaleza: os blazes nascem nela (e na gaiola de blaze dela)
                if (!owned(Thing.FORTRESS) && !achieved.contains(Thing.FORTRESS)) return doer.goFortress();
                return doer.huntBlazes(RODS);
            case STRONGHOLD:
                onTheWay = true;
                return doer.findStronghold();
            case END:
                return doer.enterEnd();
            case DRAGON:
                return doer.slayDragon();
            case FINISH:
                return doer.leaveEnd();
            case PEARL: // o enderman solta 0 ou 1 pérola: caça até ter as do plano
                return doer.huntEndermen(EYES - doer.items().count(item(Thing.EYE)));
            case POWDER: // 1 vara = 2 pós
                if ((o = produce(Thing.BLAZE_ROD, ceil(missing, 2))) != null) return o;
                return doer.craftHands("pó de blaze", item(t), want);
            case EYE: // pó de blaze + pérola (nas mãos)
                if ((o = produce(Thing.PEARL, missing)) != null || (o = produce(Thing.POWDER, missing)) != null) return o;
                return doer.craftHands("os olhos do Ender", item(t), want);
            case OVERWORLD: // pelo portal do Nether por onde chegou (o jogo liga com o do mundo normal)
                return doer.returnPortal();
            case BED: { // a lã primeiro (as ovelhas), depois as tábuas e a mesa, e as camas de uma vez
                int beds = doer.items().count(item(t)) + missing;
                if (woolSets() < missing) return doer.huntWool(beds);
                // (e as 2 dos gravetos da picareta nova, se a dele está no fim: a árvore é a mesma)
                int spare = pickLife() < NETHER_PICK_LIFE ? 2 : 0;
                if ((o = produce(Thing.PLANKS, 3 * missing + spare)) != null || (o = needTable()) != null) return o;
                return doer.craftTable("as camas", item(t), want);
            }
            default:
                return null;
        }
    }

    /**
     * Enquanto a fornalha trabalha (13 barras = 2 min): um passo de outra meta que não depende do que está fundindo, como
     * o speedrunner faz (põe o ferro e vai buscar o sílex do isqueiro). null = nada pra adiantar.
     */
    @Nullable
    LookoutRunner.Objective sideJob() {
        if (doer.inNether() || doer.portalLit()) return null;
        if (!achieved.contains(Thing.FLINT_STEEL) && !owned(Thing.FLINT_STEEL) && doer.items().count(item(Thing.FLINT)) == 0) {
            return doer.gather(RunSenses.Kind.GRAVEL, "sílex", item(Thing.FLINT), 1);
        }
        return null;
    }

    /** Falta lã pras camas (a ovelha que passa perto vale a pena, desde o começo: o speedrunner junta de passagem). */
    boolean wantsWool() {
        return !achieved.contains(Thing.BED) && doer.items().count(item(Thing.BED)) + woolSets() < BEDS;
    }

    /** Quantas camas dá pra fazer com a lã que ele tem (3 da mesma cor por cama: a ovelha preta não junta com a branca). */
    int woolSets() {
        Map<Item, Integer> by = new java.util.HashMap<>();
        for (ItemStack s : doer.items().items) if (!s.isEmpty() && s.is(ItemTags.WOOL)) by.merge(s.getItem(), s.getCount(), Integer::sum);
        int n = 0;
        for (int c : by.values()) n += c / 3;
        return n;
    }

    /** As barras que as metas já feitas gastaram (pra fundir só o que ainda falta da etapa). */
    private int ironUsedSoFar() {
        int used = 0;
        if (owned(Thing.IRON_PICK) || achieved.contains(Thing.IRON_PICK)) used += 3;
        used += 3 * Math.min(2, doer.items().count(item(Thing.BUCKET)));
        if (owned(Thing.IRON_SWORD) || achieved.contains(Thing.IRON_SWORD)) used += 2;
        if (owned(Thing.SHIELD) || achieved.contains(Thing.SHIELD)) used += 1;
        if (owned(Thing.FLINT_STEEL)) used += 1;
        return used + doer.items().count(item(Thing.IRON));
    }

    @Nullable
    private LookoutRunner.Objective needTable() {
        if (doer.tableNear()) return null;
        return produce(Thing.TABLE, 1);
    }

    @Nullable
    private LookoutRunner.Objective needFurnace() {
        if (doer.furnaceNear()) return null;
        return produce(Thing.FURNACE, 1);
    }

    /**
     * Precisa ter essa ferramenta AGORA (pra quebrar e o bloco cair: o ferro só cai com picareta de pedra ou melhor). A
     * conquistada que quebrou de tanto usar não vale aqui: no teste a de pedra quebrou cavando e ele minerava ferro com a
     * de madeira, sem cair nada, pra sempre. Faz outra (pedra no bolso ele tem de sobra).
     */
    @Nullable
    private LookoutRunner.Objective needTool(Thing tool) {
        if (doer.items().count(item(tool)) > 0) {
            owned(tool);
            return null;
        }
        return switch (tool) {
            case STONE_PICK -> {
                LookoutRunner.Objective o;
                if ((o = needTable()) != null || (o = produce(Thing.COBBLE, 3)) != null || (o = produce(Thing.STICK, 2)) != null) {
                    yield o;
                }
                yield doer.craftTable("outra picareta de pedra", exact(Items.STONE_PICKAXE), 1);
            }
            default -> produce(tool, 1);
        };
    }

    /**
     * Combustível pra fundir n coisas: carvão (1 pra 8) se tem ou se viu minério de carvão perto; senão tábua (1 pra 1,5),
     * como o jogador no começo.
     */
    @Nullable
    private LookoutRunner.Objective needFuel(int n) {
        int coal = ceil(n, 8);
        if (avail.getOrDefault(Thing.COAL, 0) >= coal) {
            avail.put(Thing.COAL, avail.get(Thing.COAL) - coal);
            return null;
        }
        if (avail.getOrDefault(Thing.COAL, 0) == 0 && doer.coalKnown()) return produce(Thing.COAL, coal);
        int planks = (int) Math.ceil(n / 1.5D) - avail.getOrDefault(Thing.COAL, 0) * 5;
        // a madeira que queima não pode ser a do escudo (lá embaixo não tem árvore): já separa as tábuas dele
        int keep = owned(Thing.SHIELD) ? 0 : 6;
        return produce(Thing.PLANKS, Math.max(1, planks) + keep);
    }

    private static int ceil(int a, int b) {
        return (a + b - 1) / b;
    }
}
