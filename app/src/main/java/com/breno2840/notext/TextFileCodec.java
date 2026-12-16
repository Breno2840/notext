package com.breno2840.notext;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/** Text codec with BOM support and conservative UTF-8 detection. */
public final class TextFileCodec {
    private TextFileCodec() {}

    public static String detectCharset(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "UTF-8";
        if (startsWith(bytes, 0xEF, 0xBB, 0xBF)) return "UTF-8";
        if (startsWith(bytes, 0xFF, 0xFE)) return "UTF-16LE";
        if (startsWith(bytes, 0xFE, 0xFF)) return "UTF-16BE";

        try {
            StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes));
            return "UTF-8";
        } catch (CharacterCodingException ignored) {
            return "windows-1252";
        }
    }

    public static String decode(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return "";
        String encoding = detectCharset(bytes);
        int offset = startsWith(bytes, 0xEF, 0xBB, 0xBF) ? 3
            : (startsWith(bytes, 0xFF, 0xFE) || startsWith(bytes, 0xFE, 0xFF)) ? 2 : 0;
        return new String(bytes, offset, bytes.length - offset, Charset.forName(encoding));
    }

    public static byte[] encode(String text, String charsetName) {
        Charset charset;
        try {
            charset = Charset.forName(charsetName == null ? "UTF-8" : charsetName);
        } catch (Exception ignored) {
            charset = StandardCharsets.UTF_8;
        }
        byte[] content = (text == null ? "" : text).getBytes(charset);
        if (charset.name().equalsIgnoreCase("UTF-16LE")) {
            byte[] withBom = new byte[content.length + 2];
            withBom[0] = (byte) 0xFF;
            withBom[1] = (byte) 0xFE;
            System.arraycopy(content, 0, withBom, 2, content.length);
            return withBom;
        }
        if (charset.name().equalsIgnoreCase("UTF-16BE")) {
            byte[] withBom = new byte[content.length + 2];
            withBom[0] = (byte) 0xFE;
            withBom[1] = (byte) 0xFF;
            System.arraycopy(content, 0, withBom, 2, content.length);
            return withBom;
        }
        return content;
    }

    private static boolean startsWith(byte[] bytes, int... prefix) {
        if (bytes.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) {
            if ((bytes[i] & 0xFF) != prefix[i]) return false;
        }
        return true;
    }
}
