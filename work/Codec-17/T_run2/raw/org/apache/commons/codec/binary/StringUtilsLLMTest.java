package org.apache.commons.codec.binary;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import org.apache.commons.codec.Charsets;
import org.junit.Test;

/**
 * Tests for {@link StringUtils}.
 */
public class StringUtilsLLMTest {

    private static final String SAMPLE_ASCII = "Hello World!";
    private static final String SAMPLE_UNICODE = "Hello \u00E9\u00E8\u00EA \u4E16\u754C";

    // ------------------------------------------------------------------------
    // Tests for equals(CharSequence, CharSequence)
    // ------------------------------------------------------------------------

    @Test
    public void testEqualsBothNull() {
        assertTrue(StringUtils.equals(null, null));
    }

    @Test
    public void testEqualsOneNull() {
        assertFalse(StringUtils.equals(null, "abc"));
        assertFalse(StringUtils.equals("abc", null));
    }

    @Test
    public void testEqualsSameInstance() {
        final String str = "abc";
        assertTrue(StringUtils.equals(str, str));

        final StringBuilder sb = new StringBuilder("abc");
        assertTrue(StringUtils.equals(sb, sb));
    }

    @Test
    public void testEqualsStrings() {
        assertTrue(StringUtils.equals("abc", "abc"));
        assertTrue(StringUtils.equals("", ""));
        assertFalse(StringUtils.equals("abc", "ABC"));
        assertFalse(StringUtils.equals("abc", "abcd"));
        assertFalse(StringUtils.equals("abcd", "abc"));
    }

    @Test
    public void testEqualsMixedCharSequences() {
        final String str = "test";
        final StringBuilder sbSame = new StringBuilder("test");
        final StringBuilder sbDiff = new StringBuilder("TEST");
        final StringBuffer sbufSame = new StringBuffer("test");
        final StringBuffer sbufDiff = new StringBuffer("testing");

        assertTrue(StringUtils.equals(str, sbSame));
        assertTrue(StringUtils.equals(sbSame, str));
        assertTrue(StringUtils.equals(sbSame, sbufSame));
        assertFalse(StringUtils.equals(str, sbDiff));
        assertFalse(StringUtils.equals(sbSame, sbufDiff));
    }

    @Test
    public void testEqualsDifferentLengths() {
        final StringBuilder sb1 = new StringBuilder("abc");
        final StringBuilder sb2 = new StringBuilder("abcd");
        assertFalse(StringUtils.equals(sb1, sb2));
        assertFalse(StringUtils.equals(sb2, sb1));
    }

    // ------------------------------------------------------------------------
    // Tests for getByteBufferUtf8(String)
    // ------------------------------------------------------------------------

    @Test
    public void testGetByteBufferUtf8Null() {
        assertNull(StringUtils.getByteBufferUtf8(null));
    }

    @Test
    public void testGetByteBufferUtf8Empty() {
        final ByteBuffer buffer = StringUtils.getByteBufferUtf8("");
        assertNotNull(buffer);
        assertEquals(0, buffer.remaining());
    }

    @Test
    public void testGetByteBufferUtf8Valid() {
        final ByteBuffer buffer = StringUtils.getByteBufferUtf8(SAMPLE_UNICODE);
        assertNotNull(buffer);
        final byte[] expected = SAMPLE_UNICODE.getBytes(Charsets.UTF_8);
        final byte[] actual = new byte[buffer.remaining()];
        buffer.get(actual);
        assertArrayEquals(expected, actual);
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesIso8859_1(String) & newStringIso8859_1(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesIso8859_1Null() {
        assertNull(StringUtils.getBytesIso8859_1(null));
    }

    @Test
    public void testNewStringIso8859_1Null() {
        assertNull(StringUtils.newStringIso8859_1(null));
    }

    @Test
    public void testIso8859_1RoundTrip() {
        final String original = "Hello \u00E9\u00E8\u00EA";
        final byte[] bytes = StringUtils.getBytesIso8859_1(original);
        assertArrayEquals(original.getBytes(Charsets.ISO_8859_1), bytes);
        final String result = StringUtils.newStringIso8859_1(bytes);
        assertEquals(original, result);
    }

    @Test
    public void testIso8859_1Empty() {
        final byte[] bytes = StringUtils.getBytesIso8859_1("");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newStringIso8859_1(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUsAscii(String) & newStringUsAscii(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUsAsciiNull() {
        assertNull(StringUtils.getBytesUsAscii(null));
    }

    @Test
    public void testNewStringUsAsciiNull() {
        assertNull(StringUtils.newStringUsAscii(null));
    }

    @Test
    public void testUsAsciiRoundTrip() {
        final byte[] bytes = StringUtils.getBytesUsAscii(SAMPLE_ASCII);
        assertArrayEquals(SAMPLE_ASCII.getBytes(Charsets.US_ASCII), bytes);
        final String result = StringUtils.newStringUsAscii(bytes);
        assertEquals(SAMPLE_ASCII, result);
    }

    @Test
    public void testUsAsciiEmpty() {
        final byte[] bytes = StringUtils.getBytesUsAscii("");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newStringUsAscii(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUtf8(String) & newStringUtf8(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUtf8Null() {
        assertNull(StringUtils.getBytesUtf8(null));
    }

    @Test
    public void testNewStringUtf8Null() {
        assertNull(StringUtils.newStringUtf8(null));
    }

    @Test
    public void testUtf8RoundTrip() {
        final byte[] bytes = StringUtils.getBytesUtf8(SAMPLE_UNICODE);
        assertArrayEquals(SAMPLE_UNICODE.getBytes(Charsets.UTF_8), bytes);
        final String result = StringUtils.newStringUtf8(bytes);
        assertEquals(SAMPLE_UNICODE, result);
    }

    @Test
    public void testUtf8Empty() {
        final byte[] bytes = StringUtils.getBytesUtf8("");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newStringUtf8(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUtf16(String) & newStringUtf16(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUtf16Null() {
        assertNull(StringUtils.getBytesUtf16(null));
    }

    @Test
    public void testNewStringUtf16Null() {
        assertNull(StringUtils.newStringUtf16(null));
    }

    @Test
    public void testUtf16RoundTrip() {
        final byte[] bytes = StringUtils.getBytesUtf16(SAMPLE_UNICODE);
        assertArrayEquals(SAMPLE_UNICODE.getBytes(Charsets.UTF_16), bytes);
        final String result = StringUtils.newStringUtf16(bytes);
        assertEquals(SAMPLE_UNICODE, result);
    }

    @Test
    public void testUtf16Empty() {
        final byte[] bytes = StringUtils.getBytesUtf16("");
        assertNotNull(bytes);
        assertEquals("", StringUtils.newStringUtf16(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUtf16Be(String) & newStringUtf16Be(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUtf16BeNull() {
        assertNull(StringUtils.getBytesUtf16Be(null));
    }

    @Test
    public void testNewStringUtf16BeNull() {
        assertNull(StringUtils.newStringUtf16Be(null));
    }

    @Test
    public void testUtf16BeRoundTrip() {
        final byte[] bytes = StringUtils.getBytesUtf16Be(SAMPLE_UNICODE);
        assertArrayEquals(SAMPLE_UNICODE.getBytes(Charsets.UTF_16BE), bytes);
        final String result = StringUtils.newStringUtf16Be(bytes);
        assertEquals(SAMPLE_UNICODE, result);
    }

    @Test
    public void testUtf16BeEmpty() {
        final byte[] bytes = StringUtils.getBytesUtf16Be("");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newStringUtf16Be(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUtf16Le(String) & newStringUtf16Le(byte[])
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUtf16LeNull() {
        assertNull(StringUtils.getBytesUtf16Le(null));
    }

    @Test
    public void testNewStringUtf16LeNull() {
        assertNull(StringUtils.newStringUtf16Le(null));
    }

    @Test
    public void testUtf16LeRoundTrip() {
        final byte[] bytes = StringUtils.getBytesUtf16Le(SAMPLE_UNICODE);
        assertArrayEquals(SAMPLE_UNICODE.getBytes(Charsets.UTF_16LE), bytes);
        final String result = StringUtils.newStringUtf16Le(bytes);
        assertEquals(SAMPLE_UNICODE, result);
    }

    @Test
    public void testUtf16LeEmpty() {
        final byte[] bytes = StringUtils.getBytesUtf16Le("");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newStringUtf16Le(bytes));
    }

    // ------------------------------------------------------------------------
    // Tests for getBytesUnchecked(String, String) & newString(byte[], String)
    // ------------------------------------------------------------------------

    @Test
    public void testGetBytesUncheckedNull() {
        assertNull(StringUtils.getBytesUnchecked(null, "UTF-8"));
    }

    @Test
    public void testNewStringNull() {
        assertNull(StringUtils.newString(null, "UTF-8"));
    }

    @Test
    public void testGetBytesUncheckedValid() {
        final byte[] bytes = StringUtils.getBytesUnchecked(SAMPLE_UNICODE, "UTF-8");
        assertArrayEquals(SAMPLE_UNICODE.getBytes(Charset.forName("UTF-8")), bytes);
    }

    @Test
    public void testNewStringValid() {
        final byte[] bytes = SAMPLE_UNICODE.getBytes(Charset.forName("UTF-8"));
        final String result = StringUtils.newString(bytes, "UTF-8");
        assertEquals(SAMPLE_UNICODE, result);
    }

    @Test(expected = IllegalStateException.class)
    public void testGetBytesUncheckedInvalidCharset() {
        StringUtils.getBytesUnchecked("test", "INVALID_CHARSET_NAME_12345");
    }

    @Test(expected = IllegalStateException.class)
    public void testNewStringInvalidCharset() {
        final byte[] bytes = new byte[]{0x61, 0x62, 0x63};
        StringUtils.newString(bytes, "INVALID_CHARSET_NAME_12345");
    }

    @Test
    public void testConstructor() {
        assertNotNull(new StringUtils());
    }
}
