/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.world;

import com.froggydude.config.FroggyConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * (v0.7.87, LM 25/11: "vamos precisar dar um tutorial para quem vai jogar dentro do mod... tem muita gente que nem
 * entende como funciona e fica esperando o froggydude aparecer"; "aparece um aviso no chat, dizendo: 'Para começar,
 * digite: "/froggydude manhunt speedrun" para começar. Ou, espere entre 5 a 10 dias para ele surgir automaticamente no
 * mundo'. O '/froggydude manhunt speedrun' é clicável, e vai automaticamente para onde tá para escrever os comandos no
 * chat, e falta só dar enter para começar. E o 'mundo' aparece escrito se passar o mouse por cima: 'Ative a
 * configuração no mod para ele surgir' se o jogador não ativou; se já tiver ativo, 'Esta opção está ativada nas
 * configurações, ele surgirá entre 5 a 10 dias (aleatório)'")
 * <p>
 * O aviso vem 3 s depois de entrar no mundo (depois das mensagens de entrada), toda vez que a pessoa entra e ainda não
 * aconteceu nada: sem manhunt rolando e sem o FroggyDude no mundo. Começou a caçada ou ele já chegou, não aparece mais.
 */
public final class Tutorial {

    /** Quanto depois de entrar (ticks): depois do "entrou no jogo" e do resto que os mods mandam no chat. */
    private static final int DELAY = 60;
    private static final String COMMAND = "/froggydude manhunt speedrun";

    /** Quem entrou e quando o aviso sai (tick do mundo). */
    private static final Map<UUID, Long> PENDING = new HashMap<>();

    private Tutorial() {
    }

    /** Entrou no mundo: o aviso sai daqui a pouco (se ainda não tiver acontecido nada). */
    public static void onLogin(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        PENDING.put(p.getUUID(), server.overworld().getGameTime() + DELAY);
    }

    /** A cada tick do servidor (barato: só olha a lista de quem acabou de entrar). */
    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        long now = server.overworld().getGameTime();
        Iterator<Map.Entry<UUID, Long>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> e = it.next();
            if (now < e.getValue()) continue;
            it.remove();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p != null && waiting(server, p)) p.sendSystemMessage(message());
        }
    }

    /** O servidor parou (o mundo fechou): esquece quem estava pra receber. */
    public static void clear() {
        PENDING.clear();
    }

    /** Ainda não aconteceu nada: sem manhunt e sem o FroggyDude no mundo. */
    static boolean waiting(MinecraftServer server, ServerPlayer p) {
        if (p.isSpectator()) return false;
        // (v0.7.117) servidor dedicado sem OP: o comando não existe pra ela, então não manda digitar
        if (!com.froggydude.command.FroggyCommand.canUse(p)) return false;
        FroggyWorldData data = FroggyWorldData.get(server);
        return !data.manhuntActive && !data.froggyAlive && FroggyKeeper.find(server) == null;
    }

    /** O aviso: o comando clicável (escreve no chat, falta o Enter) e o "mundo" com a dica da invasão. */
    static Component message() {
        Component cmd = Component.literal(COMMAND).withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, COMMAND)));
        boolean on = FroggyConfig.invasion();
        Component hint = Component.translatable(on ? "froggydude.tutorial.world_on" : "froggydude.tutorial.world_off");
        Component world = Component.translatable("froggydude.tutorial.world").withStyle(s -> s.withColor(ChatFormatting.AQUA)
                .withUnderlined(true).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hint)));
        return Component.translatable("froggydude.tutorial.chat", cmd, world).withStyle(ChatFormatting.YELLOW);
    }
}
