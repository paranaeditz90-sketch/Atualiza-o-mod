/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.crossover.speedrun;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * (v0.7.108, LM 16/12: "Sistema para detectar mobs, sons... memória") O que o Lookout3D lembra das criaturas e dos sons
 * enquanto joga: quem ele viu ou ouviu, onde, quando e o que estava fazendo. Só entra aqui o que os sentidos dele
 * pegaram ({@link RunSenses}): o que ele não viu nem ouviu, ele não sabe. Some com o tempo (memória curta: o que
 * sumiu da vista e ficou quieto ele esquece em ~30 s); os blocos que interessam (madeira, pedra, minério, lava) ficam
 * no {@link RunSenses}.
 */
final class RunMemory {

    /** O tempo (ticks) que ele lembra de uma criatura que sumiu da vista e ficou quieta. */
    static final long FORGET_CREATURE = 600L;
    /** O tempo (ticks) que um som fica na lembrança. */
    static final long FORGET_SOUND = 200L;

    /** O que um som parece ser, pra quem ouve. */
    enum SoundKind {
        /** O chiado do creeper que vai explodir. */
        FUSE("chiado de creeper"),
        /** Arco atirando, flecha batendo. */
        ARROW("flecha"),
        EXPLOSION("explosão"),
        /** Monstro: gemido, osso, aranha, passos de monstro. */
        HOSTILE("monstro"),
        /** Bicho (vaca, porco, ovelha, galinha...). */
        ANIMAL("bicho"),
        /** Jogador andando, batendo, quebrando bloco. */
        PLAYER("jogador"),
        /** Lava borbulhando. */
        LAVA("lava"),
        OTHER("barulho");

        final String label;

        SoundKind(String label) {
            this.label = label;
        }
    }

    /** Uma criatura que ele percebeu. */
    static final class Creature {
        final int id;
        final String name;
        final boolean hostile, animal, player;
        Vec3 pos;
        long seenAt = Long.MIN_VALUE / 2, heardAt = Long.MIN_VALUE / 2;
        /** O que ela estava fazendo da última vez que ele viu ("vindo em mim", "inflando", "mirando o arco"...). */
        String doing = "";
        /** O último som dela (vale o FUSE: o creeper chiando). */
        @Nullable
        SoundKind lastSound;
        /** Quando ele parou pra olhar por causa de um barulho dela (não fica olhando a cada passo). */
        long lookedAt = Long.MIN_VALUE / 2;
        /** O último chiado dela (o creeper que vai explodir): não some quando ela faz outro barulho. */
        long fuseAt = Long.MIN_VALUE / 2;

        Creature(int id, String name, boolean hostile, boolean animal, boolean player) {
            this.id = id;
            this.name = name;
            this.hostile = hostile;
            this.animal = animal;
            this.player = player;
        }

        long last() {
            return Math.max(seenAt, heardAt);
        }

        boolean seenWithin(long now, long ticks) {
            return now - seenAt <= ticks;
        }

        boolean heardWithin(long now, long ticks) {
            return now - heardAt <= ticks;
        }
    }

    /**
     * Um som que ele ouviu. seq = a ordem de chegada (o tempo do jogo não basta: no mesmo tick um bicho que mexe depois
     * dele faz barulho DEPOIS de ele já ter prestado atenção naquele tick).
     */
    record Heard(long at, long seq, Vec3 pos, SoundKind kind, int sourceId, String what) {
    }

    private final Map<Integer, Creature> creatures = new HashMap<>();
    private final ArrayDeque<Heard> sounds = new ArrayDeque<>();
    private long soundSeq;

    // ------------------------------------------------------------------ guardar

    /** Viu agora. */
    void saw(LivingEntity e, long now, String doing) {
        Creature c = creature(e);
        c.pos = e.position();
        c.seenAt = now;
        c.doing = doing;
    }

    /** Ouviu agora (source = quem fez o barulho, se dá pra saber; pos = de onde veio). */
    void heard(@Nullable LivingEntity source, Vec3 pos, SoundKind kind, String what, long now) {
        sounds.addLast(new Heard(now, ++soundSeq, pos, kind, source == null ? -1 : source.getId(), what));
        while (sounds.size() > 24) sounds.removeFirst();
        if (source == null) return;
        Creature c = creature(source);
        c.heardAt = now;
        c.lastSound = kind;
        if (kind == SoundKind.FUSE) c.fuseAt = now;
        // pelo som ele sabe mais ou menos de onde veio; se está vendo, a vista manda
        if (!c.seenWithin(now, 2)) c.pos = pos;
    }

    private Creature creature(LivingEntity e) {
        return creatures.computeIfAbsent(e.getId(), id -> new Creature(id, RunSenses.nameOf(e), RunSenses.hostile(e),
                RunSenses.animal(e), e instanceof net.minecraft.world.entity.player.Player));
    }

    /** Esquece o que ficou velho e quem não existe mais (morreu, sumiu). */
    void forget(Level level, long now) {
        for (Iterator<Creature> it = creatures.values().iterator(); it.hasNext(); ) {
            Creature c = it.next();
            Entity e = level.getEntity(c.id);
            if (now - c.last() > FORGET_CREATURE || e == null || !e.isAlive()) it.remove();
        }
        while (!sounds.isEmpty() && now - sounds.peekFirst().at() > FORGET_SOUND) sounds.removeFirst();
    }

    // ------------------------------------------------------------------ lembrar

    @Nullable
    Creature get(int id) {
        return creatures.get(id);
    }

    /** As criaturas que ele percebeu nos últimos `ticks` (vistas ou ouvidas). */
    List<Creature> recent(long now, long ticks) {
        List<Creature> out = new ArrayList<>();
        for (Creature c : creatures.values()) if (now - c.last() <= ticks) out.add(c);
        return out;
    }

    /**
     * Os sons que pedem pra olhar (monstro, flecha, explosão, chiado, jogador) que chegaram depois do som número
     * `sinceSeq`, o mais sério primeiro (no mesmo tick pode vir um gemido e um chiado: o chiado não pode se perder).
     */
    List<Heard> alarmsSince(long sinceSeq) {
        List<Heard> out = new ArrayList<>();
        for (Iterator<Heard> it = sounds.descendingIterator(); it.hasNext(); ) {
            Heard h = it.next();
            if (h.seq() <= sinceSeq) break;
            if (h.kind() != SoundKind.ANIMAL && h.kind() != SoundKind.OTHER && h.kind() != SoundKind.LAVA) out.add(h);
        }
        out.sort(Comparator.comparingInt((Heard h) -> -rank(h.kind())));
        return out;
    }

    /** O número do som mais novo (pra marcar até onde ele já prestou atenção). */
    long newestSoundSeq() {
        return soundSeq;
    }

    int soundsHeard() {
        return sounds.size();
    }

    /** "zumbi (vindo em mim, 6 blocos), vaca (9 blocos)": o que ele está vendo agora. */
    String seenSummary(Vec3 from, long now) {
        return summary(from, now, true);
    }

    /**
     * "chiado de creeper atrás (4), zumbi à esquerda (11)": o que ouviu nos últimos 5 s, um por quem fez o barulho (o
     * som mais sério dele), o perigo primeiro.
     */
    String heardSummary(Vec3 from, float yaw, long now) {
        Map<Object, Heard> best = new java.util.LinkedHashMap<>();
        for (Iterator<Heard> it = sounds.descendingIterator(); it.hasNext(); ) {
            Heard h = it.next();
            if (now - h.at() > 100) break;
            Object key = h.sourceId() >= 0 ? (Object) h.sourceId() : h.what();
            Heard b = best.get(key);
            if (b == null || rank(h.kind()) > rank(b.kind())) best.put(key, h);
        }
        if (best.isEmpty()) return "nada";
        List<Heard> list = new ArrayList<>(best.values());
        list.sort(Comparator.comparingInt((Heard h) -> -rank(h.kind())).thenComparingLong(h -> -h.at()));
        List<String> out = new ArrayList<>();
        for (Heard h : list) {
            if (out.size() == 3) {
                out.add("+" + (list.size() - 3));
                break;
            }
            out.add(h.what() + " " + side(from, yaw, h.pos()) + " (" + (int) Math.round(from.distanceTo(h.pos())) + ")");
        }
        return String.join(", ", out);
    }

    /** O quanto um som pede atenção. */
    private static int rank(SoundKind k) {
        return switch (k) {
            case FUSE -> 6;
            case ARROW, EXPLOSION -> 5;
            case HOSTILE -> 4;
            case PLAYER -> 3;
            case LAVA -> 2;
            case ANIMAL -> 1;
            default -> 0;
        };
    }

    /** O que está vendo agora: o perigo primeiro (monstro vindo, inflando, mirando), depois o mais perto. */
    private String summary(Vec3 from, long now, boolean seen) {
        List<Creature> list = new ArrayList<>();
        for (Creature c : creatures.values()) if (seen ? c.seenWithin(now, 10) : c.heardWithin(now, 100)) list.add(c);
        if (list.isEmpty()) return "nada";
        list.sort(Comparator.comparingInt((Creature c) -> c.hostile ? 0 : c.player ? 1 : 2)
                .thenComparingDouble(c -> c.pos.distanceToSqr(from)));
        List<String> out = new ArrayList<>();
        for (Creature c : list) {
            if (out.size() == 3) {
                out.add("+" + (list.size() - 3));
                break;
            }
            int d = (int) Math.round(Math.sqrt(c.pos.distanceToSqr(from)));
            out.add(c.name + " (" + (c.doing.isEmpty() ? "" : c.doing + ", ") + d + ")");
        }
        return String.join(", ", out);
    }

    /** De que lado veio, pra quem está virado pra `yaw`: na frente, atrás, à direita, à esquerda. */
    static String side(Vec3 from, float yaw, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        if (dx * dx + dz * dz < 0.25D) return "aqui";
        float dir = (float) (Math.atan2(dz, dx) * (180D / Math.PI)) - 90F;
        float rel = net.minecraft.util.Mth.wrapDegrees(dir - yaw);
        if (Math.abs(rel) <= 45F) return "na frente";
        if (Math.abs(rel) >= 135F) return "atrás";
        return rel > 0F ? "à direita" : "à esquerda"; // virado pro sul (yaw 0), o leste (yaw -90) fica à esquerda
    }
}
