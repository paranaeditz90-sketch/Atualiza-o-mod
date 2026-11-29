package com.froggydude.event;

import com.froggydude.brain.ModWeapons;
import com.froggydude.entity.FroggydudeEntity;
import com.froggydude.init.ModEntityTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * (v0.7.71, LM 28/11) Como os golpes dele chegam:
 * <ul>
 * <li>"com armadura ele tira o mesmo que sem": antes da armadura agir, o golpe dele sobe o suficiente pra que, depois da
 * armadura e da Proteção das peças, sobre exatamente o dano de quem estivesse sem armadura (a Resistência de poção
 * continua valendo: ela não é armadura). A armadura gasta mais (o golpe foi mais forte);</li>
 * <li>"ele não ataca sapos de jeito nenhum": golpe dele em sapo ou girino não acontece.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ModEntityTypes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FroggyHits {

    private FroggyHits() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (FroggydudeEntity.isKin(event.getEntity()) && fromFroggy(event.getSource())) event.setCanceled(true);
    }

    /** Depois do que aumenta o golpe (a fúria do Avaritia, na HIGH) e antes da armadura (que vem depois do evento). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        DamageSource source = event.getSource();
        if (victim.level().isClientSide || !fromFroggy(source) || source.is(DamageTypeTags.BYPASSES_ARMOR)) return;
        // com peça do Avaritia, a fúria do Avaritia já refaz a conta da armadura (AvaritiaFury.undoAvaritiaArmor)
        if (victim instanceof Player p && ModWeapons.wearsAvaritia(p)) return;
        float amount = event.getAmount();
        if (amount <= 0F || amount >= 1.0E6F) return; // o "devorado" (dano infinito) fica como está
        float armor = victim.getArmorValue();
        float toughness = (float) victim.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        int protection = source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) ? 0
                : EnchantmentHelper.getDamageProtection(victim.getArmorSlots(), source);
        if (armor <= 0F && protection <= 0) return;
        // a Proteção tira (1 - p/25) do que passou pela armadura: o que precisa passar pela armadura é isso
        float afterArmor = amount / (1.0F - Mth.clamp(protection, 0, 20) / 25.0F);
        float hit = throughArmor(afterArmor, armor, toughness);
        event.setAmount(hit);
        if (DEBUG) {
            System.out.println(String.format(java.util.Locale.ROOT, "[FROGGYDEBUG] armadura: golpe %.2f -> %.2f (armadura %.0f, "
                    + "dureza %.0f, protecao %d) em %s", amount, hit, armor, toughness, protection, victim.getName().getString()));
        }
    }

    private static final boolean DEBUG = Boolean.getBoolean("froggydude.debug");

    /** Depuração: o dano que chegou de fato (depois da armadura, da Proteção e da Resistência). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (DEBUG && !event.getEntity().level().isClientSide && fromFroggy(event.getSource())) {
            System.out.println(String.format(java.util.Locale.ROOT, "[FROGGYDEBUG] dano final %.2f em %s", event.getAmount(),
                    event.getEntity().getName().getString()));
        }
    }

    /** O golpe que, depois da armadura (a conta do jogo, CombatRules), vira {@code want}. A conta só cresce: busca binária. */
    static float throughArmor(float want, float armor, float toughness) {
        if (armor <= 0F) return want;
        float lo = want, hi = want * 5.0F + 1.0F; // a armadura tira no máximo 80%
        for (int i = 0; i < 40; i++) {
            float mid = (lo + hi) * 0.5F;
            if (CombatRules.getDamageAfterAbsorb(mid, armor, toughness) < want) lo = mid;
            else hi = mid;
        }
        return hi;
    }

    private static boolean fromFroggy(DamageSource source) {
        return source.getEntity() instanceof FroggydudeEntity || source.getDirectEntity() instanceof FroggydudeEntity;
    }
}
