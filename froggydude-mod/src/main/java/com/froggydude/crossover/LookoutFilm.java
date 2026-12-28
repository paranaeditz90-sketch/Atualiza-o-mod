/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover;

import com.froggydude.init.ModEntityTypes;
import com.froggydude.network.FilmPacket;
import com.froggydude.network.ModNetwork;
import com.froggydude.world.AntiCheat;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * (v0.7.116) /froggydude lookout filmar: quem digitou vira a câmera do Lookout3D jogando (o cliente desenha: HuntCamera). O
 * corpo do jogador vai junto, uns blocos acima dele: o mundo tem que carregar em volta, e os monstros (e a gaiola de blaze) só
 * nascem perto de um jogador que não seja espectador. Por isso vai no criativo, voando. O modo, o lugar e a dimensão de antes
 * ficam guardados no próprio jogador e voltam quando ele para de filmar, mesmo se o jogo fechar no meio.
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LookoutFilm {

    private static final String BACK = "FroggyFilmBack";
    /** Quantos blocos acima dele o corpo fica (perto o bastante pro mundo, longe o bastante pra não empurrar). */
    private static final double ABOVE = 6D;
    /** Sem achar ele por tanto tempo (morreu, saiu do mundo): para de filmar. */
    private static final int LOST_MAX = 200;

    private static final class Shot {
        final UUID lookout;
        int sent = -1, lost;

        Shot(UUID lookout) {
            this.lookout = lookout;
        }
    }

    private static final Map<UUID, Shot> FILMING = new HashMap<>();

    private LookoutFilm() {
    }

    public static boolean filming(ServerPlayer p) {
        return FILMING.containsKey(p.getUUID());
    }

    /** Começa a filmar. null = começou; senão, por que não deu. */
    @Nullable
    public static Component start(ServerPlayer p, Mob lookout) {
        // num mundo sem trapaças o criativo é castigo pra sempre: nem tenta
        if (AntiCheat.active(p.server)) return Component.translatable("froggydude.cmd.film.cheats");
        if (!p.isAlive()) return Component.translatable("froggydude.cmd.film.dead");
        CompoundTag back = new CompoundTag();
        back.putString("Mode", p.gameMode.getGameModeForPlayer().getName());
        back.putString("Dim", p.level().dimension().location().toString());
        back.putDouble("X", p.getX());
        back.putDouble("Y", p.getY());
        back.putDouble("Z", p.getZ());
        back.putFloat("Yaw", p.getYRot());
        back.putFloat("Pitch", p.getXRot());
        back.putBoolean("Flying", p.getAbilities().flying);
        back.putBoolean("Vision", p.hasEffect(MobEffects.NIGHT_VISION)); // já tinha: não tira no fim
        p.stopRiding();
        if (!p.isCreative() && !p.setGameMode(GameType.CREATIVE)) return Component.translatable("froggydude.cmd.film.cheats");
        p.getPersistentData().put(BACK, back);
        FILMING.put(p.getUUID(), new Shot(lookout.getUUID()));
        return null;
    }

    /** (v0.7.117) Morreu filmando (vazio, /kill): o corpo novo leva a marca de onde e como estava, e volta ao renascer. */
    public static void carry(net.minecraft.world.entity.player.Player from, net.minecraft.world.entity.player.Player to) {
        if (from.getPersistentData().contains(BACK)) to.getPersistentData().put(BACK, from.getPersistentData().getCompound(BACK));
    }

    /** Para de filmar e volta pro lugar, a dimensão e o modo de antes. */
    public static boolean stop(ServerPlayer p) {
        boolean was = FILMING.remove(p.getUUID()) != null;
        CompoundTag back = p.getPersistentData().getCompound(BACK);
        if (!p.getPersistentData().contains(BACK)) return was;
        p.getPersistentData().remove(BACK);
        ModNetwork.sendFilm(p, new FilmPacket(-1));
        p.blocksBuilding = true;
        if (!back.getBoolean("Vision")) p.removeEffect(MobEffects.NIGHT_VISION);
        ResourceLocation id = ResourceLocation.tryParse(back.getString("Dim"));
        ServerLevel to = id == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
        if (to != null) p.teleportTo(to, back.getDouble("X"), back.getDouble("Y"), back.getDouble("Z"), back.getFloat("Yaw"), back.getFloat("Pitch"));
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0F;
        p.setGameMode(GameType.byName(back.getString("Mode"), GameType.SURVIVAL));
        p.getAbilities().flying = back.getBoolean("Flying") && p.getAbilities().mayfly;
        p.onUpdateAbilities();
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();
        // o jogo fechou no meio da filmagem: ao entrar de novo, volta tudo como era
        if (now % 20 == 0) {
            for (ServerPlayer p : new ArrayList<>(server.getPlayerList().getPlayers())) {
                if (p.getPersistentData().contains(BACK) && !filming(p)) stop(p);
            }
        }
        if (FILMING.isEmpty()) return;
        for (Map.Entry<UUID, Shot> e : new ArrayList<>(FILMING.entrySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Shot s = e.getValue();
            if (p == null || !p.isAlive()) {
                FILMING.remove(e.getKey());
                continue;
            }
            Mob l = find(server, s.lookout);
            if (l == null) {
                if (++s.lost > LOST_MAX) {
                    stop(p);
                    p.sendSystemMessage(Component.translatable("froggydude.cmd.film.lost"));
                }
                continue;
            }
            s.lost = 0;
            follow(p, l, s, now);
        }
    }

    private static void follow(ServerPlayer p, Mob l, Shot s, int now) {
        ServerLevel lv = (ServerLevel) l.level();
        double y = Math.min(l.getY() + ABOVE, lv.getMaxBuildHeight() + 4D);
        boolean crossed = p.level() != lv;
        if (crossed) p.teleportTo(lv, l.getX(), y, l.getZ(), p.getYRot(), p.getXRot());
        else if (now % 4 == 0 && p.distanceToSqr(l.getX(), y, l.getZ()) > 2D * 2D) p.teleportTo(l.getX(), y, l.getZ());
        p.blocksBuilding = false; // no poço estreito o corpo da câmera não deixava ele pôr o bloco embaixo
        p.fallDistance = 0F;
        if (!p.getAbilities().flying && p.getAbilities().mayfly) {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
        }
        MobEffectInstance vision = p.getEffect(MobEffects.NIGHT_VISION);
        if (vision == null) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        else if (crossed || now % 100 == 0) p.connection.send(new ClientboundUpdateMobEffectPacket(p.getId(), vision)); // (o portal apagava no cliente)
        if (crossed || s.sent != l.getId() || now % 100 == 0) {
            s.sent = l.getId();
            ModNetwork.sendFilm(p, new FilmPacket(l.getId()));
        }
    }

    @Nullable
    private static Mob find(MinecraftServer server, UUID id) {
        for (ServerLevel lv : server.getAllLevels()) {
            Entity e = lv.getEntity(id);
            if (e instanceof Mob m && !m.isRemoved() && m.isAlive()) return m;
        }
        return null;
    }

    /** A câmera não pega nada do chão (ela roubava os olhos do Ender e as varas que caíam pra ele). */
    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && filming(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        FILMING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FILMING.clear();
    }
}
