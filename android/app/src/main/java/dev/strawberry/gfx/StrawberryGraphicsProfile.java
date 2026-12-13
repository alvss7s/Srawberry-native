package dev.strawberry.gfx;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Strawberry Native — Perfil de Gráficos Estilo PC + Otimização Mali-G57 MC2 / Helio G99 / PVK Frost 4.0.
 * Mapeia controles granulares (resolução, upscaling, texturas/RAM, culling, sombras/vegetação,
 * corte de shaders DM_VK_DRAW_SKIP_KEY, bisect ao vivo DM_VK_BISECT, pipelines assíncronos e trava de FPS)
 * diretamente para as variáveis reais DM_* / DM_VK_* do host.
 */
public final class StrawberryGraphicsProfile {

    public static final String TITLE_RDR1 = "01007820196A6000";
    public static final String TITLE_LGPE = "0100187003A36000";

    public enum Preset {
        MALI_G57_TURBO("Mali-G57 Turbo (30 FPS Estável)"),
        ULTRA_LEVE("Ultra Leve (Máximo FPS)"),
        EQUILIBRADO("Equilibrado (75% + FSR1)"),
        QUALIDADE_NATIVA("Qualidade / Nativo");

        public final String label;
        Preset(String label) { this.label = label; }
    }

    public enum Upscaler {
        FSR1("AMD FSR 1 (Recomendado)"),
        SGSR1("Snapdragon GSR 1"),
        BILINEAR("Bilinear (Leve)"),
        NEAREST("Nearest (Máximo FPS)"),
        NATIVE("Nativo (Sem Upscale)");

        public final String label;
        Upscaler(String label) { this.label = label; }
    }

    public enum TextureMemoryMode {
        ECONOMICO_8GB("Econômico (Otimizado 8 GB RAM)"),
        BALANCEADO("Balanceado"),
        ORIGINAL("Original do Jogo");

        public final String label;
        TextureMemoryMode(String label) { this.label = label; }
    }

    public Preset preset = Preset.MALI_G57_TURBO;
    public int resolutionPercent = 65;          // 50, 55, 60, 65, 70, 75, 80, 85, 90, 95, 100
    public Upscaler upscaler = Upscaler.FSR1;
    public float fsrSharpness = 0.25f;          // 0.0 (mais nítido) .. 1.0 (suave)
    public TextureMemoryMode textureMem = TextureMemoryMode.ECONOMICO_8GB;
    public boolean removeVegetation = true;     // corte de vegetação pesada
    public boolean skipHeavyLayers = true;      // pular shaders/camadas pesadas de pós-processamento
    public boolean aggressiveLod = true;        // LOD agressivo à distância (via escala/chunking)
    public boolean asyncPso = true;             // DM_VK_PSO_ASYNC + DM_VK_CS_ASYNC
    public boolean narrowBarriers = true;       // DM_VK_BAR_NARROW=1
    public int fpsCap = 30;                     // 30, 40, 45, 60, 0 (livre)
    public int drawChunkSize = 150;             // DM_VK_CHUNK
    public String customSkipShaderKeys = "";    // DM_VK_DRAW_SKIP_KEY (opcional, aplica ao reiniciar)
    public boolean bisectEnabled = false;       // DM_VK_BISECT toggle (aplica ao vivo via DM_CTL + env.txt)
    public String bisectSpec = "1:1:0";         // stage:mask:value (ex.: 1:1:0 = metade dos pixel shaders)

    public static StrawberryGraphicsProfile forMaliG57(String titleId) {
        StrawberryGraphicsProfile p = new StrawberryGraphicsProfile();
        p.applyPreset(Preset.MALI_G57_TURBO, titleId);
        return p;
    }

    /** Carrega o perfil salvo no env.txt do jogo, ou retorna o perfil Mali-G57 padrão. */
    public static StrawberryGraphicsProfile loadFromEnvFile(File envFile, String titleId) {
        StrawberryGraphicsProfile p = forMaliG57(titleId);
        if (envFile == null || !envFile.isFile()) return p;
        Map<String, String> kv = readEnvMap(envFile);
        if (kv.isEmpty()) return p;

        String presetName = kv.get("STRAWBERRY_PRESET");
        if (presetName != null) {
            try { p.applyPreset(Preset.valueOf(presetName), titleId); } catch (IllegalArgumentException ignored) {}
        }
        String resPct = kv.get("STRAWBERRY_RES_PCT");
        if (resPct != null) {
            try {
                int v = Integer.parseInt(resPct.trim());
                p.resolutionPercent = Math.max(50, Math.min(100, (v / 5) * 5));
            } catch (NumberFormatException ignored) {}
        }
        String upName = kv.get("STRAWBERRY_UPSCALER");
        if (upName != null) {
            try { p.upscaler = Upscaler.valueOf(upName); } catch (IllegalArgumentException ignored) {}
        } else if ("0".equals(kv.get("DM_VK_FSR"))) {
            p.upscaler = Upscaler.NATIVE;
        }
        String sharp = kv.get("DM_VK_FSR_SHARP");
        if (sharp != null) {
            try { p.fsrSharpness = Float.parseFloat(sharp.trim()); } catch (NumberFormatException ignored) {}
        }
        String texName = kv.get("STRAWBERRY_TEX_MEM");
        if (texName != null) {
            try { p.textureMem = TextureMemoryMode.valueOf(texName); } catch (IllegalArgumentException ignored) {}
        }
        if (kv.containsKey("STRAWBERRY_VEG_CUT")) p.removeVegetation = "1".equals(kv.get("STRAWBERRY_VEG_CUT"));
        if (kv.containsKey("STRAWBERRY_SKIP_LAYERS")) p.skipHeavyLayers = "1".equals(kv.get("STRAWBERRY_SKIP_LAYERS"));
        if (kv.containsKey("STRAWBERRY_LOD_AGGRESSIVE")) p.aggressiveLod = "1".equals(kv.get("STRAWBERRY_LOD_AGGRESSIVE"));
        if (kv.containsKey("DM_VK_CS_ASYNC")) p.asyncPso = !"0".equals(kv.get("DM_VK_CS_ASYNC"));
        if (kv.containsKey("DM_VK_BAR_NARROW")) p.narrowBarriers = !"0".equals(kv.get("DM_VK_BAR_NARROW"));
        String fps = kv.get("DM_FPS_LIMIT");
        if (fps != null) {
            try { p.fpsCap = Integer.parseInt(fps.trim()); } catch (NumberFormatException ignored) {}
        }
        String chunk = kv.get("DM_VK_CHUNK");
        if (chunk != null) {
            try { p.drawChunkSize = Integer.parseInt(chunk.trim()); } catch (NumberFormatException ignored) {}
        }
        String skipKeys = kv.get("DM_VK_DRAW_SKIP_KEY");
        if (skipKeys != null) {
            p.customSkipShaderKeys = skipKeys.trim();
        }
        String bisect = kv.get("DM_VK_BISECT");
        if (bisect != null && !bisect.trim().isEmpty()) {
            p.bisectEnabled = true;
            p.bisectSpec = bisect.trim();
        } else {
            p.bisectEnabled = false;
        }
        return p;
    }

    public void applyPreset(Preset target, String titleId) {
        this.preset = target;
        boolean isRdr1 = TITLE_RDR1.equalsIgnoreCase(titleId);
        boolean isLgpe = TITLE_LGPE.equalsIgnoreCase(titleId);
        switch (target) {
            case ULTRA_LEVE:
                resolutionPercent = 55;
                upscaler = Upscaler.FSR1;
                fsrSharpness = 0.20f;
                textureMem = TextureMemoryMode.ECONOMICO_8GB;
                removeVegetation = true;
                skipHeavyLayers = true;
                aggressiveLod = true;
                asyncPso = true;
                narrowBarriers = true;
                fpsCap = 30;
                drawChunkSize = 120;
                break;
            case MALI_G57_TURBO:
                resolutionPercent = isRdr1 ? 60 : (isLgpe ? 75 : 65);
                upscaler = Upscaler.FSR1;
                fsrSharpness = 0.25f;
                textureMem = TextureMemoryMode.ECONOMICO_8GB;
                removeVegetation = true;
                skipHeavyLayers = true;
                aggressiveLod = isRdr1;
                asyncPso = true;
                narrowBarriers = true;
                fpsCap = 30;
                drawChunkSize = 150;
                break;
            case EQUILIBRADO:
                resolutionPercent = 75;
                upscaler = Upscaler.FSR1;
                fsrSharpness = 0.30f;
                textureMem = TextureMemoryMode.BALANCEADO;
                removeVegetation = false;
                skipHeavyLayers = true;
                aggressiveLod = false;
                asyncPso = true;
                narrowBarriers = true;
                fpsCap = 30;
                drawChunkSize = 150;
                break;
            case QUALIDADE_NATIVA:
                resolutionPercent = 100;
                upscaler = Upscaler.NATIVE;
                fsrSharpness = 0.50f;
                textureMem = TextureMemoryMode.ORIGINAL;
                removeVegetation = false;
                skipHeavyLayers = false;
                aggressiveLod = false;
                asyncPso = true;
                narrowBarriers = true;
                fpsCap = 60;
                drawChunkSize = 300;
                break;
        }
    }

    /** Converte o perfil PC para variáveis reais DM_* / DM_VK_* do host do Peanuts Native. */
    public Map<String, String> toEnvMap(String titleId) {
        Map<String, String> env = new LinkedHashMap<>();
        env.put("STRAWBERRY_PRESET", preset.name());
        env.put("STRAWBERRY_RES_PCT", String.valueOf(resolutionPercent));
        env.put("STRAWBERRY_UPSCALER", upscaler.name());
        env.put("STRAWBERRY_TEX_MEM", textureMem.name());

        // Escala de resolução interna (handheld 720p base)
        int h = Math.max(360, Math.round(720f * (resolutionPercent / 100f)));
        h = (h / 8) * 8;
        int w = Math.round(h * 16f / 9f);
        w = (w / 8) * 8;
        env.put("DM_WINDOW_SIZE", w + "x" + h);

        // Upscaling
        if (upscaler == Upscaler.FSR1) {
            env.put("DM_VK_FSR", "1");
            env.put("DM_VK_FSR_SHARP", String.format(Locale.ROOT, "%.2f", fsrSharpness));
        } else {
            env.put("DM_VK_FSR", "0");
        }

        // Gerenciamento agressivo de RAM / Pool de Texturas (Helio G99 8 GB RAM)
        env.put("DM_VK_EAGER_TEX", "0");
        // Qualidade real de texturas na GPU via sampler Vulkan (patch_vulkan_tex_lod.py)
        if (textureMem == TextureMemoryMode.ECONOMICO_8GB) {
            env.put("DM_VK_MIP_LOD_BIAS", preset == Preset.ULTRA_LEVE ? "2.0" : "1.0");
            env.put("DM_VK_MAX_ANISO", "1.0");
        } else if (textureMem == TextureMemoryMode.BALANCEADO) {
            env.put("DM_VK_MIP_LOD_BIAS", "0.5");
            env.put("DM_VK_MAX_ANISO", "2.0");
        } else {
            env.put("DM_VK_MIP_LOD_BIAS", "0.0");
            env.put("DM_VK_MAX_ANISO", "0.0");
        }
        if (textureMem == TextureMemoryMode.ECONOMICO_8GB) {
            env.put("DM_DIRTY_BLOCK_KB", "128");
            env.put("DM_DIRTY_FAULT_RUN_KB", "256");
            env.put("DM_VK_COALESCE_PCT", "25");
            env.put("DM_APP_POOL_MB", TITLE_RDR1.equalsIgnoreCase(titleId) ? "2560" : "2816");
        } else if (textureMem == TextureMemoryMode.BALANCEADO) {
            env.put("DM_DIRTY_BLOCK_KB", "64");
            env.put("DM_DIRTY_FAULT_RUN_KB", "128");
            env.put("DM_VK_COALESCE_PCT", "35");
        }

        // Pipelines & Shaders Assíncronos (evita engasgos na Mali-G57 + PVK Frost 4.0)
        if (asyncPso) {
            env.put("DM_VK_CS_ASYNC", "1");
            env.put("DM_VK_CS_ASYNC_RETYPE", "1");
            env.put("DM_VK_CS_LANE", "2,mem=768");
        } else {
            env.put("DM_VK_CS_ASYNC", "0");
        }

        // Barreiras estreitas e chunking de draws para manter GPU alimentada sem travar
        env.put("DM_VK_BAR_NARROW", narrowBarriers ? "1" : "0");
        env.put("DM_VK_BAR_SCOPED", "1");
        env.put("DM_VK_CHUNK", String.valueOf(drawChunkSize));
        env.put("DM_VK_CHUNK_PASS", String.valueOf(drawChunkSize));

        // Culling / Vegetação / Corte de Shaders (DM_VK_DRAW_SKIP_KEY) / Bisect (DM_VK_BISECT)
        env.put("STRAWBERRY_VEG_CUT", removeVegetation ? "1" : "0");
        env.put("STRAWBERRY_SKIP_LAYERS", skipHeavyLayers ? "1" : "0");
        env.put("STRAWBERRY_LOD_AGGRESSIVE", aggressiveLod ? "1" : "0");
        if (customSkipShaderKeys != null && !customSkipShaderKeys.trim().isEmpty()) {
            env.put("DM_VK_DRAW_SKIP_KEY", customSkipShaderKeys.trim());
        }
        if (bisectEnabled && bisectSpec != null && !bisectSpec.trim().isEmpty()) {
            env.put("DM_VK_BISECT", bisectSpec.trim());
        }

        // Trava de FPS estável
        if (fpsCap > 0) {
            env.put("DM_FPS_LIMIT", String.valueOf(fpsCap));
            if (fpsCap == 30 || fpsCap == 60) {
                env.put("DM_FPS_TARGET", String.valueOf(fpsCap));
            }
        } else {
            env.put("DM_FPS_LIMIT", "0");
            env.put("DM_FPS_TARGET", "0");
        }

        return env;
    }

    /** Envia chaves suportadas ao vivo (DM_VK_BISECT, DM_VK_FSR) para o arquivo DM_CTL (ctl.txt). */
    public boolean applyLiveCtl(File ctlFile) {
        if (ctlFile == null) return false;
        File parent = ctlFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        String bisectVal = (bisectEnabled && bisectSpec != null) ? bisectSpec.trim() : "";
        String fsrVal = (upscaler == Upscaler.FSR1) ? "1" : "0";
        String sharpVal = String.format(Locale.ROOT, "%.2f", fsrSharpness);
        try (FileWriter w = new FileWriter(ctlFile, true)) {
            w.write("env DM_VK_BISECT=" + bisectVal + "\n");
            w.write("env DM_VK_FSR=" + fsrVal + "\n");
            if (upscaler == Upscaler.FSR1) {
                w.write("env DM_VK_FSR_SHARP=" + sharpVal + "\n");
            }
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }

    private static Map<String, String> readEnvMap(File envFile) {
        Map<String, String> out = new LinkedHashMap<>();
        if (envFile == null || !envFile.isFile()) return out;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(envFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                int eq = t.indexOf('=');
                if (eq > 0) {
                    out.put(t.substring(0, eq).trim(), t.substring(eq + 1).trim());
                }
            }
        } catch (IOException ignored) {}
        return out;
    }

    /** Grava env.txt preservando chaves customizadas do usuário que não sejam do bloco Strawberry. */
    public void writeEnvFile(File envFile, String titleId) throws IOException {
        Map<String, String> merged = readEnvMap(envFile);
        // Remover chaves opcionais quando o usuário limpa ou desativa no diálogo
        if (customSkipShaderKeys == null || customSkipShaderKeys.trim().isEmpty()) {
            merged.remove("DM_VK_DRAW_SKIP_KEY");
        }
        if (!bisectEnabled || bisectSpec == null || bisectSpec.trim().isEmpty()) {
            merged.remove("DM_VK_BISECT");
        }
        if (textureMem == TextureMemoryMode.ORIGINAL) {
            merged.remove("DM_DIRTY_BLOCK_KB");
            merged.remove("DM_DIRTY_FAULT_RUN_KB");
            merged.remove("DM_VK_COALESCE_PCT");
            merged.remove("DM_APP_POOL_MB");
        }
        merged.putAll(toEnvMap(titleId));
        File parent = envFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        try (OutputStreamWriter w = new OutputStreamWriter(new FileOutputStream(envFile), StandardCharsets.UTF_8)) {
            w.write("# Strawberry Native — Configuração Gráfica PC (Mali-G57 / PVK Frost 4.0)\n");
            for (Map.Entry<String, String> e : merged.entrySet()) {
                w.write(e.getKey() + "=" + e.getValue() + "\n");
            }
        }
    }
}
