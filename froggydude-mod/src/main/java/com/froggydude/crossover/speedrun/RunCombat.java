/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/**
 * (v0.7.107) As contas de luta do jeito do jogador: quanto a arma machuca e quanto tempo ela leva pra "recarregar"
 * (o jogador que bate antes da hora tira quase nada; o Lookout3D esperto espera).
 */
final class RunCombat {

    private RunCombat() {
    }

    /** O dano da arma na mão (1 = o punho), pelos modificadores do próprio item. */
    static double damageOf(ItemStack s) {
        double d = 1D;
        if (s.isEmpty()) return d;
        for (AttributeModifier m : s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
            if (m.getOperation() == AttributeModifier.Operation.ADDITION) d += m.getAmount();
        }
        return d;
    }

    /** Ticks até a arma bater com força total (espada 12,5; machado 20; o punho 5), como o jogador. */
    static int cooldownOf(ItemStack s) {
        double speed = 4D;
        if (!s.isEmpty()) {
            for (AttributeModifier m : s.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_SPEED)) {
                if (m.getOperation() == AttributeModifier.Operation.ADDITION) speed += m.getAmount();
            }
        }
        return (int) Math.ceil(20D / Math.max(0.5D, speed));
    }
}
