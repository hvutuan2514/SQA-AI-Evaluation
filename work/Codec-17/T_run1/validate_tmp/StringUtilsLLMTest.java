package org.apache.commons.codec.binary;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import org.apache.commons.codec.CharEncoding;
import org.junit.Test;

/**
 * Unit tests for {@link StringUtils}.
 */
public class StringUtilsLLMTest {

    private static final String TEST_STRING = "Hello World! \u00e9\u00e0\u00fc\u4e16\u754c";
    private static final String ASCII_STRING = "Hello World 123!";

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
        assertFalse(StringUtils.equals(null, new StringBuilder("abc")));
        assertFalse(StringUtils.equals(new StringBuilder("abc"), null));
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
        assertFalse(StringUtils.equals("abc", "ABC"));
        assertFalse(StringUtils.equals("abc", "abcd"));
        assertFalse(StringUtils.equals("abcd", "abc"));
        assertTrue(StringUtils.equals("", ""));
        assertFalse(StringUtils.equals("", "a"));
    }

    @Test
    public void testEqualsDifferentCharSequenceTypes() {
        final String str = "test";
        final StringBuilder sb = new StringBuilder("test");
        final StringBuffer sbuf = new StringBuffer("test");

        assertTrue(StringUtils.equals(str, sb));
        assertTrue(StringUtils.equals(sb, str));
        assertTrue(StringUtils.equals(sb, sbuf));
        assertTrue(StringUtils.equals(sbuf, sb));

        final StringBuilder sbDiff = new StringBuilder("Test");
        assertFalse(StringUtils.equals(str, sbDiff));
        assertFalse(StringUtils.equals(sbDiff, str));

        final StringBuilder sbLonger = new StringBuilder("testing");
        assertFalse(StringUtils.equals(str, sbLonger));
        assertFalse(StringUtils.equals(sbLonger, str));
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
        final ByteBuffer buffer = StringUtils.getByteBufferUtf8(TEST_STRING);
        assertNotNull(buffer);
        final byte[] expected = TEST_STRING.getBytes(StandardCharsets.UTF_8);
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
        final String text = "Test \u00e9\u00e8\u00f4";
        final byte[] bytes = StringUtils.getBytesIso8859_1(text);
        assertArrayEquals(text.getBytes(StandardCharsets.ISO_8859_1), bytes);
        assertEquals(text, StringUtils.newStringIso8859_1(bytes));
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
        final byte[] bytes = StringUtils.getBytesUsAscii(ASCII_STRING);
        assertArrayEquals(ASCII_STRING.getBytes(StandardCharsets.US_ASCII), bytes);
        assertEquals(ASCII_STRING, StringUtils.newStringUsAscii(bytes));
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
        final byte[] bytes = StringUtils.getBytesUtf8(TEST_STRING);
        assertArrayEquals(TEST_STRING.getBytes(StandardCharsets.UTF_8), bytes);
        assertEquals(TEST_STRING, StringUtils.newStringUtf8(bytes));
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
        final byte[] bytes = StringUtils.getBytesUtf16(TEST_STRING);
        assertArrayEquals(TEST_STRING.getBytes(StandardCharsets.UTF_16), bytes);
        assertEquals(TEST_STRING, StringUtils.newStringUtf16(bytes));
    }

    @Test
    public void testUtf16Empty() {
        final byte[] bytes = StringUtils.getBytesUtf16("");
        assertNotNull(bytes);
        // Note: UTF-16 may produce an empty array or just a BOM for an empty string,
        // but round-trip should produce an empty string.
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
        final byte[] bytes = StringUtils.getBytesUtf16Be(TEST_STRING);
        assertArrayEquals(TEST_STRING.getBytes(StandardCharsets.UTF_16BE), bytes);
        assertEquals(TEST_STRING, StringUtils.newStringUtf16Be(bytes));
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
        final byte[] bytes = StringUtils.getBytesUtf16Le(TEST_STRING);
        assertArrayEquals(TEST_STRING.getBytes(StandardCharsets.UTF_16LE), bytes);
        assertEquals(TEST_STRING, StringUtils.newStringUtf16Le(bytes));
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
        assertNull(StringUtils.getBytesUnchecked(null, CharEncoding.UTF_8));
    }

    @Test
    public void testNewStringUncheckedNull() {
        assertNull(StringUtils.newString(null, CharEncoding.UTF_8));
    }

    @Test
    public void testGetBytesUncheckedValid() {
        final byte[] bytes = StringUtils.getBytesUnchecked(TEST_STRING, "UTF-8");
        assertArrayEquals(TEST_STRING.getBytes(StandardCharsets.UTF_8), bytes);
        assertEquals(TEST_STRING, StringUtils.newString(bytes, "UTF-8"));
    }

    @Test
    public void testGetBytesUncheckedEmpty() {
        final byte[] bytes = StringUtils.getBytesUnchecked("", "UTF-8");
        assertNotNull(bytes);
        assertEquals(0, bytes.length);
        assertEquals("", StringUtils.newString(bytes, "UTF-8"));
    }

    @Test
    public void testGetBytesUncheckedUnsupportedEncoding() {
        try {
            StringUtils.getBytesUnchecked("test", "INVALID_CHARSET_NAME");
            fail("Expected IllegalStateException for invalid charset name");
        } catch (final IllegalStateException e) {
            assertTrue(e.getMessage().contains("INVALID_CHARSET_NAME"));
        }
    }

    @Test
    public void testNewStringUnsupportedEncoding() {
        try {
            StringUtils.newString(new byte[] { 'a', 'b', 'c' }, "INVALID_CHARSET_NAME");
            fail("Expected IllegalStateException for invalid charset name");
        } catch (final IllegalStateException e) {
            assertTrue(e.getMessage().contains("INVALID_CHARSET_NAME"));
        }
    }

    // ------------------------------------------------------------------------
    // Constructor instantiation test
    // ------------------------------------------------------------------------

    @Test
    public void testConstructor() {
        assertNotNull(new StringUtils());
    }
}
