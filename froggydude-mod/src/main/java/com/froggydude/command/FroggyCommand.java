/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.command;

import com.froggydude.brain.FroggyBrain;
import com.froggydude.brain.PlayerMemory;
import com.froggydude.brain.Strategy;
import com.froggydude.brain.Style;
import com.froggydude.config.AiLevel;
import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.world.AntiCheat;
import com.froggydude.world.FroggyKeeper;
import com.froggydude.world.FroggyWorldData;
import com.froggydude.world.Manhunt;
import com.froggydude.world.ManhuntMode;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;

/**
 * /froggydude. Começar/parar o manhunt, ver o info e o cérebro vale no mundo de
 * um jogador mesmo sem cheats (começar a caçada não é trapaça); o resto precisa
 * de OP/cheats. Os textos são em português: é ferramenta de quem joga/testa o mod.
 */
public final class FroggyCommand {

    private FroggyCommand() {
    }

    /** OP / cheats ligados. */
    private static boolean admin(CommandSourceStack s) {
        return s.hasPermission(2);
    }

    /**
     * (v0.7.42) Quem mexe no anti-trapaça: o console do servidor, ou o mundo de teste ("-dev"). Um jogador com
     * "Permitir trapaças" não desliga o "Trapaças? Não" nem se perdoa (senão um comando desfazia a escolha do mundo).
     */
    private static boolean warden(CommandSourceStack s) {
        return s.hasPermission(2) && (!(s.getEntity() instanceof ServerPlayer) || FroggyWorldData.isDev(s.getServer()));
    }

    /** Quem joga: OP, ou o dono do mundo de um jogador só. */
    private static boolean player(CommandSourceStack s) {
        return s.hasPermission(2) || s.getServer().isSingleplayer();
    }

    /** Essa pessoa consegue usar o /froggydude? (o aviso do tutorial só vai pra quem consegue) */
    public static boolean canUse(ServerPlayer p) {
        return player(p.createCommandSourceStack());
    }

    /** O manhunt de sobreviver X dias, em português e em inglês (a página do CurseForge é em inglês). */
    private static LiteralArgumentBuilder<CommandSourceStack> survival(String name, String days) {
        return Commands.literal(name)
                .executes(c -> manhunt(c.getSource(), ManhuntMode.SOBREVIVENCIA, FroggyConfig.get(FroggyConfig.MANHUNT_DIAS)))
                .then(Commands.argument(days, IntegerArgumentType.integer(1, 100))
                        .executes(c -> manhunt(c.getSource(), ManhuntMode.SOBREVIVENCIA, IntegerArgumentType.getInteger(c, days))));
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("froggydude").requires(FroggyCommand::player)
                .then(Commands.literal("invocar").requires(FroggyCommand::admin).executes(c -> summon(c.getSource())))
                .then(Commands.literal("info").executes(c -> info(c.getSource())))
                .then(versus())
                .then(lookoutRun())
                .then(Commands.literal("pensamento").requires(FroggyCommand::admin).executes(c -> thought(c.getSource())))
                .then(Commands.literal("diretorvoz").requires(FroggyCommand::admin).executes(c -> voiceDirector(c.getSource())))
                .then(ai())
                .then(invasion())
                .then(director())
                .then(Commands.literal("manhunt")
                        .then(Commands.literal("speedrun")
                                .executes(c -> manhunt(c.getSource(), ManhuntMode.SPEEDRUN, 0)))
                        .then(survival("sobrevivencia", "dias"))
                        .then(survival("survival", "days"))
                        .then(Commands.literal("iniciar")
                                .executes(c -> manhunt(c.getSource(), FroggyConfig.get(FroggyConfig.MANHUNT_MODO),
                                        FroggyConfig.get(FroggyConfig.MANHUNT_DIAS))))
                        .then(Commands.literal("parar").executes(c -> stopManhunt(c.getSource()))))
                .then(Commands.literal("fase2").requires(FroggyCommand::admin).executes(c -> phase2(c.getSource())))
                .then(Commands.literal("raiva2").requires(FroggyCommand::admin).executes(c -> rage2(c.getSource())))
                .then(Commands.literal("emboscada").requires(FroggyCommand::admin).executes(c -> ambush(c.getSource())))
                .then(Commands.literal("cortacaminho").requires(FroggyCommand::admin).executes(c -> cutoff(c.getSource())))
                .then(Commands.literal("travar").requires(FroggyCommand::admin).executes(c -> freeze(c.getSource())))
                // (v0.7.62) a raiva do céu agora, contra quem mandou (como se tivesse matado ele)
                .then(Commands.literal("ceu").requires(FroggyCommand::admin).executes(c -> skyRage(c.getSource())))
                // (v0.7.58) o jumpscare sem saída: mostra se o lugar conta como beco; "forcar" = o próximo sem intervalo
                .then(Commands.literal("semsaida").requires(FroggyCommand::admin).executes(c -> noEscape(c.getSource(), false))
                        .then(Commands.literal("forcar").executes(c -> noEscape(c.getSource(), true))))
                .then(Commands.literal("irritar").requires(FroggyCommand::admin).executes(c -> irk(c.getSource())))
                .then(Commands.literal("susto").requires(FroggyCommand::admin).executes(c -> jumpscare(c.getSource())))
                // (v0.7.35) o renascer com a língua agora (sem ter que matar ele e torcer pros 35%)
                .then(Commands.literal("renascer").requires(FroggyCommand::admin).executes(c -> revive(c.getSource(), false))
                        .then(Commands.literal("explosao").executes(c -> revive(c.getSource(), true))))
                .then(Commands.literal("ragdoll").requires(FroggyCommand::admin).executes(c -> ragdoll(c.getSource())))
                .then(Commands.literal("cabeca").requires(FroggyCommand::admin).executes(c -> headGrab(c.getSource())))
                // (v0.7.42) a IA dinâmica: ver e mexer nas vontades (pra testar sem esperar a fome subir)
                .then(Commands.literal("vontades").requires(FroggyCommand::admin).executes(c -> drives(c.getSource())))
                .then(Commands.literal("vontade").requires(FroggyCommand::admin)
                        .then(Commands.argument("qual", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(
                                        new String[]{"fome", "raiva", "tedio"}, b))
                                .then(Commands.argument("valor", IntegerArgumentType.integer(0, 100))
                                        .executes(c -> setDrive(c.getSource(),
                                                StringArgumentType.getString(c, "qual"),
                                                IntegerArgumentType.getInteger(c, "valor"))))))
                // (v0.7.42) o anti-trapaça do mundo: ver, ligar/desligar e perdoar quem foi pego
                .then(Commands.literal("trapacas").requires(FroggyCommand::admin)
                        .executes(c -> cheats(c.getSource()))
                        .then(Commands.literal("sim").requires(FroggyCommand::warden).executes(c -> setCheats(c.getSource(), true)))
                        .then(Commands.literal("nao").requires(FroggyCommand::warden).executes(c -> setCheats(c.getSource(), false))))
                .then(Commands.literal("perdoar").requires(FroggyCommand::warden)
                        .then(Commands.argument("jogador", GameProfileArgument.gameProfile())
                                .executes(c -> {
                                    int n = 0;
                                    for (GameProfile gp : GameProfileArgument.getGameProfiles(c, "jogador")) {
                                        if (AntiCheat.pardon(c.getSource().getServer(), gp.getId())) n++;
                                    }
                                    int count = n;
                                    c.getSource().sendSuccess(() -> t("pardoned", count), true);
                                    return n;
                                })))
                // jeito de jogador, pra testar sem ter que morrer 3 vezes
                .then(Commands.literal("zombar").requires(FroggyCommand::admin).executes(c -> mock(c.getSource())))
                .then(Commands.literal("dancar").requires(FroggyCommand::admin).executes(c -> dance(c.getSource())))
                .then(Commands.literal("golpefinal").requires(FroggyCommand::admin).executes(c -> finisher(c.getSource())))
                .then(Commands.literal("cerebro")
                        .executes(c -> brain(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("jogador", EntityArgument.player()).requires(FroggyCommand::admin)
                                .executes(c -> brain(c.getSource(), EntityArgument.getPlayer(c, "jogador")))))
                .then(Commands.literal("esquecer").requires(FroggyCommand::admin)
                        .then(Commands.argument("jogador", GameProfileArgument.gameProfile())
                                .executes(c -> {
                                    int n = 0;
                                    FroggyWorldData data = FroggyWorldData.get(c.getSource().getServer());
                                    for (GameProfile gp : GameProfileArgument.getGameProfiles(c, "jogador")) {
                                        data.brain.forget(gp.getId());
                                        n++;
                                    }
                                    data.setDirty();
                                    int count = n;
                                    c.getSource().sendSuccess(() -> t("forgot", count), true);
                                    return n;
                                })))
                .then(study())
                .then(Commands.literal("falas").requires(FroggyCommand::admin).then(Commands.literal("reiniciar").executes(c -> {
                    FroggyWorldData data = FroggyWorldData.get(c.getSource().getServer());
                    data.voice.load(new net.minecraft.nbt.CompoundTag());
                    data.setDirty();
                    c.getSource().sendSuccess(() -> t("lines_reset"), true);
                    return 1;
                }))));
    }

    /**
     * /froggydude estudo: o que ele sabe da tua rotina (IA Real, v0.6). Pra testar:
     * "lugar <tipo>" marca onde tu está como um lugar que tu usa (já na hora de voltar),
     * "tocaia" manda ele esperar lá agora,
     * "massacre" manda ele já pra tua vila (a cama/baú marcados perto de aldeões).
     */
    /** /froggydude invasao [ligar|desligar|agora|reiniciar]: o "Froggy's in your world" (sem nada: como está). */
    private static LiteralArgumentBuilder<CommandSourceStack> invasion() {
        return Commands.literal("invasao").requires(FroggyCommand::admin)
                .executes(c -> {
                    c.getSource().sendSuccess(() -> com.froggydude.world.Invasion.status(c.getSource().getServer()), false);
                    return 1;
                })
                .then(Commands.literal("ligar").executes(c -> toggleInvasion(c.getSource(), true)))
                .then(Commands.literal("desligar").executes(c -> toggleInvasion(c.getSource(), false)))
                .then(Commands.literal("agora").executes(c -> {
                    com.froggydude.world.Invasion.arriveNow(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> t("invasion_now"), true);
                    return 1;
                }))
                .then(Commands.literal("reiniciar").executes(c -> {
                    com.froggydude.world.Invasion.reset(c.getSource().getServer());
                    c.getSource().sendSuccess(() -> t("invasion_reroll"), true);
                    return 1;
                }));
    }

    /**
     * (v0.7.34) /froggydude diretor [fase calma|sinais|vislumbre|caca] [sinal ribbit|sangue|passos|bicho|tocha|porta|placa]:
     * o diretor de tensão do "aparece no teu mundo" (sem nada: em que fase está). Pra testar.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> director() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("diretor").requires(FroggyCommand::admin)
                .executes(c -> {
                    c.getSource().sendSuccess(() -> com.froggydude.world.TensionDirector.status(c.getSource().getServer()), false);
                    return 1;
                });
        LiteralArgumentBuilder<CommandSourceStack> phase = Commands.literal("fase");
        for (String[] e : new String[][]{{"calma", "CALM"}, {"sinais", "SIGNS"}, {"vislumbre", "GLIMPSE"}, {"caca", "HUNT"}}) {
            phase.then(Commands.literal(e[0]).executes(c -> {
                boolean ok = com.froggydude.world.TensionDirector.force(c.getSource().getServer(),
                        com.froggydude.world.TensionDirector.Phase.valueOf(e[1]));
                c.getSource().sendSuccess(() -> ok ? com.froggydude.world.TensionDirector.status(c.getSource().getServer())
                        : t("director_off"), true);
                return ok ? 1 : 0;
            }));
        }
        root.then(phase);
        LiteralArgumentBuilder<CommandSourceStack> sign = Commands.literal("sinal");
        for (String[] e : new String[][]{{"ribbit", "RIBBIT"}, {"sangue", "BLOOD"}, {"passos", "STEPS"}, {"bicho", "EATEN"},
                {"tocha", "TORCH"}, {"porta", "DOOR"}, {"placa", "PLACARD"}}) {
            sign.then(Commands.literal(e[0]).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                boolean ok = com.froggydude.world.TensionDirector.forceSign(c.getSource().getServer(), p,
                        com.froggydude.world.TensionDirector.Sign.valueOf(e[1]));
                c.getSource().sendSuccess(() -> t(ok ? "director_sign" : "director_sign_none"), true);
                return ok ? 1 : 0;
            }));
        }
        root.then(sign);
        return root;
    }

    private static int toggleInvasion(CommandSourceStack src, boolean on) {
        com.froggydude.config.FroggyConfig.setInvasion(on);
        src.sendSuccess(() -> com.froggydude.world.Invasion.status(src.getServer()), true);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> study() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("estudo")
                .executes(c -> showStudy(c.getSource()));
        LiteralArgumentBuilder<CommandSourceStack> place = Commands.literal("lugar").requires(FroggyCommand::admin);
        for (com.froggydude.brain.PreyStudy.Kind kind : com.froggydude.brain.PreyStudy.Kind.values()) {
            String name = switch (kind) {
                case STORAGE -> "bau";
                case BED -> "cama";
                case WORK -> "bancada";
                case MINE -> "mina";
            };
            place.then(Commands.literal(name).executes(c -> markPlace(c.getSource(), kind)));
        }
        root.then(place);
        root.then(Commands.literal("tocaia").requires(FroggyCommand::admin).executes(c -> {
            FroggydudeEntity f = FroggyKeeper.find(c.getSource().getServer());
            if (f == null) {
                c.getSource().sendFailure(t("not_loaded"));
                return 0;
            }
            f.forceStakeout();
            c.getSource().sendSuccess(() -> t("stakeout"), true);
            return 1;
        }));
        root.then(Commands.literal("massacre").requires(FroggyCommand::admin).executes(c -> {
            FroggydudeEntity f = FroggyKeeper.find(c.getSource().getServer());
            if (f == null) {
                c.getSource().sendFailure(t("not_loaded"));
                return 0;
            }
            f.forceMassacre();
            c.getSource().sendSuccess(() -> t("massacre"), true);
            return 1;
        }));
        return root;
    }

    private static int cheats(CommandSourceStack src) {
        byte v = FroggyWorldData.get(src.getServer()).cheats;
        String key = v == AntiCheat.FORBIDDEN ? "cheats_no"
                : v == AntiCheat.ALLOWED ? "cheats_yes" : "cheats_old";
        src.sendSuccess(() -> t(key), false);
        return 1;
    }

    private static int setCheats(CommandSourceStack src, boolean allowed) {
        AntiCheat.set(src.getServer(), allowed);
        src.sendSuccess(() -> t(allowed ? "cheats_yes" : "cheats_no"), true);
        return 1;
    }

    /**
     * (v0.7.102) /froggydude vs lookout3d [chances]: o FroggyDude contra o caçador do mod LookOut3D (só com ele
     * instalado; sem ele o comando existe e explica). "chances" mostra quem vence neste mundo (crossover.DuelOdds).
     */
    private static LiteralArgumentBuilder<CommandSourceStack> versus() {
        return Commands.literal("vs").then(Commands.literal("lookout3d")
                .executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    Component why = com.froggydude.crossover.LookoutDuel.start(p);
                    if (why != null) {
                        c.getSource().sendFailure(why);
                        return 0;
                    }
                    // (v0.7.103) a linha com o mod e o primeiro golpe vem no fim da cena (LookoutDuel.finish)
                    return 1;
                })
                .then(Commands.literal("chances").executes(c -> duelOdds(c.getSource()))));
    }

    /**
     * (v0.7.107) /froggydude lookout zerar|parar|pensamento: o Lookout3D jogando como jogador pra zerar o jogo
     * (crossover.speedrun.LookoutRunner; só com o mod dele). "zerar" pega o mais perto (até 64 blocos) ou chama um.
     * (v0.7.116) "cacada": o FroggyDude caça ele em ondas; "filmar": a câmera de vídeo segue ele (os dois ligam e, de novo,
     * desligam).
     */
    private static LiteralArgumentBuilder<CommandSourceStack> lookoutRun() {
        return Commands.literal("lookout").requires(FroggyCommand::admin)
                .then(Commands.literal("zerar").executes(c -> runStart(c.getSource())))
                .then(Commands.literal("parar").executes(c -> runStop(c.getSource())))
                .then(Commands.literal("pensamento").executes(c -> runThought(c.getSource())))
                .then(Commands.literal("cacada").executes(c -> huntToggle(c.getSource())))
                .then(Commands.literal("escopeta").executes(c -> huntGun(c.getSource())))
                .then(Commands.literal("filmar").executes(c -> filmToggle(c.getSource())));
    }

    /** O que está jogando: o mais perto de quem digitou, senão qualquer um, onde estiver (ele corre longe). */
    @javax.annotation.Nullable
    private static net.minecraft.world.entity.Mob playing(ServerPlayer p) {
        net.minecraft.world.entity.Mob m = nearestLookout(p);
        return m != null && com.froggydude.crossover.speedrun.LookoutRunner.running(m) ? m : com.froggydude.crossover.speedrun.LookoutRunner.anyone();
    }

    private static int huntToggle(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (com.froggydude.crossover.LookoutHunt.on()) {
            com.froggydude.crossover.LookoutHunt.stop();
            src.sendSuccess(() -> t("hunt3d.off"), false);
            return 1;
        }
        if (FroggyWorldData.get(src.getServer()).manhuntActive) { // é um FroggyDude por mundo: ele já está atrás do jogador
            src.sendFailure(t("hunt3d.busy"));
            return 0;
        }
        net.minecraft.world.entity.Mob lookout = playing(p);
        if (lookout == null) {
            src.sendFailure(t("run.none"));
            return 0;
        }
        com.froggydude.crossover.LookoutHunt.start(lookout, 20 * 60);
        src.sendSuccess(() -> t("hunt3d.on"), false);
        return 1;
    }

    /** Ele saca a escopeta no próximo golpe da caçada (pra ver sem esperar a hora). */
    private static int huntGun(CommandSourceStack src) {
        if (!com.froggydude.crossover.LookoutHunt.gunNow()) {
            src.sendFailure(t("hunt3d.nohunt"));
            return 0;
        }
        src.sendSuccess(() -> t("hunt3d.gun"), false);
        return 1;
    }

    private static int filmToggle(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (com.froggydude.crossover.LookoutFilm.filming(p)) {
            com.froggydude.crossover.LookoutFilm.stop(p);
            src.sendSuccess(() -> t("film.off"), false);
            return 1;
        }
        net.minecraft.world.entity.Mob lookout = playing(p);
        if (lookout == null) {
            src.sendFailure(t("run.none"));
            return 0;
        }
        Component why = com.froggydude.crossover.LookoutFilm.start(p, lookout);
        if (why != null) {
            src.sendFailure(why);
            return 0;
        }
        src.sendSuccess(() -> t("film.on"), false);
        return 1;
    }

    @javax.annotation.Nullable
    private static net.minecraft.world.entity.Mob nearestLookout(ServerPlayer p) {
        net.minecraft.world.entity.Mob best = null;
        double bestD = 64D * 64D;
        for (net.minecraft.world.entity.Mob m : p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,
                p.getBoundingBox().inflate(64D), m -> m.isAlive()
                        && com.froggydude.crossover.Lookout3DCompat.candidates().contains(m.getType()))) {
            double d = m.distanceToSqr(p);
            if (d < bestD) {
                best = m;
                bestD = d;
            }
        }
        return best;
    }

    private static int runStart(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!com.froggydude.crossover.Lookout3DCompat.loaded()) {
            src.sendFailure(t("vs.no_mod"));
            return 0;
        }
        net.minecraft.world.entity.Mob lookout = nearestLookout(p);
        if (lookout == null) {
            lookout = com.froggydude.crossover.Lookout3DCompat.create(p.serverLevel());
            if (lookout == null) {
                src.sendFailure(t("vs.no_entity", String.valueOf(com.froggydude.crossover.Lookout3DCompat.modId())));
                return 0;
            }
            net.minecraft.world.phys.Vec3 at = p.position().add(p.getLookAngle().multiply(1D, 0D, 1D).normalize().scale(3D));
            lookout.moveTo(at.x, p.getY(), at.z, p.getYRot() + 180F, 0F);
            lookout.setPersistenceRequired();
            p.serverLevel().addFreshEntity(lookout);
        }
        if (!com.froggydude.crossover.speedrun.LookoutRunner.start(lookout)) {
            src.sendFailure(t("run.already"));
            return 0;
        }
        src.sendSuccess(() -> t("run.started"), false);
        return 1;
    }

    private static int runStop(CommandSourceStack src) throws CommandSyntaxException {
        net.minecraft.world.entity.Mob lookout = playing(src.getPlayerOrException());
        if (lookout == null || !com.froggydude.crossover.speedrun.LookoutRunner.stop(lookout)) {
            src.sendFailure(t("run.none"));
            return 0;
        }
        if (com.froggydude.crossover.LookoutHunt.isPrey(lookout)) com.froggydude.crossover.LookoutHunt.stop();
        src.sendSuccess(() -> t("run.stopped"), false);
        return 1;
    }

    private static int runThought(CommandSourceStack src) throws CommandSyntaxException {
        net.minecraft.world.entity.Mob lookout = playing(src.getPlayerOrException());
        com.froggydude.crossover.speedrun.LookoutRunner r = lookout == null ? null : com.froggydude.crossover.speedrun.LookoutRunner.of(lookout);
        if (r == null) {
            src.sendFailure(t("run.none"));
            return 0;
        }
        src.sendSuccess(() -> t("run.thought", r.thought(), r.inventory()), false);
        src.sendSuccess(() -> t("run.senses", r.perception(), r.remembers()), false);
        return 1;
    }

    private static int duelOdds(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (!com.froggydude.crossover.Lookout3DCompat.loaded()) {
            src.sendFailure(t("vs.no_mod"));
            return 0;
        }
        net.minecraft.server.level.ServerLevel level = p.serverLevel();
        FroggydudeEntity froggy = FroggyKeeper.find(src.getServer());
        boolean tempFroggy = froggy == null;
        if (tempFroggy) froggy = com.froggydude.init.ModEntityTypes.FROGGYDUDE.get().create(level);
        net.minecraft.world.entity.Mob lookout = com.froggydude.crossover.Lookout3DCompat.create(level);
        if (froggy == null || lookout == null) {
            if (tempFroggy && froggy != null) froggy.discard();
            if (lookout != null) lookout.discard();
            src.sendFailure(t("vs.no_entity", String.valueOf(com.froggydude.crossover.Lookout3DCompat.modId())));
            return 0;
        }
        com.froggydude.crossover.DuelOdds o = com.froggydude.crossover.DuelOdds.of(level, froggy, lookout);
        String id = com.froggydude.crossover.Lookout3DCompat.idOf(lookout);
        if (tempFroggy) froggy.discard();
        lookout.discard();
        String f1 = String.format(java.util.Locale.ROOT, "%.0f", o.froggyResist);
        String f2 = String.format(java.util.Locale.ROOT, "%.1f", o.froggyForce);
        String f3 = String.format(java.util.Locale.ROOT, "%.2f", o.froggyLuck);
        String l1 = String.format(java.util.Locale.ROOT, "%.0f", o.lookoutResist);
        String l2 = String.format(java.util.Locale.ROOT, "%.1f", o.lookoutForce);
        String l3 = String.format(java.util.Locale.ROOT, "%.2f", o.lookoutLuck);
        String fh = String.format(java.util.Locale.ROOT, "%.1f", o.froggyHits);
        String lh = String.format(java.util.Locale.ROOT, "%.1f", o.lookoutHits);
        String margin = String.format(java.util.Locale.ROOT, "%.0f%%", o.margin() * 100D);
        src.sendSuccess(() -> t("vs.chances.froggy", f1, f2, f3, fh), false);
        src.sendSuccess(() -> t("vs.chances.lookout", id, l1, l2, l3, lh), false);
        src.sendSuccess(() -> t(o.froggyWins() ? "vs.chances.froggy_wins" : "vs.chances.lookout_wins", margin), false);
        return 1;
    }

    /** (v0.7.28) Resposta do comando no idioma de quem joga (en_us/pt_br: froggydude.cmd.*). */
    private static MutableComponent t(String key, Object... args) {
        return Component.translatable("froggydude.cmd." + key, args);
    }

    private static int showStudy(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        var st = FroggyWorldData.get(src.getServer()).brain.memory(p.getUUID(), p.getScoreboardName()).study;
        long now = p.serverLevel().getGameTime();
        MutableComponent out = t("study.fear", String.format(Locale.ROOT, "%.0f", st.fear(now)),
                String.format(Locale.ROOT, "%.0f", (double) com.froggydude.player.Paranoia.score(p)));
        if (st.places.isEmpty()) out.append("\n").append(t("study.nothing"));
        for (var q : st.places) {
            MutableComponent rhythm = q.gap > 0 ? t("study.rhythm", String.format(Locale.ROOT, "%.0f", q.gap / 20F),
                    String.format(Locale.ROOT, "%.0f%%", q.due(now) * 100F)) : t("study.no_rhythm");
            out.append("\n").append(t(q.roofed ? "study.place_roof" : "study.place", t("study.kind." + q.kind.name().toLowerCase(Locale.ROOT)),
                    q.pos.getX() + " " + q.pos.getY() + " " + q.pos.getZ(), q.visits, rhythm,
                    String.format(Locale.ROOT, "%.1f", q.weight)));
        }
        src.sendSuccess(() -> out, false);
        return 1;
    }

    private static int markPlace(CommandSourceStack src, com.froggydude.brain.PreyStudy.Kind kind) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggyWorldData data = FroggyWorldData.get(src.getServer());
        var st = data.brain.memory(p.getUUID(), p.getScoreboardName()).study;
        long now = p.serverLevel().getGameTime();
        net.minecraft.core.BlockPos at = p.blockPosition();
        st.visit(kind, at, p.level().dimension().location().toString(), now, !p.level().canSeeSky(at.above()));
        // como se ela voltasse ali a cada minuto e já fizesse 2 minutos que saiu
        for (var q : st.places) {
            if (q.kind == kind && q.pos.distSqr(at) <= 16) {
                q.visits = Math.max(q.visits, 3);
                q.gap = 1200F;
                q.last = now - 2400L;
                q.weight = Math.max(q.weight, 4F);
            }
        }
        data.setDirty();
        src.sendSuccess(() -> t("place_marked", kind.name().toLowerCase(Locale.ROOT)), true);
        return 1;
    }

    /** /froggydude ia [min|medio|alto|extra|max|real]: o quanto ele pensa (é escolha de quem joga, não trapaça). */
    private static LiteralArgumentBuilder<CommandSourceStack> ai() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("ia").executes(c -> {
            AiLevel now = FroggyConfig.ai();
            c.getSource().sendSuccess(() -> t("ai_now", Component.translatable(now.key())), false);
            return 1;
        });
        for (AiLevel level : AiLevel.values()) {
            root.then(Commands.literal(level.id).requires(FroggyCommand::player).executes(c -> {
                FroggyConfig.setAi(level);
                c.getSource().sendSuccess(() -> t("ai_set", Component.translatable(level.key()), Component.translatable(level.key() + ".desc")), true);
                return 1;
            }));
        }
        return root;
    }

    private static int summon(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (peaceful(src)) return 0;
        FroggydudeEntity f = FroggyKeeper.spawnNear(p, 4.0D, 6.0D, FroggyKeeper.Sight.IN_VIEW, -1F);
        if (f == null) {
            src.sendFailure(t("no_ground"));
            return 0;
        }
        src.sendSuccess(() -> t("summoned"), true);
        return 1;
    }

    /** (v0.7.117) No Pacífico o jogo apaga monstro no mesmo tick: avisa, em vez de dizer que ele chegou. */
    private static boolean peaceful(CommandSourceStack src) {
        if (src.getLevel().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) return false;
        src.sendFailure(t("peaceful"));
        return true;
    }

    private static int manhunt(CommandSourceStack src, ManhuntMode mode, int days) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        if (peaceful(src)) return 0;
        // no meio do golpe final a vítima morre em seguida, e a caçada começava já perdida
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f != null && f.isFinishing()) {
            src.sendFailure(t("manhunt_finishing"));
            return 0;
        }
        Manhunt.start(p, mode, Math.max(1, days));
        int head = FroggyConfig.get(FroggyConfig.VANTAGEM_SEGUNDOS);
        Component goal = mode == ManhuntMode.SPEEDRUN ? t("manhunt_goal_dragon") : t("manhunt_goal_days", days);
        src.sendSuccess(() -> t("manhunt_started", goal, head), true);
        return 1;
    }

    private static int stopManhunt(CommandSourceStack src) {
        Manhunt.stop(src.getServer());
        src.sendSuccess(() -> t("manhunt_stopped"), true);
        return 1;
    }

    /** Faz de conta que ele te matou 3 vezes hoje: vem zombar ("Não mexe comigo") e vai embora. */
    private static int mock(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded_summon"));
            return 0;
        }
        f.mockNow(p);
        src.sendSuccess(() -> t("mock"), true);
        return 1;
    }

    /** A dancinha de jogador, agora. */
    private static int dance(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded_summon"));
            return 0;
        }
        f.danceNow(p);
        src.sendSuccess(() -> t("dance"), true);
        return 1;
    }

    private static int irk(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (f.getTarget() == null) {
            src.sendFailure(t("irk_no_target"));
            return 0;
        }
        if (!f.irk()) {
            src.sendFailure(t("irk_not_now"));
            return 0;
        }
        src.sendSuccess(() -> t("irked"), true);
        return 1;
    }

    /** (v0.7.35) Ele se despedaça agora e renasce com a língua (o teste do Revive). */
    private static int revive(CommandSourceStack src, boolean boom) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (f.isReviving() || !com.froggydude.entity.Revive.start(f, boom)) {
            src.sendFailure(t("revive_not_now"));
            return 0;
        }
        src.sendSuccess(() -> t("revive_started"), true);
        return 1;
    }

    /** (v0.7.41) A cutscene da cabeça agora, em quem mandou (precisa estar no sobrevivência). */
    private static int headGrab(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (!com.froggydude.entity.HeadGrab.debugBegin(f, src.getEntity())) {
            src.sendFailure(t("headgrab_not_now"));
            return 0;
        }
        src.sendSuccess(() -> t("headgrab_started"), true);
        return 1;
    }

    /** (v0.7.42) As vontades dele e o que o decisor está escolhendo (a IA dinâmica só manda na IA Real). */
    private static int drives(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        String mode = com.froggydude.entity.ai.FroggyDecider.active() ? f.decider().describe() : "-";
        src.sendSuccess(() -> t("drives", Math.round(f.drives().hunger * 100F), Math.round(f.drives().anger * 100F),
                Math.round(f.drives().boredom * 100F), mode), false);
        return 1;
    }

    private static int setDrive(CommandSourceStack src, String which, int value) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (!f.drives().set(which.toLowerCase(Locale.ROOT), value / 100F)) {
            src.sendFailure(t("drive_unknown", which));
            return 0;
        }
        return drives(src);
    }

    /** (v0.7.40) Voa longe como se levasse um tiro parado (o teste do ragdoll, sem precisar de mod de arma). */
    private static int ragdoll(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (!com.froggydude.entity.Ragdoll.debugLaunch(f, src.getEntity())) {
            src.sendFailure(t("ragdoll_not_now"));
            return 0;
        }
        src.sendSuccess(() -> t("ragdoll_started"), true);
        return 1;
    }

    /** O jumpscare raro, agora (sem esperar os 3 dias): na próxima vez que ele estiver te caçando. */
    private static int jumpscare(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        f.forceJumpscare();
        src.sendSuccess(() -> t("jumpscare"), true);
        return 1;
    }

    private static int phase2(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        f.requestPhase2();
        src.sendSuccess(() -> t("phase2"), true);
        return 1;
    }

    /** (v0.7.47) Teste: a raiva 2 agora, contra quem mandou. */
    private static int rage2(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null || f.level() != p.level() || !f.beginRage2(p)) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        src.sendSuccess(() -> t("rage2"), true);
        return 1;
    }

    /** (v0.7.54) Teste: a emboscada da floresta agora (sem precisar de mata nem do sorteio). */
    private static int noEscape(CommandSourceStack src, boolean force) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null || f.level() != p.level()) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        String msg = f.noEscapeCheck(p, force);
        if (Boolean.getBoolean("froggydude.debug")) System.out.println("[FROGGYDEBUG] semsaida: " + msg);
        src.sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    private static int skyRage(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null || f.level() != p.level() || !f.startSkyRage(p)) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        src.sendSuccess(() -> t("skyrage"), true);
        return 1;
    }

    private static int ambush(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null || f.level() != p.level() || !f.beginAmbush(p)) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        src.sendSuccess(() -> t("ambush"), true);
        return 1;
    }

    /** (v0.7.88) Teste da autocorreção: trava a cabeça dele (nenhuma meta anda); em ~1 min ele tem que se recarregar. */
    private static int freeze(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        f.testFreeze();
        src.sendSuccess(() -> t("freeze"), true);
        return 1;
    }

    /** (v0.7.84) Teste: o "corta caminho e espera" do manhunt fica armado agora (só com a caçada valendo, já solto). */
    private static int cutoff(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("not_loaded"));
            return 0;
        }
        if (!com.froggydude.world.Manhunt.hunting(src.getServer())) {
            src.sendFailure(t("cutoff_no_hunt"));
            return 0;
        }
        f.armCutoffNow();
        src.sendSuccess(() -> t("cutoff"), true);
        return 1;
    }

    /** Teste: ele aparece atrás de ti e faz a cutscene do golpe final (em sobrevivência). */
    private static int finisher(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null || f.level() != p.level()) {
            src.sendFailure(t("not_loaded_summon"));
            return 0;
        }
        if (p.isCreative() || p.isSpectator()) {
            src.sendFailure(t("survival_only"));
            return 0;
        }
        // de frente pra onde tu olha: a cabeça vai cair pra lá
        net.minecraft.world.phys.Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        f.teleportTo(p.getX() - look.x * 1.4D, p.getY(), p.getZ() - look.z * 1.4D);
        com.froggydude.player.FinisherTracker.mark(p, f.getId());
        f.requestFinisher(p);
        src.sendSuccess(() -> t("finisher"), true);
        return 1;
    }

    /** (v0.7.68) /froggydude pensamento: o que a Mente dele está pensando agora e por quê. */
    private static int thought(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("thought_none"));
            return 0;
        }
        src.sendSuccess(() -> t("thought", f.mind().describe()), false);
        return 1;
    }

    /**
     * (v0.7.83) /froggydude diretorvoz: o que o diretor de voz acha agora das falas que dizem alguma coisa sobre o jogador
     * ("I see you... can't hide", "can't run, can't hide", "I'm hungry"), com o motivo.
     */
    private static int voiceDirector(CommandSourceStack src) {
        FroggydudeEntity f = FroggyKeeper.find(src.getServer());
        if (f == null) {
            src.sendFailure(t("thought_none"));
            return 0;
        }
        StringBuilder b = new StringBuilder();
        Object[][] lines = {
                {com.froggydude.entity.voice.VoiceSituation.SEE_YOU, com.froggydude.entity.voice.VoiceLine.I_SEE_YOU},
                {com.froggydude.entity.voice.VoiceSituation.CHASE, com.froggydude.entity.voice.VoiceLine.CANT_RUN_CANT_HIDE},
                {com.froggydude.entity.voice.VoiceSituation.HUNGRY, com.froggydude.entity.voice.VoiceLine.IM_HUNGRY}};
        for (Object[] l : lines) {
            var line = (com.froggydude.entity.voice.VoiceLine) l[1];
            var v = com.froggydude.entity.voice.VoiceDirector.judge(f, (com.froggydude.entity.voice.VoiceSituation) l[0], line);
            if (b.length() > 0) b.append('\n');
            b.append(line.clip).append(": ").append(v.ok() ? "pode" : "calada (" + v.why() + ")");
        }
        String out = b.toString();
        f.brainLog("diretor de voz agora: " + out.replace('\n', ' ').replace(": calada", " = calada").replace(": pode", " = pode"));
        src.sendSuccess(() -> Component.literal(out), false);
        return 1;
    }

    private static int info(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        FroggyWorldData data = FroggyWorldData.get(server);
        boolean dev = FroggyWorldData.isDev(server);
        MutableComponent out = t("info.world", t(dev ? "info.world_dev" : "info.world_normal"));
        FroggydudeEntity f = FroggyKeeper.find(server);
        MutableComponent froggy;
        if (f != null) {
            froggy = t("info.froggy_here", f.level().dimension().location().getPath(),
                    String.format(Locale.ROOT, "%.0f %.0f %.0f", f.getX(), f.getY(), f.getZ()),
                    String.format(Locale.ROOT, "%.0f/%.0f", f.getHealth(), f.getMaxHealth()), f.getFroggyState().name());
            if (f.getStrategy() != null) froggy.append(t("info.strategy", f.getStrategy().label));
        } else if (data.froggyAlive) {
            froggy = t("info.froggy_unloaded");
        } else {
            froggy = t(data.respawnAt >= 0 ? "info.froggy_dead_back" : "info.froggy_none");
        }
        out.append("\n").append(t("info.froggy", froggy));
        MutableComponent hunt;
        if (data.manhuntActive) {
            long elapsed = server.overworld().getGameTime() - data.manhuntStart;
            hunt = data.manhuntMode == ManhuntMode.SPEEDRUN ? t("info.manhunt_speedrun")
                    : t("info.manhunt_survival", elapsed / 24000L + 1, data.manhuntDays);
            if (!data.released) hunt.append(t("info.manhunt_headstart"));
        } else {
            hunt = t("info.manhunt_off");
        }
        out.append("\n").append(t("info.manhunt", hunt));
        src.sendSuccess(() -> out, false);
        return 1;
    }

    private static int brain(CommandSourceStack src, ServerPlayer target) {
        FroggyWorldData data = FroggyWorldData.get(src.getServer());
        PlayerMemory m = data.brain.find(target.getUUID());
        if (m == null) {
            src.sendSuccess(() -> t("brain_unknown", target.getScoreboardName()), false);
            return 0;
        }
        String text = describe(m, target.getScoreboardName());
        src.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    /** O que ele aprendeu, em português. */
    public static String describe(PlayerMemory m, String name) {
        StringBuilder sb = new StringBuilder();
        sb.append("[cérebro] ").append(name).append(": ").append(m.hunts).append(" caçada(s), ")
                .append(m.kills).append(" morte(s), ").append(m.escapes).append(" fuga(s); ele morreu ")
                .append(m.froggyDeaths).append("x");
        sb.append("\n  estilo:");
        for (Style s : Style.OBSERVED) {
            float share = m.share(s);
            if (share >= 0.05F) sb.append(String.format(Locale.ROOT, " %s %.0f%%,", s.label, share * 100F));
        }
        Style ctx = m.dominantStyle();
        sb.append("\n  contra quem ").append(ctx == Style.UNKNOWN ? "ainda não deu pra saber" : ctx.label).append(":");
        for (Strategy a : Strategy.values()) {
            int n = m.n[ctx.ordinal()][a.ordinal()];
            if (n == 0) sb.append(" ").append(a.label).append(" (nunca testou) |");
            else sb.append(String.format(Locale.ROOT, " %s %+.1f (%dx) |", a.label, m.q[ctx.ordinal()][a.ordinal()], n));
        }
        sb.append("\n  acerto dos ataques:");
        for (FroggyState s : new FroggyState[]{FroggyState.BITE, FroggyState.TONGUE_WHIP, FroggyState.TONGUE_GRAB,
                FroggyState.TONGUE_CAPTURE, FroggyState.TONGUE_THROW, FroggyState.JUMP_PIN, FroggyState.HIGH_JUMP,
                FroggyState.SKY_DROP}) {
            float[] hm = m.attacks.get(s.name());
            if (hm == null) continue;
            sb.append(String.format(Locale.ROOT, " %s %.0f%%,", s.name().toLowerCase(Locale.ROOT),
                    FroggyBrain.meanHitRate(m, s.name()) * 100F));
        }
        return sb.toString();
    }
}
