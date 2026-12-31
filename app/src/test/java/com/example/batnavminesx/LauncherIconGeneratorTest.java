package com.example.batnavminesx;

import org.junit.Test;
import java.io.File;
import java.io.FileOutputStream;
import java.io.ByteArrayOutputStream;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

public class LauncherIconGeneratorTest {

    @Test
    public void generateLauncherIcons() throws Exception {
        String[] folders = {"mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi", "mipmap-xxhdpi", "mipmap-xxxhdpi"};

        for (String folder : folders) {
            File dir = new File("app/src/main/res/" + folder);
            if (!dir.exists()) dir.mkdirs();

            byte[] pngBytes = createSolidPng(48, 15, 23, 42); // Navy blue #0F172A

            FileOutputStream fos1 = new FileOutputStream(new File(dir, "ic_launcher.png"));
            fos1.write(pngBytes);
            fos1.close();

            FileOutputStream fos2 = new FileOutputStream(new File(dir, "ic_launcher_round.png"));
            fos2.write(pngBytes);
            fos2.close();
        }
    }

    private byte[] createSolidPng(int size, int red, int green, int blue) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // PNG Signature
        baos.write(new byte[]{(byte)137, 80, 78, 71, 13, 10, 26, 10});

        // IHDR Chunk
        ByteArrayOutputStream ihdr = new ByteArrayOutputStream();
        writeInt(ihdr, size); // width
        writeInt(ihdr, size); // height
        ihdr.write(8); // bit depth
        ihdr.write(6); // color type (RGBA)
        ihdr.write(0); // compression
        ihdr.write(0); // filter
        ihdr.write(0); // interlace
        writeChunk(baos, "IHDR", ihdr.toByteArray());

        // IDAT Chunk
        ByteArrayOutputStream rawPixels = new ByteArrayOutputStream();
        for (int y = 0; y < size; y++) {
            rawPixels.write(0); // filter type 0
            for (int x = 0; x < size; x++) {
                rawPixels.write(red);
                rawPixels.write(green);
                rawPixels.write(blue);
                rawPixels.write(255); // alpha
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