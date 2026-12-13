package com.becomehim.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * (0.7.1) O soco normal em pé vira a marreta (o pedido do LM): bateu, ele começa a martelar e continua martelando
 * direto enquanto tu bate, sem travar entre um golpe e outro; parou de bater, ele ainda dá uns golpes (HOLD) e termina
 * o golpe que estava no meio antes de voltar. O ritmo segue o dos cliques: o sky_smash é 1 golpe a cada 5 ticks
 * (4 por segundo); esse é o máximo, por mais que clique (o LM escolheu esse ritmo na prévia). O dano tem limite no servidor (LmAttacks.meleeTooFast: 4 golpes por segundo).
 *
 * Quem joga avisa o clique (LmAttackClient); os outros jogadores, pelo braço que o jogo balança (o swing que chega do
 * servidor), sem pacote novo.
 */
final class LmPunch {

    /** Um golpe do sky_smash (0,25 s): o loop tem 2 (10 ticks). */
    private static final float PUNCH = 5F;
    private static final float LOOP = 2F * PUNCH;
    /** Sem clique por esse tempo, ele termina o golpe do meio e para (0,6 s: mais uns 2 golpes). */
    private static final float HOLD = 12F;
    /** Nem com auto click passa disso: 4 golpes por segundo (o ritmo que o LM escolheu na prévia), o mesmo limite do
     *  dano no servidor. */
    private static final float MAX_SPEED = 1F;
    /** Intervalo entre cliques que conta como "batendo seguido" (mais que isso recomeça a média). */
    private static final float BURST = 20F;

    /** (0.7.2) Parou de correr há menos que isso: ainda conta como correndo (bater tira o sprint do vanilla). */
    private static final int RUN_GRACE = 10;

    private static final class State {
        boolean on;
        /** (0.7.2) Começou batendo correndo: a marreta aparece em qualquer jeito (no galope também). */
        boolean run;
        int lastSprint = -1000;
        float phase;
        float last = -1F;
        float lastClick = -1000F;
        float gap = PUNCH;
        int lastSwing = Integer.MAX_VALUE;
        boolean wasSwinging;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private LmPunch() {
    }

    /** Quem joga clicou no "atacar" (sem bicho na mira da marreta nem da língua). */
    static void click(AbstractClientPlayer p) {
        State s = state(p);
        float now = p.tickCount + Minecraft.getInstance().getFrameTime();
        step(s, now);
        hit(s, now, running(p));
    }

    /** (0.7.2) Correndo agora (ou parou de correr faz pouco: o soco do vanilla tira o sprint). */
    static boolean running(AbstractClientPlayer p) {
        State s = state(p);
        if (p.isSprinting()) s.lastSprint = p.tickCount;
        return p.tickCount - s.lastSprint <= RUN_GRACE && p.tickCount >= s.lastSprint;
    }

    /** (0.7.2) Martelando por ter batido correndo. */
    static boolean fromRun(AbstractClientPlayer p) {
        State s = STATES.get(p.getUUID());
        return s != null && s.on && s.run;
    }

    private static void hit(State s, float now, boolean run) {
        float g = now - s.lastClick;
        if (g < 0F || g > BURST) s.gap = PUNCH;
        else s.gap = s.gap * 0.5F + Mth.clamp(g, 1F, BURST) * 0.5F;
        s.lastClick = now;
        if (!s.on) {
            s.on = true;
            s.phase = 0F;
            s.run = run;
        } else if (run) {
            s.run = true;
        }
    }

    private static State state(AbstractClientPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), k -> new State());
    }

    /** Anda o relógio do martelar até agora (chamado a cada quadro; repetir no mesmo instante não muda nada). */
    private static void step(State s, float now) {
        if (s.last < 0F || now < s.last) {
            // primeira vez, ou o relógio do jogador voltou (renasceu, trocou de mundo)
            s.last = now;
            if (now < s.lastClick) s.lastClick = -1000F;
            return;
        }
        float dt = Math.min(now - s.last, PUNCH);
        s.last = now;
        if (!s.on || dt <= 0F) return;
        float speed = Mth.clamp(PUNCH / s.gap, 1F, MAX_SPEED);
        float before = s.phase;
        s.phase += dt * speed;
        if (now - s.lastClick > HOLD) {
            // acabou o tempo: termina o golpe em andamento e para
            float end = ((int) (before / PUNCH) + 1) * PUNCH;
            if (s.phase >= end) {
                s.phase = end;
                s.on = false;
            }
        }
    }

    /** Os outros jogadores: cada balançar de braço novo é um clique. */
    private static void watch(AbstractClientPlayer p, State s, float now) {
        if (p == Minecraft.getInstance().player) return;
        boolean started = p.swinging && (!s.wasSwinging || p.swingTime < s.lastSwing);
        s.wasSwinging = p.swinging;
        s.lastSwing = p.swingTime;
        if (started) hit(s, now, running(p));
    }

    /** Martelando agora. */
    static boolean active(AbstractClientPlayer p, float partial) {
        State s = state(p);
        running(p);
        float now = p.tickCount + partial;
        watch(p, s, now);
        step(s, now);
        return s.on;
    }

    /** O tempo do sky_smash (0 a 10 ticks) agora, ou -1 se não está martelando. */
    static float animTicks(AbstractClientPlayer p, float partial) {
        State s = STATES.get(p.getUUID());
        if (s == null) return -1F;
        step(s, p.tickCount + partial);
        return s.on ? s.phase % LOOP : -1F;
    }

    static void clear() {
        STATES.clear();
    }
}
