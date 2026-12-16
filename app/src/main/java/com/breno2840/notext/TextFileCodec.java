package com.breno2840.notext;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/** Small native codec helper. Keeps BOM handling explicit and predictable. */
public final class TextFileCodec {
    private TextFileCodec() {}

    public static String decode(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "";
        if (startsWith(bytes, 0xEF, 0xBB, 0xBF)) {
            return new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
        }
        if (startsWith(bytes, 0xFF, 0xFE)) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE);
        }
        if (startsWith(bytes, 0xFE, 0xFF)) {
            return new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static byte[] encode(String text, String charsetName) {
        Charset charset;
        try {
            charset = Charset.forName(charsetName == null ? "UTF-8" : charsetName);
        } catch (Exception ignored) {
            charset = StandardCharsets.UTF_8;
        }
        return (text == null ? "" : text).getBytes(charset);
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[i] & 0xFF) != prefix[i]) return false;
        }
        return true;
    }
}
