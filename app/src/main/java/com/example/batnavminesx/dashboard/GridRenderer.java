package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import com.example.batnavminesx.GameEngine;
import com.example.batnavminesx.model.GridCoord;
import com.example.batnavminesx.model.GridGeometry;

public class GridRenderer {

    public interface GifFactory {
        Drawable create(String name);
    }

    public static class Style {
        public final Paint sandPaint;
        public final Paint sandBorderPaint;
        public final Paint sandFoamPaint;
        public final Paint sandRivetPaint;
        public final Paint sandRivetBorderPaint;
        public final Paint sandRivetHighlightPaint;
        public final Paint waterFallbackPaint;
        public final Paint gridLinePaint;
        public final Paint minePaint;
        public final Paint mineSpikePaint;
        public final Paint charredRedPaint;
        public final Paint hitMarkerPaint;
        public final Paint countTextPaint;
        public final Paint axisLabelPaint;
        public final Paint flagPolePaint;
        public final Paint flagFillPaint;
        public final Paint flagBorderPaint;
        public final float density;

        public Style(Paint sandPaint, Paint sandBorderPaint, Paint sandFoamPaint,
                     Paint sandRivetPaint, Paint sandRivetBorderPaint, Paint sandRivetHighlightPaint,
                     Paint waterFallbackPaint, Paint gridLinePaint, Paint minePaint, Paint mineSpikePaint,
                     Paint charredRedPaint, Paint hitMarkerPaint, Paint countTextPaint, Paint axisLabelPaint,
                     Paint flagPolePaint, Paint flagFillPaint, Paint flagBorderPaint, float density) {
            this.sandPaint = sandPaint;
            this.sandBorderPaint = sandBorderPaint;
            this.sandFoamPaint = sandFoamPaint;
            this.sandRivetPaint = sandRivetPaint;
            this.sandRivetBorderPaint = sandRivetBorderPaint;
            this.sandRivetHighlightPaint = sandRivetHighlightPaint;
            this.waterFallbackPaint = waterFallbackPaint;
            this.gridLinePaint = gridLinePaint;
            this.minePaint = minePaint;
            this.mineSpikePaint = mineSpikePaint;
            this.charredRedPaint = charredRedPaint;
            this.hitMarkerPaint = hitMarkerPaint;
            this.countTextPaint = countTextPaint;
            this.axisLabelPaint = axisLabelPaint;
            this.flagPolePaint = flagPolePaint;
            this.flagFillPaint = flagFillPaint;
            this.flagBorderPaint = flagBorderPaint;
            this.density = density;
        }
    }

    private final RectF sandRect = new RectF();
    private final RectF tempRect = new RectF();
    private final Path flagPath = new Path();
    private final GridAxisRenderer axisRenderer = new GridAxisRenderer();

    private float dp(float v, float density) {
        return v * density;
    }

    public void draw(Canvas canvas,
                     GameEngine engine,
                     GridGeometry geom,
                     Drawable ocean,
                     Drawable[][] gridFlammeDrawables,
                     boolean revealAllForDebug,
                     long now,
                     Style style,
                     GifFactory flammeFactory) {
        float cellSize = geom.getCellSize();
        if (cellSize <= 0f || engine == null) return;

        int dispRows = geom.getDispRows();
        int dispCols = geom.getDispCols();
        float boardLeft = geom.getOffsetX();
        float boardTop = geom.getOffsetY();
        float boardRight = boardLeft + dispCols * cellSize;
        float boardBottom = boardTop + dispRows * cellSize;

        float sandMargin = Math.max(dp(10f, style.density), cellSize * 0.28f);
        sandRect.set(boardLeft - sandMargin, boardTop - sandMargin,
                boardRight + sandMargin, boardBottom + sandMargin);

        canvas.drawRoundRect(sandRect, 14f, 14f, style.sandPaint);
        canvas.drawRoundRect(sandRect, 14f, 14f, style.sandBorderPaint);

        if (engine.getConfig().showGridAxis) {
            axisRenderer.draw(canvas, geom, style.axisLabelPaint, sandMargin);
        }

        tempRect.set(boardLeft - dp(2f, style.density), boardTop - dp(2f, style.density),
                boardRight + dp(2f, style.density), boardBottom + dp(2f, style.density));
        canvas.drawRect(tempRect, style.sandFoamPaint);

        drawCornerRivets(canvas, sandRect, style);

        if (ocean != null) {
            ocean.setBounds(Math.round(boardLeft), Math.round(boardTop),
                    Math.round(boardRight), Math.round(boardBottom));
            ocean.draw(canvas);
        } else {
            tempRect.set(boardLeft, boardTop, boardRight, boardBottom);
            canvas.drawRect(tempRect, style.waterFallbackPaint);
        }

        boolean gameOver = engine.isGameOver();
        boolean blindMode = engine.getConfig().blindMode;

        for (int dr = 0; dr < dispRows; dr++) {
            for (int dc = 0; dc < dispCols; dc++) {
                float left = boardLeft + dc * cellSize;
                float top = boardTop + dr * cellSize;
                float right = left + cellSize;
                float bottom = top + cellSize;
                float cx = left + cellSize * 0.5f;
                float cy = top + cellSize * 0.5f;

                GridCoord m = geom.toModel(dr, dc);
                int r = m.row;
                int c = m.col;

                canvas.drawRect(left, top, right, bottom, style.gridLinePaint);

                boolean isRev = engine.isRevealed(r, c);
                if (!isRev && !revealAllForDebug && !gameOver) continue;

                int val = engine.getCell(r, c);
                if (val == GameEngine.MINE) {
                    float spike = cellSize * 0.35f;
                    canvas.drawLine(cx - spike, cy, cx + spike, cy, style.mineSpikePaint);
                    canvas.drawLine(cx, cy - spike, cx, cy + spike, style.mineSpikePaint);
                    canvas.drawCircle(cx, cy, cellSize * 0.24f, style.minePaint);
                } else if (val == GameEngine.SHIP) {
                    boolean isSunk = engine.isShipSunkAt(r, c);
                    if (isRev && !isSunk && !revealAllForDebug && !gameOver) {
                        canvas.drawRect(left, top, right, bottom, style.charredRedPaint);
                        canvas.drawRect(left, top, right, bottom, style.gridLinePaint);

                        Drawable flamme = null;
                        if (gridFlammeDrawables != null && r < gridFlammeDrawables.length && c < gridFlammeDrawables[r].length) {
                            if (gridFlammeDrawables[r][c] == null && flammeFactory != null) {
                                gridFlammeDrawables[r][c] = flammeFactory.create("flamme");
                            }
                            flamme = gridFlammeDrawables[r][c];
                        }
                        if (flamme != null) {
                            flamme.setBounds(Math.round(left), Math.round(top),
                                    Math.round(right), Math.round(bottom));
                            flamme.draw(canvas);
                        } else {
                            canvas.drawCircle(cx, cy, cellSize * 0.22f, style.hitMarkerPaint);
                        }
                    }
                } else if (isRev && val == GameEngine.EMPTY) {
                    if (blindMode) {
                        drawFlutteringFlag(canvas, left, top, cellSize, r, c, now, style);
                    } else {
                        int adj = engine.getAdjacentHazardCount(r, c);
                        float textY = cy - (style.countTextPaint.descent() + style.countTextPaint.ascent()) * 0.5f;
                        canvas.drawText(String.valueOf(adj), cx, textY, style.countTextPaint);
                    }
                }
            }
        }
    }

    private void drawCornerRivets(Canvas canvas, RectF rect, Style style) {
        float rR = dp(7f, style.density);
        float rOff = dp(11f, style.density);
        float[] rx = {rect.left + rOff, rect.right - rOff, rect.left + rOff, rect.right - rOff};
        float[] ry = {rect.top + rOff, rect.top + rOff, rect.bottom - rOff, rect.bottom - rOff};
        for (int i = 0; i < 4; i++) {
            canvas.drawCircle(rx[i], ry[i], rR, style.sandRivetBorderPaint);
            canvas.drawCircle(rx[i], ry[i], rR - dp(1f, style.density), style.sandRivetPaint);
            canvas.drawCircle(rx[i] - dp(1.5f, style.density), ry[i] - dp(1.5f, style.density),
                    dp(2f, style.density), style.sandRivetHighlightPaint);
        }
    }

    private void drawFlutteringFlag(Canvas canvas, float left, float top, float cellSize,
                                    int r, int c, long now, Style style) {
        float poleX = left + cellSize * 0.28f;
        float poleTop = top + cellSize * 0.15f;
        float poleBottom = top + cellSize * 0.88f;

        canvas.drawLine(poleX, poleTop, poleX, poleBottom, style.flagPolePaint);
        canvas.drawCircle(poleX, poleBottom, dp(1.5f, style.density), style.flagPolePaint);

        float flagW = cellSize * 0.52f;
        float flagH = cellSize * 0.36f;
        float flagTop = poleTop + dp(1f, style.density);

        double phase = (now / 160.0) + (r * 1.5 + c * 2.3);
        float wave1 = (float) (Math.sin(phase) * (cellSize * 0.07f));
        float wave2 = (float) (Math.cos(phase * 1.2) * (cellSize * 0.05f));

        flagPath.reset();
        flagPath.moveTo(poleX, flagTop);
        flagPath.cubicTo(poleX + flagW * 0.4f, flagTop + wave1,
                poleX + flagW * 0.7f, flagTop - wave2,
                poleX + flagW, flagTop + wave1 * 0.5f);
        flagPath.lineTo(poleX + flagW, flagTop + flagH + wave1 * 0.5f);
        flagPath.cubicTo(poleX + flagW * 0.7f, flagTop + flagH - wave2,
                poleX + flagW * 0.4f, flagTop + flagH + wave1,
                poleX, flagTop + flagH);
        flagPath.close();

        canvas.drawPath(flagPath, style.flagFillPaint);
        canvas.drawPath(flagPath, style.flagBorderPaint);
    }
}