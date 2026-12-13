package dev.strawberry.qlaunch;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Strawberry Native — Interface QLaunch estilo Nintendo Switch / Eden para jogos recompilados.
 * Exibe barra superior (perfil, relógio, bateria), carrossel horizontal de jogos recompilados
 * com foco animado em carmesim-morango, e barra inferior circular (Biblioteca, Gráficos PC,
 * Controles RDR1, Mods PT-BR, Configurações).
 */
public final class QLaunchHomeView extends LinearLayout {

    public static final class GameTile {
        public final String titleId;
        public final String name;
        public final String version;
        public final Bitmap cover;
        public final boolean ready;

        public GameTile(String titleId, String name, String version, Bitmap cover, boolean ready) {
            this.titleId = titleId;
            this.name = name;
            this.version = version;
            this.cover = cover;
            this.ready = ready;
        }
    }

    public interface Actions {
        void onPlay(GameTile game);
        void onPcGraphics(GameTile game);
        void onOpenControls();
        void onOpenMods();
        void onOpenSettings();
        void onToggleClassicView();
    }

    private static final int BG = 0xFF10090C;
    private static final int SURFACE = 0xFF1E1217;
    private static final int STRAWBERRY = 0xFFFF335C;
    private static final int LEAF = 0xFF38C472;
    private static final int TEXT = 0xFFFFEFF3;
    private static final int TEXT_MUTED = 0xFFD49FAE;

    private final float dp;
    private final Actions actions;
    private final LinearLayout strip;
    private final TextView focusedTitle;
    private final TextView focusedSub;
    private GameTile selected;

    public QLaunchHomeView(Context ctx, List<GameTile> games, Actions actions) {
        super(ctx);
        this.dp = ctx.getResources().getDisplayMetrics().density;
        this.actions = actions;
        setOrientation(VERTICAL);
        setBackgroundColor(BG);

        // 1. Barra Superior Estilo Switch / QLaunch
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        int hPad = Math.round(24 * dp), vPad = Math.round(14 * dp);
        topBar.setPadding(hPad, vPad, hPad, Math.round(8 * dp));

        TextView badge = new TextView(ctx);
        badge.setText("Strawberry Native · QLaunch");
        badge.setTextColor(TEXT);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(badge, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        String clock = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        int battery = readBatteryPct(ctx);
        TextView status = new TextView(ctx);
        status.setText(clock + "   ·   " + (battery >= 0 ? battery + "%" : "AC"));
        status.setTextColor(TEXT_MUTED);
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        status.setTypeface(Typeface.DEFAULT_BOLD);
        topBar.addView(status);
        addView(topBar);

        // 2. Nome do jogo focado (estilo Switch acima do carrossel)
        focusedTitle = new TextView(ctx);
        focusedTitle.setTextColor(STRAWBERRY);
        focusedTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        focusedTitle.setTypeface(Typeface.DEFAULT_BOLD);
        focusedTitle.setPadding(hPad, Math.round(6 * dp), hPad, 0);
        addView(focusedTitle);

        focusedSub = new TextView(ctx);
        focusedSub.setTextColor(TEXT_MUTED);
        focusedSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        focusedSub.setPadding(hPad, Math.round(2 * dp), hPad, Math.round(10 * dp));
        addView(focusedSub);

        // 3. Carrossel Horizontal de Jogos Recompilados
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        strip = new LinearLayout(ctx);
        strip.setOrientation(HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(hPad, Math.round(8 * dp), hPad, Math.round(8 * dp));
        hsv.addView(strip);
        addView(hsv, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        populateGames(ctx, games);

        // 4. Barra Inferior Circular estilo QLaunch / Eden
        LinearLayout dock = new LinearLayout(ctx);
        dock.setOrientation(HORIZONTAL);
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(hPad, Math.round(8 * dp), hPad, Math.round(16 * dp));

        dock.addView(makeDockButton(ctx, "Jogar", STRAWBERRY, () -> {
            if (selected != null && actions != null) actions.onPlay(selected);
        }));
        dock.addView(makeDockButton(ctx, "Gráficos PC", SURFACE, () -> {
            if (selected != null && actions != null) actions.onPcGraphics(selected);
        }));
        dock.addView(makeDockButton(ctx, "Controles", SURFACE, () -> {
            if (actions != null) actions.onOpenControls();
        }));
        dock.addView(makeDockButton(ctx, "Mods PT-BR", SURFACE, () -> {
            if (actions != null) actions.onOpenMods();
        }));
        dock.addView(makeDockButton(ctx, "Config.", SURFACE, () -> {
            if (actions != null) actions.onOpenSettings();
        }));
        dock.addView(makeDockButton(ctx, "Grade", SURFACE, () -> {
            if (actions != null) actions.onToggleClassicView();
        }));
        addView(dock);
    }

    private void populateGames(Context ctx, List<GameTile> games) {
        strip.removeAllViews();
        if (games == null || games.isEmpty()) {
            focusedTitle.setText("Nenhum jogo recompilado ainda");
            focusedSub.setText("Adicione seu dump (NSP/XCI) nas Configurações para montar o pacote.");
            return;
        }
        int tileSize = Math.round(156 * dp);
        int gap = Math.round(14 * dp);
        for (int i = 0; i < games.size(); i++) {
            final GameTile g = games.get(i);
            FrameLayout card = new FrameLayout(ctx);
            LayoutParams lp = new LayoutParams(tileSize, tileSize);
            lp.setMargins(0, 0, gap, 0);
            card.setLayoutParams(lp);
            card.setPadding(Math.round(4 * dp), Math.round(4 * dp), Math.round(4 * dp), Math.round(4 * dp));

            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (g.cover != null) {
                iv.setImageBitmap(g.cover);
            } else {
                iv.setBackgroundColor(SURFACE);
            }
            card.addView(iv, new FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

            if (!g.ready) {
                TextView tag = new TextView(ctx);
                tag.setText("Preparar");
                tag.setTextColor(Color.WHITE);
                tag.setBackgroundColor(0xBB000000);
                tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                tag.setPadding(Math.round(8 * dp), Math.round(3 * dp), Math.round(8 * dp), Math.round(3 * dp));
                FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
                card.addView(tag, tlp);
            }

            card.setOnClickListener(v -> {
                if (selected == g && actions != null) {
                    actions.onPlay(g);
                } else {
                    selectTile(g, card);
                }
            });
            strip.addView(card);
            if (i == 0) selectTile(g, card);
        }
    }

    private void selectTile(GameTile g, View activeCard) {
        selected = g;
        focusedTitle.setText(g.name);
        focusedSub.setText((g.ready ? "Pronto para jogar" : "Pendente de preparo") + (g.version != null ? "  ·  " + g.version : "") + "  ·  Toque novamente para abrir");

        for (int i = 0; i < strip.getChildCount(); i++) {
            View child = strip.getChildAt(i);
            boolean isSel = child == activeCard;
            GradientDrawable border = new GradientDrawable();
            border.setColor(SURFACE);
            border.setCornerRadius(14 * dp);
            border.setStroke(Math.round((isSel ? 3f : 1f) * dp), isSel ? STRAWBERRY : 0xFF3A202B);
            child.setBackground(border);
            child.animate().scaleX(isSel ? 1.06f : 0.96f).scaleY(isSel ? 1.06f : 0.96f).setDuration(160).start();
        }
    }

    private TextView makeDockButton(Context ctx, String label, int bgColor, Runnable onClick) {
        TextView btn = new TextView(ctx);
        btn.setText(label);
        btn.setTextColor(TEXT);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        int ph = Math.round(14 * dp), pv = Math.round(10 * dp);
        btn.setPadding(ph, pv, ph, pv);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(22 * dp);
        bg.setStroke(Math.round(dp), bgColor == STRAWBERRY ? STRAWBERRY : 0xFF3A202B);
        btn.setBackground(bg);
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(Math.round(5 * dp), 0, Math.round(5 * dp), 0);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private static int readBatteryPct(Context ctx) {
        Intent i = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return -1;
        int level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        return (level >= 0 && scale > 0) ? Math.round((level * 100f) / scale) : -1;
    }
}
