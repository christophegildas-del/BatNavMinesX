package com.example.batnavminesx.model;

import java.util.Map;
import java.util.Random;
import java.util.Set;

public class Board {
    private final Grid grid;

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
        return grid.getShipsMap();
    }

    public Map<Integer, Mine> getMinesMap() {
        return grid.getMinesMap();
    }

    public Set<Integer> getSunkShipIds() {
        return grid.getSunkShipIds();
    }

    public void reset() {
        grid.reset();
    }

    public boolean placeShip(int length, int shipId, Random rand) {
        return grid.placeShip(length, shipId, rand);
    }

    public void placeMines(int numMines, Random rand) {
        grid.placeMines(numMines, rand);
    }

    public boolean isShipSunkAt(int r, int c) {
        return grid.isShipSunkAt(r, c);
    }

    public Ship getShipAt(int r, int c) {
        return grid.getShipAt(r, c);
    }

    public void revealShipCells(int shipId) {
        grid.revealShipCells(shipId);
    }
}