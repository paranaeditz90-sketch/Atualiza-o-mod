/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.player;

import com.froggydude.config.GoreLevel;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * No servidor: o nível de gore que cada jogador escolheu no jogo dele (o
 * cliente manda ao entrar e quando muda). Quem não mandou (servidor sem o mod
 * no cliente, por exemplo) conta como Pesado.
 */
public final class GorePrefs {

    private static final Map<UUID, GoreLevel> LEVELS = new ConcurrentHashMap<>();

    private GorePrefs() {
    }

    public static void set(Player player, GoreLevel level) {
        LEVELS.put(player.getUUID(), level);
    }

    public static GoreLevel of(Player player) {
        return LEVELS.getOrDefault(player.getUUID(), GoreLevel.HEAVY);
    }

    public static void forget(Player player) {
        LEVELS.remove(player.getUUID());
    }
}
