package br.com.centralv720;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Bounded JPEG extraction for a trusted multipart MJPEG source. */
final class MjpegFrames {
    static final int MAX_FRAME = 4 * 1024 * 1024;
    static byte[] next(InputStream input) throws IOException {
        int prev = -1, value;
        while ((value = input.read()) != -1) {
            if (prev == 0xff && value == 0xd8) break;
            prev = value;
        }
        if (value == -1) return null;
        ByteArrayOutputStream out = new ByteArrayOutputStream(65536);
        out.write(0xff);
        out.write(0xd8);
        prev = 0xd8;
        while ((value = input.read()) != -1) {
            if (out.size() >= MAX_FRAME) throw new IOException("Quadro acima do limite");
            out.write(value);
            if (prev == 0xff && value == 0xd9) return out.toByteArray();
            prev = value;
        }
        throw new IOException("Quadro JPEG incompleto");
    }
}
