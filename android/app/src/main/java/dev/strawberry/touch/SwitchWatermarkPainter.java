package dev.strawberry.touch;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;

/**
 * Strawberry Native — Marca d'água dos botões originais do Nintendo Switch dentro dos botões mobile.
 * Desenha sutilmente (meio vazado / translúcido) qual botão do Switch (A, B, X, Y, -, +, L, R, ZL, ZR, L3, R3)
 * cada botão mobile representa (ex: Pular -> X, Mapa -> -, Correr -> A, Atirar -> ZR), para nunca confundir.
 */
public final class SwitchWatermarkPainter {

    private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SwitchWatermarkPainter(float dp) {
        glyphPaint.setTextAlign(Paint.Align.CENTER);
        glyphPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(Math.max(1f, 1.1f * dp));
    }

    /**
     * Desenha a marca d'água do botão original do Switch na parte inferior de um botão mobile.
     *
     * @param canvas      Canvas do overlay de controles
     * @param cx          Centro X do botão mobile
     * @param cy          Centro Y do botão mobile
     * @param radius      Raio do botão mobile em pixels
     * @param switchGlyph Símbolo original do Switch (ex: "A", "B", "X", "Y", "−", "+", "ZL", "ZR")
     * @param opacity     Opacidade geral dos controles (0..1)
     * @param pressed     Se o botão está pressionado
     */
    public void drawWatermark(Canvas canvas, float cx, float cy, float radius, String switchGlyph, float opacity, boolean pressed) {
        if (switchGlyph == null || switchGlyph.isEmpty() || radius < 12f) return;

        int alpha = Math.round((pressed ? 150 : 105) * Math.max(0.25f, Math.min(1f, opacity)));
        int color = pressed ? Color.argb(alpha, 30, 16, 22) : Color.argb(alpha, 255, 232, 238);

        float badgeR = radius * 0.28f;
        float bx = cx;
        float by = cy + radius * 0.52f;

        ringPaint.setColor(color);
        canvas.drawCircle(bx, by, badgeR, ringPaint);

        glyphPaint.setColor(color);
        glyphPaint.setTextSize(badgeR * (switchGlyph.length() > 1 ? 1.05f : 1.35f));
        Paint.FontMetrics fm = glyphPaint.getFontMetrics();
        float textY = by - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(switchGlyph, bx, textY, glyphPaint);
    }
}
