package dev.strawberry.theme;

/**
 * Strawberry Native — Textos principais em Português (PT-BR) para o launcher,
 * dicas de driver PanVK / PVK Frost 4.0 em GPUs Mali-G57 e suporte a Mods PT-BR.
 */
public final class StrawberryStringsPtBr {
    private StrawberryStringsPtBr() {}

    public static final String APP_NAME = "Strawberry Native";
    public static final String MENU_PLAY = "Jogar";
    public static final String MENU_PC_GRAPHICS = "Gráficos PC (Mali-G57)";
    public static final String MENU_CONTROLS = "Controles Mobile (RDR1)";
    public static final String MENU_MODS = "Mods e Traduções PT-BR";
    public static final String MENU_SETTINGS = "Configurações";
    public static final String MENU_QLAUNCH = "Modo QLaunch (Switch)";

    public static final String MALI_DRIVER_TIP =
        "GPU Arm Mali detectada (ex: Mali-G57 MC2 / Helio G99). " +
        "O driver nativo da Mali não suporta placed memory maps — instale e selecione o driver " +
        "PanVK / PVK Frost 4.0 em Configurações › Driver de GPU › Adicionar driver.";

    public static final String LGPE_PTBR_MOD_TIP =
        "Pokémon: Let's Go, Eevee! (0100187003A36000): para jogar em Português, " +
        "importe seu pacote RomFS de tradução PT-BR na aba Mods do jogo. " +
        "O Strawberry Native preserva o mod automaticamente entre builds.";
}
