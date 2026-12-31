package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import com.example.batnavminesx.GameConfig;
import com.example.batnavminesx.GameEngine;

import java.util.List;

public class HeaderRenderer {

    public static class Style {
        public final Paint headerBgPaint;
        public final Paint headerBorderPaint;
        public final Paint lightOverlayPaint;
        public final Paint boxBgPaint;
        public final Paint boxBorderPaint;
        public final Paint boxLabelPaint;
        public final Paint boxValuePaint;
        public final Paint titlePaint;
        public final Paint subtitlePaint;
        public final Paint statusPaint;
        public final Paint trophyPaint;
        public final Paint gearTextPaint;
        public final float density;
        public final float scaledDensity;

        public Style(Paint headerBgPaint, Paint headerBorderPaint, Paint lightOverlayPaint,
                     Paint boxBgPaint, Paint boxBorderPaint, Paint boxLabelPaint, Paint boxValuePaint,
                     Paint titlePaint, Paint subtitlePaint, Paint statusPaint, Paint trophyPaint,
                     Paint gearTextPaint, float density, float scaledDensity) {
            this.headerBgPaint = headerBgPaint;
            this.headerBorderPaint = headerBorderPaint;
            this.lightOverlayPaint = lightOverlayPaint;
            this.boxBgPaint = boxBgPaint;
            this.boxBorderPaint = boxBorderPaint;
            this.boxLabelPaint = boxLabelPaint;
            this.boxValuePaint = boxValuePaint;
            this.titlePaint = titlePaint;
            this.subtitlePaint = subtitlePaint;
            this.statusPaint = statusPaint;
            this.trophyPaint = trophyPaint;
            this.gearTextPaint = gearTextPaint;
            this.density = density;
            this.scaledDensity = scaledDensity;
        }
    }

    private final Path clipPath = new Path();
    private final RectF boxRect = new RectF();

    private float dp(float v, float density) { return v * density; }
    private float sp(float v, float scaledDensity) { return v * scaledDensity; }

    public boolean draw(Canvas canvas, TopDashBoard top, GameEngine engine, Drawable dashBg,
                        int localPlayerIndex, long now, long turnChangeAnimStartTime, Style style) {
        boolean needsAnimFrame = false;
        RectF card = top.headerCardRect;

        if (dashBg != null) {
            dashBg.setBounds(Math.round(card.left), Math.round(card.top),
                    Math.round(card.right), Math.round(card.bottom));
            canvas.save();
            clipPath.reset();
            clipPath.addRoundRect(card, 16f, 16f, Path.Direction.CW);
            canvas.clipPath(clipPath);
            dashBg.draw(canvas);
            canvas.drawRoundRect(card, 16f, 16f, style.lightOverlayPaint);
            canvas.restore();
        } else {
            canvas.drawRoundRect(card, 16f, 16f, style.headerBgPaint);
        }
        canvas.drawRoundRect(card, 16f, 16f, style.headerBorderPaint);

        // Engrenage
        canvas.drawRoundRect(top.btnGear, 8f, 8f, style.boxBgPaint);
        canvas.drawRoundRect(top.btnGear, 8f, 8f, style.boxBorderPaint);
        style.gearTextPaint.setTextSize(dp(16f, style.density));
        style.gearTextPaint.setColor(Color.rgb(56, 189, 248));
        float gY = top.btnGear.centerY() - (style.gearTextPaint.descent() + style.gearTextPaint.ascent()) * 0.5f;
        canvas.drawText("⚙️", top.btnGear.centerX(), gY, style.gearTextPaint);

        List<String> lines = engine.getSummaryLines();
        float cx = card.centerX();

        if (engine.isGameOver()) {
            style.trophyPaint.setTextAlign(Paint.Align.CENTER);
            style.trophyPaint.setTextSize(sp(34f, style.scaledDensity));
            style.statusPaint.setTextAlign(Paint.Align.CENTER);
            style.statusPaint.setTextSize(sp(20f, style.scaledDensity));
            style.titlePaint.setTextAlign(Paint.Align.CENTER);
            style.titlePaint.setTextSize(sp(13f, style.scaledDensity));

            float curY = card.top + dp(32f, style.density);
            canvas.drawText("🏆", cx, curY, style.trophyPaint);
            curY += style.trophyPaint.getFontSpacing() * 0.75f;

            if (lines.size() > 1) {
                canvas.drawText(lines.get(1).replace("🏆 ", ""), cx, curY, style.statusPaint);
                curY += style.statusPaint.getFontSpacing() * 0.85f;
            }
            if (!lines.isEmpty()) {
                canvas.drawText(lines.get(0), cx, curY, style.titlePaint);
            }
            return false;
        }

        GameConfig cfg = engine.getConfig();
        boolean isSolo = cfg.playerNames != null && cfg.playerNames.length == 1;

        float nameScale = 1.0f;
        if (!isSolo && turnChangeAnimStartTime > 0L) {
            long elapsed = now - turnChangeAnimStartTime;
            if (elapsed >= 0L && elapsed < 1000L) {
                float progress = elapsed / 1000f;
                nameScale = 1.0f + 0.38f * (float) Math.abs(Math.sin(progress * 2.0 * Math.PI));
                needsAnimFrame = true;
            }
        }

        int p = engine.getCurrentPlayer();
        int opp = (p == 0) ? 1 : 0;

        if (cfg.playerColors != null && cfg.playerColors.length > p) {
            style.titlePaint.setColor(cfg.playerColors[p]);
        } else {
            style.titlePaint.setColor(Color.WHITE);
        }

        style.titlePaint.setTextAlign(Paint.Align.CENTER);
        float curY = card.top + dp(24f, style.density);
        if (!lines.isEmpty()) {
            String titleLine = lines.get(0);
            if (titleLine.contains(" (Rejouer")) {
                int pIdx = titleLine.indexOf(" (Rejouer");
                String mainName = titleLine.substring(0, pIdx);
                String subChoice = titleLine.substring(pIdx).replace("(", "").replace(")", "").trim();

                style.titlePaint.setTextSize(sp(22f, style.scaledDensity) * nameScale);
                canvas.drawText(mainName, cx, curY, style.titlePaint);
                curY += style.titlePaint.getFontSpacing() * 0.70f;

                style.subtitlePaint.setTextAlign(Paint.Align.CENTER);
                style.subtitlePaint.setTextSize(sp(14f, style.scaledDensity));
                canvas.drawText(subChoice, cx, curY, style.subtitlePaint);
                curY += style.subtitlePaint.getFontSpacing() * 0.60f;
            } else {
                style.titlePaint.setTextSize(sp(22f, style.scaledDensity) * nameScale);
                canvas.drawText(titleLine, cx, curY, style.titlePaint);
                curY += style.titlePaint.getFontSpacing() + dp(4f, style.density);
            }
        }

        String ptsVal;
        if (isSolo) {
            ptsVal = engine.getScore(p) + " pts";
        } else {
            String oppTag = (cfg.playerNames != null && cfg.playerNames.length > opp)
                    ? cfg.playerNames[opp] : ("J" + (opp + 1));
            if (oppTag.length() > 6) oppTag = oppTag.substring(0, 5) + ".";
            ptsVal = engine.getScore(p) + " pts (" + oppTag + " : " + engine.getScore(opp) + ")";
        }

        String timeVal = engine.isPlayerEliminated(p) ? "ÉLIMINÉ"
                : (cfg.maxGameDurationSeconds > 0
                   ? engine.formatTime(engine.getPlayerRemainingTimeMs(p))
                   : engine.formatTime(engine.getPlayerElapsedTimeMs(p)));

        String[] labels = isSolo
                ? new String[]{"⭐ POINTS", "⏱️ TEMPS"}
                : new String[]{"⭐ POINTS", "⚓ RÉSERVE", "⏱️ TEMPS"};
        String[] values = isSolo
                ? new String[]{ptsVal, timeVal}
                : new String[]{ptsVal, String.valueOf(engine.getReserve(p)), timeVal};

        float padX = card.left + dp(10f, style.density);
        float cardW = card.width() - dp(20f, style.density);
        float boxGap = dp(6f, style.density);
        float boxW = (cardW - (labels.length - 1) * boxGap) / labels.length;
        float boxH = dp(40f, style.density);

        for (int b = 0; b < labels.length; b++) {
            float bLeft = padX + b * (boxW + boxGap);
            boxRect.set(bLeft, curY, bLeft + boxW, curY + boxH);
            canvas.drawRoundRect(boxRect, 10f, 10f, style.boxBgPaint);
            canvas.drawRoundRect(boxRect, 10f, 10f, style.boxBorderPaint);

            float bCx = boxRect.centerX();
            canvas.drawText(labels[b], bCx, boxRect.top + dp(13f, style.density), style.boxLabelPaint);

            float maxValW = boxW - dp(6f, style.density);
            float origValSz = sp(11.5f, style.scaledDensity);
            style.boxValuePaint.setTextSize(origValSz);
            float vw = style.boxValuePaint.measureText(values[b]);
            if (vw > maxValW && maxValW > 0f) {
                style.boxValuePaint.setTextSize(Math.max(sp(8.5f, style.scaledDensity), origValSz * (maxValW / vw)));
            }
            canvas.drawText(values[b], bCx, boxRect.bottom - dp(8f, style.density), style.boxValuePaint);
        }

        String statusMsg = null;
        if (localPlayerIndex >= 0 && engine.getCurrentPlayer() != localPlayerIndex) {
            statusMsg = "🟡 Attente du coup de " + cfg.playerNames[engine.getCurrentPlayer()] + "...";
        } else if (lines.size() > 3) {
            statusMsg = lines.get(3);
        } else if (lines.size() > 2) {
            statusMsg = lines.get(2);
        }

        if (statusMsg != null) {
            style.statusPaint.setTextAlign(Paint.Align.CENTER);
            float origSz = sp(12.5f, style.scaledDensity);
            style.statusPaint.setTextSize(origSz);
            float maxStatusW = card.width() - dp(24f, style.density);
            float tw = style.statusPaint.measureText(statusMsg);
            if (tw > maxStatusW && maxStatusW > 0f) {
                style.statusPaint.setTextSize(Math.max(sp(9f, style.scaledDensity), origSz * (maxStatusW / tw)));
            }
            canvas.drawText(statusMsg, cx, curY + boxH + dp(16f, style.density), style.statusPaint);
        }

        return needsAnimFrame;
    }
}