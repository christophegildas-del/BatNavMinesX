package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameEngine;

public class ConsoleRenderer {

    private final Path clipPath = new Path();
    private final RectF tempRect = new RectF();
    private final RectF nameplateRect = new RectF();

    public boolean draw(Canvas canvas,
                        BottomDashBoard bottom,
                        GameEngine engine,
                        Drawable dashBg,
                        boolean isDetectMineMode,
                        boolean revealAllForDebug,
                        Paint consoleBgPaint,
                        Paint consoleBezelPaint,
                        Paint lightOverlayPaint,
                        Paint btnMarineFillPaint,
                        Paint btnMarineBorderPaint,
                        Paint instrumentSymbolPaint,
                        Paint nameplateFillPaint,
                        Paint nameplateBorderPaint,
                        Paint nameplateTextPaint,
                        float density,
                        float scaledDensity) {
        boolean needsPulseFrame = false;
        RectF consoleRect = bottom.consoleRect;

        if (dashBg != null) {
            dashBg.setBounds(Math.round(consoleRect.left), Math.round(consoleRect.top),
                    Math.round(consoleRect.right), Math.round(consoleRect.bottom));
            canvas.save();
            clipPath.reset();
            clipPath.addRoundRect(consoleRect, 16f, 16f, Path.Direction.CW);
            canvas.clipPath(clipPath);
            dashBg.draw(canvas);
            canvas.drawRoundRect(consoleRect, 16f, 16f, lightOverlayPaint);
            canvas.restore();
        } else {
            canvas.drawRoundRect(consoleRect, 16f, 16f, consoleBgPaint);
        }
        canvas.drawRoundRect(consoleRect, 16f, 16f, consoleBezelPaint);

        if (engine.isGameOver()) {
            drawInstrument(canvas, bottom, bottom.btnReset, "⚓ Nouvelle partie", 4, true, false,
                    isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
            return false;
        }

        GameConfig cfg = engine.getConfig();
        boolean isSolo = cfg.playerNames != null && cfg.playerNames.length == 1;

        if (!isSolo) {
            boolean awaiting = engine.isAwaitingReserveChoice() && engine.countActivePlayers() > 1;
            int rem = engine.getReserve(engine.getCurrentPlayer());
            boolean replayHighlight = awaiting && engine.canUseReserveToReplay();
            if (replayHighlight || awaiting) needsPulseFrame = true;

            drawInstrument(canvas, bottom, bottom.btnReplay, "🔄 Rejouer (" + rem + ")", 0,
                    engine.canUseReserveToReplay(), replayHighlight, isDetectMineMode,
                    btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
            drawInstrument(canvas, bottom, bottom.btnEndTurn, "🔔 Suivant", 1,
                    awaiting, awaiting, isDetectMineMode,
                    btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
        }

        boolean canAction = !engine.isAwaitingReserveChoice()
                && !engine.isPlayerEliminated(engine.getCurrentPlayer());

        if (!cfg.blindMode) {
            drawInstrument(canvas, bottom, bottom.btnDiscovery, "📡 Découverte", 2, canAction, false,
                    isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
        }
        if (cfg.numMines > 0) {
            drawInstrument(canvas, bottom, bottom.btnDetectMine,
                    isDetectMineMode ? "💣 Mine ON" : "💣 Mine ?", 3, canAction, false,
                    isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
        }
        if (cfg.trialMode) {
            drawInstrument(canvas, bottom, bottom.btnReset, "⚓ Relancer", 4, true, false,
                    isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
            drawInstrument(canvas, bottom, bottom.btnDebug,
                    revealAllForDebug ? "👁️ Masquer" : "👁️ Voir carte", 5, true, false,
                    isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                    nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint, density, scaledDensity);
        }
        return needsPulseFrame;
    }

    private void drawInstrument(Canvas canvas, BottomDashBoard bottom, RectF rect, String label, int type,
                                boolean enabled, boolean pulseHighlight, boolean isDetectMineMode,
                                Paint btnMarineFillPaint, Paint btnMarineBorderPaint,
                                Paint instrumentSymbolPaint, Paint nameplateFillPaint,
                                Paint nameplateBorderPaint, Paint nameplateTextPaint,
                                float density, float scaledDensity) {
        if (rect == null || rect.width() <= 0f || rect.height() <= 0f) return;
        float instH = rect.height() * 0.58f;
        float plateH = rect.height() * 0.38f;
        bottom.drawDashboardControlInstrument(canvas, rect, label, type, enabled, pulseHighlight,
                isDetectMineMode, btnMarineFillPaint, btnMarineBorderPaint, instrumentSymbolPaint,
                nameplateFillPaint, nameplateBorderPaint, nameplateTextPaint,
                tempRect, nameplateRect, instH, plateH, 2f * density, 10f * scaledDensity);
    }
}