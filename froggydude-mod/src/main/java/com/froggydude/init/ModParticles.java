/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.init;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Partículas do mod. A textura e o comportamento ficam no cliente (client.BloodParticle). */
public class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ModEntityTypes.MOD_ID);

    /** Pedaço de sangue: voa na direção do jato, cai com peso e fica um pouco no chão. */
    public static final RegistryObject<SimpleParticleType> BLOOD =
            PARTICLES.register("blood", () -> new SimpleParticleType(false));

    /** Nuvem de poeira do galope (pega a cor do chão). */
    public static final RegistryObject<SimpleParticleType> DUST_PUFF =
            PARTICLES.register("dust_puff", () -> new SimpleParticleType(false));

    /** Sangue se espalhando na água (quem lava o sangue deixa a água vermelha em volta). */
    public static final RegistryObject<SimpleParticleType> BLOOD_CLOUD =
            PARTICLES.register("blood_cloud", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
    }
}
