package com.example.batnavminesx.dashboard;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import com.example.batnavminesx.GameEngine;
import com.example.batnavminesx.GameViewModel;

import java.util.List;

public class TopDashBoard extends DashBoard {
    public final RectF headerCardRect = new RectF();
    public final RectF btnGear = new RectF();

    public boolean containsGear(float x, float y) {
        return btnGear.contains(x, y);
    }
}