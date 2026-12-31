package com.example.batnavminesx.model;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;

public class GameAnimation {
    public static final int TYPE_SPLASH = 0;
    public static final int TYPE_EXPLOSION = 1;
    public static final int TYPE_FLASH_GREEN_MINE = 2;

    private final int displayRow;
    private final int displayCol;
    private final int type;
    private final long startTime;
    private final long durationMs;
    private final Drawable drawable;

    private static final Paint greenFlashPaint = new Paint();

    static {
        greenFlashPaint.setColor(Color.rgb(34, 197, 94)); // #22C55E Bright Green
    }

    public GameAnimation(int displayRow, int displayCol, int type,
                         long startTime, long durationMs, Drawable drawable) {
        this.displayRow = displayRow;
        this.displayCol = displayCol;
        this.type = type;
        this.startTime = startTime;
        this.durationMs = durationMs;
        this.drawable = drawable;
    }

    public int getDisplayRow() { return displayRow; }
    public int getDisplayCol() { return displayCol; }
    public int getType() { return type; }

    public boolean isExpired(long now) {
        return (now - startTime) > durationMs;
    }

    public void render(Canvas canvas, float offsetX, float offsetY, float cellSize, long now) {
        float left = offsetX + displayCol * cellSize;
        float top = offsetY + displayRow * cellSize;
        float right = left + cellSize;
        float bottom = top + cellSize;

        if (type == TYPE_FLASH_GREEN_MINE) {
            long elapsed = Math.max(0L, now - startTime);
            boolean isOn = (elapsed / 180L) % 2L == 0L;
            if (isOn) {
                canvas.drawRect(left, top, right, bottom, greenFlashPaint);
            }
            return;
        }

        if (drawable == null) return;

        if (type == TYPE_SPLASH) {
            float pad = cellSize * 0.35f;
            drawable.setBounds(
                    Math.round(left - pad),
                    Math.round(top - pad),
                    Math.round(right + pad),
                    Math.round(bottom + pad)
            );
        } else {
            drawable.setBounds(
                    Math.round(left),
                    Math.round(top),
                    Math.round(right),
                    Math.round(bottom)
            );
        }
        drawable.draw(canvas);
    }
}