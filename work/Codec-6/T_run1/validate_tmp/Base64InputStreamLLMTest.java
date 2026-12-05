/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.codec.binary;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Unit tests for {@link Base64InputStream}.
 */
public class Base64InputStreamLLMTest {

    private static final String HELLO_WORLD_STR = "Hello World";
    private static final String HELLO_WORLD_B64 = "SGVsbG8gV29ybGQ=";

    @Test
    public void testMarkSupported() {
        InputStream bais = new ByteArrayInputStream(new byte[0]);
        Base64InputStream in = new Base64InputStream(bais);
        assertFalse(in.markSupported());
    }

    @Test
    public void testReadNullArray() throws IOException {
        InputStream bais = new ByteArrayInputStream(new byte[10]);
        Base64InputStream in = new Base64InputStream(bais);
        try {
            in.read(null, 0, 1);
            fail("Expected NullPointerException on null buffer");
        } catch (NullPointerException expected) {
            // expected
        } finally {
            in.close();
        }
    }

    @Test
    public void testReadInvalidIndexOutOfBounds() throws IOException {
        InputStream bais = new ByteArrayInputStream(new byte[10]);
        Base64InputStream in = new Base64InputStream(bais);
        byte[] buf = new byte[10];

        try {
            in.read(buf, -1, 1);
            fail("Expected IndexOutOfBoundsException for negative offset");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }

        try {
            in.read(buf, 0, -1);
            fail("Expected IndexOutOfBoundsException for negative length");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }

        try {
            in.read(buf, 11, 0);
            fail("Expected IndexOutOfBoundsException for offset > buf.length");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }

        try {
            in.read(buf, 5, 6);
            fail("Expected IndexOutOfBoundsException for offset + len > buf.length");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }

        in.close();
    }

    @Test
    public void testReadZeroLength() throws IOException {
        InputStream bais = new ByteArrayInputStream(HELLO_WORLD_B64.getBytes("UTF-8"));
        Base64InputStream in = new Base64InputStream(bais);
        byte[] buf = new byte[10];

        assertEquals(0, in.read(buf, 0, 0));
        assertEquals(0, in.read(buf, buf.length, 0));
        in.close();
    }

    @Test
    public void testEmptyInputStreamDecode() throws IOException {
        InputStream bais = new ByteArrayInputStream(new byte[0]);
        Base64InputStream in = new Base64InputStream(bais);

        assertEquals(-1, in.read());
        byte[] buf = new byte[10];
        assertEquals(-1, in.read(buf, 0, buf.length));
        in.close();
    }

    @Test
    public void testEmptyInputStreamEncode() throws IOException {
        InputStream bais = new ByteArrayInputStream(new byte[0]);
        Base64InputStream in = new Base64InputStream(bais, true);

        assertEquals(-1, in.read());
        byte[] buf = new byte[10];
        assertEquals(-1, in.read(buf, 0, buf.length));
        in.close();
    }

    @Test
    public void testDefaultConstructorIsDecode() throws IOException {
        byte[] encoded = HELLO_WORLD_B64.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            baos.write(b);
        }
        in.close();

        assertEquals(HELLO_WORLD_STR, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeSingleByteRead() throws IOException {
        byte[] encoded = HELLO_WORLD_B64.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded), false);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            baos.write(b);
        }
        in.close();

        assertEquals(HELLO_WORLD_STR, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeByteArrayRead() throws IOException {
        byte[] encoded = HELLO_WORLD_B64.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded), false);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[4];
        int readLen;
        while ((readLen = in.read(buf, 0, buf.length)) != -1) {
            baos.write(buf, 0, readLen);
        }
        in.close();

        assertEquals(HELLO_WORLD_STR, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeWithOffsetBuffer() throws IOException {
        byte[] encoded = HELLO_WORLD_B64.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded), false);

        byte[] buf = new byte[20];
        int offset = 5;
        int readLen = in.read(buf, offset, HELLO_WORLD_STR.length());

        assertEquals(HELLO_WORLD_STR.length(), readLen);
        String result = new String(buf, offset, readLen, "UTF-8");
        assertEquals(HELLO_WORLD_STR, result);

        // Subsequent read should hit EOF
        assertEquals(-1, in.read(buf, offset, 5));
        in.close();
    }

    @Test
    public void testEncodeSingleByteRead() throws IOException {
        byte[] plain = HELLO_WORLD_STR.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(plain), true, 0, null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            baos.write(b);
        }
        in.close();

        assertEquals(HELLO_WORLD_B64, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testEncodeByteArrayReadExactBuffer() throws IOException {
        // Triggers the optimization branch where b.length == len
        byte[] plain = HELLO_WORLD_STR.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(plain), true, 0, null);

        byte[] buf = new byte[HELLO_WORLD_B64.length()];
        int readLen = in.read(buf, 0, buf.length);

        assertEquals(HELLO_WORLD_B64.length(), readLen);
        assertEquals(HELLO_WORLD_B64, new String(buf, "UTF-8"));
        assertEquals(-1, in.read(buf, 0, buf.length));
        in.close();
    }

    @Test
    public void testEncodeByteArrayReadSubBuffer() throws IOException {
        // Exercises the branch where b.length != len
        byte[] plain = HELLO_WORLD_STR.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(plain), true, 0, null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[32];
        int readLen;
        while ((readLen = in.read(buf, 2, 5)) != -1) {
            baos.write(buf, 2, readLen);
        }
        in.close();

        assertEquals(HELLO_WORLD_B64, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testEncodeWithCustomLineLengthAndSeparator() throws IOException {
        byte[] plain = "12345678".getBytes("UTF-8");
        // Base64 of "12345678" is "MTIzNDU2Nzg=" (12 chars)
        // With lineLength=4 and separator "\n", should be "MTIz\nNDU2\nNzg=\n"
        byte[] separator = new byte[]{'\n'};
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(plain), true, 4, separator);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            baos.write(b);
        }
        in.close();

        assertEquals("MTIz\nNDU2\nNzg=\n", new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testEncodeLineLengthZeroDisablesLineSeparator() throws IOException {
        byte[] plain = "12345678".getBytes("UTF-8");
        byte[] separator = new byte[]{'\r', '\n'};
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(plain), true, 0, separator);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            baos.write(b);
        }
        in.close();

        assertEquals("MTIzNDU2Nzg=", new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testReadUnsignedBytes() throws IOException {
        // Test bytes with high bit set to verify read() returns 0..255 and not negative numbers
        byte[] raw = new byte[]{(byte) 0x80, (byte) 0xFF, 0x00, (byte) 0x7F};
        // Encode them using Base64 utility
        byte[] encoded = Base64.encodeBase64(raw);

        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded), false);
        assertEquals(0x80, in.read());
        assertEquals(0xFF, in.read());
        assertEquals(0x00, in.read());
        assertEquals(0x7F, in.read());
        assertEquals(-1, in.read());
        in.close();
    }

    @Test
    public void testDecodeWithIgnoredCharacters() throws IOException {
        // Base64 with interspersed whitespaces, tabs, newlines
        String encodedWithWhitespace = "  SGVs \r\n bG8g \t V29ybGQ= \n ";
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encodedWithWhitespace.getBytes("UTF-8")));

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        byte[] buf = new byte[8];
        int r;
        while ((r = in.read(buf, 0, buf.length)) != -1) {
            baos.write(buf, 0, r);
        }
        in.close();

        assertEquals(HELLO_WORLD_STR, new String(baos.toByteArray(), "UTF-8"));
    }

    @Test
    public void testDecodeOnlyIgnoredCharacters() throws IOException {
        String spacesOnly = "   \r\n\t  \n";
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(spacesOnly.getBytes("UTF-8")));

        assertEquals(-1, in.read());
        in.close();
    }

    @Test
    public void testLargeDataRoundTrip() throws IOException {
        // Generate pseudo-random deterministic large byte array exceeding buffer size (8192 bytes)
        byte[] original = new byte[16384];
        for (int i = 0; i < original.length; i++) {
            original[i] = (byte) (i % 256);
        }

        // Encode via Base64InputStream
        ByteArrayOutputStream encodedOut = new ByteArrayOutputStream();
        Base64InputStream encodeStream = new Base64InputStream(
                new ByteArrayInputStream(original), true, 0, null);
        byte[] buffer = new byte[1024];
        int count;
        while ((count = encodeStream.read(buffer)) != -1) {
            encodedOut.write(buffer, 0, count);
        }
        encodeStream.close();

        // Decode via Base64InputStream
        ByteArrayOutputStream decodedOut = new ByteArrayOutputStream();
        Base64InputStream decodeStream = new Base64InputStream(
                new ByteArrayInputStream(encodedOut.toByteArray()), false);
        while ((count = decodeStream.read(buffer)) != -1) {
            decodedOut.write(buffer, 0, count);
        }
        decodeStream.close();

        assertArrayEquals(original, decodedOut.toByteArray());
    }

    @Test
    public void testSubsequentReadCallsAfterEOF() throws IOException {
        byte[] encoded = HELLO_WORLD_B64.getBytes("UTF-8");
        Base64InputStream in = new Base64InputStream(new ByteArrayInputStream(encoded));

        byte[] buf = new byte[64];
        int r = in.read(buf, 0, buf.length);
        assertTrue(r > 0);

        assertEquals(-1, in.read(buf, 0, buf.length));
        assertEquals(-1, in.read(buf, 0, buf.length));
        assertEquals(-1, in.read());
        assertEquals(-1, in.read());

        in.close();
    }
}
