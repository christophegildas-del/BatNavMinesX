package com.example.batnavminesx.model;

import com.example.batnavminesx.GameEngine;

public class Fire {
    private final int row;
    private final int col;

    public Fire(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }

    public GameEngine.ShotResult executeShoot(GameEngine engine) {
        if (engine == null) return null;
        return engine.shoot(row, col);
    }

    public GameEngine.ShotResult executeDetectMine(GameEngine engine) {
        if (engine == null) return null;
        return engine.detectMine(row, col);
    }
}