package com.example.batnavminesx.model;

import java.util.Objects;

public final class GridCoord {
    public final int row;
    public final int col;

    public GridCoord(int row, int col) {
        this.row = row;
        this.col = col;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GridCoord)) return false;
        GridCoord that = (GridCoord) o;
        return row == that.row && col == that.col;
    }

    @Override
    public int hashCode() {
        return Objects.hash(row, col);
    }
}