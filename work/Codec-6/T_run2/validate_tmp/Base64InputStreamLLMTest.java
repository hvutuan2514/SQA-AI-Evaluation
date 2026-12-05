package org.apache.commons.codec.binary;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

public class Base64InputStreamLLMTest {

    private static final String STRING_TO_ENCODE = "Hello World! Testing Base64InputStream functionality.";
    private static final String ENCODED_STRING = "SGVsbG8gV29ybGQhIFRlc3RpbmcgQmFzZTY0SW5wdXRTdHJlYW0gZnVuY3Rpb25hbGl0eS4=";

    @Test
    public void testMarkSupported() {
        InputStream in = new ByteArrayInputStream(new byte[0]);
        Base64InputStream b64In = new Base64InputStream(in);
        assertFalse(b64In.markSupported());
    }

    @Test(expected = NullPointerException.class)
    public void testReadNullBuffer() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[10]));
        b64In.read(null, 0, 1);
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void testReadNegativeOffset() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[10]));
        b64In.read(new byte[10], -1, 1);
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void testReadNegativeLen() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[10]));
        b64In.read(new byte[10], 0, -1);
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void testReadOffsetGreaterThanLength() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[10]));
        b64In.read(new byte[10], 11, 0);
    }

    @Test(expected = IndexOutOfBoundsException.class)
    public void testReadOffsetPlusLenGreaterThanLength() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[10]));
        b64In.read(new byte[10], 6, 5);
    }

    @Test
    public void testReadLenZero() throws IOException {
        byte[] input = STRING_TO_ENCODE.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(input));
        byte[] buffer = new byte[10];

        assertEquals(0, b64In.read(buffer, 0, 0));
        assertEquals(0, b64In.read(buffer, buffer.length, 0));
    }

    @Test
    public void testEmptyStreamDecode() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[0]));
        assertEquals(-1, b64In.read());

        byte[] buf = new byte[10];
        assertEquals(-1, b64In.read(buf, 0, buf.length));
    }

    @Test
    public void testEmptyStreamEncode() throws IOException {
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(new byte[0]), true);
        assertEquals(-1, b64In.read());

        byte[] buf = new byte[10];
        assertEquals(-1, b64In.read(buf, 0, buf.length));
    }

    @Test
    public void testDefaultConstructorIsDecode() throws IOException {
        byte[] encodedBytes = ENCODED_STRING.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(encodedBytes));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[16];
        int bytesRead;
        while ((bytesRead = b64In.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, bytesRead);
        }

        assertEquals(STRING_TO_ENCODE, new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testEncodeReadByteByByte() throws IOException {
        byte[] rawBytes = STRING_TO_ENCODE.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(rawBytes), true, 0, null);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int b;
        while ((b = b64In.read()) != -1) {
            out.write(b);
        }

        assertEquals(ENCODED_STRING, new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeReadByteByByte() throws IOException {
        byte[] encodedBytes = ENCODED_STRING.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(encodedBytes));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int b;
        while ((b = b64In.read()) != -1) {
            out.write(b);
        }

        assertEquals(STRING_TO_ENCODE, new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testReadByteReturnsUnsignedInt() throws IOException {
        // Values -1 (0xFF), -128 (0x80), 0 (0x00), 127 (0x7F)
        byte[] raw = new byte[]{(byte) 0xFF, (byte) 0x80, (byte) 0x00, (byte) 0x7F};
        byte[] base64Data = Base64.encodeBase64(raw);

        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(base64Data));
        assertEquals(255, b64In.read());
        assertEquals(128, b64In.read());
        assertEquals(0, b64In.read());
        assertEquals(127, b64In.read());
        assertEquals(-1, b64In.read());
    }

    @Test
    public void testReadWithOffsetAndLengthSubSlice() throws IOException {
        byte[] encodedBytes = ENCODED_STRING.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(encodedBytes));

        byte[] dest = new byte[100];
        Arrays.fill(dest, (byte) 0);
        int readCount = b64In.read(dest, 10, 20);

        assertEquals(20, readCount);
        // Verify prefix was untouched
        for (int i = 0; i < 10; i++) {
            assertEquals(0, dest[i]);
        }
        // Verify expected decoded bytes
        byte[] expectedPrefix = Arrays.copyOf(STRING_TO_ENCODE.getBytes("UTF-8"), 20);
        byte[] actualSlice = Arrays.copyOfRange(dest, 10, 30);
        assertArrayEquals(expectedPrefix, actualSlice);
    }

    @Test
    public void testReadOptimizationBranchDirectBuffer() throws IOException {
        // Triggers the optimization `if (c > 0 && b.length == len)`
        byte[] raw = STRING_TO_ENCODE.getBytes("UTF-8");
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(raw), true, 0, null);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8];
        int count;
        while ((count = b64In.read(buf, 0, buf.length)) != -1) {
            out.write(buf, 0, count);
        }

        assertEquals(ENCODED_STRING, new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testEncodeWithCustomLineLengthAndSeparator() throws IOException {
        byte[] raw = "12345678901234567890".getBytes("UTF-8");
        byte[] separator = new byte[]{'-', '-'};
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(raw), true, 8, separator);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[64];
        int readLen;
        while ((readLen = b64In.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, readLen);
        }

        String expected = new String(Base64.encodeBase64Chunked(raw));
        // Verify with the standard Base64 output format using the same parameters
        Base64 b64 = new Base64(8, separator);
        byte[] expectedBytes = b64.encode(raw);
        assertArrayEquals(expectedBytes, out.toByteArray());
    }

    @Test
    public void testDecodeWithIgnoredLineLengthAndSeparator() throws IOException {
        byte[] encodedBytes = ENCODED_STRING.getBytes("UTF-8");
        // lineLength and separator should be ignored when doEncode is false
        Base64InputStream b64In = new Base64InputStream(
                new ByteArrayInputStream(encodedBytes), false, 4, new byte[]{'\r', '\n'}
        );

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[32];
        int readLen;
        while ((readLen = b64In.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, readLen);
        }

        assertEquals(STRING_TO_ENCODE, new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeWithWhitespaceAndNonBase64Characters() throws IOException {
        String noisyEncoded = "  SGVs\r\n   bG8g\t\t\n  V29y\n\nbGQ= \n";
        Base64InputStream b64In = new Base64InputStream(new ByteArrayInputStream(noisyEncoded.getBytes("UTF-8")));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[16];
        int readLen;
        while ((readLen = b64In.read(buffer, 0, buffer.length)) != -1) {
            out.write(buffer, 0, readLen);
        }

        assertEquals("Hello World", new String(out.toByteArray(), "UTF-8"));
    }

    @Test
    public void testLargePayloadRoundTrip() throws IOException {
        byte[] original = new byte[32 * 1024];
        new Random(42).nextBytes(original);

        // Encode
        Base64InputStream encoderIn = new Base64InputStream(new ByteArrayInputStream(original), true);
        ByteArrayOutputStream encodedOut = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int bytesRead;
        while ((bytesRead = encoderIn.read(buffer, 0, buffer.length)) != -1) {
            encodedOut.write(buffer, 0, bytesRead);
        }

        // Decode
        Base64InputStream decoderIn = new Base64InputStream(new ByteArrayInputStream(encodedOut.toByteArray()), false);
        ByteArrayOutputStream decodedOut = new ByteArrayOutputStream();
        buffer = new byte[512];
        while ((bytesRead = decoderIn.read(buffer, 0, buffer.length)) != -1) {
            decodedOut.write(buffer, 0, bytesRead);
        }

        assertArrayEquals(original, decodedOut.toByteArray());
    }
}
