package org.apache.commons.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.io.StringReader;

import org.junit.Test;

public class ExtendedBufferedReaderLLMTest {

    private ExtendedBufferedReader createReader(String input) {
        return new ExtendedBufferedReader(new StringReader(input));
    }

    @Test
    public void testInitialState() {
        ExtendedBufferedReader reader = createReader("hello");
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testEmptyReader() throws IOException {
        ExtendedBufferedReader reader = createReader("");

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.lookAhead());
        assertNull(reader.readLine());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadSingleChars() throws IOException {
        ExtendedBufferedReader reader = createReader("ab");

        assertEquals('a', reader.read());
        assertEquals('a', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals('b', reader.read());
        assertEquals('b', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadSingleCharLineCountingCRLF() throws IOException {
        ExtendedBufferedReader reader = createReader("a\r\nb");

        assertEquals('a', reader.read());
        assertEquals(0, reader.getLineNumber());

        assertEquals('\r', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('\n', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('b', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(1, reader.getLineNumber());
    }

    @Test
    public void testReadSingleCharLineCountingLFOnly() throws IOException {
        ExtendedBufferedReader reader = createReader("a\nb\nc");

        assertEquals('a', reader.read());
        assertEquals(0, reader.getLineNumber());

        assertEquals('\n', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('b', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('\n', reader.read());
        assertEquals(2, reader.getLineNumber());

        assertEquals('c', reader.read());
        assertEquals(2, reader.getLineNumber());
    }

    @Test
    public void testReadSingleCharLineCountingCROnly() throws IOException {
        ExtendedBufferedReader reader = createReader("a\rb\rc");

        assertEquals('a', reader.read());
        assertEquals(0, reader.getLineNumber());

        assertEquals('\r', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('b', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('\r', reader.read());
        assertEquals(2, reader.getLineNumber());

        assertEquals('c', reader.read());
        assertEquals(2, reader.getLineNumber());
    }

    @Test
    public void testReadSingleCharConsecutiveCRLF() throws IOException {
        ExtendedBufferedReader reader = createReader("\r\r\n\n");

        assertEquals('\r', reader.read());
        assertEquals(1, reader.getLineNumber());

        assertEquals('\r', reader.read());
        assertEquals(2, reader.getLineNumber());

        assertEquals('\n', reader.read());
        assertEquals(2, reader.getLineNumber());

        assertEquals('\n', reader.read());
        assertEquals(3, reader.getLineNumber());
    }

    @Test
    public void testReadCharArrayZeroLength() throws IOException {
        ExtendedBufferedReader reader = createReader("hello");
        char[] buf = new char[5];

        int read = reader.read(buf, 0, 0);
        assertEquals(0, read);
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadCharArray() throws IOException {
        ExtendedBufferedReader reader = createReader("abcdef");
        char[] buf = new char[4];

        int len1 = reader.read(buf, 0, 4);
        assertEquals(4, len1);
        assertEquals("abcd", new String(buf, 0, len1));
        assertEquals('d', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        int len2 = reader.read(buf, 0, 4);
        assertEquals(2, len2);
        assertEquals("ef", new String(buf, 0, len2));
        assertEquals('f', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        int len3 = reader.read(buf, 0, 4);
        assertEquals(-1, len3);
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadCharArrayWithOffset() throws IOException {
        ExtendedBufferedReader reader = createReader("xyz");
        char[] buf = new char[5];

        int len = reader.read(buf, 2, 3);
        assertEquals(3, len);
        assertEquals('x', buf[2]);
        assertEquals('y', buf[3]);
        assertEquals('z', buf[4]);
        assertEquals('z', reader.readAgain());
    }

    @Test
    public void testReadCharArrayLineCountingCRLF() throws IOException {
        ExtendedBufferedReader reader = createReader("a\r\nb\r\n");
        char[] buf = new char[10];

        int len = reader.read(buf, 0, buf.length);
        assertEquals(6, len);
        assertEquals(2, reader.getLineNumber());
        assertEquals('\n', reader.readAgain());
    }

    @Test
    public void testReadCharArrayLineCountingLFOnly() throws IOException {
        ExtendedBufferedReader reader = createReader("a\nb\n");
        char[] buf = new char[10];

        int len = reader.read(buf, 0, buf.length);
        assertEquals(4, len);
        assertEquals(2, reader.getLineNumber());
        assertEquals('\n', reader.readAgain());
    }

    @Test
    public void testReadCharArrayLineCountingCROnly() throws IOException {
        ExtendedBufferedReader reader = createReader("a\rb\r");
        char[] buf = new char[10];

        int len = reader.read(buf, 0, buf.length);
        assertEquals(4, len);
        assertEquals(2, reader.getLineNumber());
        assertEquals('\r', reader.readAgain());
    }

    @Test
    public void testReadCharArrayCRLFSpanningAcrossReads() throws IOException {
        ExtendedBufferedReader reader = createReader("a\r\nb");
        char[] buf = new char[2];

        int len1 = reader.read(buf, 0, 2);
        assertEquals(2, len1);
        assertEquals("a\r", new String(buf, 0, len1));
        assertEquals(1, reader.getLineNumber());
        assertEquals('\r', reader.readAgain());

        int len2 = reader.read(buf, 0, 2);
        assertEquals(2, len2);
        assertEquals("\nb", new String(buf, 0, len2));
        assertEquals(1, reader.getLineNumber());
        assertEquals('b', reader.readAgain());
    }

    @Test
    public void testReadLineBasic() throws IOException {
        ExtendedBufferedReader reader = createReader("line1\r\nline2\nline3\rline4");

        assertEquals("line1", reader.readLine());
        assertEquals(1, reader.getLineNumber());
        assertEquals('1', reader.readAgain());

        assertEquals("line2", reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals('2', reader.readAgain());

        assertEquals("line3", reader.readLine());
        assertEquals(3, reader.getLineNumber());
        assertEquals('3', reader.readAgain());

        assertEquals("line4", reader.readLine());
        assertEquals(4, reader.getLineNumber());
        assertEquals('4', reader.readAgain());

        assertNull(reader.readLine());
        assertEquals(4, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadLineEmptyLines() throws IOException {
        ExtendedBufferedReader reader = createReader("\n\r\n");

        assertEquals("", reader.readLine());
        assertEquals(1, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());

        assertEquals("", reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());

        assertNull(reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadLineEmptyLinePreservesLastChar() throws IOException {
        ExtendedBufferedReader reader = createReader("a\n\n");

        assertEquals("a", reader.readLine());
        assertEquals('a', reader.readAgain());
        assertEquals(1, reader.getLineNumber());

        assertEquals("", reader.readLine());
        assertEquals('a', reader.readAgain());
        assertEquals(2, reader.getLineNumber());

        assertNull(reader.readLine());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testLookAhead() throws IOException {
        ExtendedBufferedReader reader = createReader("abc");

        assertEquals('a', reader.lookAhead());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals('a', reader.lookAhead());
        assertEquals('a', reader.read());
        assertEquals('a', reader.readAgain());

        assertEquals('b', reader.lookAhead());
        assertEquals('b', reader.read());
        assertEquals('c', reader.lookAhead());
        assertEquals('c', reader.read());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.lookAhead());
        assertEquals('c', reader.readAgain());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testLookAheadAtEOF() throws IOException {
        ExtendedBufferedReader reader = createReader("");

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.lookAhead());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testMixedReadAndLookAheadAndReadLine() throws IOException {
        ExtendedBufferedReader reader = createReader("foo\r\nbar\r\nbaz");

        assertEquals('f', reader.lookAhead());
        assertEquals('f', reader.read());
        assertEquals('f', reader.readAgain());

        String restOfLine = reader.readLine();
        assertEquals("oo", restOfLine);
        assertEquals('o', reader.readAgain());
        assertEquals(1, reader.getLineNumber());

        assertEquals('b', reader.lookAhead());
        assertEquals(1, reader.getLineNumber());

        char[] buf = new char[4];
        int len = reader.read(buf, 0, 4);
        assertEquals(4, len);
        assertEquals("bar\r", new String(buf, 0, len));
        assertEquals('\r', reader.readAgain());
        assertEquals(2, reader.getLineNumber());

        assertEquals("baz", reader.readLine());
        assertEquals(3, reader.getLineNumber());
        assertEquals('z', reader.readAgain());

        assertNull(reader.readLine());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadCharArrayEmptyStreamReturnsNegativeOne() throws IOException {
        ExtendedBufferedReader reader = createReader("");
        char[] buf = new char[10];

        int len = reader.read(buf, 0, 5);
        assertEquals(-1, len);
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }
}
