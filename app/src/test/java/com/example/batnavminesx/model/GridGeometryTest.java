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

        assertEquals("A", geom.getDisplayColLabel(0));
        assertEquals("O", geom.getDisplayColLabel(14));
        assertEquals("1", geom.getDisplayRowLabel(0));
        assertEquals("10", geom.getDisplayRowLabel(9));

        for (int r = 0; r < 15; r++) {
            for (int c = 0; c < 10; c++) {
                float[] screen = geom.gridToScreen(r, c);
                int[] model = geom.screenToGrid(screen[0], screen[1]);
                assertNotNull("Cell (" + r + "," + c + ") should map to screen and back", model);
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

        assertEquals("A", geom.getDisplayColLabel(0));
        assertEquals("J", geom.getDisplayColLabel(9));
        assertEquals("1", geom.getDisplayRowLabel(0));
        assertEquals("15", geom.getDisplayRowLabel(14));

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
    public void testAdjacentCellMapping() {
        GridGeometry geom = new GridGeometry();
        geom.update(1000, 600, 10, 15, 20f, 20f, 12f, 300f);

        float[] screen1 = geom.gridToScreen(5, 5);
        float[] screen2 = geom.gridToScreen(5, 6);
        
        int[] model1 = geom.screenToGrid(screen1[0], screen1[1]);
        int[] model2 = geom.screenToGrid(screen2[0], screen2[1]);

        assertNotNull(model1);
        assertNotNull(model2);
        assertEquals(5, model1[0]);
        assertEquals(5, model1[1]);
        assertEquals(5, model2[0]);
        assertEquals(6, model2[1]);
    }
}
