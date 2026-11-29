/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.network;

import java.util.HashSet;
import java.util.Set;

/**
 * No cliente: quais jogadores (por id de entidade) estão sem o braço esquerdo.
 * Sem classes de cliente do Minecraft aqui, então é seguro no servidor também.
 */
public final class ClientArmState {

    private static final Set<Integer> ARMLESS = new HashSet<>();

    private ClientArmState() {
    }

    public static void set(int entityId, boolean armless) {
        if (armless) ARMLESS.add(entityId);
        else ARMLESS.remove(entityId);
    }

    public static boolean isArmless(int entityId) {
        return ARMLESS.contains(entityId);
    }

    public static void clear() {
        ARMLESS.clear();
    }
}
