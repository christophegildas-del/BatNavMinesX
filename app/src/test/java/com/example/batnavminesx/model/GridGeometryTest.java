package com.example.batnavminesx.model;

import org.junit.Test;
import static org.junit.Assert.*;

public class GridGeometryTest {

    @Test
    public void testGridGeometryRectangularLandscape10x15() {
        GridGeometry geom = new GridGeometry();
        // W = 10, H = 15, Landscape width = 1000, height = 600
        geom.update(1000, 600, 10, 15, 20f, 20f, 12f, 300f);

        assertEquals(10, geom.getDispRows());
        assertEquals(15, geom.getDispCols());
        assertTrue(geom.isRotated());

        for (int r = 0; r < 15; r++) {
            for (int c = 0; c < 10; c++) {
                float[] screen = geom.gridToScreen(r, c);
                int[] model = geom.screenToGrid(screen[0], screen[1]);
                assertNotNull(model);
                assertEquals(r, model[0]);
                assertEquals(c, model[1]);
            }
        }
    }

    @Test
    public void testGridGeometryRectangularPortrait10x15() {
        GridGeometry geom = new GridGeometry();
        // W = 10, H = 15, Portrait width = 600, height = 1000
        geom.update(600, 1000, 10, 15, 20f, 20f, 12f, 0f);

        assertEquals(15, geom.getDispRows());
        assertEquals(10, geom.getDispCols());
        assertFalse(geom.isRotated());

        for (int r = 0; r < 15; r++) {
            for (int c = 0; c < 10; c++) {
                float[] screen = geom.gridToScreen(r, c);
                int[] model = geom.screenToGrid(screen[0], screen[1]);
                assertNotNull(model);
                assertEquals(r, model[0]);
                assertEquals(c, model[1]);
            }
        }
    }

    @Test
    public void testGridGeometryRectangularLandscape15x12() {
        GridGeometry geom = new GridGeometry();
        // W = 15, H = 12, Landscape width = 1000, height = 600
        geom.update(1000, 600, 15, 12, 20f, 20f, 12f, 300f);

        assertEquals(15, geom.getDispRows());
        assertEquals(12, geom.getDispCols());
        assertTrue(geom.isRotated());

        for (int r = 0; r < 12; r++) {
            for (int c = 0; c < 15; c++) {
                float[] screen = geom.gridToScreen(r, c);
                int[] model = geom.screenToGrid(screen[0], screen[1]);
                assertNotNull(model);
                assertEquals(r, model[0]);
                assertEquals(c, model[1]);
            }
        }
    }
}