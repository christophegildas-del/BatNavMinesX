package com.example.batnavminesx.model;

public class Cell {
    public static final int EMPTY = 0;
    public static final int SHIP = 1;
    public static final int MINE = 2;

    private final int row;
    private final int col;
    private int type;
    private boolean revealed;
    private int artifactId;

    public Cell(int row, int col) {
        this.row = row;
        this.col = col;
        this.type = EMPTY;
        this.revealed = false;
        this.artifactId = 0;
    }

    public int getRow() { return row; }
    public int getCol() { return col; }

    public int getType() { return type; }
    public void setType(int type) { this.type = type; }

    public boolean isRevealed() { return revealed; }
    public void setRevealed(boolean revealed) { this.revealed = revealed; }

    public int getArtifactId() { return artifactId; }
    public void setArtifactId(int artifactId) { this.artifactId = artifactId; }

    public boolean isEmpty() { return type == EMPTY; }
    public boolean hasShip() { return type == SHIP; }
    public boolean hasMine() { return type == MINE; }

    public void reset() {
        this.type = EMPTY;
        this.revealed = false;
        this.artifactId = 0;
    }
}