package dev.peanuts.ui;

import java.util.Map;

/**
 * Placed memory maps on an Arm GPU (Mali, Immortalis; GitHub issues #20 and #262). Arm's own driver has neither VK_KHR_map_memory2 nor
 * VK_EXT_map_memory_placed, so on these phones System is no way out of a missing placed map: only a PanVK build that has them is, and not every
 * PanVK build does (on Arm's kbase kernel driver a build needs its own way to place memory). The start-up notice (GameActivity.readinessDecide) and
 * the GPU driver page take their words from here. No Android classes, so it runs on the JVM.
 */
public final class MaliDriver {
    private MaliDriver() {}

    /** Arm's PCI vendor ID, as VkPhysicalDeviceProperties.vendorID reports it (gpu.vendor); PanVK reports it too */
    static final long VENDOR_ARM = 0x13b5;

    /** Whether the readiness facts are an Arm GPU's: its vendor ID, else its name */
    public static boolean arm(Map<String, String> f) {
        if (f == null) return false;
        String v = f.get("gpu.vendor");
        if (v != null && !v.trim().isEmpty()) {
            try { return Long.decode(v.trim()) == VENDOR_ARM; } catch (NumberFormatException e) { /* the name decides */ }
        }
        return DriverMatch.MALI.equals(DriverMatch.family(f.get("gpu.name")));
    }

    /**
     * The start-up notice's words after "Missing: ..." when placed memory maps are missing on an Arm GPU. driver: the picked driver's name, null for
     * System; f: the check's facts, whose driver.custom names the custom driver that really ran (empty: it did not load, and Android's driver ran).
     * Never "Pick System": the phone's own driver lacks them as well.
     */
    public static String advice(String driver, Map<String, String> f) {
        String where = "Configurações › Driver de GPU › Adicionar driver";
        if (driver == null)
            return ".\n\nO driver nativo Arm Mali (como na Mali-G57 MC2) não suporta placed memory maps, fazendo a tela ficar preta enquanto o jogo roda. "
                    + "Instale e selecione o driver PanVK / PVK Frost 4.0 em " + where + " ou nas Configurações do Jogo.";
        boolean loaded = f != null && f.containsKey("gpu.name") && !f.getOrDefault("driver.custom", "").isEmpty();
        if (!loaded && f != null && f.containsKey("gpu.name"))
            return ".\n\nO driver de GPU selecionado (" + driver + ") não carregou e o celular voltou ao driver nativo Arm Mali, que não tem placed memory maps: "
                    + "a tela fica preta enquanto o jogo roda. Recomendamos instalar o PanVK / PVK Frost 4.0 (" + where + ") para GPUs Mali (ex.: Mali-G57 MC2).";
        return ".\n\nCom este driver de GPU (" + driver + ") nada é desenhado: a tela fica preta enquanto o jogo roda. "
                + "O driver nativo Arm Mali também não suporta placed memory maps. Escolha uma build PanVK / PVK Frost 4.0 com suporte (" + where + "), "
                + "nesta tela ou nas Configurações do Jogo.";
    }

    /** The GPU driver page's hint under Add a driver on a Mali or Immortalis phone */
    static String hint() {
        return "GPUs Arm Mali (como Mali-G57 MC2) precisam de um driver PanVK com placed memory maps — recomendamos o PanVK / PVK Frost 4.0. Verifique a compatibilidade para o seu modelo de GPU.";
    }
}
