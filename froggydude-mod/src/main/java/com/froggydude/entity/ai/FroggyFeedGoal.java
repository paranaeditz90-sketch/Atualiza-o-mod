/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity.ai;

import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.BloodFx;
import com.froggydude.entity.BloodType;
import com.froggydude.entity.FeedLock;
import com.froggydude.entity.FroggyState;
import com.froggydude.entity.FroggydudeEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Quando a vida do Froggy está baixa, ele ignora o jogador, procura um mob
 * próximo (de preferência já ferido) e corre até ele, derruba e devora pra
 * recuperar vida. Se apanhar durante a refeição, larga tudo e revida na
 * hora (ver FroggydudeEntity#hurt).
 *
 * E ele está sempre com fome (LM, v0.4.3): sem gente na mira e de barriga vazia
 * (FroggydudeEntity#isHungry, uns 15-30 s depois de comer), qualquer bicho que
 * estiver por perto vira comida - vaca, porco, ovelha, golem, o cachorro de alguém.
 *
 * Blaze é diferente: ele vai atrás de blaze sempre que vê um, com ou sem fome.
 * Comer blaze arde ("freaking spicy") e joga ele direto na fase 2.
 *
 * Aldeão é a comida favorita (LM: "players e aldeões, mesmas animações"): sem
 * ninguém pra caçar, ele vai atrás do aldeão que vir; dá o bote, come em
 * flexão uns segundos e passa pra sequência da zebra (FroggyFinisherGoal):
 * arranca os braços (uma peça só, cruzada) e a cabeça. Aldeão criança fica fora.
 */
public class FroggyFeedGoal extends Goal {

    private static final double SEARCH_RADIUS = 16.0D;
    /**
     * Comendo, de bruços em cima do bicho caído: a boca dele fica 1,73 bloco na frente
     * dos pés (rig da flexão de 0.7.17, a prancha comprida) - em cima do meio do corpo deitado.
     */
    private static final double FEED_DISTANCE = 1.8D;
    /** Aldeão: 3 s de flexão (~9 mordidas) antes de arrancar os braços e a cabeça. */
    private static final int VILLAGER_PUSHUPS = 60;
    /**
     * Bicho: 2,5 s de flexão nele vivo e ele morre - o corpo se desmonta em pedaços e
     * ele continua em cima, comendo os pedaços (FroggyFeastGoal, v0.7).
     */
    private static final int KILL_TICKS = 50;
    /**
     * Warden (v0.7.9, LM: "vem com tudo pra cima do warden, enquanto o warden toma dano por
     * causa das mordidas"): cada mordida tira 3,5% da vida dele; no fim da rodada (2,5 s), se
     * ainda tiver mais de 35%, o warden joga ele longe com o boom e ele volta. Fraco: come.
     */
    private static final float WARDEN_BITE = 0.035F;
    private static final float WARDEN_EAT_AT = 0.35F;
    /** O bote (animação jump_pin, igual ao do jogador): impulso no tick 4, 11 ticks no ar. */
    private static final int POUNCE_LAUNCH = 4;
    private static final int POUNCE_AIR = 11;
    private static final double POUNCE_VY = 0.40D;

    private final FroggydudeEntity froggy;
    private int chaseTimeout;
    private boolean pouncing;
    /** A comida é quem veio brigar com ele (golem, warden...): bote, prende e come vivo. */
    private boolean fight;
    /** (v0.7.42) IA Real: começou porque o decisor escolheu comer (então para se ele mudar de ideia). */
    private boolean chosen;

    public FroggyFeedGoal(FroggydudeEntity froggy) {
        this.froggy = froggy;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public boolean canUse() {
        if (com.froggydude.crossover.LookoutHunt.hunts(froggy)) return false; // caçando o Lookout3D: não para pra comer
        if (froggy.getFroggyState().isCombatAction() || froggy.isFrenzyActive()) return false;
        if (froggy.getFroggyState() == FroggyState.CONTORTING || froggy.getFroggyState() == FroggyState.ROAR) return false;
        // IA Real: cercando quem se trancou, come o que tem lá fora primeiro (Grox 0:44-1:35)
        LivingEntity siege = froggy.pollSiegeMeal();
        if (siege != null) {
            froggy.setFeedTarget(siege);
            return true;
        }
        // IA Real: ferido do lado de quem bate nele, primeiro foge (FroggyRetreatGoal), depois come
        if (fleeFirst()) return false;
        // bicho brigando com ele (golem, warden, lobo...): não troca soco, come (LM: "os golems
        // morrem igual aos outros mobs")
        LivingEntity rival = froggy.getTarget();
        if (froggy.isFightPrey(rival) && froggy.distanceTo(rival) < 32.0F) {
            froggy.setFeedTarget(rival);
            fight = true;
            return true;
        }
        // IA Real: de tocaia no canto do teto não desce pra comer a vaca que passou
        if (froggy.isStakingOut()) return false;
        if (froggy.getFeedSearchCooldown() > 0) return false;

        LivingEntity blaze = findBlaze();
        if (blaze != null) {
            froggy.setFeedTarget(blaze);
            return true;
        }
        // speedrun: aldeão perto de quem quer zerar vira comida (sem troca de pérola/cama)
        LivingEntity villager = findSabotageVillager();
        if (villager != null) {
            froggy.setFeedTarget(villager);
            froggy.brainLog("comendo o aldeão perto da vítima (sem troca pra quem quer zerar)");
            return true;
        }
        // (v0.7.42) IA Real: comer não passa mais na frente de tudo. Ele avisa o decisor que tem comida à vista e só
        // vai se for a escolha dele (a fome contra a caçada, a tocaia, a vila...). No massacre da vila, come os aldeões
        if (FroggyDecider.active() && !froggy.isMassacring()) {
            if (froggy.isHolding()) return false;
            LivingEntity food = findVictim();
            if (food == null) {
                froggy.setFeedSearchCooldown(40);
                return false;
            }
            froggy.decider().offer(com.froggydude.brain.Intent.FEED);
            if (!feedChosen()) {
                froggy.setFeedSearchCooldown(10);
                return false;
            }
            chosen = true;
            froggy.setFeedTarget(food);
            if (favorite(food)) froggy.brainLog("aldeão à vista: comida favorita");
            return true;
        }
        // a comida favorita: sem gente pra caçar, o aldeão que ele vê vira a refeição
        if (froggy.wantsVillager() && !(froggy.getTarget() instanceof Player) && !froggy.isHolding()) {
            LivingEntity v = findFavoriteVillager();
            if (v != null) {
                froggy.setFeedTarget(v);
                froggy.brainLog("aldeão à vista: comida favorita");
                return true;
            }
        }
        // sempre com fome (LM): sem gente na mira e de barriga vazia, qualquer bicho serve
        boolean starving = froggy.isHungry() && !(froggy.getTarget() instanceof Player) && !froggy.isHolding();
        if (!froggy.wantsToHeal() && !starving) return false;

        LivingEntity victim = findVictim();
        if (victim == null) {
            froggy.setFeedSearchCooldown(60);
            return false;
        }
        froggy.setFeedTarget(victim);
        return true;
    }

    /** O decisor escolheu comer (no massacre da vila quem come é o caminho antigo, sem o decisor). */
    private boolean feedChosen() {
        return froggy.decider().intent() == com.froggydude.brain.Intent.FEED;
    }

    /**
     * Ferido com quem bate nele por perto: foge antes de comer. (v0.7.42) Na IA Real só se o decisor escolheu fugir; com
     * raiva ele fica e briga, e aí pode comer o bicho do lado (comer cura).
     */
    private boolean fleeFirst() {
        return FroggyRetreatGoal.mustFlee(froggy)
                && (!FroggyDecider.active() || froggy.decider().allows(com.froggydude.brain.Intent.HEAL));
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity victim = froggy.getFeedTarget();
        // (v0.7.42) IA Real: ela apareceu perto (ou a fome passou): o decisor muda de ideia e ele larga, a não ser no
        // meio da mordida
        if (chosen && victim != null && victim.isAlive()) {
            froggy.decider().offer(com.froggydude.brain.Intent.FEED);
            if (!feedChosen() && froggy.getFroggyState() != FroggyState.FEEDING) return false;
        }
        return victim != null && victim.isAlive()
                && (froggy.getFroggyState() == FroggyState.FEEDING || chaseTimeout > 0 && !fleeFirst());
    }

    @Override
    public void start() {
        chaseTimeout = fight ? 240 : 100;
        // a comida lá longe (vista de longe): tempo de chegar lá
        LivingEntity victim = froggy.getFeedTarget();
        if (victim != null) chaseTimeout = Math.max(chaseTimeout, 60 + (int) (froggy.distanceTo(victim) * 3.0F));
        pouncing = false;
        froggy.setFroggyState(FroggyState.CHASE);
    }

    @Override
    public void stop() {
        LivingEntity victim = froggy.getFeedTarget();
        if (victim != null) FeedLock.release(victim);
        froggy.setFeedTarget(null);
        // ferido: já procura a próxima presa logo (até se curar)
        froggy.setFeedSearchCooldown(froggy.wantsToHeal() ? 30 : 100);
        FroggyState st = froggy.getFroggyState();
        if (st == FroggyState.FEEDING || pouncing && st == FroggyState.JUMP_PIN) {
            froggy.setFroggyState(FroggyState.CHASE);
        }
        pouncing = false;
        fight = false;
        chosen = false;
    }

    @Override
    public void tick() {
        // voando longe (o boom do warden): espera levantar
        if (froggy.getFroggyState() == FroggyState.FLUNG) return;
        LivingEntity victim = froggy.getFeedTarget();
        if (victim == null) return;

        if (froggy.getFroggyState() == FroggyState.FEEDING) {
            eat(victim);
            return;
        }
        if (pouncing) {
            if (froggy.getFroggyState() == FroggyState.JUMP_PIN) {
                pounce(victim);
                return;
            }
            pouncing = false; // apanhou no ar e largou
        }
        // apanhou no meio (largou a comida pra revidar): o bicho levanta
        FeedLock.release(victim);

        chaseTimeout--;
        froggy.getLookControl().setLookAt(victim, 30F, 30F);
        // levou o boom do warden: o dobro (corre violentamente pra cima dele)
        // (v0.7.101, LM 01/12) atrás de comida corre de quatro, como atrás de gente (antes ia andando em pé, a 1,3)
        double speed = FroggyCombatGoal.huntSpeed() * (fight && froggy.isEnraged() ? 2.0D : 1.0D);
        froggy.getNavigation().moveTo(victim, speed);

        double dist = froggy.distanceTo(victim);
        if ((favorite(victim) || fight) && dist >= 2.6D && dist <= 6.5D && froggy.onGround() && victim.onGround()
                && froggy.hasLineOfSight(victim) && Math.abs(victim.getY() - froggy.getY()) < 1.2D) {
            // aldeão: o bote, igual ao do jogador
            pouncing = true;
            chaseTimeout = Math.max(chaseTimeout, 40);
            froggy.getNavigation().stop();
            froggy.faceTarget(victim);
            froggy.setFroggyState(FroggyState.JUMP_PIN);
            return;
        }
        if (dist <= (victim instanceof Blaze ? 2.8D : 2.2D)) tackle(victim);
    }

    /** Derruba e começa a devorar. */
    private void tackle(LivingEntity victim) {
        froggy.faceTarget(victim);
        victim.hurt(froggy.damageSources().mobAttack(froggy), 4.0F);
        FeedLock.lock(victim);
        froggy.setFroggyState(FroggyState.FEEDING);
        froggy.getNavigation().stop();
    }

    /** No ar até cair em cima (a animação jump_pin): no pouso já começa a flexão. */
    private void pounce(LivingEntity victim) {
        int t = froggy.getStateTicks();
        if (t < POUNCE_LAUNCH) {
            froggy.faceTarget(victim);
            return;
        }
        if (t == POUNCE_LAUNCH) {
            // o aldeão trava de medo; ele cai na distância de comer
            FeedLock.lock(victim);
            double dx = victim.getX() - froggy.getX(), dz = victim.getZ() - froggy.getZ();
            double d = Math.max(1.0E-3D, Math.sqrt(dx * dx + dz * dz));
            double vh = Math.max(0D, d - FEED_DISTANCE) / FroggyCombatGoal.horizontalFactor(POUNCE_AIR);
            froggy.faceDirection(dx, dz);
            froggy.setDeltaMovement(dx / d * vh, POUNCE_VY, dz / d * vh);
            froggy.setNoFallTicks(60);
            froggy.hasImpulse = true;
            froggy.onLeapLaunch();
            return;
        }
        if ((froggy.onGround() && t >= POUNCE_LAUNCH + 5) || t >= POUNCE_LAUNCH + POUNCE_AIR + 4) {
            pouncing = false;
            froggy.spawnBlood(victim, 4);
            tackle(victim);
        }
    }

    /** Aldeão adulto: a comida favorita, que leva a sequência inteira (bote, flexão, braços, cabeça). */
    private static boolean favorite(LivingEntity e) {
        return e instanceof AbstractVillager v && !v.isBaby();
    }

    /**
     * A refeição ("Taste testing Minecraft mobs"): o bicho caído de lado, ele de
     * bruços por cima fazendo "flexão" - a cabeça desce mordendo a cada 0,3 s e
     * arranca pedaço (sangue, ou lasca da cor do que o bicho é feito).
     */
    private void eat(LivingEntity victim) {
        int t = froggy.getStateTicks();
        FeedLock.lock(victim);
        froggy.getNavigation().stop();
        froggy.setDeltaMovement(0, froggy.getDeltaMovement().y, 0);
        Vec3 dir = froggy.position().subtract(victim.position()).multiply(1, 0, 1);
        double d = dir.length();
        if (d > 1.0E-3D && Math.abs(d - FEED_DISTANCE) > 0.08D) {
            Vec3 spot = victim.position().add(dir.scale(FEED_DISTANCE / d));
            froggy.setPos(spot.x, froggy.getY(), spot.z);
        }
        if (t % 10 == 0) froggy.faceTarget(victim);
        if (favorite(victim) && t >= VILLAGER_PUSHUPS) {
            // chega de flexão: agora arranca os braços e a cabeça (mesma tabela do jogador).
            // Sem alvo de comida esta Goal sai, e a do golpe final pega a mesma vítima
            froggy.setFeedTarget(null);
            froggy.requestFinisher(victim);
            return;
        }
        if (froggy.pushupStep()) {
            froggy.onPushupBite();
            if (victim instanceof net.minecraft.world.entity.monster.warden.Warden w) {
                // a mordida vem a cada 0,3 s e o "invulnerável" depois de apanhar dura 0,5: sem
                // isso metade das mordidas não contava
                w.invulnerableTime = 0;
                w.hurt(froggy.damageSources().mobAttack(froggy), w.getMaxHealth() * WARDEN_BITE);
            }
            // cada mordida cura um tico (uns +20% numa refeição inteira, mais os 20% do fim)
            froggy.heal(froggy.getMaxHealth() * 0.01F);
            BloodType type = BloodType.of(victim);
            Vec3 at = victim.position().add(0, Math.min(0.5D, victim.getBbWidth() * 0.5D), 0);
            if (type.bleeds()) {
                froggy.spawnBlood(victim, 2);
            } else {
                // golem, esqueleto, blaze...: lascas do que ele é feito voando da boca
                BloodFx.spray(froggy.level(), at, new Vec3(0, 1, 0), 5, 0.22F, BloodType.residue(victim));
            }
            if (froggy.getPushupBites() % 2 == 1) froggy.stainMouth(victim, 0.08F);
            if (froggy.getPushupBites() % 3 == 2) {
                froggy.spawnMouthBlood(2, BloodType.residue(victim), type.bleeds());
            }
        }
        if (t >= KILL_TICKS && victim instanceof net.minecraft.world.entity.monster.warden.Warden w
                && w.isAlive() && w.getHealth() > w.getMaxHealth() * WARDEN_EAT_AT) {
            // ainda forte: o warden se solta e joga ele longe com o boom (ele volta com tudo)
            FeedLock.release(w);
            froggy.setFeedTarget(null);
            froggy.wardenThrow(w);
            return;
        }
        if (t >= KILL_TICKS) {
            FeedLock.release(victim);
            froggy.eatVictim(victim);
            froggy.setFeedTarget(null);
        }
    }

    private LivingEntity findBlaze() {
        AABB area = froggy.getBoundingBox().inflate(SEARCH_RADIUS, 6.0D, SEARCH_RADIUS);
        return froggy.level().getEntitiesOfClass(Blaze.class, area, e -> e.isAlive() && froggy.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(froggy::distanceTo)).orElse(null);
    }

    /**
     * Manhunt speedrun, longe da luta: o aldeão mais perto dele que esteja perto de
     * alguém que ele caça ("I guess Froggy ate this villager", vs Grox 4:15).
     */
    private LivingEntity findSabotageVillager() {
        if (!(froggy.level() instanceof net.minecraft.server.level.ServerLevel level)) return null;
        com.froggydude.world.FroggyWorldData data = com.froggydude.world.FroggyWorldData.get(level);
        if (!data.manhuntActive || !data.released || data.manhuntMode != com.froggydude.world.ManhuntMode.SPEEDRUN) return null;
        if (froggy.isHolding()) return null;
        List<net.minecraft.server.level.ServerPlayer> runners = level.players().stream()
                .filter(p -> !p.isSpectator() && !p.isCreative()).toList();
        for (Player p : runners) {
            if (p.distanceTo(froggy) < 12.0D) return null; // luta primeiro
        }
        AABB area = froggy.getBoundingBox().inflate(24.0D);
        return level.getEntitiesOfClass(net.minecraft.world.entity.npc.AbstractVillager.class, area,
                        v -> v.isAlive() && runners.stream().anyMatch(p -> p.distanceTo(v) < 48.0D))
                .stream().min(Comparator.comparingDouble(froggy::distanceTo)).orElse(null);
    }

    private LivingEntity findVictim() {
        // ferido procura mais longe
        double r = SEARCH_RADIUS * FroggyConfig.ai().sense * (froggy.wantsToHeal() ? 1.5D : 1.0D);
        AABB area = froggy.getBoundingBox().inflate(r);
        List<LivingEntity> nearby = froggy.level().getEntitiesOfClass(LivingEntity.class, area, FroggyFeedGoal::food);
        if (nearby.isEmpty()) return farFood(FroggyFeedGoal::food);

        // aldeão primeiro (a comida favorita); depois os feridos (% de vida menor) e os mais próximos
        return nearby.stream()
                .min(Comparator
                        .comparingInt((LivingEntity e) -> favorite(e) ? 0 : 1)
                        .thenComparingDouble((LivingEntity e) -> e.getHealth() / e.getMaxHealth())
                        .thenComparingDouble(froggy::distanceTo))
                .orElse(null);
    }

    private static boolean food(LivingEntity e) {
        // (v0.7.44) as maids do Touhou Little Maid não viram comida (GoreSafe)
        return e.isAlive() && e instanceof Mob && !(e instanceof Monster) && !(e instanceof FroggydudeEntity)
                && !FroggydudeEntity.isKin(e) // (v0.7.71) sapo é da família
                && !FroggydudeEntity.isSeaCreature(e) // (v0.7.72) bicho do mar ele ignora
                && !(e instanceof AbstractVillager v && v.isBaby()) && !com.froggydude.entity.GoreSafe.spared(e);
    }

    /**
     * Nada perto e com fome (só se chega aqui com fome): o que ele enxerga lá longe, até a
     * distância de renderização (v0.7.5, LM: "vê, mas só vai com fome"). Só o que está à
     * vista; o aldeão primeiro, depois o mais perto.
     */
    @javax.annotation.Nullable
    private LivingEntity farFood(java.util.function.Predicate<LivingEntity> what) {
        double far = froggy.sightRange();
        if (far <= SEARCH_RADIUS * FroggyConfig.ai().sense * 1.5D) return null;
        AABB area = froggy.getBoundingBox().inflate(far, 24.0D, far);
        List<LivingEntity> seen = new java.util.ArrayList<>(froggy.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> what.test(e) && froggy.distanceToSqr(e) <= far * far));
        seen.sort(Comparator.comparingInt((LivingEntity e) -> favorite(e) ? 0 : 1).thenComparingDouble(froggy::distanceToSqr));
        int checks = 0;
        for (LivingEntity e : seen) {
            if (++checks > 16) break;
            if (froggy.hasLineOfSight(e)) {
                froggy.brainLog(String.format(java.util.Locale.ROOT, "com fome: %s lá longe (%.0f blocos)",
                        e.getName().getString(), froggy.distanceTo(e)));
                return e;
            }
        }
        return null;
    }

    /** O aldeão adulto mais perto que ele está vendo. */
    private LivingEntity findFavoriteVillager() {
        AABB area = froggy.getBoundingBox().inflate(SEARCH_RADIUS, 6.0D, SEARCH_RADIUS);
        LivingEntity near = froggy.level().getEntitiesOfClass(AbstractVillager.class, area,
                        v -> v.isAlive() && !v.isBaby() && froggy.hasLineOfSight(v))
                .stream().min(Comparator.comparingDouble(froggy::distanceTo)).orElse(null);
        // com vontade de aldeão (é fome) e nenhum perto: o que ele vê lá longe
        return near != null ? near : farFood(e -> e instanceof AbstractVillager v && v.isAlive() && !v.isBaby());
    }
}
