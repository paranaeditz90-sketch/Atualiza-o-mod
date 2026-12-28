/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.init;

import com.froggydude.entity.voice.VoiceLine;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

/**
 * Sons do Froggy. Os arquivos .ogg ficam em assets/froggydude/sounds/ e a
 * lista de quais arquivos cada som sorteia está em assets/froggydude/sounds.json.
 */
public class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ModEntityTypes.MOD_ID);

    /** Parado/andando, à toa: o resmungo e a risada (o ribbit é de raiva, ver RIBBIT). */
    public static final RegistryObject<SoundEvent> AMBIENT = register("froggydude.ambient");
    /**
     * Ribbit = RAIVA (LM: "Ribbits = Raiva, na lore original"): apanhando, a presa
     * fugindo ou fora do alcance, na fase 2.
     */
    public static final RegistryObject<SoundEvent> RIBBIT = register("froggydude.ribbit");
    /** Quando ele te acha ("I'm hungry", "you can't run, you can't hide"). */
    public static final RegistryObject<SoundEvent> HUNT = register("froggydude.hunt");
    /** Farejando o rastro (FroggyTrackGoal). */
    public static final RegistryObject<SoundEvent> SNIFF = register("froggydude.sniff");
    /** Apanhou: grunhido curto. */
    public static final RegistryObject<SoundEvent> HURT = register("froggydude.hurt");
    /** De vez em quando, no lugar do grunhido: "I love pain". */
    public static final RegistryObject<SoundEvent> LOVE_PAIN = register("froggydude.love_pain");
    public static final RegistryObject<SoundEvent> DEATH = register("froggydude.death");
    /** O grito da fase 2. */
    public static final RegistryObject<SoundEvent> SCREAM = register("froggydude.scream");
    /** (v0.7.44) O uivo da entrada ("Ooooooh!" do vídeo, no pacote de voz; sem ele, o uivo do lobo grave). */
    public static final RegistryObject<SoundEvent> INTRO_HOWL = register("froggydude.intro_howl");
    /** (v0.7.46) Correndo furioso na fase 2: o grito/risada de quando ele vem pra cima (vídeos do LM 23/11). */
    public static final RegistryObject<SoundEvent> FRENZY_RUN = register("froggydude.frenzy_run");
    /** (v0.7.46) Escondido, fora da vista de quem ele caça: canta "A, B, C, D, E, F, G..." (vs Grox, vídeos do LM). */
    public static final RegistryObject<SoundEvent> ABC = register("froggydude.abc");
    /** (v0.7.49) A raiva 2: o som original dele se contorcendo louco (1,6 s, vídeo do LM 23/11; no pacote de voz). */
    public static final RegistryObject<SoundEvent> RAGE2 = register("froggydude.rage2");
    /** (v0.7.54) A emboscada na floresta: o graveto quebrando e o "I can see you, but you can't see me" (no pacote de voz). */
    public static final RegistryObject<SoundEvent> AMBUSH_SNAP = register("froggydude.ambush_snap");
    public static final RegistryObject<SoundEvent> AMBUSH_LINE = register("froggydude.ambush_line");
    public static final RegistryObject<SoundEvent> BITE = register("froggydude.bite");
    /** Comendo / "you taste so good". */
    public static final RegistryObject<SoundEvent> EAT = register("froggydude.eat");
    /** O estalo da língua saindo. */
    public static final RegistryObject<SoundEvent> TONGUE = register("froggydude.tongue");
    /** Provou com a língua. */
    public static final RegistryObject<SoundEvent> TASTE = register("froggydude.taste");
    /** Esforço do salto de sapo. */
    public static final RegistryObject<SoundEvent> LEAP = register("froggydude.leap");
    /**
     * O tiro da escopeta do Lookout3D, em três camadas (sons do Minecraft, com "preload": já abertos antes do primeiro tiro; o estalo bate
     * no pico no instante zero. LM 28/12: "os sons de tiro não deveriam sair no exato momento onde a arma atira?").
     */
    public static final RegistryObject<SoundEvent> GUN_CRACK = register("froggydude.gun_crack");
    public static final RegistryObject<SoundEvent> GUN_BOOM = register("froggydude.gun_boom");
    public static final RegistryObject<SoundEvent> GUN_ECHO = register("froggydude.gun_echo");
    /** Montado em cima da vítima. */
    public static final RegistryObject<SoundEvent> PIN = register("froggydude.pin");
    /** Fase 2: gemendo e reclamando de dor enquanto corre ("freaking spicy"). */
    public static final RegistryObject<SoundEvent> PAIN = register("froggydude.pain");
    /** Cada soco do esmagamento. */
    public static final RegistryObject<SoundEvent> SMASH = register("froggydude.smash");
    /** A voz a cada soco do esmagamento ("tai! tai! tai!"). */
    public static final RegistryObject<SoundEvent> SMASH_TAI = register("froggydude.smash_tai");
    /** O baque do pulo altíssimo no chão. */
    public static final RegistryObject<SoundEvent> SKY_LAND = register("froggydude.sky_land");
    /** (v0.7.63) A voz de "profecia" dele na raiva do céu (do pacote de voz; ~17,1 s). */
    public static final RegistryObject<SoundEvent> SKY_PROPHECY = register("froggydude.sky_prophecy");
    /** (v0.7.65) O grito do mergulho do céu (o "UHHH!!!" do vídeo do LM, esticado pra 2,44 s; do pacote de voz). */
    public static final RegistryObject<SoundEvent> SKY_SCREAM = register("froggydude.sky_scream");
    /**
     * (v0.7.76, vídeo do LM 29/11) O pulo do céu (o ataque): o áudio original inteiro, de uma vez (4,6 s): o
     * "raratatato!" de aviso no agachar, o vento e o grito da queda, que passa do impacto. Do pacote de voz.
     */
    public static final RegistryObject<SoundEvent> SKY_DROP_YELL = register("froggydude.sky_drop");
    /** (v0.7.74, vídeo do LM 29/11) O "po-po-po-po!" galopando de quatro bem rápido (3,2 s; do pacote de voz). */
    public static final RegistryObject<SoundEvent> RUN_FOURS = register("froggydude.run_fours");
    /**
     * (v0.7.79, 2 vídeos do LM 29/11) O "tai tai tai" da marreta: o áudio original de uma vez (a voz e as pancadas), 24
     * sílabas a 4 por segundo, uma em cada soco (6 s; duas emendas dos dois vídeos). Do pacote de voz.
     */
    public static final RegistryObject<SoundEvent> SMASH_CHANT = register("froggydude.smash_chant");
    /** Braço sendo arrancado. */
    public static final RegistryObject<SoundEvent> RIP = register("froggydude.rip");
    /** Ossos estalando na contorção da fase 2 (vs Grox, 5:16: "hughghuguuhuh *crack*"). */
    public static final RegistryObject<SoundEvent> CRACK = register("froggydude.crack");
    /**
     * O começo da contorção. No mod é o primeiro estalo (os outros a FroggyFrenzyGoal toca
     * nos trancos da animação); o pacote de voz põe o som original inteiro (3,4 s de gemido
     * com os ossos estalando, o mesmo no short da fase 2, na versão longa e no "horror mod").
     */
    public static final RegistryObject<SoundEvent> CONTORT = register("froggydude.contort", 48F);
    /**
     * Os estalos e os gemidos que a contorção toca por conta própria (no mod: o CRACK e o
     * HURT). O pacote de voz cala os dois, porque o som original já traz tudo; senão
     * embolavam com ele (o "bloco de osso sendo posto no chão" que o LM ouviu).
     */
    public static final RegistryObject<SoundEvent> CONTORT_CRACK = register("froggydude.contort_crack");
    public static final RegistryObject<SoundEvent> CONTORT_GRUNT = register("froggydude.contort_grunt");
    /**
     * A cutscene inteira com o áudio dele comendo a zebra (o vídeo "Eating a Zebra"):
     * só o pacote de voz tem o arquivo; no mod é vazio e ficam os sons de cada golpe.
     * FINISHER_R é a mesma coisa a partir do braço direito (quem já não tinha o esquerdo).
     */
    public static final RegistryObject<SoundEvent> FINISHER = register("froggydude.finisher");
    public static final RegistryObject<SoundEvent> FINISHER_R = register("froggydude.finisher_r");
    /** (v0.7.41) A mesma coisa só da cabeça (a cutscene da cabeça falhou: Finisher.HEAD_ONLY). */
    public static final RegistryObject<SoundEvent> FINISHER_H = register("froggydude.finisher_h");
    /** Mastigando o braço. */
    public static final RegistryObject<SoundEvent> CHEW = register("froggydude.chew");
    /** As patadas do galope de quatro (junto com o passo do bloco do chão). */
    public static final RegistryObject<SoundEvent> GALLOP = register("froggydude.gallop");
    /**
     * O banquete em cima dos pedaços (v0.7): o "nhum nhum NHOM" com o sangue, em loop
     * perfeito no cliente (client.pieces.FeastSounds) no ritmo da raiva e da fome. Sem o
     * pacote de voz é mudo - aí quem soa são as mordidas (FEAST_BITE, FEAST_SQUISH).
     */
    public static final RegistryObject<SoundEvent> FEAST = register("froggydude.feast");
    /** Cada mordida do banquete sem o pacote: dente e mastigada (o pacote cala). */
    public static final RegistryObject<SoundEvent> FEAST_BITE = register("froggydude.feast_bite");
    /** O molhado do sangue a cada mordida sem o pacote (o pacote cala). */
    public static final RegistryObject<SoundEvent> FEAST_SQUISH = register("froggydude.feast_squish");
    /** (v0.7.40) O gemido curto a cada tiro de mod de arma que ele leva (LM: "8B [...] para cada tiro que ele leva"). */
    public static final RegistryObject<SoundEvent> SHOT_MOAN = register("froggydude.shot_moan");

    /**
     * Uma fala por som (froggydude.voice.&lt;clipe&gt;), pra tocar na ordem dos vídeos
     * (entity/voice). Sem o pacote de voz, cada uma cai no som de reserva da categoria.
     */
    public static final Map<VoiceLine, RegistryObject<SoundEvent>> VOICE = new EnumMap<>(VoiceLine.class);

    static {
        for (VoiceLine line : VoiceLine.values()) {
            VOICE.put(line, register(line.soundName()));
        }
    }

    @javax.annotation.Nullable
    private static volatile Boolean voicePack;

    /**
     * (v0.7.79) O jar tem a voz original dentro (o pacote interno, ver ClientModEvents#addVoicePack)? O jar do GitHub sem
     * o segredo da voz não tem: aí os sons que só existem lá (o canto da marreta) não tocam e o mod usa o jeito antigo.
     * Vale no servidor também (é o mesmo jar).
     */
    public static boolean voicePack() {
        Boolean v = voicePack;
        if (v == null) {
            boolean found = false;
            try {
                var file = net.minecraftforge.fml.ModList.get().getModFileById(ModEntityTypes.MOD_ID);
                found = file != null && java.nio.file.Files.isDirectory(file.getFile().findResource("resourcepacks", "froggydude_voz"));
            } catch (RuntimeException ignored) {
                // sem a lista de mods (não deveria acontecer): sem a voz
            }
            voicePack = v = found;
        }
        return v;
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ModEntityTypes.MOD_ID, name)));
    }

    /**
     * Com o alcance fixo (blocos). (v0.7.117) A distância do sounds.json não valia: quem decide pra quem mandar o som é o
     * servidor, e ele só olha o volume (16 blocos vezes o volume).
     */
    private static RegistryObject<SoundEvent> register(String name, float range) {
        return SOUNDS.register(name,
                () -> SoundEvent.createFixedRangeEvent(new ResourceLocation(ModEntityTypes.MOD_ID, name), range));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
