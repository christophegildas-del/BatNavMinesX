package com.example.batnavminesx.animation;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Movie;
import android.graphics.RectF;

import java.io.InputStream;

public class AnimatedGif {
    private final Movie movie;
    private final long startTime;

    public AnimatedGif(Context context, int resId) {
        this.startTime = System.currentTimeMillis();
        Movie m = null;
        try {
            InputStream is = context.getResources().openRawResource(resId);
            m = Movie.decodeStream(is);
        } catch (Exception e) {
            e.printStackTrace();
        }
        this.movie = m;
    }

    public boolean isValid() {
        return movie != null;
    }

    public void draw(Canvas canvas, float left, float top, float right, float bottom) {
        if (movie == null) return;

        int duration = movie.duration();
        if (duration == 0) duration = 1000;

        long now = System.currentTimeMillis();
        int relTime = (int) ((now - startTime) % duration);
        movie.setTime(relTime);

        canvas.save();
        canvas.translate(left, top);
        float w = right - left;
        float h = bottom - top;
        float mw = movie.width();
        float mh = movie.height();
        if (mw > 0 && mh > 0) {
            float sx = w / mw;
            float sy = h / mh;
            canvas.scale(sx, sy);
        }
        movie.draw(canvas, 0, 0);
        canvas.restore();
    }

    public void draw(Canvas canvas, RectF rect) {
        if (rect != null) {
            draw(canvas, rect.left, rect.top, rect.right, rect.bottom);
        }
    }
}