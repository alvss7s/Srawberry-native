package dev.strawberry.touch;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Strawberry Native — Layouts Mobile estilo Red Dead Redemption nativo + Câmera por toque na tela.
 * Três modos alternáveis em 1 toque durante o jogo:
 *   1. A Pé (exploração: correr, pular, agachar, interagir, mapa)
 *   2. A Cavalo (esporar/galopar, frear, descer, assobiar, mira montado)
 *   3. Combate / Dead Eye (mirar ZL, atirar ZR, Dead Eye R3, cobertura, recarregar)
 * Todos os botões trazem o rótulo da ação mobile + a marca d'água do botão original do Switch.
 */
public final class Rdr1MobileLayouts {

    public enum Mode {
        A_PE("A Pé"),
        A_CAVALO("Cavalo"),
        COMBATE("Combate");

        public final String label;
        Mode(String label) { this.label = label; }
    }

    public static final class ButtonSpec {
        public final String mobileAction;
        public final String switchWatermark;
        public final float nx, ny;   // coordenadas normalizadas (0..1) em paisagem
        public final float scale;

        public ButtonSpec(String mobileAction, String switchWatermark, float nx, float ny, float scale) {
            this.mobileAction = mobileAction;
            this.switchWatermark = switchWatermark;
            this.nx = nx;
            this.ny = ny;
            this.scale = scale;
        }
    }

    /** Retorna o mapeamento de botões mobile para cada estado do Red Dead Redemption 1. */
    public static List<ButtonSpec> layoutFor(Mode mode) {
        switch (mode) {
            case A_CAVALO:
                return Arrays.asList(
                    new ButtonSpec("Galopar", "A", 0.88f, 0.78f, 1.15f),
                    new ButtonSpec("Frear", "R", 0.76f, 0.84f, 0.95f),
                    new ButtonSpec("Descer", "Y", 0.91f, 0.58f, 0.95f),
                    new ButtonSpec("Mirar", "ZL", 0.14f, 0.42f, 1.05f),
                    new ButtonSpec("Atirar", "ZR", 0.80f, 0.62f, 1.10f),
                    new ButtonSpec("Armas", "L", 0.12f, 0.62f, 0.90f),
                    new ButtonSpec("Mapa", "−", 0.08f, 0.14f, 0.82f),
                    new ButtonSpec("Menu", "+", 0.92f, 0.14f, 0.82f)
                );
            case COMBATE:
                return Arrays.asList(
                    new ButtonSpec("Atirar", "ZR", 0.86f, 0.74f, 1.25f),
                    new ButtonSpec("Mirar", "ZL", 0.14f, 0.44f, 1.15f),
                    new ButtonSpec("Dead Eye", "R3", 0.74f, 0.78f, 1.00f),
                    new ButtonSpec("Cobertura", "R", 0.90f, 0.52f, 0.95f),
                    new ButtonSpec("Recarregar", "B", 0.78f, 0.56f, 0.90f),
                    new ButtonSpec("Armas", "L", 0.12f, 0.64f, 0.90f),
                    new ButtonSpec("Pular", "X", 0.66f, 0.84f, 0.85f),
                    new ButtonSpec("Mapa", "−", 0.08f, 0.14f, 0.82f),
                    new ButtonSpec("Menu", "+", 0.92f, 0.14f, 0.82f)
                );
            case A_PE:
            default:
                return Arrays.asList(
                    new ButtonSpec("Correr", "A", 0.88f, 0.78f, 1.12f),
                    new ButtonSpec("Pular", "X", 0.76f, 0.82f, 0.96f),
                    new ButtonSpec("Interagir", "Y", 0.90f, 0.58f, 0.96f),
                    new ButtonSpec("Agachar", "L3", 0.66f, 0.84f, 0.85f),
                    new ButtonSpec("Assobiar", "↑", 0.12f, 0.46f, 0.86f),
                    new ButtonSpec("Armas", "L", 0.12f, 0.64f, 0.90f),
                    new ButtonSpec("Mirar", "ZL", 0.78f, 0.60f, 0.95f),
                    new ButtonSpec("Mapa", "−", 0.08f, 0.14f, 0.82f),
                    new ButtonSpec("Menu", "+", 0.92f, 0.14f, 0.82f)
                );
        }
    }

    /**
     * Barra discreta (pill) para alternar o layout RDR1 em tempo real (A Pé / Cavalo / Combate).
     * A câmera funciona por toque e arrasto direto na metade direita da tela (modo Hidden Right Stick).
     */
    public interface ModeListener {
        void onModeSelected(Mode mode);
    }

    public static LinearLayout createQuickSwitcher(Context ctx, Mode initial, ModeListener listener) {
        float dp = ctx.getResources().getDisplayMetrics().density;
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        int padH = Math.round(6 * dp), padV = Math.round(4 * dp);
        bar.setPadding(padH, padV, padH, padV);

        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(0xAA140B0F);
        pillBg.setCornerRadius(20 * dp);
        pillBg.setStroke(Math.round(dp), 0x66FF335C);
        bar.setBackground(pillBg);

        final Mode[] current = { initial };
        final TextView[] tabs = new TextView[Mode.values().length];

        Runnable refresh = () -> {
            Mode[] modes = Mode.values();
            for (int i = 0; i < modes.length; i++) {
                boolean active = modes[i] == current[0];
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(active ? 0xDDFF335C : 0x00000000);
                bg.setCornerRadius(14 * dp);
                tabs[i].setBackground(bg);
                tabs[i].setTextColor(active ? 0xFFFFFFFF : 0xFFD49FAE);
            }
        };

        Mode[] modes = Mode.values();
        for (int i = 0; i < modes.length; i++) {
            final Mode m = modes[i];
            TextView tv = new TextView(ctx);
            tv.setText(m.label);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setPadding(Math.round(10 * dp), Math.round(4 * dp), Math.round(10 * dp), Math.round(4 * dp));
            tv.setOnClickListener(v -> {
                current[0] = m;
                refresh.run();
                if (listener != null) listener.onModeSelected(m);
            });
            tabs[i] = tv;
            bar.addView(tv);
        }
        refresh.run();
        return bar;
    }

    public static List<Mode> allModes() {
        return Collections.unmodifiableList(Arrays.asList(Mode.values()));
    }
}
