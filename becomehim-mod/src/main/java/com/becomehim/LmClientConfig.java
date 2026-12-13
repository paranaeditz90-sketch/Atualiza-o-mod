package com.becomehim;

import net.minecraftforge.common.ForgeConfigSpec;

/** (0.7.2) becomehim-client.toml: o que cada jogador escolhe pra si (fica salvo entre uma partida e outra). */
public final class LmClientConfig {

    public static final ForgeConfigSpec SPEC;
    /** Os ataques de língua automáticos (a língua de longe em pé e a de perto no galope). Muda pela roda. */
    public static final ForgeConfigSpec.BooleanValue TONGUE;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("attacks");
        TONGUE = b.comment("Automatic tongue attacks when you hit (also toggled in the wheel).",
                        "Ataques de língua automáticos ao bater (também liga/desliga na roda).")
                .define("tongue", true);
        b.pop();
        SPEC = b.build();
    }

    private LmClientConfig() {
    }

    public static boolean tongue() {
        try {
            return TONGUE.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    /** Liga/desliga e salva no arquivo. */
    public static void toggleTongue() {
        try {
            TONGUE.set(!TONGUE.get());
            TONGUE.save();
        } catch (IllegalStateException notLoaded) {
            // sem o arquivo carregado não tem o que trocar
        }
    }
}
