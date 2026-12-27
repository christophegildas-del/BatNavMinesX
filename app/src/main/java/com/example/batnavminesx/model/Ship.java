package com.example.batnavminesx.model;

public class Ship extends Artifact {
    public final int length;
    public final int startRow;
    public final int startCol;
    public final boolean horizontal;
    public final boolean reversed;
    private int remainingCells;

    public Ship(int id, int length, int startRow, int startCol, boolean horizontal, boolean reversed) {
        super(id, length);
        this.length = length;
        this.startRow = startRow;
        this.startCol = startCol;
        this.horizontal = horizontal;
        this.reversed = reversed;
        this.remainingCells = length;
    }

    public int getRemainingCells() {
        return remainingCells;
    }

    public int hit() {
        if (remainingCells > 0) {
            remainingCells--;
        }
        return remainingCells;
    }

    @Override
    public boolean isSunk() {
        return remainingCells <= 0;
    }

    @SuppressWarnings("unused")
    public int getSegmentIndex(int r, int c) {
        int pos = horizontal ? (c - startCol) : (r - startRow);
        if (reversed) {
            return (length - 1) - pos;
        } else {
            return pos;
        }
    }
}