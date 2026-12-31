package com.example.batnavminesx.model;

import android.graphics.RectF;

public class GridGeometry {
    private int modelCols; // W
    private int modelRows; // H
    private int dispRows;
    private int dispCols;
    private boolean isLandscape;
    private boolean isRotated; // true = rotation 90° horaire du modèle vers l'écran

    private float cellSize;
    private float offsetX;
    private float offsetY;
    private float headerMargin;

    public void update(int viewW, int viewH, int modelW, int modelH,
                       float topInset, float bottomInset, float padH, float sidebarW) {
        this.modelCols = Math.max(1, modelW);
        this.modelRows = Math.max(1, modelH);
        this.isLandscape = viewW > viewH;

        // Rotation 90° si l'orientation écran ne correspond pas au ratio de la grille
        boolean gridIsWide = this.modelCols > this.modelRows;
        boolean gridIsTall = this.modelRows > this.modelCols;
        this.isRotated = (isLandscape && gridIsTall) || (!isLandscape && gridIsWide);

        if (isRotated) {
            this.dispRows = this.modelCols;
            this.dispCols = this.modelRows;
        } else {
            this.dispRows = this.modelRows;
            this.dispCols = this.modelCols;
        }

        float areaLeft = isLandscape ? (sidebarW + padH) : padH;
        float areaRight = viewW - padH;
        float areaTop = topInset;
        float areaBottom = viewH - bottomInset;

        float availW = Math.max(1f, areaRight - areaLeft);
        float availH = Math.max(1f, areaBottom - areaTop);

        // Réserve un peu de place pour les titres d'axes (gauche + haut) et la bordure sable
        float approxCell = Math.min(availW / (dispCols + 1.2f), availH / (dispRows + 1.2f));
        this.headerMargin = Math.max(18f, approxCell * 0.55f);
        float sandMargin = Math.max(8f, approxCell * 0.25f);

        float usableW = Math.max(1f, availW - headerMargin - sandMargin * 2f);
        float usableH = Math.max(1f, availH - headerMargin - sandMargin * 2f);

        this.cellSize = Math.min(usableW / dispCols, usableH / dispRows);

        float boardW = dispCols * cellSize;
        float boardH = dispRows * cellSize;

        float totalW = boardW + headerMargin + sandMargin * 2f;
        float totalH = boardH + headerMargin + sandMargin * 2f;

        float boxLeft = areaLeft + (availW - totalW) / 2f;
        float boxTop = areaTop + (availH - totalH) / 2f;

        this.offsetX = boxLeft + headerMargin + sandMargin;
        this.offsetY = boxTop + headerMargin + sandMargin;
    }

    public int getModelCols() { return modelCols; }
    public int getModelRows() { return modelRows; }
    public int getGridWidth() { return modelCols; }
    public int getGridHeight() { return modelRows; }
    public int getDispRows() { return dispRows; }
    public int getDispCols() { return dispCols; }
    public float getCellSize() { return cellSize; }
    public float getOffsetX() { return offsetX; }
    public float getOffsetY() { return offsetY; }
    public float getHeaderMargin() { return headerMargin; }
    public boolean isRotated() { return isRotated; }
    public boolean isLandscape() { return isLandscape; }

    /** Rotation 90° horaire : (r, c) -> (dr = c, dc = modelRows - 1 - r) */
    public GridCoord toDisplay(int row, int col) {
        if (!isRotated) {
            return new GridCoord(row, col);
        }
        return new GridCoord(col, modelRows - 1 - row);
    }

    /** Inverse exact de toDisplay : (dr, dc) -> (r = modelRows - 1 - dc, c = dr) */
    public GridCoord toModel(int dispRow, int dispCol) {
        if (!isRotated) {
            return new GridCoord(dispRow, dispCol);
        }
        return new GridCoord(modelRows - 1 - dispCol, dispRow);
    }

    public float[] gridToScreen(int r, int c) {
        GridCoord d = toDisplay(r, c);
        float x = offsetX + d.col * cellSize + cellSize / 2f;
        float y = offsetY + d.row * cellSize + cellSize / 2f;
        return new float[]{x, y};
    }

    public int[] screenToGrid(float x, float y) {
        GridCoord m = screenToModel(x, y);
        if (m == null) return null;
        return new int[]{m.row, m.col};
    }

    public void cellDisplayRect(int dispRow, int dispCol, RectF out) {
        float left = offsetX + dispCol * cellSize;
        float top = offsetY + dispRow * cellSize;
        out.set(left, top, left + cellSize, top + cellSize);
    }

    public void shipDisplayRect(Ship ship, float insetFactor, RectF out) {
        int minDr = Integer.MAX_VALUE, maxDr = Integer.MIN_VALUE;
        int minDc = Integer.MAX_VALUE, maxDc = Integer.MIN_VALUE;
        for (Cell c : ship.getOccupiedCells()) {
            GridCoord d = toDisplay(c.getRow(), c.getCol());
            if (d.row < minDr) minDr = d.row;
            if (d.row > maxDr) maxDr = d.row;
            if (d.col < minDc) minDc = d.col;
            if (d.col > maxDc) maxDc = d.col;
        }
        float m = cellSize * insetFactor;
        out.set(
                offsetX + minDc * cellSize + m,
                offsetY + minDr * cellSize + m,
                offsetX + (maxDc + 1) * cellSize - m,
                offsetY + (maxDr + 1) * cellSize - m
        );
    }

    public GridCoord screenToModel(float x, float y) {
        if (cellSize <= 0f) return null;
        int dc = (int) Math.floor((x - offsetX) / cellSize);
        int dr = (int) Math.floor((y - offsetY) / cellSize);
        if (dr < 0 || dr >= dispRows || dc < 0 || dc >= dispCols) return null;
        GridCoord m = toModel(dr, dc);
        if (m.row < 0 || m.row >= modelRows || m.col < 0 || m.col >= modelCols) return null;
        return m;
    }

    /** Libellé d'en-tête pour une colonne affichée dc (ex. A..Z ou 1..N selon l'axe). */
    public String getDisplayColLabel(int dispCol) {
        GridCoord sample = toModel(0, dispCol);
        return isRotated ? String.valueOf(sample.row + 1) : columnLetter(sample.col);
    }

    /** Libellé d'en-tête pour une ligne affichée dr. */
    public String getDisplayRowLabel(int dispRow) {
        GridCoord sample = toModel(dispRow, 0);
        return isRotated ? columnLetter(sample.col) : String.valueOf(sample.row + 1);
    }

    private String columnLetter(int col) {
        return String.valueOf((char) ('A' + (col % 26)));
    }
}