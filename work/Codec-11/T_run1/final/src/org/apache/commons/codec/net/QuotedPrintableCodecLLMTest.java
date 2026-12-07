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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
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

    private static final String US_ASCII = "US-ASCII";
    private static final String UTF_8 = "UTF-8";
    private static final String ISO_8859_1 = "ISO-8859-1";

    @Test
    public void testDefaultConstructor() {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        assertEquals(CharEncoding.UTF_8, qpcodec.getDefaultCharset());
    }

    @Test
    public void testConstructorWithCharset() {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec(ISO_8859_1);
        assertEquals(ISO_8859_1, qpcodec.getDefaultCharset());
    }

    @Test
    public void testNullInputs() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();

        assertNull(QuotedPrintableCodec.encodeQuotedPrintable(null, null));
        assertNull(QuotedPrintableCodec.encodeQuotedPrintable(new BitSet(), null));
        assertNull(QuotedPrintableCodec.decodeQuotedPrintable(null));

        assertNull(qpcodec.encode((byte[]) null));
        assertNull(qpcodec.decode((byte[]) null));

        assertNull(qpcodec.encode((String) null));
        assertNull(qpcodec.decode((String) null));

        assertNull(qpcodec.encode((String) null, UTF_8));
        assertNull(qpcodec.decode((String) null, UTF_8));

        assertNull(qpcodec.encode((Object) null));
        assertNull(qpcodec.decode((Object) null));
    }

    @Test
    public void testEmptyInputs() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();

        assertArrayEquals(new byte[0], QuotedPrintableCodec.encodeQuotedPrintable(null, new byte[0]));
        assertArrayEquals(new byte[0], QuotedPrintableCodec.decodeQuotedPrintable(new byte[0]));

        assertArrayEquals(new byte[0], qpcodec.encode(new byte[0]));
        assertArrayEquals(new byte[0], qpcodec.decode(new byte[0]));

        assertEquals("", qpcodec.encode(""));
        assertEquals("", qpcodec.decode(""));

        assertEquals("", qpcodec.encode("", UTF_8));
        assertEquals("", qpcodec.decode("", UTF_8));
    }

    @Test
    public void testSimpleEncodeDecodeBytes() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        String plain = "Hello World!";
        byte[] encoded = qpcodec.encode(plain.getBytes(US_ASCII));
        assertEquals("Hello World!", new String(encoded, US_ASCII));

        byte[] decoded = qpcodec.decode(encoded);
        assertEquals(plain, new String(decoded, US_ASCII));
    }

    @Test
    public void testSimpleEncodeDecodeString() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        String plain = "Hello World! = Special?";
        String encoded = qpcodec.encode(plain);
        assertEquals("Hello World! =3D Special?", encoded);
        assertEquals(plain, qpcodec.decode(encoded));
    }

    @Test
    public void testEncodeDecodeWithExplicitCharset() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        String plain = "Grüße aus Köln";

        String encodedUtf8 = qpcodec.encode(plain, UTF_8);
        assertEquals("Gr=C3=BC=C3=9Fe aus K=C3=B6ln", encodedUtf8);
        assertEquals(plain, qpcodec.decode(encodedUtf8, UTF_8));

        String encodedIso = qpcodec.encode(plain, ISO_8859_1);
        assertEquals("Gr=FC=DFe aus K=F6ln", encodedIso);
        assertEquals(plain, qpcodec.decode(encodedIso, ISO_8859_1));
    }

    @Test
    public void testEncodeTrailingWhitespace() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();

        // Rule #3: trailing space or tab must be encoded
        String plainSpace = "test ";
        String encodedSpace = qpcodec.encode(plainSpace);
        assertEquals("test=20", encodedSpace);
        assertEquals(plainSpace, qpcodec.decode(encodedSpace));

        String plainTab = "test\t";
        String encodedTab = qpcodec.encode(plainTab);
        assertEquals("test=09", encodedTab);
        assertEquals(plainTab, qpcodec.decode(encodedTab));
    }

    @Test
    public void testCustomPrintableBitSet() throws Exception {
        BitSet customBitSet = new BitSet(256);
        customBitSet.set('a');
        customBitSet.set('b');

        byte[] input = "abc".getBytes(US_ASCII);
        byte[] encoded = QuotedPrintableCodec.encodeQuotedPrintable(customBitSet, input);
        // 'c' is ascii 0x63, hex 63
        assertEquals("ab=63", new String(encoded, US_ASCII));
    }

    @Test
    public void testSoftLineBreakEncoding() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // Construct a string longer than SAFE_LENGTH (73)
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 80; i++) {
            sb.append('A');
        }
        String original = sb.toString();
        String encoded = qpcodec.encode(original);

        assertTrue("Encoded string should contain soft line break", encoded.contains("=\r\n"));
        assertEquals(original, qpcodec.decode(encoded));
    }

    @Test
    public void testSoftLineBreakDecoding() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // Soft line break =\r\n followed by continuation
        String encoded = "Hello=\r\n World!";
        assertEquals("Hello World!", qpcodec.decode(encoded));
    }

    @Test
    public void testDecodeOmitsStandaloneCrLf() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // RFC 1521 decoding: standalone CR and LF are discarded
        byte[] input = "line1\r\nline2\nline3\r".getBytes(US_ASCII);
        byte[] decoded = qpcodec.decode(input);
        assertEquals("line1line2line3", new String(decoded, US_ASCII));
    }

    @Test
    public void testDecodeEscapedCrLf() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // Literal CRLF must be encoded as =0D=0A
        String encoded = "line1=0D=0Aline2";
        assertEquals("line1\r\nline2", qpcodec.decode(encoded));
    }

    @Test
    public void testDecodeLowerCaseHex() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        String encoded = "Hello=3dWorld";
        assertEquals("Hello=World", qpcodec.decode(encoded));
    }

    @Test
    public void testDecodeInvalidHexDigit() {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        try {
            qpcodec.decode("Hello=3Z");
            fail("DecoderException expected for invalid hex digit");
        } catch (DecoderException expected) {
            // expected
        }

        try {
            qpcodec.decode("Hello=Z3");
            fail("DecoderException expected for invalid hex digit");
        } catch (DecoderException expected) {
            // expected
        }
    }

    @Test
    public void testDecodeTruncatedEscape() {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        try {
            qpcodec.decode("Hello=");
            fail("DecoderException expected for truncated escape sequence");
        } catch (DecoderException expected) {
            // expected
        }

        try {
            qpcodec.decode("Hello=3");
            fail("DecoderException expected for truncated escape sequence");
        } catch (DecoderException expected) {
            // expected
        }
    }

    @Test
    public void testObjectEncodeDecode() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();

        // String
        Object encodedString = qpcodec.encode((Object) "Hello = World");
        assertTrue(encodedString instanceof String);
        assertEquals("Hello =3D World", encodedString);

        Object decodedString = qpcodec.decode(encodedString);
        assertTrue(decodedString instanceof String);
        assertEquals("Hello = World", decodedString);

        // byte[]
        byte[] rawBytes = "Hello = World".getBytes(US_ASCII);
        Object encodedBytes = qpcodec.encode((Object) rawBytes);
        assertTrue(encodedBytes instanceof byte[]);
        assertArrayEquals("Hello =3D World".getBytes(US_ASCII), (byte[]) encodedBytes);

        Object decodedBytes = qpcodec.decode(encodedBytes);
        assertTrue(decodedBytes instanceof byte[]);
        assertArrayEquals(rawBytes, (byte[]) decodedBytes);
    }

    @Test(expected = EncoderException.class)
    public void testEncodeUnsupportedType() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        qpcodec.encode(Double.valueOf(3.14));
    }

    @Test(expected = DecoderException.class)
    public void testDecodeUnsupportedType() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        qpcodec.decode(Double.valueOf(3.14));
    }

    @Test(expected = UnsupportedEncodingException.class)
    public void testEncodeInvalidCharset() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        qpcodec.encode("test", "INVALID_CHARSET_NAME");
    }

    @Test(expected = UnsupportedEncodingException.class)
    public void testDecodeInvalidCharset() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        qpcodec.decode("test", "INVALID_CHARSET_NAME");
    }

    @Test(expected = EncoderException.class)
    public void testEncodeWithInvalidDefaultCharset() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec("INVALID_CHARSET_NAME");
        qpcodec.encode("test");
    }

    @Test(expected = DecoderException.class)
    public void testDecodeWithInvalidDefaultCharset() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec("INVALID_CHARSET_NAME");
        qpcodec.decode("test");
    }

    @Test
    public void testNegativeByteEncoding() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // Negative byte: 0xFF is -1 in signed byte representation
        byte[] input = new byte[] { -1, -2, -128 };
        byte[] encoded = qpcodec.encode(input);
        assertEquals("=FF=FE=80", new String(encoded, US_ASCII));

        byte[] decoded = qpcodec.decode(encoded);
        assertArrayEquals(input, decoded);
    }

    @Test
    public void testAllPrintableAscii() throws Exception {
        QuotedPrintableCodec qpcodec = new QuotedPrintableCodec();
        // RFC 1521: 33-60 and 62-126 are printable without encoding, except '=' (61)
        StringBuilder sb = new StringBuilder();
        for (int i = 33; i <= 126; i++) {
            if (i != '=') {
                sb.append((char) i);
            }
        }
        String unencodedPrintables = sb.toString();
        // Encoding it should not escape any of these characters (as long as within safe length)
        String first30 = unencodedPrintables.substring(0, 30);
        assertEquals(first30, qpcodec.encode(first30));
    }
}
