/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * (etapa 4, LM 17/12: "come como jogador") A fome do Lookout3D quando ele joga: a mesma conta da barra de comida do
 * jogador (o FoodData do jogo, que só funciona com jogador), com a vida dele (250) no lugar dos 20 do jogador. Sem comer,
 * a vida dele não volta (o mod dele não regenera); de barriga cheia, volta devagar (1 coração do jogador a cada 4 s =
 * 12,5 de vida); com saturação, mais rápido, gastando a comida. Correr, pular, bater e apanhar dão fome, como no jogador.
 */
final class RunFood {

    /** A barra (0 a 20) e a saturação (0 até a barra), como as do jogador; começa cheia (o jogador nasce assim). */
    private int food = 20;
    private float saturation = 5F, exhaustion;
    private int timer;

    int food() {
        return food;
    }

    float saturation() {
        return saturation;
    }

    /** Correndo (0,1 por bloco), pulando (0,05; correndo, 0,2), batendo (0,1), apanhando (0,1), quebrando bloco (0,005). */
    void exhaust(float amount) {
        exhaustion = Math.min(exhaustion + amount, 40F);
    }

    /** O jogador com a barra em 6 ou menos não consegue correr. */
    boolean canSprint() {
        return food > 6;
    }

    /**
     * Um tick: a fome que ele juntou gasta a saturação e depois a barra; de barriga cheia a vida volta. Devolve quanto
     * curar agora (na escala da vida dele) ou, negativo, o dano da fome (a barra vazia; só até metade da vida).
     */
    float tick(float health, float maxHealth) {
        float scale = maxHealth / 20F;
        if (exhaustion > 4F) {
            exhaustion -= 4F;
            if (saturation > 0F) saturation = Math.max(saturation - 1F, 0F);
            else food = Math.max(food - 1, 0);
        }
        boolean hurt = health > 0F && health < maxHealth;
        if (saturation > 0F && hurt && food >= 20) {
            if (++timer >= 10) {
                float f = Math.min(saturation, 6F);
                exhaust(f);
                timer = 0;
                return f / 6F * scale;
            }
        } else if (food >= 18 && hurt) {
            if (++timer >= 80) {
                exhaust(6F);
                timer = 0;
                return scale;
            }
        } else if (food <= 0) {
            if (++timer >= 80) {
                timer = 0;
                if (health > maxHealth / 2F) return -scale;
            }
        } else {
            timer = 0;
        }
        return 0F;
    }

    /** Comeu: a barra e a saturação sobem do jeito do jogo (a saturação nunca passa da barra). */
    void ate(FoodProperties fp) {
        food = Math.min(food + fp.getNutrition(), 20);
        saturation = Math.min(saturation + fp.getNutrition() * fp.getSaturationModifier() * 2F, food);
    }

    /**
     * Vale comer isso agora? O jogador come quando a barra baixou o bastante pra comida não sobrar, ou quando está
     * machucado e a barra não está cheia (pra vida voltar).
     */
    boolean wants(@Nullable FoodProperties fp, float health, float maxHealth) {
        if (fp == null) return false;
        if (food <= 20 - fp.getNutrition()) return true;
        return food < 20 && health < maxHealth * 0.7F;
    }

    /** O que ele come primeiro: o que enche mais (o bife assado antes da carne crua), sem a comida ruim (carne podre). */
    static int score(ItemStack s) {
        FoodProperties fp = s.getFoodProperties(null);
        if (fp == null || !s.isEdible()) return -1;
        boolean bad = fp.getEffects().stream().anyMatch(e -> !e.getFirst().getEffect().isBeneficial());
        return fp.getNutrition() * 10 + (int) (fp.getSaturationModifier() * 10F) - (bad ? 200 : 0);
    }

    CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("Food", food);
        t.putFloat("Sat", saturation);
        t.putFloat("Exh", exhaustion);
        return t;
    }

    void load(CompoundTag t) {
        if (!t.contains("Food")) return;
        food = t.getInt("Food");
        saturation = t.getFloat("Sat");
        exhaustion = t.getFloat("Exh");
    }

    String summary() {
        return String.format(java.util.Locale.ROOT, "fome %d/20 sat %.1f", food, saturation);
    }
}
