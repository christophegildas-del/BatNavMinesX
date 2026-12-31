package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Paint;

import com.example.batnavminesx.model.GridGeometry;

public class GridAxisRenderer {
    public void draw(Canvas canvas, GridGeometry geom, Paint labelPaint, float sandMargin) {
        float cell = geom.getCellSize();
        if (cell <= 0f) return;

        float baseY = geom.getOffsetY() - sandMargin - labelPaint.descent() - 4f;
        labelPaint.setTextAlign(Paint.Align.CENTER);
        for (int dc = 0; dc < geom.getDispCols(); dc++) {
            float cx = geom.getOffsetX() + (dc + 0.5f) * cell;
            canvas.drawText(geom.getDisplayColLabel(dc), cx, baseY, labelPaint);
        }

        float baseX = geom.getOffsetX() - sandMargin - cell * 0.25f;
        labelPaint.setTextAlign(Paint.Align.RIGHT);
        float vOffset = (labelPaint.descent() + labelPaint.ascent()) / 2f;
        for (int dr = 0; dr < geom.getDispRows(); dr++) {
            float cy = geom.getOffsetY() + (dr + 0.5f) * cell - vOffset;
            canvas.drawText(geom.getDisplayRowLabel(dr), baseX, cy, labelPaint);
        }
    }
}