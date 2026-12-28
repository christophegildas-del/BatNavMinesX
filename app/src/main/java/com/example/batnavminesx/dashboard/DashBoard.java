package com.example.batnavminesx.dashboard;

import android.graphics.RectF;

public abstract class DashBoard {
    protected final RectF rect = new RectF();

    public RectF getRect() {
        return rect;
    }

    public boolean contains(float x, float y) {
        return rect.contains(x, y);
    }
}