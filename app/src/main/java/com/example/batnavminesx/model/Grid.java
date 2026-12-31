package com.example.batnavminesx.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Grid {
    private final int width;
    private final int height;
    private final Cell[][] cells;
    private final Map<Integer, Ship> shipsMap = new HashMap<>();
    private final Map<Integer, Mine> minesMap = new HashMap<>();
    private final Set<Integer> sunkShipIds = new HashSet<>();
    private final GridGeometry geometry = new GridGeometry();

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

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getSize() { return Math.max(width, height); }

    public Map<Integer, Ship> getShipsMap() { return shipsMap; }
    public Map<Integer, Mine> getMinesMap() { return minesMap; }
    public Set<Integer> getSunkShipIds() { return sunkShipIds; }
    public GridGeometry getGeometry() { return geometry; }

    public boolean isValidPosition(int r, int c) {
        return r >= 0 && r < height && c >= 0 && c < width;
    }

    public Cell getCell(int r, int c) {
        if (!isValidPosition(r, c)) return null;
        return cells[r][c];
    }

    public void reset() {
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                cells[r][c].reset();
            }
        }
        shipsMap.clear();
        minesMap.clear();
        sunkShipIds.clear();
    }

    public boolean placeShip(int length, int shipId, Random rand) {
        int w = width;
        int h = height;
        if (length <= 0 || (length > w && length > h)) return false;

        int attempts = 0;
        while (attempts < 300) {
            attempts++;
            boolean horizontal = rand.nextBoolean();
            int rBound = horizontal ? h : h - length + 1;
            int cBound = horizontal ? w - length + 1 : w;

            if (rBound <= 0 || cBound <= 0) continue;

            int r = rand.nextInt(rBound);
            int c = rand.nextInt(cBound);

            if (canPlaceShip(r, c, length, horizontal)) {
                Ship ship = new Ship(shipId, length, r, c, horizontal, rand.nextBoolean());
                for (int i = 0; i < length; i++) {
                    int nr = horizontal ? r : r + i;
                    int nc = horizontal ? c + i : c;
                    Cell cell = getCell(nr, nc);
                    if (cell != null) {
                        cell.setType(Cell.SHIP);
                        cell.setArtifactId(shipId);
                        ship.getOccupiedCells().add(cell);
                    }
                }
                shipsMap.put(shipId, ship);
                return true;
            }
        }
        return false;
    }

    private boolean canPlaceShip(int r, int c, int length, boolean horizontal) {
        for (int i = 0; i < length; i++) {
            int nr = horizontal ? r : r + i;
            int nc = horizontal ? c + i : c;
            if (!isAreaClear(nr, nc)) return false;
        }
        return true;
    }

    public void placeMines(int numMines, Random rand) {
        int w = width;
        int h = height;
        int placedMines = 0;
        int attempts = 0;
        int mineId = 1;
        while (placedMines < numMines && attempts < 3000) {
            attempts++;
            int r = rand.nextInt(h);
            int c = rand.nextInt(w);
            if (isAreaClear(r, c)) {
                Cell cell = getCell(r, c);
                if (cell != null) {
                    cell.setType(Cell.MINE);
                    cell.setArtifactId(mineId);
                    Mine mine = new Mine(mineId, r, c);
                    mine.getOccupiedCells().add(cell);
                    minesMap.put(mineId, mine);
                    placedMines++;
                    mineId++;
                }
            }
        }
    }

    public boolean isShipSunkAt(int r, int c) {
        Cell cell = getCell(r, c);
        if (cell == null || !cell.hasShip()) return false;
        return sunkShipIds.contains(cell.getArtifactId());
    }

    public Ship getShipAt(int r, int c) {
        Cell cell = getCell(r, c);
        if (cell == null || !cell.hasShip()) return null;
        int shipId = cell.getArtifactId();
        return shipsMap.get(shipId);
    }

    public void revealShipCells(int shipId) {
        Ship ship = shipsMap.get(shipId);
        if (ship != null) {
            for (Cell sc : ship.getOccupiedCells()) {
                sc.setRevealed(true);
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
                if (dr == 0 && dr == 0) continue;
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
                if (dr == 0 && dr == 0) continue;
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