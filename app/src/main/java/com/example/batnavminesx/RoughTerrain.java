package com.example.batnavminesx;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PointF;
import android.util.DisplayMetrics;

import java.util.ArrayList;
import java.util.List;

public class RoughTerrain {

    private float centerX, centerY;
    private float radiusX, radiusY;
    private Path terrainPath;

    private Paint terrainPaint;
    private Paint rockPaint;

    // Particules visuelles statiques représentant les "cailloux"
    private List<PointF> rocks = new ArrayList<>();
    private List<Float> rockRadii = new ArrayList<>();

    public RoughTerrain(Context context, float centerXDp, float centerYDpFromBottom, float widthDp, float heightDp) {
        DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        float density = metrics.density;
        float screenHeightDp = metrics.heightPixels / density;

        this.centerX = centerXDp * density;
        float yDp = screenHeightDp - centerYDpFromBottom;
        this.centerY = yDp * density;

        this.radiusX = (widthDp / 2f) * density;
        this.radiusY = (heightDp / 2f) * density;

        initPaints();
        generateTerrainPath();
        generateRocks(density);
    }

    private void initPaints() {
        // Fond terre/sable
        terrainPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        terrainPaint.setColor(Color.parseColor("#8D6E63")); // Marron texturé
        terrainPaint.setStyle(Paint.Style.FILL);

        // Cailloux/graviers
        rockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rockPaint.setColor(Color.parseColor("#5D4037")); // Marron foncé
        rockPaint.setStyle(Paint.Style.FILL);
    }

    /**
     * Génère une forme irrélégulière
     */
    private void generateTerrainPath() {
        terrainPath = new Path();
        int pointsCount = 14;
        List<PointF> points = new ArrayList<>();

        for (int i = 0; i < pointsCount; i++) {
            double angle = i * (2 * Math.PI / pointsCount);
            float variance = (float) (0.75 + Math.random() * 0.35);
            float px = centerX + (float) (Math.cos(angle) * radiusX * variance);
            float py = centerY + (float) (Math.sin(angle) * radiusY * variance);
            points.add(new PointF(px, py));
        }

        terrainPath.moveTo(points.get(0).x, points.get(0).y);
        for (int i = 0; i < pointsCount; i++) {
            PointF current = points.get(i);
            terrainPath.lineTo(current.x, current.y);
        }
        terrainPath.close();
    }

    /**
     * Génère des cailloux décoratifs à l'intérieur de la zone (tailles entre 1dp et 7dp)
     */
    private void generateRocks(float density) {
        int numRocks = (int) (radiusX * radiusY / 1500f);

        for (int i = 0; i < numRocks; i++) {
            float angle = (float) (Math.random() * 2 * Math.PI);
            float dist = (float) Math.sqrt(Math.random());
            float rx = centerX + (float) (Math.cos(angle) * radiusX * dist * 0.85f);
            float ry = centerY + (float) (Math.sin(angle) * radiusY * dist * 0.85f);

            rocks.add(new PointF(rx, ry));
            rockRadii.add((float) (1f + Math.random() * 6f) * density);
        }
    }

    public void draw(Canvas canvas) {
        // Dessin du fond en terre/sable
        canvas.drawPath(terrainPath, terrainPaint);

        // Dessin des cailloux incrustés (1dp à 7dp)
        for (int i = 0; i < rocks.size(); i++) {
            PointF p = rocks.get(i);
            float r = rockRadii.get(i);
            canvas.drawCircle(p.x, p.y, r, rockPaint);
        }
    }
}