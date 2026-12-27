package com.example.batnavminesx.model;

import java.util.ArrayList;
import java.util.List;

public abstract class Artifact {
    protected final int id;
    protected final int size;
    protected final List<Cell> occupiedCells = new ArrayList<>();

    public Artifact(int id, int size) {
        this.id = id;
        this.size = size;
    }

    public int getId() { return id; }
    public int getSize() { return size; }
    public List<Cell> getOccupiedCells() { return occupiedCells; }

    public abstract boolean isSunk();
}