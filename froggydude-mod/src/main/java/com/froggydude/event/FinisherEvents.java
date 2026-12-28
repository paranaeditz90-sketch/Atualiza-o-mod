/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.event;

import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModDamageTypes;
import com.froggydude.init.ModEntityTypes;
import com.froggydude.player.FinisherTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * O golpe dele que MATARIA vira a cutscene (LM: "quando ele te mataria"): o
 * dano é cancelado e, no próximo tick, a FroggyFinisherGoal começa. Durante a
 * cutscene a vítima não leva mais nada (só a cabeça arrancada no fim) e não
 * consegue bater, usar item nem quebrar bloco.
 *
 * Não começa se: criativo/espectador, ou com um totem na mão (o totem salva,
 * como no jogo normal - ninguém foi roubado de um totem).
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class FinisherEvents {

    /** Na cutscene nada encosta (nem empurrão, nem som de dano). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p)
                && !event.getSource().is(ModDamageTypes.DEVOURED)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        // (v0.7.30) a armadura do Avaritia não protege contra a fúria dele: o dano que ela zerou volta ANTES de decidir
        // se o golpe mata (senão o golpe que mataria não virava a cutscene)
        AvaritiaFury.undoAvaritiaArmor(event);
        if (FinisherTracker.isVictim(p)) {
            if (!event.getSource().is(ModDamageTypes.DEVOURED)) event.setCanceled(true);
            return;
        }
        // o dano do fim da própria cutscene (às vezes chega depois, no Extremo) não vira outra cutscene
        if (event.getSource().is(ModDamageTypes.DEVOURED)) return;
        FroggydudeEntity froggy = froggyOf(event.getSource());
        if (froggy == null || !froggy.isAlive() || froggy.isFinishing()) return;
        if (p.getHealth() - event.getAmount() > 0F) return;
        if (p.isCreative() || p.isSpectator() || holdsTotem(p) || p.level() != froggy.level()) return;
        event.setCanceled(true);
        p.setHealth(Math.max(1F, p.getHealth()));
        FinisherTracker.mark(p, froggy.getId());
        froggy.requestFinisher(p);
    }

    private static FroggydudeEntity froggyOf(DamageSource s) {
        if (s.getEntity() instanceof FroggydudeEntity f) return f;
        if (s.getDirectEntity() instanceof FroggydudeEntity f) return f;
        return null;
    }

    private static boolean holdsTotem(Player p) {
        return p.getMainHandItem().is(Items.TOTEM_OF_UNDYING) || p.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
    }

    // ---- a vítima não faz nada durante a cutscene

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(PlayerEvent.BreakSpeed event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && FinisherTracker.isVictim(p) && p.isAlive() && ranAway(p)) {
            p.getPersistentData().putBoolean(FLED, true);
        }
        FinisherTracker.clear(event.getEntity());
    }

    /** (v0.7.117) Saiu do jogo no meio do golpe final: morre quando voltar (antes voltava vivo, com 1 de vida e sem o braço). */
    private static final String FLED = "FroggyFledFinisher";

    /**
     * Saiu porque quis? A internet que caiu e o servidor que fechou não contam. Se o jogo travou no mundo de um jogador, o
     * mundo volta do último salvamento, sem a marca.
     */
    private static boolean ranAway(ServerPlayer p) {
        net.minecraft.network.chat.Component why = p.connection == null ? null : p.connection.connection.getDisconnectedReason();
        String key = why != null && why.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : "";
        return !key.equals("disconnect.timeout") && !key.equals("multiplayer.disconnect.server_shutdown");
    }

    /** Voltou: ele termina o que começou (depois dos 3 s em que o jogo não deixa quem acabou de entrar levar dano). */
    @SubscribeEvent
    public static void onReturn(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.player.tickCount % 20 != 0 || event.player.tickCount < 80
                || !(event.player instanceof ServerPlayer p) || !p.getPersistentData().contains(FLED)) return;
        p.getPersistentData().remove(FLED);
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return;
        p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("froggydude.fled_finisher").withStyle(net.minecraft.ChatFormatting.RED));
        p.hurt(com.froggydude.entity.ai.FroggyFinisherGoal.devoured(p.serverLevel(), com.froggydude.world.FroggyKeeper.find(p.server)), Float.MAX_VALUE);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FinisherTracker.clearAll();
    }
}
