/*
 * FroggyDude mod - Copyright (c) 2026 LM. Todos os direitos reservados / All Rights Reserved.
 * Portar, redistribuir ou publicar versões modificadas deste mod sem permissão por escrito do autor é proibido.
 * Porting, redistributing or publishing modified versions of this mod without the author's written permission is
 * prohibited. O personagem FroggyDude e a voz dele pertencem ao criador original e são usados com autorização.
 * Ver COPYRIGHT.md.
 */
package com.froggydude.integrity;

import com.froggydude.init.ModEntityTypes;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * (v0.7.75, LM 29/11: "tela de anti porte: se o mod detectar mudança no código, tela preta pedindo um código") A
 * conferência do próprio jar do mod.
 * <p>
 * Na hora de gerar o jar (build.gradle, tarefa {@code integridade}, depois do reobf) vai junto uma lista com o SHA-256 de
 * cada classe e arquivo do mod ({@link #LISTA}). No jogo, o jar do mod é relido e cada arquivo é conferido com a lista:
 * arquivo mudado, a mais ou faltando = o mod foi alterado. Outros mods não contam (só o arquivo deste mod é lido). Fica
 * fora a pasta da voz (35 MB, não é código).
 * <ul>
 * <li>Alterado: o cliente mostra a tela preta pedindo o código ({@code client.porte.PorteScreen}). Com o código certo, a
 * instalação fica liberada (uma marca em config/, que só vale pra pasta do jogo onde foi digitado).</li>
 * <li>Não deu pra ler o jar (lançador diferente, jar dentro de jar...): não trava ninguém, só avisa no log. Melhor deixar
 * passar uma cópia mexida do que trancar quem jogava a cópia certa.</li>
 * <li>No ambiente de desenvolvimento (runClient) não confere ({@code -Dfroggydude.integridadeJar=arquivo.jar} confere um
 * jar de fora, pra testar).</li>
 * </ul>
 * O código não fica em texto em lugar nenhum: só o PBKDF2 dele (120 mil rodadas, com sal), conferido em tempo constante.
 * Fechar o jogo sempre funciona; nada além da marca em config/ é escrito.
 */
public final class Integridade {

    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** A lista dentro do jar (uma linha por arquivo: "sha256  caminho"). */
    public static final String LISTA = "META-INF/froggydude/integridade.txt";
    /** A marca de "liberado" desta instalação. */
    private static final String MARCA = "froggydude-liberado.txt";

    private static final byte[] SAL = hex("fa2ab315637e37593b78177f50e4a0b6");
    private static final byte[] CODIGO = hex("f8cfcee0d5496a074ece1db30725f42890738630785f90f61385c94916fcae07");
    private static final int RODADAS = 120_000;

    public enum Estado {
        /** O jar bate com a lista. */
        OK,
        /** Algum arquivo do mod foi mudado, posto ou tirado. */
        ALTERADO,
        /** Não dá pra conferir (desenvolvimento, ou o jar não pôde ser lido): não trava. */
        SEM_CONFERIR
    }

    @Nullable
    private static volatile Estado estado;
    @Nullable
    private static volatile Boolean liberado;

    private Integridade() {
    }

    /** O que se conferiu (a primeira chamada lê o jar: ~3 MB, alguns milissegundos). */
    public static Estado estado() {
        Estado e = estado;
        if (e == null) {
            synchronized (Integridade.class) {
                if (estado == null) estado = conferir();
                e = estado;
            }
        }
        return e;
    }

    /** O jogo deve ficar na tela do código: mod alterado e esta instalação ainda não liberada. */
    public static boolean travado() {
        if (estado() != Estado.ALTERADO) return false;
        Boolean l = liberado;
        if (l == null) liberado = l = lerMarca();
        return !l;
    }

    /** O código digitado é o certo? (maiúscula/minúscula, espaço, "O" no lugar do zero e o "-" do fim não importam) */
    public static boolean confere(String digitado) {
        try {
            PBEKeySpec spec = new PBEKeySpec(normaliza(digitado).toCharArray(), SAL, RODADAS, 256);
            byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            spec.clearPassword();
            return MessageDigest.isEqual(h, CODIGO);
        } catch (Exception ex) {
            LOGGER.warn("[FroggyDude] não deu pra conferir o código: {}", ex.toString());
            return false;
        }
    }

    /** Código certo: esta instalação (esta pasta do jogo) fica liberada. */
    public static void liberar() {
        liberado = true;
        try {
            Files.writeString(FMLPaths.CONFIGDIR.get().resolve(MARCA), marcaDestaInstalacao() + "\n", StandardCharsets.UTF_8);
        } catch (IOException ex) {
            LOGGER.warn("[FroggyDude] não deu pra gravar a liberação: {}", ex.toString());
        }
    }

    static String normaliza(String s) {
        String c = s == null ? "" : s.strip().toUpperCase(Locale.ROOT).replace('O', '0');
        while (c.endsWith("-")) c = c.substring(0, c.length() - 1);
        return c;
    }

    /** Fica na lista: as classes do mod, o mods.toml, o pack.mcmeta e tudo de assets/ e data/ (a voz não). */
    public static boolean naLista(String nome) {
        if (nome.endsWith("/")) return false;
        return nome.startsWith("com/froggydude/") && nome.endsWith(".class") || nome.equals("META-INF/mods.toml")
                || nome.equals("pack.mcmeta") || nome.startsWith("assets/") || nome.startsWith("data/");
    }

    // ---------------------------------------------------------------- a conferência

    private static Estado conferir() {
        Path jar = jarDoMod();
        if (jar == null) return Estado.SEM_CONFERIR;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry lista = zip.getEntry(LISTA);
            if (lista == null) return alterado("o jar não tem a lista de integridade");
            Map<String, String> esperado = new HashMap<>();
            for (String linha : new String(ler(zip, lista), StandardCharsets.UTF_8).split("\n")) {
                int sp = linha.indexOf("  ");
                if (sp == 64) esperado.put(linha.substring(66).strip(), linha.substring(0, 64));
            }
            if (esperado.isEmpty()) return alterado("a lista de integridade está vazia");
            int n = 0;
            for (Enumeration<? extends ZipEntry> en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!naLista(e.getName())) continue;
                String h = esperado.remove(e.getName());
                if (h == null) return alterado("arquivo a mais: " + e.getName());
                if (!h.equals(sha256(ler(zip, e)))) return alterado("arquivo mudado: " + e.getName());
                n++;
            }
            if (!esperado.isEmpty()) return alterado("arquivo faltando: " + esperado.keySet().iterator().next());
            LOGGER.info("[FroggyDude] integridade: ok ({} arquivos conferidos)", n);
            return Estado.OK;
        } catch (IOException | RuntimeException ex) {
            LOGGER.warn("[FroggyDude] integridade: não deu pra ler o jar do mod ({}); sem conferir", ex.toString());
            return Estado.SEM_CONFERIR;
        }
    }

    private static Estado alterado(String motivo) {
        LOGGER.warn("[FroggyDude] integridade: o mod foi alterado ({})", motivo);
        return Estado.ALTERADO;
    }

    /** O jar deste mod; null no desenvolvimento (lá o mod são pastas, não um jar). */
    @Nullable
    private static Path jarDoMod() {
        String teste = System.getProperty("froggydude.integridadeJar");
        if (teste != null && !teste.isBlank()) return Paths.get(teste);
        if (!FMLEnvironment.production) return null;
        try {
            var info = ModList.get().getModFileById(ModEntityTypes.MOD_ID);
            if (info == null) return null;
            Path p = info.getFile().getFilePath();
            return p != null && Files.isRegularFile(p) ? p : null;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static boolean lerMarca() {
        try {
            Path m = FMLPaths.CONFIGDIR.get().resolve(MARCA);
            return Files.isRegularFile(m) && Files.readString(m, StandardCharsets.UTF_8).strip().equals(marcaDestaInstalacao());
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }

    /** A marca só vale pra esta pasta do jogo (copiar o arquivo pra outra instalação não libera lá). */
    private static String marcaDestaInstalacao() {
        String pasta = FMLPaths.GAMEDIR.get().toAbsolutePath().normalize().toString();
        return sha256(("froggydude-porte-v1|" + pasta).getBytes(StandardCharsets.UTF_8));
    }

    private static byte[] ler(ZipFile zip, ZipEntry e) throws IOException {
        try (InputStream in = zip.getInputStream(e)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream((int) Math.max(32, Math.min(e.getSize(), 1 << 24)));
            in.transferTo(out);
            return out.toByteArray();
        }
    }

    private static String sha256(byte[] b) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(b);
            StringBuilder sb = new StringBuilder(64);
            for (byte x : d) sb.append(String.format(Locale.ROOT, "%02x", x));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
}
