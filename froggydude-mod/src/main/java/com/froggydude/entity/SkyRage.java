/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.entity;

import com.froggydude.config.FroggyConfig;
import com.froggydude.entity.ai.FroggyFinisherGoal;
import com.froggydude.init.ModSounds;
import com.froggydude.network.ModNetwork;
import com.froggydude.network.SkyRagePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * (v0.7.62) A raiva do céu (item 6 da fila; vídeo do LM "MediaFire 13:44", 25-45 s). Quem matou ele, ele não morre:
 * <ol>
 * <li>fica mole no chão um instante e começa a SUBIR flutuando, devagar (no vídeo: ~3 blocos em ~3 s, o corpo mole, as
 * pernas penduradas), e depois cada vez mais rápido até virar um pontinho no céu (~50 blocos);</li>
 * <li>quem matou (e quem está perto) lê o aviso de conquista vermelho com sangue escorrendo "RUN FOR YOUR LIFE!!!! NOW!!" e
 * corre sem cansar até acabar (~10 s);</li>
 * <li>lá do alto ele segue por cima de quem matou e, aos 10 s, MERGULHA reto e muito rápido (no vídeo: do pontinho até a
 * cara em ~0,5 s), de pé e de braços abertos, até colar na cara; o grito rouco no mergulho;</li>
 * <li>a cara enche a tela, a tela fica vermelha e a pessoa morre (o mergulho mata na hora; LM 24/11);</li>
 * <li>ele fica na pose "()" da raiva uns 2 s e parte pro próximo. Volta com metade da vida.</li>
 * </ol>
 * (v0.7.63, LM 24/11) Com a voz de "profecia" dele (o vídeo de referência do LM, ~17 s): a voz começa na morte; ele
 * fica reto, tomba de costas, sobe um pouco e GIRA deitado em volta do próprio eixo (~5,5 voltas) até a voz acabar; aí
 * dispara pro céu e vem o aviso. E o mergulho dá pra DESVIAR (LM: "não matar o jogador logo de cara, ficaria
 * injogável").
 * (v0.7.64, LM 24/11, o vídeo do deserto) Sem a sombra no chão: o mergulho é em ONDA (sobe uns 3-4 blocos e volta, sem
 * parar de vir; v0.7.92, LM 26/11: a subida não, ela é lisa), e ele fica lá em cima NA FRENTE de quem matou, pra dar pra
 * ver ele vindo. O
 * mergulho vem em linha reta na pessoa, ondulando; a 5 blocos ele trava a mira: quem já saiu do caminho escapa (ele passa
 * reto e bate no chão: cratera pequena e tonto ~4 s, apanhando). Quem não saiu: a cara enche a tela, a câmera treme e o
 * vermelho vai subindo (~1,2 s) até a tela de morte.
 * (v0.7.65, LM 24/11) Ele SOBE durante a voz (girando), chega lá em cima no fim dela, fica ~1,2 s parado e
 * aí vem o GRITO novo (o "UHHH!!!" do vídeo do LM, esticado) com ele descendo em onda, chegando no fim do grito (v0.7.93,
 * LM 30/11: bem mais rápido, em ~1 s, com a onda curta e rápida; o resto do grito cobre a cara colada). O
 * desvio: até 5 blocos ele vem direto em ti, mirando onde tu vai estar (correr reto não salva); a 5 blocos trava a mira,
 * e só quem muda de rumo/para ali escapa.
 * Só com céu aberto em cima dele e num mundo com céu (no Nether não); quem matou tem que ser jogador (sobrevivência),
 * a até 64 blocos. Na dúvida, morre normal. Se quem matou sumir (saiu, mudou de mundo, foi longe), ele desce e caça normal.
 */
public final class SkyRage {

    /**
     * Parado antes de subir: o tombo do "sky_tip" (o emote original: curva pra frente ~1 s, arqueia pra trás subindo 1
     * bloco e deita no ar aos ~3,3-4 s; o vídeo da profecia do LM de 24/11 deita aos ~3,5 s da voz). Sobe quando ele
     * acaba de deitar.
     */
    static final int STILL = 74;
    /** A voz de "profecia" (froggydude.sky_prophecy, 17,1 s): sobe girando durante ela e chega lá em cima no fim. */
    static final int PROPHECY = 342;
    /**
     * O giro deitado (graus/tick), do fim do tombo até o fim da voz. Era ~5,5 voltas (LM 24/11: "umas 5-6 voltas",
     * contadas num repost que parece acelerado). (LM 01/12: "usa para caber certinho com o áudio original") Agora é o
     * ritmo do emote (90°/s, uma volta a cada 4 s) acertado pra caber na voz: 3,5 voltas (~94°/s), a última acabando
     * junto com ela. Meia volta a mais, como antes: ele termina virado pro mesmo lado, e o resto da cena não muda.
     */
    private static final float SPIN_RATE = 360F * 3.5F / (PROPHECY - STILL);
    /** Parado lá em cima depois da voz, antes do grito e do mergulho (LM: "uns 1,2 s"). */
    static final int PAUSE = 24;
    /** O grito do mergulho (froggydude.sky_scream, 2,44 s): ele chega na pessoa quando o grito acaba. */
    static final int SCREAM_TICKS = 49;
    /** Lá em cima: um pontinho ~32 blocos acima e ~24 na frente de quem matou (dá pra ver ele vindo). */
    private static final double TOP = 32.0D;
    private static final double HOVER_DIST = 24.0D;
    /**
     * A onda do mergulho: amplitude (blocos, pra cada lado) e período (ticks). (v0.7.93, LM 30/11: "subindo e descendo
     * (como onda) de forma muito rápida") Era um sobe-e-volta de 3,5 blocos a cada 12 ticks (0,6 s), na vertical: com o
     * mergulho rápido isso virava degrau (só freava a queda). Agora sobe e desce 2,2 blocos pra cada lado a cada 5 ticks
     * (0,25 s), de través na linha do mergulho: quem está embaixo vê ele subir e descer na tela.
     */
    private static final double WAVE_A = 2.2D;
    private static final int WAVE_T = 5;
    /** O mergulho começa aqui (ticks desde a morte): a voz e a pausa. */
    static final int DIVE_AT = PROPHECY + PAUSE;
    /** A esta distância ele trava a mira (LM: "precisa desviar antes de 5 blocos"). */
    static final double LOCK_DIST = 5.0D;
    /**
     * (v0.7.93) Mais rápido, ele trava a mira mais longe: quem desvia continua tendo esse tempo (ticks) entre a trava e a
     * chegada, como antes (a 5 blocos na velocidade de antes eram ~5-6 ticks).
     */
    private static final int LOCK_TICKS = 6;
    /** (v0.7.93, LM 30/11: "ele desce bem mais rápido em direção ao player") Do alto até a cara em ~1 s (era ~2,2 s). */
    private static final int DIVE_TICKS = 20;
    /** Chegando no ponto travado: quem está a mais que isso dele (na horizontal) escapou. */
    static final double HIT_R = 1.0D;
    /** Tonto depois de errar. */
    static final int STUN_TICKS = 80;
    /** Mergulho: a velocidade sai da distância (chega no fim do grito), entre estas (blocos/tick). */
    private static final double DIVE_MIN = 1.2D, DIVE_TOP = 5.0D;
    private static final int DIVE_MAX = 160;
    /**
     * Quanto ele afunda no chão no baque. (v0.7.64) Medido na gravação com a cara segurada ~1,3 s (o galope curvado parado):
     * 0,68 mostrava o alto da cabeça, 0,38 a coroa, 0,20 a cara; 0,15 põe os olhos na altura do olho.
     */
    private static final double SINK = 0.15D;
    /** A cara colada, a câmera tremendo e o vermelho subindo, antes de morrer (ticks). */
    private static final int FACE_TICKS = 24;
    /** Na pose "()" depois de matar. */
    static final int LAND_TICKS = 40;
    /** Fôlego infinito: a fome mínima pra poder correr. */
    private static final int SPRINT_FOOD = 7;

    public static final class Run {
        final UUID killer;
        final int startedAt;
        final List<UUID> runners;
        int phaseAt;
        double vy;
        boolean yelled;
        /** -1 = ainda não acertou. */
        int hitAt = -1;
        /** Chegou colado na cara (-1 = ainda não). */
        int arrivedAt = -1;
        /** Já trocou pra de pé e puxou a câmera (uns ticks antes de chegar). */
        boolean preLanded;
        /** Desceu sem matar (quem matou sumiu). */
        boolean aborting;
        /** Já mandou o aviso "RUN FOR YOUR LIFE" (no fim da voz). */
        boolean warned;
        /** A altura "sem a onda" (NaN = ainda não). */
        double baseY = Double.NaN;
        /** Onde ele começou a subir (null = ainda não). */
        @Nullable
        Vec3 riseFrom;
        /** O mergulho: blocos/tick (da distância, pra chegar no fim do grito). */
        double diveSpeed = 1.0D;
        /** Onde quem matou estava no tick anterior (pra mirar onde ela vai estar). */
        @Nullable
        Vec3 prevK;
        /** De que lado de quem matou ele fica lá em cima (na horizontal, pra onde ela olhava no aviso). */
        Vec3 side = new Vec3(0, 0, 1);
        /** O mergulho: o ponto na linha reta (a onda vai por cima disso) e a direção. */
        @Nullable
        Vec3 base;
        Vec3 dir = new Vec3(0, -1, 0);
        /** A mira travada (a 5 blocos; null = ainda seguindo a pessoa). */
        @Nullable
        Vec3 lock;
        /** Já decidiu: pegou (vai pra cara) ou errou (passa reto e bate no chão). */
        boolean committed;
        boolean missing;

        Run(UUID killer, int startedAt, List<UUID> runners) {
            this.killer = killer;
            this.startedAt = startedAt;
            this.runners = runners;
        }
    }

    private SkyRage() {
    }

    /** Na morte: sorteia e, se der, começa (devolve true = não morre). */
    public static boolean tryStart(FroggydudeEntity froggy, DamageSource source) {
        if (!(froggy.level() instanceof ServerLevel level)) return false;
        if (!(source.getEntity() instanceof ServerPlayer killer) || killer.isCreative() || killer.isSpectator()) return false;
        if (froggy.getRandom().nextInt(100) >= FroggyConfig.get(FroggyConfig.RAIVA_CEU_CHANCE)) return false;
        return start(froggy, killer, false);
    }

    /** Começa agora contra {@code killer} (também pelo /froggydude ceu, que ignora a chance). */
    public static boolean start(FroggydudeEntity froggy, ServerPlayer killer, boolean command) {
        if (!(froggy.level() instanceof ServerLevel level) || killer.level() != level) return false;
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            froggy.brainLog("raiva do céu: sem céu aqui");
            return false;
        }
        if (!level.canSeeSky(froggy.blockPosition().above(2))) {
            froggy.brainLog("raiva do céu: teto em cima dele");
            return false;
        }
        if (froggy.distanceTo(killer) > 64.0F) return false;
        List<UUID> runners = new ArrayList<>();
        for (Player p : level.players()) {
            if (p instanceof ServerPlayer sp && !sp.isSpectator() && (sp == killer || sp.distanceTo(froggy) <= 64.0F)) {
                runners.add(sp.getUUID());
                // a voz de profecia presa na pessoa (segue ela, não some se correr)
                sp.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(
                        ModSounds.SKY_PROPHECY.get()), SoundSource.HOSTILE, sp, 1.0F, 1.0F, froggy.getRandom().nextLong()));
            }
        }
        Run run = new Run(killer.getUUID(), froggy.tickCount, runners);
        run.phaseAt = froggy.tickCount;
        froggy.beginSkyRage(run); // corta a fala de morte (ela começou no mesmo tick: as duas tocavam juntas)
        // (v0.7.70) a profecia segura o canal da voz pelo tempo dela (17 s): nada fala por cima
        froggy.holdVoice(ModSounds.SKY_PROPHECY.get(), FroggydudeEntity.voiceTicks(ModSounds.SKY_PROPHECY.get()));
        froggy.level().playSound(null, froggy.getX(), froggy.getY() + 1.0D, froggy.getZ(), ModSounds.CONTORT_CRACK.get(),
                SoundSource.HOSTILE, 3.0F, 0.8F);
        froggy.brainLog("raiva do céu: " + killer.getScoreboardName() + " me matou; subo e mergulho nele"
                + (command ? " (comando)" : ""));
        return true;
    }

    public static void tick(FroggydudeEntity froggy, Run run) {
        if (!(froggy.level() instanceof ServerLevel level)) return;
        int t = froggy.tickCount - run.startedAt;
        ServerPlayer killer = level.getServer().getPlayerList().getPlayer(run.killer);
        boolean valid = killer != null && killer.isAlive() && killer.level() == level && !killer.isCreative()
                && !killer.isSpectator() && killer.distanceTo(froggy) < 160.0F;
        if (run.hitAt < 0 && run.warned) stamina(level, run);
        FroggyState s = froggy.getFroggyState();
        if (!valid && run.hitAt < 0 && !run.aborting) {
            run.aborting = true;
            froggy.brainLog("raiva do céu: quem me matou sumiu; desço");
            for (UUID id : run.runners) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p == null) continue;
                ModNetwork.sendSkyRage(p, SkyRagePacket.END, 0);
                p.connection.send(new ClientboundStopSoundPacket(ModSounds.SKY_PROPHECY.get().getLocation(), SoundSource.HOSTILE));
            }
        }
        froggy.setDeltaMovement(Vec3.ZERO);
        froggy.fallDistance = 0F;
        if (run.aborting) {
            // desce devagar até o chão e volta a caçar
            Vec3 at = froggy.position();
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
            double y = Math.max(ground, at.y - 0.9D);
            froggy.moveTo(at.x, y, at.z, froggy.getYRot(), 0F);
            if (y <= ground + 0.01D) froggy.endSkyRage();
            return;
        }
        if (s == FroggyState.SKY_RISE) {
            Vec3 at = froggy.position();
            if (t < STILL) return;
            if (run.riseFrom == null) {
                run.riseFrom = at;
                Vec3 look = killer.getViewVector(1.0F).multiply(1, 0, 1); // lá em cima: na frente de onde ela olha
                run.side = look.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : look.normalize();
            }
            // sobe durante a voz (devagar no começo, devagar no fim) até o lugar lá em cima, na frente dela, girando;
            // chega no fim da voz e fica lá. (v0.7.92, LM 26/11: "quando ele cai e começa a subir, ele não fica em
            // movimento de ondas, ele fica normal. Só quando ele desce do céu que fica em movimento de ondas") Subida
            // lisa, sem a onda; a onda é só no mergulho.
            Vec3 hover = hoverSpot(killer, run, level);
            double pr = Mth.clamp((t - STILL) / (double) (PROPHECY - STILL), 0.0D, 1.0D);
            double e = pr * pr * (3.0D - 2.0D * pr);
            Vec3 b = run.riseFrom.add(hover.subtract(run.riseFrom).scale(e));
            run.baseY = b.y;
            double nx = b.x, nz = b.z, ny = b.y;
            if (t >= PROPHECY && !run.warned) warn(froggy, run, killer, level);
            // deitado, girando em volta do próprio eixo durante a voz (como um espeto); subindo, meio girando, devagar
            float spin = Mth.wrapDegrees(froggy.getYRot() + (t < PROPHECY ? SPIN_RATE : 1.6F));
            froggy.moveTo(nx, ny, nz, spin, 0F);
            froggy.setYHeadRot(spin);
            froggy.setYBodyRot(spin);
            if (t >= DIVE_AT) beginDive(froggy, run, killer);
            return;
        }
        if (s == FroggyState.SKY_STUN) {
            if (froggy.stateTicks() >= STUN_TICKS) froggy.endSkyRage();
            return;
        }
        if (s == FroggyState.SKY_LAND) {
            if (froggy.stateTicks() >= LAND_TICKS) froggy.endSkyRage();
            return;
        }
        if (s == FroggyState.SKY_DIVE || run.preLanded) {
            if (run.hitAt >= 0) {
                // acertou: na cara (a tela dela fica vermelha) e depois desce pro chão na pose "()"
                if (froggy.tickCount - run.hitAt >= 6) land(froggy, level);
                return;
            }
            if (run.arrivedAt >= 0) {
                // colado na cara: o cliente (sem deslize) mostra ele aqui no tick seguinte; a cara enche a tela uns 2
                // ticks e aí vem o vermelho
                Vec3 face = faceSpot(killer);
                froggy.moveTo(face.x, face.y, face.z, yawTo(face, killer), 0F);
                froggy.setYHeadRot(froggy.getYRot());
                froggy.setYBodyRot(froggy.getYRot());
                if (Boolean.getBoolean("froggydude.debug")) {
                    System.out.println(String.format(java.util.Locale.ROOT,
                            "[FROGGYDEBUG] ceu cara t=%d froggy y=%.2f jogador y=%.2f olho=%.2f dist=%.2f estado=%s furia=%s",
                            froggy.tickCount - run.arrivedAt, froggy.getY(), killer.getY(), killer.getEyeY(),
                            froggy.position().subtract(killer.position()).horizontalDistance(), froggy.getFroggyState(),
                            froggy.isFrenzyActive()));
                }
                if (froggy.tickCount - run.arrivedAt >= FACE_TICKS) hit(froggy, run, killer, level);
                return;
            }
            int dt = froggy.tickCount - run.phaseAt;
            if (run.base == null) run.base = froggy.position();
            if (run.missing) {
                // passou reto (a pessoa saiu do caminho): segue na mesma direção até bater no chão
                Vec3 n = run.base.add(run.dir.scale(Math.max(1.2D, run.diveSpeed * 1.5D)));
                BlockPos bp = BlockPos.containing(n);
                boolean ground = !level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()
                        || n.y <= level.getMinBuildHeight() + 1;
                if (ground || dt > DIVE_MAX) {
                    crash(froggy, run, run.base, level);
                    return;
                }
                run.base = n;
                froggy.moveTo(n.x, n.y, n.z, froggy.getYRot(), 0F);
                return;
            }
            if (run.committed) {
                // pegou: vai pra cara dela (curvado, a cara na altura do olho)
                Vec3 face = faceSpot(killer);
                Vec3 d = face.subtract(run.base);
                double len = d.length();
                double fast = Math.max(1.2D, run.diveSpeed * 1.5D);
                if (len <= fast || dt > DIVE_MAX) {
                    froggy.moveTo(face.x, face.y, face.z, yawTo(face, killer), 0F);
                    froggy.setYHeadRot(froggy.getYRot());
                    froggy.setYBodyRot(froggy.getYRot());
                    run.arrivedAt = froggy.tickCount;
                    return;
                }
                run.base = run.base.add(d.scale(fast / len));
                froggy.moveTo(run.base.x, run.base.y, run.base.z, yawTo(run.base, killer), 0F);
                froggy.setFaceYawSynced(froggy.getYRot()); // (v0.7.94) de frente pra ela (ver o mergulho abaixo)
                return;
            }
            // mira onde ela vai estar quando ele chegar (correndo reto não adianta); a 5 blocos trava
            Vec3 k = killer.position();
            Vec3 vel = run.prevK == null ? Vec3.ZERO : k.subtract(run.prevK).multiply(1, 0, 1);
            run.prevK = k;
            if (vel.length() > 0.6D) vel = vel.normalize().scale(0.6D); // teleporte/pérola: não conta
            Vec3 chest = k.add(0, 1.0D, 0);
            double eta = Math.min(30.0D, run.base.distanceTo(chest) / run.diveSpeed);
            Vec3 lead = chest.add(vel.scale(eta));
            double lockDist = Math.max(LOCK_DIST, run.diveSpeed * LOCK_TICKS);
            if (run.lock == null && run.base.distanceTo(lead) <= lockDist) {
                run.lock = lead; // a 5 blocos: trava a mira aqui
                froggy.brainLog(String.format(java.util.Locale.ROOT, "raiva do céu: travei a mira em %s (t=%d, %.1f blocos, adiantado %.1f)",
                        killer.getScoreboardName(), froggy.tickCount - run.startedAt, run.base.distanceTo(chest), lead.distanceTo(chest)));
            }
            Vec3 aim = run.lock != null ? run.lock : lead;
            Vec3 d = aim.subtract(run.base);
            double len = d.length();
            if (run.lock != null && len <= run.diveSpeed * 1.5D) {
                // chegou no ponto travado: ainda está ali? pega. Saiu? passa reto
                double off = Math.sqrt((k.x - aim.x) * (k.x - aim.x) + (k.z - aim.z) * (k.z - aim.z));
                froggy.brainLog(String.format(java.util.Locale.ROOT, "raiva do céu: cheguei (t=%d), a %.2f blocos da mira",
                        froggy.tickCount - run.startedAt, off));
                if (off <= HIT_R && Math.abs(k.y + 1.0D - aim.y) < 2.5D) {
                    run.committed = true;
                    run.preLanded = true;
                    froggy.setFroggyState(FroggyState.CHASE); // o galope curvado da fúria: a cara na altura do olho
                    froggy.setRunningFlag(true);
                    froggy.setMovingFlag(true); // segura a corrida curvada (a cara na altura do olho) o tempo todo
                    ModNetwork.sendSkyRage(killer, SkyRagePacket.FACE, 0); // a câmera dela vem pra cara dele, tremendo
                } else {
                    run.missing = true;
                    froggy.brainLog(String.format(java.util.Locale.ROOT, "raiva do céu: %s desviou (%.1f blocos)",
                            killer.getScoreboardName(), off));
                }
                return;
            }
            if (len > 1.0E-4D) run.dir = d.scale(1.0D / len);
            Vec3 n = run.base.add(run.dir.scale(Math.min(len, run.diveSpeed)));
            run.base = n;
            // a onda de través na linha do mergulho (o "pra cima" dela: sobe e desce na tela de quem está embaixo),
            // sumindo perto da trava (chega reto na mira)
            double taper = Mth.clamp((n.distanceTo(aim) - lockDist) / 4.0D, 0.0D, 1.0D);
            Vec3 up = new Vec3(0, 1, 0).subtract(run.dir.scale(run.dir.y));
            up = up.lengthSqr() < 1.0E-4D ? new Vec3(0, 1, 0) : up.normalize();
            double off = wave(dt) * taper;
            Vec3 at = n.add(up.scale(off));
            double y = at.y;
            froggy.moveTo(at.x, y, at.z, yawTo(n, killer), 0F);
            // (v0.7.94, LM 30/11: "ele desce de costas por algum motivo") o giro chega no cliente pelo pacote de movimento,
            // que no mergulho rápido às vezes não pegava (na gravação da 0.7.93 o cliente ficou virado a -142°, o resto
            // do giro deitado da subida). O rosto sincronizado (o corpo obedece ele nas cenas) não se perde.
            froggy.setFaceYawSynced(froggy.getYRot());
            if (Boolean.getBoolean("froggydude.debug")) {
                System.out.println(String.format(java.util.Locale.ROOT, "[FROGGYDEBUG] ceu mergulho dt=%d y=%.2f reta=%.2f onda=%.2f falta=%.1f yRot=%.0f",
                        dt, y, n.y, off, n.distanceTo(aim), Mth.wrapDegrees(froggy.getYRot())));
            }
            // atravessando teto/árvore: o estrondo dos blocos (sem quebrar nada)
            BlockPos bp = BlockPos.containing(at.x, y + 1.0D, at.z);
            BlockState bs = level.getBlockState(bp);
            if (!bs.isAir() && !bs.getCollisionShape(level, bp).isEmpty()) {
                level.levelEvent(2001, bp, Block.getId(bs));
            }
            return;
        }
    }

    /** A onda: sobe e desce WAVE_A pra cada lado, uma volta a cada WAVE_T ticks. */
    private static double wave(int k) {
        return WAVE_A * Math.sin(2.0D * Math.PI * k / WAVE_T);
    }

    /** Lá em cima: na frente de quem matou (do lado que ela olhava no aviso), alto. */
    private static Vec3 hoverSpot(ServerPlayer killer, Run run, ServerLevel level) {
        double y = Math.min(killer.getY() + TOP, level.getMaxBuildHeight() - 8);
        return new Vec3(killer.getX() + run.side.x * HOVER_DIST, y, killer.getZ() + run.side.z * HOVER_DIST);
    }

    /** Acabou a voz: o aviso "RUN FOR YOUR LIFE" e a corrida sem cansar (~10 s) até o mergulho. */
    private static void warn(FroggydudeEntity froggy, Run run, ServerPlayer killer, ServerLevel level) {
        run.warned = true;
        for (UUID id : run.runners) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) ModNetwork.sendSkyRage(p, SkyRagePacket.RUN, PAUSE + SCREAM_TICKS);
        }
        froggy.brainLog("raiva do céu: acabou a profecia; lá em cima, mergulho daqui a " + PAUSE / 20.0F + " s");
    }

    /** Errou: bate no chão onde passou, cratera pequena, quem estava perto é jogado, e fica tonto. */
    private static void crash(FroggydudeEntity froggy, Run run, Vec3 at, ServerLevel level) {
        BlockPos base = BlockPos.containing(at.x, at.y + 0.5D, at.z);
        for (int i = 0; i < 6 && level.getBlockState(base.below()).getCollisionShape(level, base.below()).isEmpty(); i++) {
            base = base.below();
        }
        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            // a cratera: uma bacia rasa (raio 2, 1 de fundo; 2 no meio), só terra/pedra/areia (nada com conteúdo, nada duro)
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > 5) continue;
                    for (int dy = 1; dy <= (d2 <= 1 ? 2 : 1); dy++) {
                        BlockPos q = base.offset(dx, -dy, dz);
                        BlockState bs = level.getBlockState(q);
                        float hard = bs.getDestroySpeed(level, q);
                        if (bs.isAir() || hard < 0F || hard > 3.0F || bs.hasBlockEntity() || !bs.getFluidState().isEmpty()) continue;
                        level.destroyBlock(q, false, froggy);
                    }
                }
            }
        }
        base = base.below();
        while (base.getY() > level.getMinBuildHeight()
                && level.getBlockState(base.below()).getCollisionShape(level, base.below()).isEmpty()) {
            base = base.below();
        }
        froggy.moveTo(at.x, base.getY(), at.z, froggy.getYRot(), 0F);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, base.getY() + 0.5D, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, base.getY() + 0.3D, at.z, 30, 1.5D, 0.2D, 1.5D, 0.02D);
        level.playSound(null, at.x, base.getY(), at.z, ModSounds.SKY_LAND.get(), SoundSource.HOSTILE, 4.0F, 0.8F);
        level.playSound(null, at.x, base.getY(), at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 3.0F, 0.7F);
        for (Player p : level.players()) {
            double d = p.position().distanceTo(at);
            if (d < 6.0D && !p.isSpectator()) {
                Vec3 push = p.position().subtract(at).multiply(1, 0, 1);
                push = push.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : push.normalize();
                p.push(push.x * 0.9D, 0.45D, push.z * 0.9D);
                p.hurtMarked = true;
            }
        }
        for (UUID id : run.runners) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) ModNetwork.sendSkyRage(p, SkyRagePacket.END, 0);
        }
        run.hitAt = froggy.tickCount; // a corrida sem cansar acaba
        froggy.setSnap(false);
        froggy.setRunningFlag(false);
        froggy.noPhysics = false;
        froggy.setNoGravity(false);
        froggy.setFroggyState(FroggyState.SKY_STUN);
        froggy.brainLog("raiva do céu: errei, bati no chão; tonto");
    }

    private static void beginDive(FroggydudeEntity froggy, Run run, ServerPlayer killer) {
        run.phaseAt = froggy.tickCount;
        run.base = new Vec3(froggy.getX(), Double.isNaN(run.baseY) ? froggy.getY() : run.baseY, froggy.getZ());
        // (v0.7.93) chega em ~1 s, no meio do grito (o resto do grito cobre a cara colada e o vermelho); era no fim dele
        double dist = run.base.distanceTo(killer.position().add(0, 1.0D, 0));
        run.diveSpeed = Mth.clamp(dist / DIVE_TICKS, DIVE_MIN, DIVE_TOP);
        froggy.setSnap(true); // o cliente sem deslize: senão o mergulho chegava atrasado
        froggy.setFroggyState(FroggyState.SKY_DIVE);
        froggy.openMouth(60);
        // em fúria (a fase 2, sem a contorção): curvado, a cara dele fica na altura do olho de quem ele encara (igual ao
        // susto do beco); em pé normal o modelo é bem mais alto que a caixa e a câmera via o peito. E é a raiva que fica
        // quando ele parte pro próximo
        if (!froggy.isFrenzyActive()) froggy.startFrenzy(400);
        // (v0.7.65) o grito novo (o "UHHH!!!" do vídeo do LM, esticado): preso em quem matou (segue ela, alto), e no lugar
        // dele pros outros
        killer.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(
                ModSounds.SKY_SCREAM.get()), SoundSource.HOSTILE, killer, 1.0F, 1.0F, froggy.getRandom().nextLong()));
        froggy.level().playSound(killer, froggy.getX(), froggy.getY(), froggy.getZ(), ModSounds.SKY_SCREAM.get(),
                SoundSource.HOSTILE, 8.0F, 1.0F);
        froggy.holdVoice(ModSounds.SKY_SCREAM.get(), FroggydudeEntity.voiceTicks(ModSounds.SKY_SCREAM.get())); // (v0.7.70)
        froggy.brainLog("raiva do céu: mergulho em " + killer.getScoreboardName());
    }

    private static void hit(FroggydudeEntity froggy, Run run, ServerPlayer killer, ServerLevel level) {
        run.hitAt = froggy.tickCount;
        ModNetwork.sendSkyRage(killer, SkyRagePacket.HIT, 0);
        for (UUID id : run.runners) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null && p != killer) ModNetwork.sendSkyRage(p, SkyRagePacket.END, 0);
        }
        level.playSound(null, killer.getX(), killer.getY(), killer.getZ(), ModSounds.SKY_LAND.get(), SoundSource.HOSTILE, 3.0F, 1.0F);
        level.playSound(null, killer.getX(), killer.getY(), killer.getZ(), ModSounds.CRACK.get(), SoundSource.HOSTILE, 2.5F, 0.9F);
        killer.hurt(FroggyFinisherGoal.devoured(level, froggy), Float.MAX_VALUE);
        froggy.brainLog("raiva do céu: matei " + killer.getScoreboardName());
    }

    /** Desce pro chão embaixo de onde está e fica na pose "()". */
    private static void land(FroggydudeEntity froggy, ServerLevel level) {
        Vec3 at = froggy.position();
        BlockPos p = BlockPos.containing(at.x, at.y + 0.5D, at.z);
        for (int i = 0; i < 6 && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty(); i++) {
            p = p.below();
        }
        froggy.moveTo(at.x, p.getY(), at.z, froggy.getYRot(), 0F);
        froggy.setSnap(false);
        froggy.setRunningFlag(false);
        froggy.setMovingFlag(false);
        froggy.setFroggyState(FroggyState.SKY_LAND);
    }

    /** Fôlego infinito pra quem foi avisado: sem gastar fome e com fome pra correr. */
    private static void stamina(ServerLevel level, Run run) {
        for (UUID id : run.runners) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p == null || !p.isAlive()) continue;
            var food = p.getFoodData();
            food.addExhaustion(-food.getExhaustionLevel());
            if (food.getFoodLevel() < SPRINT_FOOD) food.setFoodLevel(SPRINT_FOOD);
        }
    }

    /**
     * Colado na cara: 0,45 bloco na frente dela, na horizontal, nos pés dela, um tico à esquerda; de pé (TAUNT) a cara dele
     * fica na altura do olho dela (igual ao susto do beco). Na chegada a câmera dela é puxada pra frente
     * (SkyRagePacket.FACE): olhando pro pontinho lá em cima, ela via o corpo dele por baixo e não a cara.
     */
    static Vec3 faceSpot(ServerPlayer p) {
        Vec3 flat = p.getViewVector(1.0F).multiply(1, 0, 1);
        flat = flat.lengthSqr() < 1.0E-4D ? new Vec3(0, 0, 1) : flat.normalize();
        Vec3 left = new Vec3(flat.z, 0, -flat.x);
        Vec3 at = p.position().add(flat.scale(0.45D)).add(left.scale(0.12D));
        // o baque afunda ele um tico no chão: a cabeça dele (o modelo é bem mais alto que a caixa) desce até o olho dela
        return new Vec3(at.x, p.getY() - SINK, at.z);
    }

    private static float yawTo(Vec3 from, ServerPlayer p) {
        Vec3 d = p.position().subtract(from);
        if (d.horizontalDistanceSqr() < 1.0E-4D) return p.getYRot() + 180.0F;
        return (float) (Math.atan2(d.z, d.x) * (180D / Math.PI)) - 90.0F;
    }

    /** Pra mensagens de depuração. */
    @Nullable
    static String phase(FroggydudeEntity f) {
        return f.getFroggyState().name();
    }
}
