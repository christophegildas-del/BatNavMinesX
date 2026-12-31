package com.example.batnavminesx.animation;

import android.graphics.Canvas;
import com.example.batnavminesx.model.GameAnimation;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GameAnimationManager {
    private final List<GameAnimation> activeEffects = new ArrayList<>();

    public void addEffect(GameAnimation anim) {
        if (anim != null) {
            activeEffects.add(anim);
        }
    }

    public void clear() {
        activeEffects.clear();
    }

    public void renderEffects(Canvas canvas, float offsetX, float offsetY, float cellSize, long now) {
        Iterator<GameAnimation> it = activeEffects.iterator();
        while (it.hasNext()) {
            GameAnimation anim = it.next();
            if (anim.isExpired(now)) {
                it.remove();
            } else {
                anim.render(canvas, offsetX, offsetY, cellSize, now);
            }
        }
    }

    public boolean hasActiveEffects() {
        return !activeEffects.isEmpty();
    }
}