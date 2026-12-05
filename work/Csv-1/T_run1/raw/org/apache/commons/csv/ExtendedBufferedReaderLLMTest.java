package org.apache.commons.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.io.StringReader;
import org.junit.Test;

public class ExtendedBufferedReaderLLMTest {

    private ExtendedBufferedReader create(String input) {
        return new ExtendedBufferedReader(new StringReader(input));
    }

    @Test
    public void testInitialState() {
        ExtendedBufferedReader reader = create("test");
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadSingleCharacters() throws IOException {
        ExtendedBufferedReader reader = create("abc");

        assertEquals('a', reader.read());
        assertEquals('a', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals('b', reader.read());
        assertEquals('b', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals('c', reader.read());
        assertEquals('c', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadEmptyString() throws IOException {
        ExtendedBufferedReader reader = create("");
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testReadLineCountsWithSingleCharRead() throws IOException {
        // LF only
        ExtendedBufferedReader readerLF = create("a\nb\n");
        assertEquals('a', readerLF.read());
        assertEquals(0, readerLF.getLineNumber());
        assertEquals('\n', readerLF.read());
        assertEquals(1, readerLF.getLineNumber());
        assertEquals('b', readerLF.read());
        assertEquals(1, readerLF.getLineNumber());
        assertEquals('\n', readerLF.read());
        assertEquals(2, readerLF.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, readerLF.read());
        assertEquals(2, readerLF.getLineNumber());

        // CR only
        ExtendedBufferedReader readerCR = create("a\rb\r");
        assertEquals('a', readerCR.read());
        assertEquals(0, readerCR.getLineNumber());
        assertEquals('\r', readerCR.read());
        assertEquals(1, readerCR.getLineNumber());
        assertEquals('b', readerCR.read());
        assertEquals(1, readerCR.getLineNumber());
        assertEquals('\r', readerCR.read());
        assertEquals(2, readerCR.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, readerCR.read());
        assertEquals(2, readerCR.getLineNumber());

        // CRLF together should only increment line count once per newline
        ExtendedBufferedReader readerCRLF = create("a\r\nb\r\n");
        assertEquals('a', readerCRLF.read());
        assertEquals(0, readerCRLF.getLineNumber());
        assertEquals('\r', readerCRLF.read());
        assertEquals(1, readerCRLF.getLineNumber());
        assertEquals('\n', readerCRLF.read());
        assertEquals(1, readerCRLF.getLineNumber());
        assertEquals('b', readerCRLF.read());
        assertEquals(1, readerCRLF.getLineNumber());
        assertEquals('\r', readerCRLF.read());
        assertEquals(2, readerCRLF.getLineNumber());
        assertEquals('\n', readerCRLF.read());
        assertEquals(2, readerCRLF.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, readerCRLF.read());
        assertEquals(2, readerCRLF.getLineNumber());

        // LFCR (inverted order) increments for both
        ExtendedBufferedReader readerLFCR = create("a\n\rb");
        assertEquals('a', readerLFCR.read());
        assertEquals(0, readerLFCR.getLineNumber());
        assertEquals('\n', readerLFCR.read());
        assertEquals(1, readerLFCR.getLineNumber());
        assertEquals('\r', readerLFCR.read());
        assertEquals(2, readerLFCR.getLineNumber());
        assertEquals('b', readerLFCR.read());
        assertEquals(2, readerLFCR.getLineNumber());
    }

    @Test
    public void testReadCharArrayZeroLength() throws IOException {
        ExtendedBufferedReader reader = create("abc");
        char[] buf = new char[5];
        int readCount = reader.read(buf, 0, 0);

        assertEquals(0, readCount);
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        // Subsequent read should still start from 'a'
        assertEquals('a', reader.read());
    }

    @Test
    public void testReadCharArrayNormal() throws IOException {
        ExtendedBufferedReader reader = create("hello world\r\nnext line");
        char[] buf = new char[10];

        int readCount = reader.read(buf, 0, 5);
        assertEquals(5, readCount);
        assertEquals("hello", new String(buf, 0, 5));
        assertEquals('o', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        readCount = reader.read(buf, 2, 8);
        assertEquals(8, readCount);
        assertEquals(" world\r\n", new String(buf, 2, 8));
        assertEquals('\n', reader.readAgain());
        assertEquals(1, reader.getLineNumber());
    }

    @Test
    public void testReadCharArrayAtEof() throws IOException {
        ExtendedBufferedReader reader = create("a");
        char[] buf = new char[5];

        int readCount = reader.read(buf, 0, 1);
        assertEquals(1, readCount);
        assertEquals('a', reader.readAgain());

        readCount = reader.read(buf, 0, 1);
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, readCount);
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadCharArraySplitCrlf() throws IOException {
        // Test when '\r' is the last char of one buffer read and '\n' is the first of the next
        ExtendedBufferedReader reader = create("foo\r\nbar");
        char[] buf = new char[4];

        int readCount1 = reader.read(buf, 0, 4); // reads "foo\r"
        assertEquals(4, readCount1);
        assertEquals("foo\r", new String(buf, 0, 4));
        assertEquals('\r', reader.readAgain());
        assertEquals(1, reader.getLineNumber());

        int readCount2 = reader.read(buf, 0, 4); // reads "\nbar"
        assertEquals(4, readCount2);
        assertEquals("\nbar", new String(buf, 0, 4));
        assertEquals('r', reader.readAgain());
        // Line number should not increase for '\n' because preceding char was '\r'
        assertEquals(1, reader.getLineNumber());
    }

    @Test
    public void testReadCharArrayMultipleLineFeeds() throws IOException {
        ExtendedBufferedReader reader = create("\r\r\n\n\r");
        char[] buf = new char[10];
        int count = reader.read(buf, 0, 10);

        assertEquals(5, count);
        // Line increments:
        // index 0: '\r' -> 1
        // index 1: '\r' -> 2
        // index 2: '\n' (preceded by '\r') -> no increment (2)
        // index 3: '\n' (preceded by '\n') -> 3
        // index 4: '\r' -> 4
        assertEquals(4, reader.getLineNumber());
        assertEquals('\r', reader.readAgain());
    }

    @Test
    public void testReadLine() throws IOException {
        ExtendedBufferedReader reader = create("line1\r\nline2\nline3\rline4");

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
        ExtendedBufferedReader reader = create("\n\r\n");

        // First line is empty string
        assertEquals("", reader.readLine());
        assertEquals(1, reader.getLineNumber());
        // For empty line, lastChar is not overwritten by line.charAt(...)
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());

        // Second line is empty string
        assertEquals("", reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());

        assertNull(reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }

    @Test
    public void testReadLineOnEmptyInput() throws IOException {
        ExtendedBufferedReader reader = create("");
        assertNull(reader.readLine());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(0, reader.getLineNumber());
    }

    @Test
    public void testLookAhead() throws IOException {
        ExtendedBufferedReader reader = create("abc");

        // Peeking should not advance the reader or change lastChar / lineCounter
        assertEquals('a', reader.lookAhead());
        assertEquals(ExtendedBufferedReader.UNDEFINED, reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        assertEquals('a', reader.lookAhead());
        assertEquals('a', reader.read());
        assertEquals('a', reader.readAgain());

        assertEquals('b', reader.lookAhead());
        assertEquals('a', reader.readAgain());

        assertEquals('b', reader.read());
        assertEquals('c', reader.read());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.lookAhead());
        assertEquals('c', reader.readAgain());

        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.read());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.lookAhead());
    }

    @Test
    public void testMixOfReadAndReadLine() throws IOException {
        ExtendedBufferedReader reader = create("foo\r\nbar\r\nbaz");

        assertEquals('f', reader.read());
        assertEquals('o', reader.read());
        assertEquals('o', reader.readAgain());
        assertEquals(0, reader.getLineNumber());

        // readLine() reads the remainder of the first line ("o\r\n" -> "o")
        assertEquals("o", reader.readLine());
        assertEquals(1, reader.getLineNumber());
        assertEquals('o', reader.readAgain());

        assertEquals("bar", reader.readLine());
        assertEquals(2, reader.getLineNumber());
        assertEquals('r', reader.readAgain());

        assertEquals("baz", reader.readLine());
        assertEquals(3, reader.getLineNumber());
        assertEquals('z', reader.readAgain());

        assertNull(reader.readLine());
        assertEquals(ExtendedBufferedReader.END_OF_STREAM, reader.readAgain());
    }
}
