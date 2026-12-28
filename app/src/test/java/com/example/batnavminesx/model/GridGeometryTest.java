package com.example.batnavminesx.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class GridGeometryTest {

    @Test
    public void testGridGeometryRectangularLandscape() {
        GridGeometry geom = new GridGeometry();
        // W = 10, H = 15, Landscape width = 1000, height = 600
        geom.update(1000, 600, 10, 15, 20f, 20f, 12f, 300f);

        assertEquals(10, geom.getDispRows());
        assertEquals(15, geom.getDispCols());
        assertTrue(geom.isRotated());
    }

    @Test
    public void testGridGeometryRectangularPortrait() {
        GridGeometry geom = new GridGeometry();
        // W = 10, H = 15, Portrait width = 600, height = 1000
        geom.update(600, 1000, 10, 15, 20f, 20f, 12f, 0f);

        assertEquals(15, geom.getDispRows());
        assertEquals(10, geom.getDispCols());
        assertFalse(geom.isRotated());
    }
}