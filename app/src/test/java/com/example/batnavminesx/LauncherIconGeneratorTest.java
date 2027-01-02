package com.example.batnavminesx;

import org.junit.Test;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

public class LauncherIconGeneratorTest {

    @Test
    public void generateLauncherIcons() throws Exception {
        int[] sizes = {48, 72, 96, 144, 192};
        String[] folders = {"mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi"};

        for (int i = 0; i < folders.length; i++) {
            int size = sizes[i];
            File dir = new File("src/main/res/" + folders[i]);
            if (!dir.exists()) {
                dir = new File("app/src/main/res/" + folders[i]);
            }
            if (!dir.exists()) dir.mkdirs();

            // 1. Standard icon (square/rounded square)
            byte[] pngSquare = createIconPng(size, false);
            try (FileOutputStream fos = new FileOutputStream(new File(dir, "ic_launcher.png"))) {
                fos.write(pngSquare);
            }

            // 2. Round icon (circular mask)
            byte[] pngRound = createIconPng(size, true);
            try (FileOutputStream fos = new FileOutputStream(new File(dir, "ic_launcher_round.png"))) {
                fos.write(pngRound);
            }
        }
    }

    private byte[] createIconPng(int size, boolean isRound) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // PNG Signature
        baos.write(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});

        // IHDR Chunk
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        writeInt(ihdr, size);
        writeInt(ihdr, size);
        ihdr.write(8); // bit depth 8
        ihdr.write(6); // color type 6 (RGBA)
        ihdr.write(0); // compression
        ihdr.write(0); // filter
        ihdr.write(0); // interlace
        writeChunk(baos, "IHDR", ihdr.toByteArray());

        // IDAT Chunk
        ByteArrayOutputStream rawPixels = new ByteArrayOutputStream();
        double cornerRadius = size * 0.2;

        for (int y = 0; y < size; y++) {
            rawPixels.write(0); // filter type 0
            for (int x = 0; x < size; x++) {
                int[] rgba = getPixelRgba(x, y, size, isRound, cornerRadius);
                rawPixels.write(rgba[0]); // R
                rawPixels.write(rgba[1]); // G
                rawPixels.write(rgba[2]); // B
                rawPixels.write(rgba[3]); // A
            }
        }

        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (DeflaterOutputStream dos = new DeflaterOutputStream(compressed)) {
            dos.write(rawPixels.toByteArray());
        }
        writeChunk(baos, "IDAT", compressed.toByteArray());

        // IEND Chunk
        writeChunk(baos, "IEND", new byte[0]);

        return baos.toByteArray();
    }

    private int[] getPixelRgba(int x, int y, int size, boolean isRound, double cornerRadius) {
        double nx = (x + 0.5) / size;
        double ny = (y + 0.5) / size;
        double dx = nx - 0.5;
        double dy = ny - 0.5;

        // Mask / Clip check
        if (isRound) {
            if (dx * dx + dy * dy > 0.25) {
                return new int[]{0, 0, 0, 0};
            }
        } else {
            double cx = x < cornerRadius ? cornerRadius : (x > size - cornerRadius ? size - cornerRadius : x);
            double cy = y < cornerRadius ? cornerRadius : (y > size - cornerRadius ? size - cornerRadius : y);
            double cdx = x - cx;
            double cdy = y - cy;
            if (cdx * cdx + cdy * cdy > cornerRadius * cornerRadius) {
                return new int[]{0, 0, 0, 0};
            }
        }

        // Base Navy Background: #0A192F
        int r = 10, g = 25, b = 47, a = 255;

        // Diagonal Dark Ocean Accent: #0B3C5D
        if (nx + ny >= 1.0) {
            r = 11; g = 60; b = 93;
        }

        // Sonar reticle rings & lines: cyan #38BDF8
        double distCenter = Math.sqrt(dx * dx + dy * dy);
        boolean isRing1 = Math.abs(distCenter - 0.28) < 0.015;
        boolean isRing2 = Math.abs(distCenter - 0.14) < 0.015;
        boolean isVLine = Math.abs(nx - 0.5) < 0.012 && ny >= 0.15 && ny <= 0.85;
        boolean isHLine = Math.abs(ny - 0.5) < 0.012 && nx >= 0.15 && nx <= 0.85;

        if (isRing1 || isRing2 || isVLine || isHLine) {
            r = 56; g = 189; b = 248;
        }

        // Battleship Hull & Bridge
        // Turrets
        double dTurret1 = Math.hypot(nx - 0.30, ny - 0.44);
        double dTurret2 = Math.hypot(nx - 0.70, ny - 0.44);
        if (dTurret1 <= 0.035 || dTurret2 <= 0.035) {
            r = 226; g = 232; b = 240;
        } else if (nx >= 0.44 && nx <= 0.56 && ny >= 0.38 && ny <= 0.42) { // Bridge window
            r = 56; g = 189; b = 248;
        } else if (nx >= 0.35 && nx <= 0.65 && ny >= 0.40 && ny <= 0.48) { // Bridge
            r = 100; g = 116; b = 139;
        } else if (nx >= 0.22 && nx <= 0.78 && ny >= 0.42 && ny <= 0.52) { // Hull
            r = 248; g = 250; b = 252;
        }

        // Spiked Naval Mine (bottom-right center: cx=0.62, cy=0.62)
        double mcx = 0.62, mcy = 0.62;
        double mdx = nx - mcx;
        double mdy = ny - mcy;
        double mdist = Math.sqrt(mdx * mdx + mdy * mdy);

        // Spikes (8-axis lines)
        double angle = Math.atan2(mdy, mdx);
        double normalizeAngle = (angle + 2 * Math.PI) % (Math.PI / 4);
        boolean isSpikeAxis = (normalizeAngle < 0.1 || normalizeAngle > (Math.PI / 4 - 0.1));
        if (isSpikeAxis && mdist >= 0.08 && mdist <= 0.16) {
            r = 255; g = 255; b = 255;
        }

        // Gloss highlight
        if (Math.hypot(nx - 0.59, ny - 0.59) <= 0.025) {
            r = 255; g = 255; b = 255;
        } else if (mdist <= 0.10) {
            if (mdist >= 0.085) { // Amber border
                r = 245; g = 158; b = 11;
            } else { // Red body
                r = 220; g = 38; b = 38;
            }
        }

        return new int[]{r, g, b, a};
    }

    private void writeInt(ByteArrayOutputStream out, int v) {
        out.write((v >>> 24) & 0xFF);
        out.write((v >>> 16) & 0xFF);
        out.write((v >>> 8) & 0xFF);
        out.write(v & 0xFF);
    }

    private void writeChunk(ByteArrayOutputStream out, String type, byte[] data) throws Exception {
        writeInt(out, data.length);
        byte[] typeBytes = type.getBytes("US-ASCII");
        out.write(typeBytes);
        out.write(data);

        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        writeInt(out, (int) crc.getValue());
    }
}
