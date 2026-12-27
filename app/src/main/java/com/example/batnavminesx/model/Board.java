package com.example.batnavminesx.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Board {
    private final Grid grid;
    private final Map<Integer, Ship> shipsMap = new HashMap<>();
    private final Map<Integer, Mine> minesMap = new HashMap<>();
    private final Set<Integer> sunkShipIds = new HashSet<>();

    public Board(int gridSize) {
        this(gridSize, gridSize);
    }

    public Board(int width, int height) {
        this.grid = new Grid(width, height);
    }

    public Grid getGrid() {
        return grid;
    }

    public Map<Integer, Ship> getShipsMap() {
        return shipsMap;
    }

    public Map<Integer, Mine> getMinesMap() {
        return minesMap;
    }

    public Set<Integer> getSunkShipIds() {
        return sunkShipIds;
    }

    public void reset() {
        grid.reset();
        shipsMap.clear();
        minesMap.clear();
        sunkShipIds.clear();
    }

    public boolean placeShip(int length, int shipId, Random rand) {
        int w = grid.getWidth();
        int h = grid.getHeight();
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
                    Cell cell = grid.getCell(nr, nc);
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
            if (!grid.isAreaClear(nr, nc)) return false;
        }
        return true;
    }

    public void placeMines(int numMines, Random rand) {
        int w = grid.getWidth();
        int h = grid.getHeight();
        int placedMines = 0;
        int attempts = 0;
        int mineId = 1;
        while (placedMines < numMines && attempts < 3000) {
            attempts++;
            int r = rand.nextInt(h);
            int c = rand.nextInt(w);
            if (grid.isAreaClear(r, c)) {
                Cell cell = grid.getCell(r, c);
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
        Cell cell = grid.getCell(r, c);
        if (cell == null || !cell.hasShip()) return false;
        return sunkShipIds.contains(cell.getArtifactId());
    }

    public Ship getShipAt(int r, int c) {
        Cell cell = grid.getCell(r, c);
        if (cell == null || !cell.hasShip()) return null;
        return shipsMap.get(cell.getArtifactId());
    }

    public void revealShipCells(int shipId) {
        int w = grid.getWidth();
        int h = grid.getHeight();
        for (int r = 0; r < h; r++) {
            for (int c = 0; c < w; c++) {
                Cell cell = grid.getCell(r, c);
                if (cell != null && cell.hasShip() && cell.getArtifactId() == shipId) {
                    cell.setRevealed(true);
                }
            }
        }
    }
}