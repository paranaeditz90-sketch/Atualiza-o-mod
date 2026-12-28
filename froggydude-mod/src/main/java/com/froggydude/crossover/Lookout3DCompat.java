/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * (v0.7.102) O mod LookOut3D (PKFL, CurseForge 1846042, Forge 1.20.1) como dependência OPCIONAL: nada daqui é usado
 * sem ele, e o FroggyDude não depende de nenhuma classe dele (nem pra compilar).
 *
 * O id do mod e o da criatura não estão na página dele, então são achados com o jogo rodando: o mod carregado cujo id
 * tem "lookout", e nele a criatura com "lookout" (ou "hunter") no nome; sem isso, a primeira que for um mob. O
 * comando mostra no chat o id que achou (pra conferir e, se for o caso, fixar depois).
 */
public final class Lookout3DCompat {

    private static boolean searched;
    @Nullable
    private static String modId;
    // (v0.7.103) só a gravação de teste (src/cinetest, fora do jar) liga isto: um boneco no lugar do caçador quando o
    // mod dele não está carregado. No jogo de verdade fica sempre null.
    @Nullable
    private static String standInId;
    @Nullable
    private static Function<ServerLevel, Mob> standIn;

    private Lookout3DCompat() {
    }

    /** Só pro teste de gravação (não é chamado por nada do mod): um boneco faz o papel do caçador. */
    public static void standIn(String id, Function<ServerLevel, Mob> factory) {
        standInId = id;
        standIn = factory;
    }

    /** O id do mod LookOut3D carregado (null sem ele). */
    @Nullable
    public static String modId() {
        if (!searched) {
            searched = true;
            String best = null;
            for (IModInfo m : ModList.get().getMods()) {
                String id = m.getModId();
                if (!id.toLowerCase(Locale.ROOT).contains("lookout")) continue;
                if (id.equalsIgnoreCase("lookout3d")) {
                    best = id;
                    break;
                }
                // (v0.7.117) outro nome: só vale se for mesmo do mod dele (um "lookout tower" qualquer não é)
                if (best == null && hasHunter(id)) best = id;
            }
            if (best == null) {
                // o id do mod pode não ter "lookout": procura pelas criaturas registradas
                for (ResourceLocation key : ForgeRegistries.ENTITY_TYPES.getKeys()) {
                    if (key.getNamespace().toLowerCase(Locale.ROOT).contains("lookout")
                            && ModList.get().isLoaded(key.getNamespace())) {
                        best = key.getNamespace();
                        break;
                    }
                }
            }
            modId = best;
        }
        return modId != null ? modId : standInId;
    }

    /** Tem uma criatura "lookout"/"hunter" nesse mod? */
    private static boolean hasHunter(String id) {
        for (ResourceLocation key : ForgeRegistries.ENTITY_TYPES.getKeys()) {
            if (!key.getNamespace().equals(id)) continue;
            String path = key.getPath().toLowerCase(Locale.ROOT);
            if (path.contains("lookout") || path.contains("hunter")) return true;
        }
        return false;
    }

    public static boolean loaded() {
        return modId() != null;
    }

    /** As criaturas do mod dele, a mais provável primeiro. */
    public static List<EntityType<?>> candidates() {
        String id = modId();
        List<EntityType<?>> out = new ArrayList<>();
        if (id == null) return out;
        for (var e : ForgeRegistries.ENTITY_TYPES.getEntries()) {
            if (e.getKey().location().getNamespace().equals(id)) out.add(e.getValue());
        }
        out.sort(Comparator.comparingInt(Lookout3DCompat::rank));
        return out;
    }

    private static int rank(EntityType<?> type) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        String path = key == null ? "" : key.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("lookout")) return 0;
        if (path.contains("hunter")) return 1;
        if (type.getCategory() == MobCategory.MONSTER) return 2;
        if (type.getCategory() == MobCategory.MISC) return 4;
        return 3;
    }

    /** Cria (sem pôr no mundo) o caçador do LookOut3D; null se não achar nenhuma criatura dele que seja mob. */
    @Nullable
    public static Mob create(ServerLevel level) {
        for (EntityType<?> type : candidates()) {
            Entity e;
            try {
                e = type.create(level);
            } catch (RuntimeException ex) {
                continue;
            }
            if (e instanceof Mob m) return m;
            if (e != null) e.discard();
        }
        return standIn != null ? standIn.apply(level) : null;
    }

    public static String idOf(Entity e) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return key == null ? "?" : key.toString();
    }
}
