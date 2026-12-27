package com.example.batnavminesx.model;

public class Grid {
    private final int width;
    private final int height;
    private final Cell[][] cells;

    public Grid(int size) {
        this(size, size);
    }

    public Grid(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.cells = new Cell[this.height][this.width];
        for (int r = 0; r < this.height; r++) {
            for (int c = 0; c < this.width; c++) {
                this.cells[r][c] = new Cell(r, c);
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getSize() {
        return Math.max(width, height);
    }

    public boolean isValidPosition(int r, int c) {
        return r >= 0 && r < height && c >= 0 && c < width;
    }

    public Cell getCell(int r, int c) {
        if (!isValidPosition(r, c)) {
            return null;
        }
        return cells[r][c];
    }

    public void reset() {
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                cells[r][c].reset();
            }
        }
    }

    public boolean isAreaClear(int r, int c) {
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                int rr = r + dr;
                int cc = c + dc;
                if (isValidPosition(rr, cc)) {
                    if (!cells[rr][cc].isEmpty()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    public int countAdjacentHazards(int r, int c) {
        int count = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int rr = r + dr;
                int cc = c + dc;
                if (isValidPosition(rr, cc)) {
                    Cell cell = cells[rr][cc];
                    if (cell.hasShip() || cell.hasMine()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    public int countKnownHazards(int r, int c) {
        int knownHazards = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int rr = r + dr;
                int cc = c + dc;
                if (isValidPosition(rr, cc)) {
                    Cell cell = cells[rr][cc];
                    if (cell.isRevealed() && (cell.hasShip() || cell.hasMine())) {
                        knownHazards++;
                    }
                }
            }
        }
        return knownHazards;
    }

    public int revealAdjacentEmptyCells(int r, int c) {
        int revealedCount = 0;
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int rr = r + dr;
                int cc = c + dc;
                if (isValidPosition(rr, cc)) {
                    Cell cell = cells[rr][cc];
                    if (!cell.isRevealed() && cell.isEmpty()) {
                        cell.setRevealed(true);
                        revealedCount++;
                    }
                }
            }
        }
        return revealedCount;
    }
}