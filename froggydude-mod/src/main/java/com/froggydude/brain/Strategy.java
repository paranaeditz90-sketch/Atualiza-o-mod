/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.brain;

/** Como ele começa uma caçada (o que o cérebro aprende a escolher). */
public enum Strategy {
    /** Segue de longe, para e encara; ataca quando a vítima chega perto ou vacila. */
    STALK("apavorar"),
    /** Galope direto pra cima. */
    RUSH("caçar direto"),
    /** Dá a volta e chega por trás de onde a vítima está olhando. */
    FLANK("cercar por trás");

    public final String label;

    Strategy(String label) {
        this.label = label;
    }
}
