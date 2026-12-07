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

package org.apache.commons.codec.net;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

import java.io.UnsupportedEncodingException;
import java.util.BitSet;

import org.apache.commons.codec.CharEncoding;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.EncoderException;
import org.junit.Test;

/**
 * Unit tests for {@link QuotedPrintableCodec}.
 */
public class QuotedPrintableCodecLLMTest {

    @Test
    public void testDefaultConstructor() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        assertEquals(CharEncoding.UTF_8, qp.getDefaultCharset());
    }

    @Test
    public void testCustomCharsetConstructor() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec(CharEncoding.ISO_8859_1);
        assertEquals(CharEncoding.ISO_8859_1, qp.getDefaultCharset());
    }

    @Test
    public void testEncodeNullAndEmptyBytes() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        assertNull(qp.encode((byte[]) null));
        assertArrayEquals(new byte[0], qp.encode(new byte[0]));

        assertNull(QuotedPrintableCodec.encodeQuotedPrintable(null, null));
        assertArrayEquals(new byte[0], QuotedPrintableCodec.encodeQuotedPrintable(null, new byte[0]));
    }

    @Test
    public void testDecodeNullAndEmptyBytes() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        assertNull(qp.decode((byte[]) null));
        assertArrayEquals(new byte[0], qp.decode(new byte[0]));

        assertNull(QuotedPrintableCodec.decodeQuotedPrintable(null));
        assertArrayEquals(new byte[0], QuotedPrintableCodec.decodeQuotedPrintable(new byte[0]));
    }

    @Test
    public void testBasicEncodeDecodeByteArray() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        String plain = "Hello World! This is a simple test.";
        byte[] encoded = qp.encode(plain.getBytes(CharEncoding.UTF_8));
        byte[] decoded = qp.decode(encoded);
        assertEquals(plain, new String(decoded, CharEncoding.UTF_8));
    }

    @Test
    public void testSpecialPrintableChars() throws Exception {
        // '=' is 61 (between 33 and 60, and 62 and 126), so '=' MUST be encoded as =3D
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        byte[] input = "a=b".getBytes(CharEncoding.US_ASCII);
        byte[] expected = "a=3Db".getBytes(CharEncoding.US_ASCII);
        assertArrayEquals(expected, qp.encode(input));

        byte[] decoded = qp.decode(expected);
        assertArrayEquals(input, decoded);
    }

    @Test
    public void testCustomBitSetEncode() throws Exception {
        BitSet custom = new BitSet(256);
        custom.set('a');
        custom.set('b');

        byte[] input = "abc".getBytes(CharEncoding.US_ASCII);
        // 'c' is 0x63, not in bitset, so it should be encoded as =63
        byte[] expected = "ab=63".getBytes(CharEncoding.US_ASCII);
        byte[] result = QuotedPrintableCodec.encodeQuotedPrintable(custom, input);
        assertArrayEquals(expected, result);
    }

    @Test
    public void testTrailingWhitespaceEncoding() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        // Space is 0x20 (=20), Tab is 0x09 (=09)
        // Rule #3: trailing whitespace on the input must be encoded
        byte[] inputWithSpace = "test ".getBytes(CharEncoding.US_ASCII);
        byte[] encodedSpace = qp.encode(inputWithSpace);
        assertEquals("test=20", new String(encodedSpace, CharEncoding.US_ASCII));

        byte[] inputWithTab = "test\t".getBytes(CharEncoding.US_ASCII);
        byte[] encodedTab = qp.encode(inputWithTab);
        assertEquals("test=09", new String(encodedTab, CharEncoding.US_ASCII));

        // When space is not at the very end (bytes.length - 2)
        byte[] inputInternalSpace = "te st".getBytes(CharEncoding.US_ASCII);
        byte[] encodedInternal = qp.encode(inputInternalSpace);
        assertEquals("te st", new String(encodedInternal, CharEncoding.US_ASCII));
    }

    @Test
    public void testSoftLineBreakDecoding() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        // Soft line break is "=\r\n" or "=\r" followed by LF, which gets skipped
        byte[] encoded = "Hello,=\r\n World!".getBytes(CharEncoding.US_ASCII);
        byte[] decoded = qp.decode(encoded);
        // Note: decoded ignores bare CR and LF, and soft line break leaves " World!"
        assertEquals("Hello, World!", new String(decoded, CharEncoding.US_ASCII));
    }

    @Test
    public void testDecodingIgnoresBareCrLf() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        // b != CR && b != LF condition drops CR and LF
        byte[] encoded = "Line1\r\nLine2\nLine3\r".getBytes(CharEncoding.US_ASCII);
        byte[] decoded = qp.decode(encoded);
        assertEquals("Line1Line2Line3", new String(decoded, CharEncoding.US_ASCII));
    }

    @Test
    public void testLongLineSoftLineBreakEncoding() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        // Repeating 'A' 80 times. SAFE_LENGTH is 73.
        // pos increments until SAFE_LENGTH (73), then writes byte, then writes "=\r\n"
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            sb.append('A');
        }
        byte[] input = sb.toString().getBytes(CharEncoding.US_ASCII);
        byte[] encoded = qp.encode(input);
        String encodedStr = new String(encoded, CharEncoding.US_ASCII);

        // Verify it contains a soft break
        assert(encodedStr.contains("=\r\n"));

        // Verify roundtrip decoding restores original string
        byte[] decoded = qp.decode(encoded);
        assertEquals(sb.toString(), new String(decoded, CharEncoding.US_ASCII));
    }

    @Test
    public void testDecodeInvalidHexDigit() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        try {
            qp.decode("Hello =ZG World".getBytes(CharEncoding.US_ASCII));
            fail("Expected DecoderException for invalid hex digits");
        } catch (DecoderException expected) {
            // Success
        }
    }

    @Test
    public void testDecodeTruncatedEscapeSequence() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        try {
            // Trailing '=' with no characters after
            qp.decode("Hello=".getBytes(CharEncoding.US_ASCII));
            fail("Expected DecoderException for truncated escape");
        } catch (DecoderException expected) {
            // Success
        }

        try {
            // Trailing '=' with only 1 hex digit
            qp.decode("Hello=3".getBytes(CharEncoding.US_ASCII));
            fail("Expected DecoderException for truncated escape");
        } catch (DecoderException expected) {
            // Success
        }
    }

    @Test
    public void testDecodeLowerCaseHexDigits() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        // "=3d" lowercase instead of "=3D"
        byte[] decoded = qp.decode("a=3db".getBytes(CharEncoding.US_ASCII));
        assertEquals("a=b", new String(decoded, CharEncoding.US_ASCII));
    }

    @Test
    public void testEncodeDecodeStringNullAndEmpty() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        assertNull(qp.encode((String) null));
        assertEquals("", qp.encode(""));

        assertNull(qp.decode((String) null));
        assertEquals("", qp.decode(""));

        assertNull(qp.encode((String) null, CharEncoding.UTF_8));
        assertEquals("", qp.encode("", CharEncoding.UTF_8));

        assertNull(qp.decode((String) null, CharEncoding.UTF_8));
        assertEquals("", qp.decode("", CharEncoding.UTF_8));
    }

    @Test
    public void testEncodeDecodeStringWithSpecificCharset() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        String original = "Caf\u00e9"; // é is 0xE9 in ISO-8859-1, 0xC3 0xA9 in UTF-8

        String encodedIso = qp.encode(original, CharEncoding.ISO_8859_1);
        assertEquals("Caf=E9", encodedIso);
        String decodedIso = qp.decode(encodedIso, CharEncoding.ISO_8859_1);
        assertEquals(original, decodedIso);

        String encodedUtf8 = qp.encode(original, CharEncoding.UTF_8);
        assertEquals("Caf=C3=A9", encodedUtf8);
        String decodedUtf8 = qp.decode(encodedUtf8, CharEncoding.UTF_8);
        assertEquals(original, decodedUtf8);
    }

    @Test
    public void testEncodeDecodeStringDefaultCharset() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec(CharEncoding.UTF_8);
        String original = "\u041f\u0440\u0438\u0432\u0435\u0442";
        String encoded = qp.encode(original);
        String decoded = qp.decode(encoded);
        assertEquals(original, decoded);
    }

    @Test
    public void testEncodeUnsupportedCharsetThrowsException() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        try {
            qp.encode("test", "NON_EXISTENT_CHARSET_XYZ");
            fail("Expected UnsupportedEncodingException");
        } catch (UnsupportedEncodingException expected) {
            // Success
        }
    }

    @Test
    public void testDecodeUnsupportedCharsetThrowsException() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        try {
            qp.decode("test", "NON_EXISTENT_CHARSET_XYZ");
            fail("Expected UnsupportedEncodingException");
        } catch (UnsupportedEncodingException expected) {
            // Success
        }
    }

    @Test
    public void testEncodeWithInvalidDefaultCharsetThrowsEncoderException() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec("INVALID_CHARSET_123");
        try {
            qp.encode("test");
            fail("Expected EncoderException");
        } catch (EncoderException expected) {
            // Success
        }
    }

    @Test
    public void testDecodeWithInvalidDefaultCharsetThrowsDecoderException() {
        QuotedPrintableCodec qp = new QuotedPrintableCodec("INVALID_CHARSET_123");
        try {
            qp.decode("test");
            fail("Expected DecoderException");
        } catch (DecoderException expected) {
            // Success
        }
    }

    @Test
    public void testEncodeObject() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();

        assertNull(qp.encode((Object) null));

        // String
        Object encodedString = qp.encode((Object) "Hello = World");
        assertEquals("Hello =3D World", encodedString);

        // byte[]
        byte[] bytes = "Hello = World".getBytes(CharEncoding.UTF_8);
        Object encodedBytes = qp.encode((Object) bytes);
        assertArrayEquals("Hello =3D World".getBytes(CharEncoding.UTF_8), (byte[]) encodedBytes);

        // Invalid object type
        try {
            qp.encode(12345);
            fail("Expected EncoderException for non String/byte[] object");
        } catch (EncoderException expected) {
            // Success
        }
    }

    @Test
    public void testDecodeObject() throws Exception {
        QuotedPrintableCodec qp = new QuotedPrintableCodec();

        assertNull(qp.decode((Object) null));

        // String
        Object decodedString = qp.decode((Object) "Hello =3D World");
        assertEquals("Hello = World", decodedString);

        // byte[]
        byte[] bytes = "Hello =3D World".getBytes(CharEncoding.UTF_8);
        Object decodedBytes = qp.decode((Object) bytes);
        assertArrayEquals("Hello = World".getBytes(CharEncoding.UTF_8), (byte[]) decodedBytes);

        // Invalid object type
        try {
            qp.decode(new Object());
            fail("Expected DecoderException for non String/byte[] object");
        } catch (DecoderException expected) {
            // Success
        }
    }

    @Test
    public void testNegativeByteValuesEncoding() throws Exception {
        // Test that negative byte values (which are treated as unsigned octets > 127) are properly escaped
        byte[] input = new byte[] { -1, -128, 0 }; // 0xFF, 0x80, 0x00
        QuotedPrintableCodec qp = new QuotedPrintableCodec();
        byte[] encoded = qp.encode(input);
        assertEquals("=FF=80=00", new String(encoded, CharEncoding.US_ASCII));

        byte[] decoded = qp.decode(encoded);
        assertArrayEquals(input, decoded);
    }
}
