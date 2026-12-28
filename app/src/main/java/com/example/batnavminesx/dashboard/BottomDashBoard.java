package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

public class BottomDashBoard extends DashBoard {
    public final RectF consoleRect = new RectF();
    public final RectF btnReplay = new RectF();
    public final RectF btnEndTurn = new RectF();
    public final RectF btnDiscovery = new RectF();
    public final RectF btnDetectMine = new RectF();
    public final RectF btnReset = new RectF();
    public final RectF btnDebug = new RectF();

    public boolean containsReplay(float x, float y) { return btnReplay.contains(x, y); }
    public boolean containsEndTurn(float x, float y) { return btnEndTurn.contains(x, y); }
    public boolean containsDiscovery(float x, float y) { return btnDiscovery.contains(x, y); }
    public boolean containsDetectMine(float x, float y) { return btnDetectMine.contains(x, y); }
    public boolean containsReset(float x, float y) { return btnReset.contains(x, y); }
    public boolean containsDebug(float x, float y) { return btnDebug.contains(x, y); }

    public void drawDashboardControlInstrument(Canvas canvas, RectF rect, String label, int type, boolean enabled, boolean pulseHighlight,
                                               boolean isDetectMineMode,
                                               Paint btnMarineFillPaint, Paint btnMarineBorderPaint,
                                               Paint instrumentSymbolPaint, Paint nameplateFillPaint,
                                               Paint nameplateBorderPaint, Paint nameplateTextPaint,
                                               RectF tempRect, RectF nameplateRect,
                                               float instHeight, float plateHeight,
                                               float functionDp, float functionSp) {
        if (rect == null || rect.width() <= 0 || rect.height() <= 0) return;

        float instTop = rect.top;
        float plateTop = rect.bottom - plateHeight;

        nameplateRect.set(rect.left + functionDp, plateTop, rect.right - functionDp, rect.bottom);

        int topColor, bottomColor, borderColor, textColor, symbolColor;
        long now = System.currentTimeMillis();

        if (!enabled) {
            topColor = Color.rgb(40, 50, 65);
            bottomColor = Color.rgb(20, 28, 40);
            borderColor = Color.rgb(71, 85, 105);
            textColor = Color.rgb(148, 163, 184);
            symbolColor = Color.rgb(100, 116, 139);
        } else {
            textColor = Color.WHITE;
            switch (type) {
                case 0: // Rejouer
                    topColor = Color.rgb(14, 165, 233);
                    bottomColor = Color.rgb(3, 105, 161);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
                case 1: // Suivant / Buzzer
                    topColor = Color.rgb(220, 38, 38);
                    bottomColor = Color.rgb(127, 29, 29);
                    borderColor = Color.rgb(251, 191, 36);
                    symbolColor = Color.rgb(251, 146, 60);
                    break;
                case 2: // Découverte / Sonar
                    topColor = Color.rgb(15, 118, 110);
                    bottomColor = Color.rgb(4, 47, 46);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
                case 3: // Détecter Mine
                    if (isDetectMineMode) {
                        topColor = Color.rgb(220, 38, 38);
                        bottomColor = Color.rgb(127, 29, 29);
                        borderColor = Color.rgb(251, 191, 36);
                        symbolColor = Color.rgb(251, 191, 36);
                    } else {
                        topColor = Color.rgb(180, 83, 9);
                        bottomColor = Color.rgb(69, 26, 3);
                        borderColor = Color.rgb(245, 158, 11);
                        symbolColor = Color.rgb(245, 158, 11);
                    }
                    break;
                case 4: // Nouvelle partie / Relancer
                    topColor = Color.rgb(217, 119, 6);
                    bottomColor = Color.rgb(120, 53, 15);
                    borderColor = Color.rgb(251, 191, 36);
                    symbolColor = Color.rgb(251, 191, 36);
                    break;
                default: // Debug
                    topColor = Color.rgb(51, 65, 85);
                    bottomColor = Color.rgb(30, 41, 59);
                    borderColor = Color.rgb(56, 189, 248);
                    symbolColor = Color.rgb(56, 189, 248);
                    break;
            }

            if (pulseHighlight) {
                boolean flashGold = (now % 400) < 200;
                borderColor = flashGold ? Color.rgb(255, 230, 100) : Color.rgb(220, 38, 38);
                symbolColor = flashGold ? Color.rgb(255, 240, 150) : Color.rgb(255, 200, 100);
            }
        }

        canvas.save();
        if (pulseHighlight) {
            float scale = 1.0f + 0.22f * (float) Math.abs(Math.sin((now / 150.0)));
            canvas.scale(scale, scale, rect.centerX(), rect.centerY());
        }

        // Instrument Housing Oval
        tempRect.set(rect.centerX() - instHeight * 0.42f, instTop, rect.centerX() + instHeight * 0.42f, instTop + instHeight * 0.84f);
        android.graphics.LinearGradient instGrad = new android.graphics.LinearGradient(
                tempRect.left, tempRect.top, tempRect.left, tempRect.bottom,
                topColor, bottomColor, android.graphics.Shader.TileMode.CLAMP
        );
        btnMarineFillPaint.setShader(instGrad);
        canvas.drawOval(tempRect, btnMarineFillPaint);
        btnMarineFillPaint.setShader(null);

        btnMarineBorderPaint.setColor(borderColor);
        canvas.drawOval(tempRect, btnMarineBorderPaint);

        // Instrument Symbol / Drawing
        instrumentSymbolPaint.setTextSize(instHeight * 0.52f);
        instrumentSymbolPaint.setColor(symbolColor);

        String symbolStr = "⚓";
        if (type == 0) symbolStr = "🔄";
        else if (type == 1) symbolStr = "🔔";
        else if (type == 2) symbolStr = "📡";
        else if (type == 3) symbolStr = "💣";
        else if (type == 4) symbolStr = "⚓";
        else if (type == 5) symbolStr = "👁️";

        canvas.drawText(symbolStr, rect.centerX(), instTop + instHeight * 0.65f, instrumentSymbolPaint);

        // Ornate Brass Nameplate
        android.graphics.LinearGradient plateGrad = new android.graphics.LinearGradient(
                nameplateRect.left, nameplateRect.top, nameplateRect.left, nameplateRect.bottom,
                Color.rgb(217, 119, 6), Color.rgb(120, 53, 15), android.graphics.Shader.TileMode.CLAMP
        );
        nameplateFillPaint.setShader(plateGrad);
        canvas.drawRoundRect(nameplateRect, 6f, 6f, nameplateFillPaint);
        nameplateFillPaint.setShader(null);

        nameplateBorderPaint.setColor(Color.rgb(251, 191, 36));
        canvas.drawRoundRect(nameplateRect, 6f, 6f, nameplateBorderPaint);

        // Engraved text on nameplate
        nameplateTextPaint.setColor(textColor);
        nameplateTextPaint.setTextSize(Math.min(functionSp, plateHeight * 0.55f));

        float pY = nameplateRect.centerY() - (nameplateTextPaint.descent() + nameplateTextPaint.ascent()) / 2f;
        nameplateTextPaint.setShadowLayer(2f, 1f, 1f, Color.argb(180, 0, 0, 0));

        String cleanLabel = label.replaceAll("[^\\p{L}\\p{N}\\s\\?\\(\\)]", "").trim();
        canvas.drawText(cleanLabel, nameplateRect.centerX(), pY, nameplateTextPaint);
        nameplateTextPaint.clearShadowLayer();

        canvas.restore();
    }
}