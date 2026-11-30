/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.integrity;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModInfo;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * (v0.7.85, LM 26/11: "se o jogador usar mods como 'viltrumite' e semelhantes (como aquele mod de adaptação da âncora),
 * antes de iniciar o Minecraft aparece uma tela em preto escrito em vermelho: 'Odeio trapaças, que tal jogar limpo?
 * Humano.'"; 29/11: "Wheel of Adaptation e algumas variantes. E sim, bloqueia qualquer botão do jogo do menu, apenas
 * aquela mensagem que falei") Os mods de trapaça instalados. Com algum deles, o jogo inteiro vira a tela preta
 * (client.trapaca.TrapacaClient).
 * <p>
 * Os ids foram conferidos dentro dos jars de verdade (CurseForge e Modrinth, 30/11/2026):
 * <ul>
 * <li>a roda de adaptação (o Mahoraga do Jujutsu Kaisen) e as variantes: Adaptation Wheel ({@code adaptationwheel}),
 * Mahoraga Wheel / Wheel of Mahoraga / Mahoraga's Wheel of Adaptation ({@code mahoragawheel}), Mahoraga Mod
 * ({@code mahoraga_mod}), Mahoraga e Mahoraga Adaptation ({@code mahoraga}), Mahoraga: Rebuild ({@code mahoragarebuild});</li>
 * <li>o Viltrumite ({@code viltrumitecore}) e o voo dele ({@code viltrumiteflight}), e os "semelhantes" com os poderes
 * de viltrumita: Turtles: Viltrumites ({@code turtles_viltrumites}), Invincible Craft ({@code invincible_craft}) e o
 * Official Invincible Mod ({@code invincible_inc}).</li>
 * </ul>
 * Variante nova (outro autor, outro id): pega pelo nome ou pelo id com "mahoraga", "viltrum", "adaptation wheel" ou
 * "wheel of adaptation" (sem espaço nem pontuação). Só "adaptation" não basta: tem mod honesto com essa palavra.
 */
public final class ModsDeTrapaca {

    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** Os ids conferidos nos jars. */
    private static final Set<String> IDS = Set.of("adaptationwheel", "mahoragawheel", "mahoraga_mod", "mahoraga",
            "mahoragarebuild", "viltrumitecore", "viltrumiteflight", "turtles_viltrumites", "invincible_craft",
            "invincible_inc");
    /** Pedaços que entregam uma variante (no id ou no nome, em minúsculas, só letras e números). */
    private static final String[] PEDACOS = {"mahoraga", "viltrum", "adaptationwheel", "wheelofadaptation"};

    private static volatile List<String> achados;

    private ModsDeTrapaca() {
    }

    /** Os mods de trapaça instalados ("Nome (id)"); vazia = nenhum. Lido uma vez (a lista de mods não muda no jogo). */
    public static List<String> achados() {
        List<String> a = achados;
        if (a != null) return a;
        List<String> out = new ArrayList<>();
        ModList mods = ModList.get();
        if (mods == null) return Collections.emptyList(); // cedo demais: ainda não tem a lista (tenta de novo depois)
        for (IModInfo m : mods.getMods()) {
            if (trapaca(m.getModId(), m.getDisplayName())) out.add(m.getDisplayName() + " (" + m.getModId() + ")");
        }
        // teste no ambiente de desenvolvimento (./gradlew runClient -PtrapacaTeste): finge um mod de trapaça
        if (Boolean.getBoolean("froggydude.trapacaTeste")) out.add("teste (-PtrapacaTeste)");
        a = Collections.unmodifiableList(out);
        achados = a;
        if (!a.isEmpty()) LOGGER.warn("[froggydude] mods de trapaça instalados, o jogo fica travado na tela preta: {}", a);
        return a;
    }

    /** Tem mod de trapaça instalado: o jogo fica na tela preta. */
    public static boolean bloqueia() {
        return !achados().isEmpty();
    }

    /** Esse mod é de trapaça? (o id conferido, ou um pedaço que entrega a variante no id ou no nome) */
    static boolean trapaca(String id, String nome) {
        String i = id == null ? "" : id.toLowerCase(Locale.ROOT);
        if (IDS.contains(i)) return true;
        String junto = limpo(i) + " " + limpo(nome);
        for (String p : PEDACOS) {
            if (junto.contains(p)) return true;
        }
        return false;
    }

    /** Em minúsculas, só letras e números ("Mahoraga's Wheel of Adaptation" = "mahoragaswheelofadaptation"). */
    private static String limpo(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toLowerCase(Locale.ROOT).toCharArray()) {
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') b.append(c);
        }
        return b.toString();
    }
}
