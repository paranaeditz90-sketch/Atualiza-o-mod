/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * (v0.7.102) Quem ganha o FroggyDude vs Lookout3D (LM 12/12: "o resultado depende de quem é mais forte/resistente,
 * varia por mundo"). A cena de teste ainda para no encontro; isto já fica pronto pra luta inteira.
 *
 * Com os números de verdade de cada um (os atributos que o mod de cada um dá, e o que os mods de pack mudarem):
 *   resistência = vida máxima x (1 + 4% por ponto de armadura + 2% por ponto de dureza da armadura)
 *   força       = dano de ataque (sem esse atributo: 5)
 *   sorte       = de 0,75 a 1,25, sorteada UMA vez por lutador a partir da semente do mundo
 *   golpes pra derrubar o outro = resistência do outro / (força x sorte)
 * Quem precisa de menos golpes vence (empate: o mais resistente). Mesmo mundo, mesmo resultado; outro mundo, a sorte
 * muda. Se um for muito mais forte, a sorte não vira o jogo (de propósito: é "quem é mais forte").
 */
public final class DuelOdds {

    /** Pra a semente do mundo não dar a mesma sorte de outra coisa do mod. */
    private static final long SALT = 0x4C4F4F4B4F555433L; // "LOOKOUT3"

    public final double froggyResist, froggyForce, froggyLuck;
    public final double lookoutResist, lookoutForce, lookoutLuck;
    /** Golpes que cada um precisa dar pra derrubar o outro. */
    public final double froggyHits, lookoutHits;

    private DuelOdds(LivingEntity froggy, LivingEntity lookout, long seed) {
        RandomSource r = RandomSource.create(seed ^ SALT);
        froggyLuck = 0.75D + 0.5D * r.nextDouble();
        lookoutLuck = 0.75D + 0.5D * r.nextDouble();
        froggyResist = resist(froggy);
        lookoutResist = resist(lookout);
        froggyForce = force(froggy);
        lookoutForce = force(lookout);
        froggyHits = lookoutResist / (froggyForce * froggyLuck);
        lookoutHits = froggyResist / (lookoutForce * lookoutLuck);
    }

    public static DuelOdds of(ServerLevel level, LivingEntity froggy, LivingEntity lookout) {
        return new DuelOdds(froggy, lookout, level.getSeed());
    }

    /** O FroggyDude vence neste mundo. */
    public boolean froggyWins() {
        if (Math.abs(froggyHits - lookoutHits) < 1.0E-6D) return froggyResist >= lookoutResist;
        return froggyHits < lookoutHits;
    }

    /** Folga de quem vence, de 0 (por um fio) a 1 (atropelo). */
    public double margin() {
        double a = Math.min(froggyHits, lookoutHits), b = Math.max(froggyHits, lookoutHits);
        return b <= 0D ? 0D : 1D - a / b;
    }

    private static double resist(LivingEntity e) {
        return Math.max(1D, e.getMaxHealth()) * (1D + 0.04D * attr(e, Attributes.ARMOR, 0D)
                + 0.02D * attr(e, Attributes.ARMOR_TOUGHNESS, 0D));
    }

    private static double force(LivingEntity e) {
        return Math.max(0.5D, attr(e, Attributes.ATTACK_DAMAGE, 5D));
    }

    private static double attr(LivingEntity e, Attribute a, double fallback) {
        AttributeInstance i = e.getAttribute(a);
        return i == null ? fallback : i.getValue();
    }
}
