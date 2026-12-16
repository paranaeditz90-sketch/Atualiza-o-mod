/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * (v0.7.107) Fabricar como o jogador: pelas receitas do próprio jogo (qualquer madeira, as receitas de outros mods
 * também), 2x2 no inventário e 3x3 só com a mesa de trabalho do lado.
 */
final class RunCraft {

    private RunCraft() {
    }

    /** Uma receita que dá o que ele quer e que dá pra fazer com o que ele tem (2x2 se não tem mesa perto). */
    @Nullable
    static CraftingRecipe find(Level level, RunInventory inv, Predicate<ItemStack> want, boolean table) {
        for (CraftingRecipe r : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (r instanceof CustomRecipe) continue;
            ItemStack out = r.getResultItem(level.registryAccess());
            if (out.isEmpty() || !want.test(out)) continue;
            if (!table && !fits2x2(r)) continue;
            if (match(inv, r.getIngredients()) != null) return r;
        }
        return null;
    }

    /** Precisa de mesa (não cabe no 2x2 do inventário)? Pela primeira receita que dá o item. */
    static boolean needsTable(Level level, Predicate<ItemStack> want) {
        boolean any = false;
        for (CraftingRecipe r : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (r instanceof CustomRecipe) continue;
            ItemStack out = r.getResultItem(level.registryAccess());
            if (out.isEmpty() || !want.test(out)) continue;
            if (fits2x2(r)) return false;
            any = true;
        }
        return any;
    }

    static boolean fits2x2(CraftingRecipe r) {
        if (r instanceof ShapedRecipe s) return s.getWidth() <= 2 && s.getHeight() <= 2;
        int n = 0;
        for (Ingredient i : r.getIngredients()) if (!i.isEmpty()) n++;
        return n <= 4;
    }

    /** Faz uma vez: tira os ingredientes e guarda o resultado (o que não couber volta pra quem chamou). */
    static ItemStack craft(Level level, RunInventory inv, CraftingRecipe r) {
        int[] slots = match(inv, r.getIngredients());
        if (slots == null) return ItemStack.EMPTY;
        for (int slot : slots) inv.items.get(slot).shrink(1);
        return inv.add(r.getResultItem(level.registryAccess()).copy());
    }

    /**
     * Qual espaço do inventário vai em cada ingrediente (null = falta). Os ingredientes com menos opções escolhem
     * primeiro (um graveto específico antes de "qualquer tábua").
     */
    @Nullable
    private static int[] match(RunInventory inv, NonNullList<Ingredient> ings) {
        List<Ingredient> need = new ArrayList<>();
        for (Ingredient i : ings) if (!i.isEmpty()) need.add(i);
        int[] left = new int[RunInventory.SIZE];
        for (int i = 0; i < RunInventory.SIZE; i++) left[i] = inv.items.get(i).getCount();
        need.sort(Comparator.comparingInt(i -> options(inv, i)));
        int[] out = new int[need.size()];
        for (int k = 0; k < need.size(); k++) {
            Ingredient ing = need.get(k);
            int found = -1;
            for (int i = 0; i < RunInventory.SIZE && found < 0; i++) {
                if (left[i] > 0 && ing.test(inv.items.get(i))) found = i;
            }
            if (found < 0) return null;
            left[found]--;
            out[k] = found;
        }
        return out;
    }

    private static int options(RunInventory inv, Ingredient ing) {
        int n = 0;
        for (ItemStack s : inv.items) if (!s.isEmpty() && ing.test(s)) n += s.getCount();
        return n;
    }
}
