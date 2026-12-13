package dev.strawberry.gfx;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * Strawberry Native — Menu de Gráficos Estilo PC (In-Game e nas Configurações do Jogo).
 * Totalmente em Português (PT-BR), com paleta morango escura, corte de shaders (DM_VK_DRAW_SKIP_KEY),
 * assistente de bisect ao vivo (DM_VK_BISECT) e aplicação direta no env.txt + controles ao vivo.
 */
public final class StrawberryGraphicsDialog {

    /** Callback opcional para aplicar ajustes suportados ao vivo (Native.fpsCapSet/fpsLimitSet + DM_CTL). */
    public interface LiveApplier {
        void apply(StrawberryGraphicsProfile profile);
    }

    private static final int BG_DARK = 0xFF140B0F;
    private static final int CARD_DARK = 0xFF211218;
    private static final int INPUT_DARK = 0xFF190D12;
    private static final int ACCENT_RED = 0xFFFF335C;
    private static final int ACCENT_GREEN = 0xFF38C472;
    private static final int ACCENT_AMBER = 0xFFFFB74D;
    private static final int TEXT_MAIN = 0xFFFFEFF3;
    private static final int TEXT_SUB = 0xFFD49FAE;

    private StrawberryGraphicsDialog() {}

    public static void show(Activity activity, String titleId, String gameName, File envFile, Runnable onApplied) {
        show(activity, titleId, gameName, envFile, null, onApplied);
    }

    public static void show(Activity activity, String titleId, String gameName, File envFile, LiveApplier liveApplier, Runnable onApplied) {
        final StrawberryGraphicsProfile profile = StrawberryGraphicsProfile.loadFromEnvFile(envFile, titleId);
        final float dp = activity.getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(BG_DARK);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(18 * dp);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);

        // Cabeçalho
        TextView title = new TextView(activity);
        title.setText("Gráficos PC — " + (gameName != null && !gameName.trim().isEmpty() ? gameName : titleId));
        title.setTextColor(TEXT_MAIN);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView subtitle = new TextView(activity);
        subtitle.setText("Otimizado para Mali-G57 MC2 · Helio G99 · 8 GB RAM · PVK Frost 4.0");
        subtitle.setTextColor(ACCENT_GREEN);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        subtitle.setPadding(0, Math.round(4 * dp), 0, Math.round(8 * dp));
        root.addView(subtitle);

        // Legenda clara: o que aplica ao vivo vs ao reiniciar
        TextView modeLegend = new TextView(activity);
        modeLegend.setText(
            "• AO VIVO (imediato): Limite de FPS, FSR/Nitidez e Bisect (DM_VK_BISECT).\n" +
            "• AO REINICIAR: Resolução interna, Texturas/RAM, Shaders assíncronos e Corte de Shaders (DM_VK_DRAW_SKIP_KEY)."
        );
        modeLegend.setTextColor(TEXT_SUB);
        modeLegend.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        root.addView(cardWrap(activity, modeLegend, dp));

        // 1. Preset Global
        addSection(activity, root, "1. Preset Gráfico Global (Reiniciar)", dp);
        RadioGroup presetGroup = new RadioGroup(activity);
        for (StrawberryGraphicsProfile.Preset p : StrawberryGraphicsProfile.Preset.values()) {
            RadioButton rb = makeRadio(activity, p.label, p == profile.preset);
            rb.setTag(p);
            presetGroup.addView(rb);
        }
        root.addView(cardWrap(activity, presetGroup, dp));

        // 2. Escala de Resolução Interna
        addSection(activity, root, "2. Escala de Resolução Interna (Reiniciar)", dp);
        LinearLayout resBox = new LinearLayout(activity);
        resBox.setOrientation(LinearLayout.VERTICAL);
        TextView resLabel = new TextView(activity);
        resLabel.setTextColor(TEXT_MAIN);
        resLabel.setText("Escala atual: " + profile.resolutionPercent + "% (menor = mais FPS na Mali-G57)");
        SeekBar resSeek = new SeekBar(activity);
        resSeek.setMax(10); // 50% .. 100% em passos de 5%
        resSeek.setProgress(Math.max(0, Math.min(10, (profile.resolutionPercent - 50) / 5)));
        resSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int prog, boolean user) {
                profile.resolutionPercent = 50 + (prog * 5);
                resLabel.setText("Escala atual: " + profile.resolutionPercent + "% (menor = mais FPS na Mali-G57)");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        resBox.addView(resLabel);
        resBox.addView(resSeek);
        root.addView(cardWrap(activity, resBox, dp));

        // 3. Upscaling & Nitidez
        addSection(activity, root, "3. Upscaling e Nitidez — RCAS (Ao Vivo via DM_CTL)", dp);
        RadioGroup upGroup = new RadioGroup(activity);
        for (StrawberryGraphicsProfile.Upscaler u : StrawberryGraphicsProfile.Upscaler.values()) {
            RadioButton rb = makeRadio(activity, u.label, u == profile.upscaler);
            rb.setTag(u);
            upGroup.addView(rb);
        }
        upGroup.setOnCheckedChangeListener((g, id) -> {
            View v = g.findViewById(id);
            if (v != null && v.getTag() instanceof StrawberryGraphicsProfile.Upscaler) {
                profile.upscaler = (StrawberryGraphicsProfile.Upscaler) v.getTag();
            }
        });
        root.addView(cardWrap(activity, upGroup, dp));

        // 4. Texturas e Memória RAM
        addSection(activity, root, "4. Texturas e Gerenciamento de RAM — 8 GB (Reiniciar)", dp);
        RadioGroup texGroup = new RadioGroup(activity);
        for (StrawberryGraphicsProfile.TextureMemoryMode m : StrawberryGraphicsProfile.TextureMemoryMode.values()) {
            RadioButton rb = makeRadio(activity, m.label, m == profile.textureMem);
            rb.setTag(m);
            texGroup.addView(rb);
        }
        texGroup.setOnCheckedChangeListener((g, id) -> {
            View v = g.findViewById(id);
            if (v != null && v.getTag() instanceof StrawberryGraphicsProfile.TextureMemoryMode) {
                profile.textureMem = (StrawberryGraphicsProfile.TextureMemoryMode) v.getTag();
            }
        });
        root.addView(cardWrap(activity, texGroup, dp));

        // 5. Otimizações de Cenário, Culling e Shaders
        addSection(activity, root, "5. Vegetação, Culling, LOD e Shaders (Reiniciar)", dp);
        LinearLayout optBox = new LinearLayout(activity);
        optBox.setOrientation(LinearLayout.VERTICAL);
        CheckBox cbVeg = makeCheck(activity, "Remover vegetação / gramas pesadas (quando suportado)", profile.removeVegetation);
        CheckBox cbLayers = makeCheck(activity, "Pular camadas pesadas de pós-processamento (Speedhack)", profile.skipHeavyLayers);
        CheckBox cbLod = makeCheck(activity, "LOD agressivo à distância (alivia GPU Mali-G57)", profile.aggressiveLod);
        CheckBox cbAsync = makeCheck(activity, "Pipelines e Compute Shaders assíncronos (menos travadas)", profile.asyncPso);
        CheckBox cbNarrow = makeCheck(activity, "Barreiras Vulkan otimizadas (DM_VK_BAR_NARROW)", profile.narrowBarriers);
        optBox.addView(cbVeg);
        optBox.addView(cbLayers);
        optBox.addView(cbLod);
        optBox.addView(cbAsync);
        optBox.addView(cbNarrow);
        root.addView(cardWrap(activity, optBox, dp));

        // 6. Trava de FPS
        addSection(activity, root, "6. Limite de FPS (Ao Vivo + Salvo no env.txt)", dp);
        RadioGroup fpsGroup = new RadioGroup(activity);
        fpsGroup.setOrientation(LinearLayout.HORIZONTAL);
        int[] caps = {30, 40, 45, 60, 0};
        for (int c : caps) {
            RadioButton rb = makeRadio(activity, c == 0 ? "Livre" : (c + " FPS"), c == profile.fpsCap);
            rb.setTag(c);
            fpsGroup.addView(rb);
        }
        fpsGroup.setOnCheckedChangeListener((g, id) -> {
            View v = g.findViewById(id);
            if (v != null && v.getTag() instanceof Integer) {
                profile.fpsCap = (Integer) v.getTag();
            }
        });
        root.addView(cardWrap(activity, fpsGroup, dp));

        // 7. Corte de Shaders / Grama / Sombras (DM_VK_DRAW_SKIP_KEY)
        addSection(activity, root, "7. Corte de Shaders / Grama / Sombras (DM_VK_DRAW_SKIP_KEY)", dp);
        LinearLayout skipBox = new LinearLayout(activity);
        skipBox.setOrientation(LinearLayout.VERTICAL);
        TextView skipHint = new TextView(activity);
        skipHint.setText(
            "Insira chaves hex de shaders separadas por vírgula descobertas com DM_VK_BISECT para pular passes pesados de grama ou sombras (ex.: no RDR1). Aplica ao reiniciar o jogo."
        );
        skipHint.setTextColor(TEXT_SUB);
        skipHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        skipHint.setPadding(0, 0, 0, Math.round(8 * dp));
        EditText skipKeysInput = makeInput(
            activity,
            "Ex.: 0x1a2b3c4d,0x9e8f7a6b (vazio = desativado)",
            profile.customSkipShaderKeys,
            dp
        );
        skipBox.addView(skipHint);
        skipBox.addView(skipKeysInput);
        root.addView(cardWrap(activity, skipBox, dp));

        // 8. Assistente de Bisect de Shaders ao Vivo (DM_VK_BISECT)
        addSection(activity, root, "8. Assistente de Bisect ao Vivo (DM_VK_BISECT)", dp);
        LinearLayout bisectBox = new LinearLayout(activity);
        bisectBox.setOrientation(LinearLayout.VERTICAL);
        CheckBox cbBisect = makeCheck(
            activity,
            "Ativar filtro DM_VK_BISECT ao vivo (para caçar shaders pesados)",
            profile.bisectEnabled
        );
        TextView bisectNote = new TextView(activity);
        bisectNote.setText(
            "Formato: <stage>:<mask hex>:<value hex> (Stage 0=Vertex, 1=Pixel/grama/sombras, 2=Geometry, 5=Compute). " +
            "Use 1:1:0 e 1:1:1 para dividir os pixel shaders ao meio em tempo real via DM_CTL (~100 ms)."
        );
        bisectNote.setTextColor(ACCENT_AMBER);
        bisectNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        bisectNote.setPadding(0, Math.round(4 * dp), 0, Math.round(8 * dp));
        EditText bisectInput = makeInput(
            activity,
            "1:1:0",
            profile.bisectSpec,
            dp
        );
        bisectInput.setEnabled(profile.bisectEnabled);
        cbBisect.setOnCheckedChangeListener((b, checked) -> bisectInput.setEnabled(checked));

        LinearLayout bisectBtns = new LinearLayout(activity);
        bisectBtns.setOrientation(LinearLayout.HORIZONTAL);
        bisectBtns.setPadding(0, Math.round(8 * dp), 0, 0);
        Button btnHalfA = makeSmallButton(activity, "Metade A (1:1:0)", dp);
        Button btnHalfB = makeSmallButton(activity, "Metade B (1:1:1)", dp);
        Button btnClear = makeSmallButton(activity, "Desligar", dp);
        btnHalfA.setOnClickListener(v -> { cbBisect.setChecked(true); bisectInput.setText("1:1:0"); });
        btnHalfB.setOnClickListener(v -> { cbBisect.setChecked(true); bisectInput.setText("1:1:1"); });
        btnClear.setOnClickListener(v -> { cbBisect.setChecked(false); bisectInput.setText(""); });
        bisectBtns.addView(btnHalfA);
        bisectBtns.addView(btnHalfB);
        bisectBtns.addView(btnClear);

        bisectBox.addView(cbBisect);
        bisectBox.addView(bisectNote);
        bisectBox.addView(bisectInput);
        bisectBox.addView(bisectBtns);
        root.addView(cardWrap(activity, bisectBox, dp));

        // Sincronizar preset selecionado com os controles
        presetGroup.setOnCheckedChangeListener((g, id) -> {
            View v = g.findViewById(id);
            if (v != null && v.getTag() instanceof StrawberryGraphicsProfile.Preset) {
                profile.applyPreset((StrawberryGraphicsProfile.Preset) v.getTag(), titleId);
                resSeek.setProgress(Math.max(0, Math.min(10, (profile.resolutionPercent - 50) / 5)));
                selectTag(upGroup, profile.upscaler);
                selectTag(texGroup, profile.textureMem);
                selectTag(fpsGroup, profile.fpsCap);
                cbVeg.setChecked(profile.removeVegetation);
                cbLayers.setChecked(profile.skipHeavyLayers);
                cbLod.setChecked(profile.aggressiveLod);
                cbAsync.setChecked(profile.asyncPso);
                cbNarrow.setChecked(profile.narrowBarriers);
            }
        });

        new AlertDialog.Builder(activity)
            .setView(scroll)
            .setPositiveButton("Aplicar e Salvar", (d, w) -> {
                profile.removeVegetation = cbVeg.isChecked();
                profile.skipHeavyLayers = cbLayers.isChecked();
                profile.aggressiveLod = cbLod.isChecked();
                profile.asyncPso = cbAsync.isChecked();
                profile.narrowBarriers = cbNarrow.isChecked();
                profile.customSkipShaderKeys = skipKeysInput.getText() == null ? "" : skipKeysInput.getText().toString().trim();
                profile.bisectEnabled = cbBisect.isChecked();
                profile.bisectSpec = bisectInput.getText() == null ? "" : bisectInput.getText().toString().trim();
                try {
                    if (envFile != null) {
                        profile.writeEnvFile(envFile, titleId);
                    }
                    if (liveApplier != null) {
                        liveApplier.apply(profile);
                    }
                    String msg = liveApplier != null
                        ? "Salvo! FPS, FSR e Bisect aplicados ao vivo; resolução/RAM/DM_VK_DRAW_SKIP_KEY aplicam ao reiniciar."
                        : "Gráficos Strawberry salvos em " + (envFile != null ? envFile.getName() : "env.txt") + "! Reinicie o jogo para aplicar.";
                    Toast.makeText(activity, msg, Toast.LENGTH_LONG).show();
                    if (onApplied != null) onApplied.run();
                } catch (Exception ex) {
                    Toast.makeText(activity, "Erro ao salvar env.txt: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                }
            })
            .setNegativeButton("Cancelar", null)
            .show();
    }

    private static void selectTag(RadioGroup group, Object tag) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof RadioButton && tag != null && tag.equals(child.getTag())) {
                ((RadioButton) child).setChecked(true);
                break;
            }
        }
    }

    private static void addSection(Activity a, LinearLayout parent, String text, float dp) {
        TextView tv = new TextView(a);
        tv.setText(text);
        tv.setTextColor(ACCENT_RED);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, Math.round(12 * dp), 0, Math.round(6 * dp));
        parent.addView(tv);
    }

    private static View cardWrap(Activity a, View child, float dp) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(12 * dp);
        card.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD_DARK);
        bg.setCornerRadius(14 * dp);
        bg.setStroke(Math.round(dp), 0xFF3A202B);
        card.setBackground(bg);
        card.addView(child);
        return card;
    }

    private static EditText makeInput(Activity a, String hint, String value, float dp) {
        EditText et = new EditText(a);
        et.setHint(hint);
        et.setText(value != null ? value : "");
        et.setTextColor(TEXT_MAIN);
        et.setHintTextColor(0xFF8C6372);
        et.setTypeface(Typeface.MONOSPACE);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        int p = Math.round(10 * dp);
        et.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(INPUT_DARK);
        bg.setCornerRadius(10 * dp);
        bg.setStroke(Math.round(dp), 0xFF522A3A);
        et.setBackground(bg);
        return et;
    }

    private static Button makeSmallButton(Activity a, String label, float dp) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(TEXT_MAIN);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF361A24);
        bg.setCornerRadius(8 * dp);
        bg.setStroke(Math.round(dp), ACCENT_RED);
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        int m = Math.round(3 * dp);
        lp.setMargins(m, 0, m, 0);
        b.setLayoutParams(lp);
        int p = Math.round(6 * dp);
        b.setPadding(p, p, p, p);
        return b;
    }

    private static RadioButton makeRadio(Activity a, String text, boolean checked) {
        RadioButton rb = new RadioButton(a);
        rb.setText(text);
        rb.setTextColor(TEXT_MAIN);
        rb.setChecked(checked);
        return rb;
    }

    private static CheckBox makeCheck(Activity a, String text, boolean checked) {
        CheckBox cb = new CheckBox(a);
        cb.setText(text);
        cb.setTextColor(TEXT_MAIN);
        cb.setChecked(checked);
        return cb;
    }
}
