package com.example.batnavminesx.model;

public class Mine extends Artifact {
    private final int row;
    private final int col;
    private boolean triggered;

    public Mine(int id, int row, int col) {
        super(id, 1);
        this.row = row;
        this.col = col;
        this.triggered = false;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }

    public boolean isTriggered() { return triggered; }
    public void trigger() { this.triggered = true; }

    @Override
    public boolean isSunk() { return triggered; }
}