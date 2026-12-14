package com.becomehim.client;

import com.becomehim.BecomeHim;
import com.becomehim.LmMode;
import com.becomehim.LmModes;
import com.becomehim.LmMove;
import com.becomehim.LmWallClimb;
import com.becomehim.network.LmNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** O dia a dia do cliente: abrir a roda, os pulos, o corpo do FroggyDude e as patadas do galope. */
@Mod.EventBusSubscriber(modid = BecomeHim.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LmClientEvents {

    /** Dois toques no agachar com até isso de intervalo abrem a roda. */
    private static final int DOUBLE_TAP = 8;
    /** Segurando o agachar esse tempo (no chão), o próximo pulo é o super alto. */
    private static final int CHARGE = 14;
    /** Soltou o agachar: o pulo carregado ainda vale por esse tempo. */
    private static final int CHARGE_KEEP = 10;
    /** Pulo super alto (~11 blocos, como o do Froggydude caindo em cima). */
    private static final double SKY_VY = 1.5D;
    private static final double SKY_PUSH = 0.15D;
    /** Bote galopando: empurrão pra frente e um tiquinho mais alto. */
    private static final double LEAP_PUSH = 0.3D;
    private static final double LEAP_UP = 1.08D;
    /** O mortal gira em volta da cintura (o meio do corpo, ~0,95 bloco do chão). */
    private static final double FLIP_PIVOT = 0.95D;

    private static int ticks;
    private static int lastShiftTap = -100;
    private static int charge;
    private static int chargeReleasedAt = -100;
    private static boolean charged;

    /** Patadas do galope de cada jogador: relógio da passada e qual pata. */
    private static final Map<Integer, double[]> STRIDES = new HashMap<>();

    private LmClientEvents() {
    }

    static int ticks() {
        return ticks;
    }

    static boolean serverHasMod() {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        return conn != null && LmNetwork.CHANNEL.isRemotePresent(conn.getConnection());
    }

    static void chooseMode(LmMode mode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        // aplica na hora (o servidor confirma); servidor sem o mod: só eu vejo
        LmModes.setClient(mc.player.getUUID(), mode);
        if (serverHasMod()) LmNetwork.CHANNEL.sendToServer(new LmNetwork.SetMode(mode));
        LmHud.toast(Component.translatable("becomehim.mode.toast." + mode.id));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            STRIDES.clear();
            return;
        }
        input(mc, p);
        chargeTick(p);
        LmMoves.tick();
        strides(mc);
        wallBodies(mc);
    }

    /** Graus por tick que o corpo vira pra ficar de frente pra parede (até 35 graus: 2 ticks). */
    private static final float WALL_TURN = 20F;

    /**
     * (v0.3.5) Subindo a parede: o corpo vira reto de frente pra ela, com as patas no plano dos blocos (sem
     * flutuar), mesmo chegando meio torto. No fim do tick, depois do vanilla virar o corpo (o desenho mistura do
     * tick anterior pra esse, sem tranco), e não no desenho (que também desenha o boneco do inventário).
     */
    private static void wallBodies(Minecraft mc) {
        if (mc.level == null) return;
        for (AbstractClientPlayer pl : mc.level.players()) {
            Direction wall = LmWallClimb.climbingWall(pl);
            if (wall != null) pl.yBodyRot = Mth.approachDegrees(pl.yBodyRot, wall.toYRot(), WALL_TURN);
        }
    }

    private static void input(Minecraft mc, LocalPlayer p) {
        while (LmKeys.WHEEL.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new LmWheelScreen(LmKeys.WHEEL.getKey().getValue()));
        }
        while (LmKeys.CAMERA.consumeClick()) {
            LmCamera.next();
        }
        // dois toques no agachar (funciona com qualquer botão do Zalith, até o fixo)
        while (mc.options.keyShift.consumeClick()) {
            if (ticks - lastShiftTap <= DOUBLE_TAP && mc.screen == null) {
                lastShiftTap = -100;
                mc.setScreen(new LmWheelScreen(InputConstants.UNKNOWN.getValue()));
            } else {
                lastShiftTap = ticks;
            }
        }
    }

    /**
     * Segurar o agachar no chão carrega o pulo super alto (tremidinha + som quando fica pronto).
     * (0.7.3) Só parado: andando agachado (em pé ou correndo de 4) é só andar mais devagar.
     */
    private static void chargeTick(LocalPlayer p) {
        boolean froggy = LmModes.get(p).froggy();
        if (froggy && p.isShiftKeyDown() && p.onGround() && !LmAnims.moving(p)) {
            charge++;
            if (charge == CHARGE) {
                charged = true;
                p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), BecomeHim.CHARGED.get(), SoundSource.PLAYERS,
                        0.8F, 1.0F, false);
                for (int i = 0; i < 8; i++) {
                    double a = i / 8D * Math.PI * 2D;
                    p.level().addParticle(BecomeHim.DUST_PUFF.get(), p.getX() + Math.cos(a) * 0.4D, p.getY() + 0.05D,
                            p.getZ() + Math.sin(a) * 0.4D, Math.cos(a) * 0.05D, 0.01D, Math.sin(a) * 0.05D);
                }
            }
        } else {
            if (charge >= CHARGE) chargeReleasedAt = ticks;
            charge = 0;
            if (!froggy || ticks - chargeReleasedAt > CHARGE_KEEP) charged = false;
        }
    }

    /** Os pulos do FroggyDude (só o próprio jogador: o movimento dele é do cliente). */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer p) || p != Minecraft.getInstance().player) return;
        LmMode mode = LmModes.get(p);
        if (!mode.froggy()) return;
        Vec3 v = p.getDeltaMovement();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        if (charged) {
            charged = false;
            charge = 0;
            p.setDeltaMovement(v.x + fx * SKY_PUSH, SKY_VY, v.z + fz * SKY_PUSH);
            LmMoves.local(p, LmMove.SKY);
        } else if (mode == LmMode.FRENZY) {
            // em pé curvado: pulo normal (no vídeo ele não pula de sapo na fase 2)
            return;
        } else if (mode == LmMode.GALLOP && p.isSprinting()) {
            p.setDeltaMovement(v.x + fx * LEAP_PUSH, v.y * LEAP_UP, v.z + fz * LEAP_PUSH);
            LmMoves.local(p, LmMove.LEAP);
        } else if (mode == LmMode.GALLOP) {
            LmMoves.local(p, LmMove.HOP);
        }
    }

    /**
     * O jogo abre o campo de visão conforme a velocidade: com o galope (2,5x) a tela
     * ficava estourada de tão aberta. Conta só a corrida normal.
     */
    @SubscribeEvent
    public static void onFov(ComputeFovModifierEvent event) {
        Player p = event.getPlayer();
        if (!LmModes.get(p).fast() || p.isUsingItem()) return;
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        float walk = p.getAbilities().getWalkingSpeed();
        if (speed == null || walk <= 0F) return;
        double base = speed.getBaseValue() * (p.isSprinting() ? 1.3D : 1D);
        float f = p.getAbilities().flying ? 1.1F : 1F;
        f *= ((float) base / walk + 1F) / 2F;
        // um pouquinho mais aberto que a corrida comum: dá a sensação de velocidade
        if (p.isSprinting()) f *= 1.05F;
        event.setNewFovModifier(Mth.lerp(Minecraft.getInstance().options.fovEffectScale().get().floatValue(), 1F, f));
    }

    // ---------------------------------------------------------------------- corpo

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (LmCamera.hides(player)) {
            event.setCanceled(true);
            return;
        }
        if (!(player instanceof AbstractClientPlayer p) || !LmModes.get(p).froggy() || !replaceable(p)) return;
        event.setCanceled(true);
        LmActsClient.faceBody(p);
        boolean knocked = LmKnockClient.apply(event.getPoseStack(), p, event.getPartialTick());
        boolean flipping = flip(event.getPoseStack(), p, event.getPartialTick());
        LmRenderer.get().render(p, p.getYRot(), event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight());
        if (flipping) event.getPoseStack().popPose();
        if (knocked) event.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Pre<?, ?> event) {
        if (LmCamera.hides(event.getEntity())) event.setCanceled(true);
    }

    /** O mortal: o corpo inteiro dá a volta pra trás em torno do meio dele (a cintura). */
    private static boolean flip(PoseStack pose, AbstractClientPlayer p, float partial) {
        float turn = LmMoves.flipTurn(p, partial);
        if (turn < 0F) return false;
        float k = turn * turn * (3F - 2F * turn);
        float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
        pose.pushPose();
        pose.translate(0D, FLIP_PIVOT, 0D);
        // em volta da direita do corpo: o ângulo positivo tomba pra trás (igual cair de costas)
        pose.mulPose(new Quaternionf().rotationAxis(Mth.TWO_PI * k, -Mth.cos(yaw), 0F, -Mth.sin(yaw)));
        pose.translate(0D, -FLIP_PIVOT, 0D);
        return true;
    }

    /**
     * Dormindo, de élitro, montado ou espectador: o corpo de jogador normal. (v0.3.9) Nadando agora é o boneco do
     * FroggyDude com o nado do vídeo (antes, nadando, voltava o jogador normal com o nado padrão do jogo).
     */
    private static boolean replaceable(AbstractClientPlayer p) {
        return !p.isSpectator() && !p.isSleeping() && !p.isFallFlying() && !p.isAutoSpinAttack() && !p.isPassenger();
    }

    // ------------------------------------------------------------- galope: patadas

    /**
     * Cada patada levanta poeira e terra; as de trás fazem o barulho do galope (igual ao
     * Froggydude: duas patadas por passada, ~5 ticks por passada na velocidade 1).
     */
    private static void strides(Minecraft mc) {
        for (AbstractClientPlayer p : mc.level.players()) {
            LmMode mode = LmModes.get(p);
            if (!mode.fast() || p.isSpectator() || p.isInvisible() || !replaceable(p) || p.isVisuallySwimming()
                    || LmTransformClient.busy(p)) {
                STRIDES.remove(p.getId());
                continue;
            }
            double v = LmAnims.groundSpeed(p);
            if (!p.onGround() || v < 0.05D || p.isShiftKeyDown()) continue;
            double[] s = STRIDES.computeIfAbsent(p.getId(), k -> new double[2]);
            s[0] += LmAnims.runSpeed(v);
            // galope: 2 patadas por passada de 5 ticks; fase 2 (run_frenzy, 0,3 s): 2 passos em 6 ticks
            double every = mode == LmMode.FRENZY ? 3.0D : 2.5D;
            if (s[0] >= every) {
                s[0] -= every;
                s[1] = s[1] > 0D ? 0D : 1D;
                strideEffects(p, s[1] > 0D, p.isSprinting(), mode == LmMode.FRENZY);
            }
        }
    }

    private static void strideEffects(AbstractClientPlayer p, boolean hind, boolean fast, boolean biped) {
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double off = biped ? 0.1D : hind ? -0.45D : 0.55D;
        double px = p.getX() + fx * off, pz = p.getZ() + fz * off;
        var rnd = p.getRandom();
        int puffs = biped ? (fast ? 9 : 4) : fast ? 6 : 3;
        for (int i = 0; i < puffs; i++) {
            double side = (rnd.nextDouble() - 0.5D) * 0.12D;
            p.level().addParticle(BecomeHim.DUST_PUFF.get(),
                    px + (rnd.nextDouble() - 0.5D) * 0.7D, p.getY() + 0.08D, pz + (rnd.nextDouble() - 0.5D) * 0.7D,
                    -fx * (0.02D + rnd.nextDouble() * 0.05D) + fz * side, 0.004D + rnd.nextDouble() * 0.012D,
                    -fz * (0.02D + rnd.nextDouble() * 0.05D) - fx * side);
        }
        if (biped) {
            // fase 2: só o passo pesado no bloco, a cada pé
            BlockState under = p.getBlockStateOn();
            SoundType type = under.getSoundType();
            p.level().playLocalSound(px, p.getY(), pz, type.getStepSound(), SoundSource.PLAYERS,
                    type.getVolume() * 0.4F, type.getPitch() * 0.8F, false);
        } else if (hind) {
            float pitch = 0.9F + rnd.nextFloat() * 0.2F;
            p.level().playLocalSound(px, p.getY(), pz, BecomeHim.GALLOP.get(), SoundSource.PLAYERS,
                    fast ? 0.7F : 0.45F, pitch, false);
            BlockState under = p.getBlockStateOn();
            SoundType type = under.getSoundType();
            p.level().playLocalSound(px, p.getY(), pz, type.getStepSound(), SoundSource.PLAYERS,
                    type.getVolume() * 0.35F, type.getPitch() * 0.75F, false);
        }
        BlockState below = p.getBlockStateOn();
        if (below.isAir()) return;
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, below);
        // câmera de cinema rente ao chão: a terra voando bem na lente vira um quadrado marrom na tela
        if (p == Minecraft.getInstance().player && LmCamera.active()) return;
        for (int i = 0; i < 3; i++) {
            p.level().addParticle(crumbs, px + (rnd.nextDouble() - 0.5D) * 0.5D, p.getY() + 0.1D,
                    pz + (rnd.nextDouble() - 0.5D) * 0.5D,
                    -fx * 0.15D + (rnd.nextDouble() - 0.5D) * 0.15D, 0.18D, -fz * 0.15D + (rnd.nextDouble() - 0.5D) * 0.15D);
        }
    }

    /**
     * (0.7.3) Renasceu (ou trocou de mundo): o jogador novo começa do zero, sem golpe, pulo carregado ou
     * passada do corpo de antes.
     */
    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        LmMoves.clear();
        STRIDES.clear();
        LmPunch.clear();
        charged = false;
        charge = 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        LmModes.clearClient();
        LmMoves.clear();
        LmCamera.reset();
        STRIDES.clear();
        LmPunch.clear();
        LmWheelIcons.forget();
        charged = false;
        charge = 0;
    }
}
