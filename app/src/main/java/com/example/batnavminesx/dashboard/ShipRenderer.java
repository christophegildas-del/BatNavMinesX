package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import com.example.batnavminesx.model.GridGeometry;
import com.example.batnavminesx.model.Ship;

import java.util.function.BiFunction;

public class ShipRenderer {
    private final RectF rect = new RectF();

    public void drawShip(Canvas canvas, GridGeometry geom, Ship ship, boolean isSunk,
                         boolean revealAllForDebug, boolean gameOver,
                         BiFunction<Integer, Boolean, Drawable> gifProvider, Paint fallbackPaint) {
        if (ship == null || (!revealAllForDebug && !gameOver && !isSunk)) return;

        geom.shipDisplayRect(ship, 0.05f, rect);
        boolean drawHorizontal = geom.isRotated() != ship.horizontal;
        Drawable gif = gifProvider.apply(ship.length, drawHorizontal);

        canvas.save();
        if (ship.reversed) {
            float cx = rect.centerX();
            float cy = rect.centerY();
            if (drawHorizontal) {
                canvas.scale(-1f, 1f, cx, cy);
            } else {
                canvas.scale(1f, -1f, cx, cy);
            }
        }
        if (gif != null) {
            gif.setBounds(Math.round(rect.left), Math.round(rect.top),
                    Math.round(rect.right), Math.round(rect.bottom));
            gif.draw(canvas);
        } else {
            canvas.drawRoundRect(rect, geom.getCellSize() * 0.2f, geom.getCellSize() * 0.2f, fallbackPaint);
        }
        canvas.restore();
    }
}