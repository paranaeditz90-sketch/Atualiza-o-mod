/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * (v0.7.107) O inventário do Lookout3D quando ele joga (LookoutRunner): 36 espaços, como o do jogador. Fica no nosso
 * mod (o dele não tem inventário); vai salvo nos dados da criatura.
 */
final class RunInventory {

    static final int SIZE = 36;
    final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    int count(Predicate<ItemStack> what) {
        int n = 0;
        for (ItemStack s : items) if (!s.isEmpty() && what.test(s)) n += s.getCount();
        return n;
    }

    int count(Item item) {
        return count(s -> s.is(item));
    }

    /** Guarda (junta com o que já tem); devolve o que não coube. */
    ItemStack add(ItemStack stack) {
        ItemStack left = stack.copy();
        for (ItemStack s : items) {
            if (left.isEmpty()) break;
            if (s.isEmpty() || !ItemStack.isSameItemSameTags(s, left)) continue;
            int room = Math.min(s.getMaxStackSize(), 64) - s.getCount();
            int moved = Math.min(room, left.getCount());
            if (moved <= 0) continue;
            s.grow(moved);
            left.shrink(moved);
        }
        for (int i = 0; i < SIZE && !left.isEmpty(); i++) {
            if (!items.get(i).isEmpty()) continue;
            int moved = Math.min(left.getMaxStackSize(), left.getCount());
            items.set(i, left.split(moved));
        }
        return left;
    }

    /** Tira n do que serve; não tira nada se não tem n. */
    boolean take(Predicate<ItemStack> what, int n) {
        if (count(what) < n) return false;
        for (ItemStack s : items) {
            if (n <= 0) break;
            if (s.isEmpty() || !what.test(s)) continue;
            int used = Math.min(n, s.getCount());
            s.shrink(used);
            n -= used;
        }
        return true;
    }

    ItemStack first(Predicate<ItemStack> what) {
        for (ItemStack s : items) if (!s.isEmpty() && what.test(s)) return s;
        return ItemStack.EMPTY;
    }

    /** A melhor ferramenta pra quebrar esse bloco (vazio = a mão). */
    ItemStack bestTool(BlockState state) {
        ItemStack best = ItemStack.EMPTY;
        float bestSpeed = 1F;
        boolean bestHarvest = !state.requiresCorrectToolForDrops();
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            float speed = s.getDestroySpeed(state);
            boolean harvest = !state.requiresCorrectToolForDrops() || s.isCorrectToolForDrops(state);
            if ((harvest && !bestHarvest) || (harvest == bestHarvest && speed > bestSpeed)) {
                best = s;
                bestSpeed = speed;
                bestHarvest = harvest;
            }
        }
        return best;
    }

    /** A melhor arma (o que mais machuca na mão; vazio = o punho). */
    ItemStack bestWeapon() {
        ItemStack best = ItemStack.EMPTY;
        double bestDamage = 1D;
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            double dmg = RunCombat.damageOf(s);
            if (dmg > bestDamage) {
                best = s;
                bestDamage = dmg;
            }
        }
        return best;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) continue;
            CompoundTag t = s.save(new CompoundTag());
            t.putByte("Slot", (byte) i);
            list.add(t);
        }
        tag.put("Items", list);
        return tag;
    }

    void load(CompoundTag tag) {
        for (int i = 0; i < SIZE; i++) items.set(i, ItemStack.EMPTY);
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            int slot = t.getByte("Slot") & 255;
            if (slot < SIZE) items.set(slot, ItemStack.of(t));
        }
    }

    /** "oak_log=3, stick=2" (pro pensamento e o log). */
    String summary() {
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            var key = ForgeRegistries.ITEMS.getKey(s.getItem());
            out.merge(key == null ? "?" : key.getPath(), s.getCount(), Integer::sum);
        }
        return out.toString();
    }
}
