package com.example.batnavminesx.model;

public class GridGeometry {
    private int gridWidth;
    private int gridHeight;
    private int dispRows;
    private int dispCols;
    private boolean isLandscape;
    private boolean isRotated;

    private float cellSize;
    private float offsetX;
    private float offsetY;

    public void update(int w, int h, int W, int H, float topInset, float bottomInset, float padH, float sidebarW) {
        this.gridWidth = W;
        this.gridHeight = H;
        this.isLandscape = (w > h);

        if (isLandscape) {
            this.dispRows = Math.min(W, H);
            this.dispCols = Math.max(W, H);
            this.isRotated = (H > W);
        } else {
            this.dispRows = Math.max(W, H);
            this.dispCols = Math.min(W, H);
            this.isRotated = (W > H);
        }

        float gridAreaLeft = isLandscape ? (sidebarW + padH) : padH;
        float gridAreaRight = w - padH;
        float gridAreaTop = topInset;
        float gridAreaBottom = h - bottomInset;

        float availW = Math.max(1f, gridAreaRight - gridAreaLeft);
        float availH = Math.max(1f, gridAreaBottom - gridAreaTop);

        float cellW = availW / (dispCols + 0.5f);
        float cellH = availH / (dispRows + 0.5f);
        this.cellSize = Math.min(cellW, cellH);

        float boardW = dispCols * cellSize;
        float boardH = dispRows * cellSize;
        float sandMargin = cellSize * 0.25f;

        float sandW = boardW + 2 * sandMargin;
        float sandH = boardH + 2 * sandMargin;

        float sandLeft = gridAreaLeft + (availW - sandW) / 2f;
        float sandTop = gridAreaTop + (availH - sandH) / 2f;

        this.offsetX = sandLeft + sandMargin;
        this.offsetY = sandTop + sandMargin;
    }

    public int getGridWidth() { return gridWidth; }
    public int getGridHeight() { return gridHeight; }
    public int getDispRows() { return dispRows; }
    public int getDispCols() { return dispCols; }
    public float getCellSize() { return cellSize; }
    public float getOffsetX() { return offsetX; }
    public float getOffsetY() { return offsetY; }
    public boolean isRotated() { return isRotated; }
    public boolean isLandscape() { return isLandscape; }

    public int getModelRow(int dr, int dc) {
        if (!isRotated) return dr;
        if (isLandscape) return dc;
        return gridHeight - 1 - dc;
    }

    public int getModelCol(int dr, int dc) {
        if (!isRotated) return dc;
        if (isLandscape) return gridWidth - 1 - dr;
        return dr;
    }

    public int[] screenToGrid(float x, float y) {
        if (cellSize <= 0) return null;
        int dc = (int) ((x - offsetX) / cellSize);
        int dr = (int) ((y - offsetY) / cellSize);
        if (dr >= 0 && dr < dispRows && dc >= 0 && dc < dispCols) {
            int r = getModelRow(dr, dc);
            int c = getModelCol(dr, dc);
            if (r >= 0 && r < gridHeight && c >= 0 && c < gridWidth) {
                return new int[]{r, c};
            }
        }
        return null;
    }
}