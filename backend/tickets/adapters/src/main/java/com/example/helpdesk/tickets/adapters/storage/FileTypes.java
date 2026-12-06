package com.example.helpdesk.tickets.adapters.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;

/**
 * Determines a file's type from its content, never from what the browser
 * claims, and only for the types the helpdesk accepts.
 */
public final class FileTypes {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] GIF = {'G', 'I', 'F', '8'};
    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-'};
    private static final int TEXT_PROBE = 8192;

    private FileTypes() {}

    /** The media type of an allowed file, or empty if the type is not allowed. */
    public static Optional<String> detect(Path file) throws IOException {
        byte[] head;
        try (InputStream in = Files.newInputStream(file)) {
            head = in.readNBytes(TEXT_PROBE);
        }
        if (startsWith(head, PNG)) {
            return Optional.of("image/png");
        }
        if (startsWith(head, JPEG)) {
            return Optional.of("image/jpeg");
        }
        if (startsWith(head, GIF)) {
            return Optional.of("image/gif");
        }
        if (startsWith(head, PDF)) {
            return Optional.of("application/pdf");
        }
        if (isText(head)) {
            return Optional.of("text/plain");
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        return content.length >= prefix.length && Arrays.equals(content, 0, prefix.length, prefix, 0, prefix.length);
    }

    /** Valid UTF-8 without control characters other than tabs and line breaks, such as a log file. */
    private static boolean isText(byte[] head) {
        if (head.length == 0) {
            return false;
        }
        try {
            // the probe may cut a character in two; ignore an incomplete one at the end
            var text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(head, 0, completeLength(head)));
            return text.chars().noneMatch(c -> c < 0x20 && c != '\t' && c != '\n' && c != '\r');
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    private static int completeLength(byte[] head) {
        var end = head.length;
        for (var i = 1; i <= 3 && end - i >= 0; i++) {
            var b = head[end - i] & 0xFF;
            if (b >= 0xC0) {   // the start of a multi-byte character
                var needed = b >= 0xF0 ? 4 : b >= 0xE0 ? 3 : 2;
                return needed > i ? end - i : end;
            }
            if (b < 0x80) {
                return end;
            }
        }
        return end;
    }
}
