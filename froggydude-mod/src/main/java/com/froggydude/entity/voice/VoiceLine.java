/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity.voice;

/**
 * Cada fala dele é um som próprio ({@code froggydude.voice.<clipe>}), pra o
 * mod escolher QUAL fala vai tocar (a ordem dos vídeos, ver {@link VoiceSituation}).
 * Sem o pacote de voz, cada uma cai no som de reserva da categoria
 * (sounds.json); com o pacote "FroggyDude-Voz", toca o clipe original.
 *
 * A duração (em ticks) é a do clipe original: serve pra ele não começar uma
 * fala por cima da outra.
 */
public enum VoiceLine {
    // avistou a presa
    HEY_HUMANS("hunt_hey_humans", 30),
    IM_HUNGRY("hunt_im_hungry", 29),
    WANNA_EAT_YOU("hunt_wanna_eat_you", 23),
    VERY_HUNGRY("hunt_very_hungry", 39),
    WANT_YOUR_FLESH("hunt_want_your_flesh", 25),
    // a presa fugindo
    GET_BACK_HERE("hunt_get_back_here", 14),
    CANT_RUN_CANT_HIDE("hunt_cant_run_cant_hide", 46),
    BECOME_FOOD("hunt_become_food", 35),
    NEVER_LOSE_PREY("hunt_never_lose_prey", 43),
    // subiu/escondeu e ele chegou
    YOU_THINK_ESCAPE("hunt_you_think_escape", 42),
    LAUGH("ambient_laugh", 52),
    // língua
    LIKE_THE_WAY_YOU_TASTE("taste_like_the_way_you_taste", 31),
    SCARED_OF_MY_TONGUE("taste_scared_of_my_tongue", 58),
    // apanhando
    LOVE_PAIN_1("hurt_love_pain_1", 47),
    LOVE_PAIN_2("hurt_love_pain_2", 53),
    LOVE_PAIN_3("hurt_love_pain_3", 31),
    // (v0.7.40) das gravações do LM de 16/11 (o FroggyDude levando tiro do Grox): "I love pain" e a fala das balas
    LOVE_PAIN_4("hurt_love_pain_4", 48),
    SHOOT_ME("hurt_shoot_me", 68),
    // derrubou / montado
    GIVE_ME_YOUR_BODY_1("pin_give_me_your_body_1", 40),
    GIVE_ME_YOUR_BODY_2("pin_give_me_your_body_2", 35),
    GIVE_ME_YOUR_BODY_3("pin_give_me_your_body_3", 22),
    // (v0.7.90, LM 28/11: "Novo som", vídeo b5a2260d) o "give me your body" que vem depois do grito do bote
    GIVE_ME_YOUR_BODY_4("pin_give_me_your_body_4", 28),
    // (v0.7.90) o grito ("AAAAAH!") do mesmo vídeo: no ar, no bote em cima de alguém (VoiceSituation.POUNCE)
    POUNCE_SCREAM("pounce_scream", 44),
    STAY_ON_GROUND("pin_stay_on_ground", 92),
    // comendo
    MMMM("eat_mmmm", 19),
    THAT_WAS_DELICIOUS("eat_that_was_delicious", 26),
    VERY_DELICIOUS("eat_very_delicious", 70),
    SO_FREAKING_DELICIOUS("eat_so_freaking_delicious", 54),
    TASTE_SO_GOOD("eat_taste_so_good", 59),
    REALLY_GOOD("eat_really_good", 34),
    WANT_MORE("eat_want_more", 33),
    WHOS_NEXT("hunt_whos_next", 20),
    LOVE_TASTE_HUMANS("eat_love_taste_humans", 52),
    EXOTIC_MEAT("eat_exotic_meat", 62),
    PANDA_DELICIOUS("eat_panda_delicious", 58),
    FREAKING_SPICY("pain_freaking_spicy", 25),
    // IA Real: chegou perto sem ser visto (Grox, caverna 1:53-1:59: "I see you!", risadinha,
    // "you can't hide from me!" e aí pula de lado e esmaga)
    I_SEE_YOU("hunt_i_see_you", 147),
    // IA Real: o faro (vs Every Opponent 7:11 e 10:19)
    SMELL_HIM("hunt_smell_him", 52),
    SMELL_MILE_AWAY("hunt_smell_mile_away", 37),
    SNIFF_NEARBY("hunt_sniff_nearby", 83),
    // IA Real: encarando de longe antes de partir pra cima (vs Every Opponent 9:13)
    SMELL_FEAR("hunt_smell_fear", 80),
    // IA Real: apanhando demais, foge, se cura e volta com um plano (vs Every Opponent 16:56-17:36 e 7:58)
    // (v0.7.40) o rugido longo (~4 s) do bote na cabeça (gravação do LM de 16/11): a cutscene jogável da cabeça
    ROAR_RIP("roar_rip", 84),
    GET_OUT("retreat_get_out", 40),
    LOW_HEALTH("retreat_low_health", 143),
    BACK_TO_FULL("retreat_back_to_full", 22),
    PLAN_SMASH("retreat_plan_smash", 187),
    PLAN_ATTACK("retreat_plan_attack", 218),
    // morrendo
    NO_NO_NOOO("death_no_no_nooo", 50),
    NOOOOO("death_nooooo", 33);

    /** Nome do clipe (o som é froggydude.voice.&lt;clip&gt;). */
    public final String clip;
    /** Duração do clipe original, em ticks. */
    public final int ticks;

    VoiceLine(String clip, int ticks) {
        this.clip = clip;
        this.ticks = ticks;
    }

    public String soundName() {
        return "froggydude.voice." + clip;
    }
}
