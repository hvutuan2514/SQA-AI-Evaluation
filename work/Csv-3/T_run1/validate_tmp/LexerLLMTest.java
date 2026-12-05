package org.apache.commons.csv;

import static org.apache.commons.csv.Constants.BACKSPACE;
import static org.apache.commons.csv.Constants.CR;
import static org.apache.commons.csv.Constants.END_OF_STREAM;
import static org.apache.commons.csv.Constants.FF;
import static org.apache.commons.csv.Constants.LF;
import static org.apache.commons.csv.Constants.TAB;
import static org.apache.commons.csv.Constants.UNDEFINED;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.StringReader;
import org.junit.Test;

public class LexerLLMTest {

    private static class TestLexer extends Lexer {
        TestLexer(final CSVFormat format, final ExtendedBufferedReader in) {
            super(format, in);
        }

        @Override
        Token nextToken(final Token reusableToken) throws IOException {
            return reusableToken;
        }
    }

    private TestLexer createLexer(final String input, final CSVFormat format) {
        final ExtendedBufferedReader reader = new ExtendedBufferedReader(new StringReader(input));
        return new TestLexer(format, reader);
    }






    @Test
    public void testIsStartOfLine() {
        final TestLexer lexer = createLexer("", CSVFormat.DEFAULT);

        assertTrue(lexer.isStartOfLine(CR));
        assertTrue(lexer.isStartOfLine(LF));
        assertTrue(lexer.isStartOfLine(UNDEFINED));
        assertFalse(lexer.isStartOfLine('a'));
        assertFalse(lexer.isStartOfLine(' '));
        assertFalse(lexer.isStartOfLine(END_OF_STREAM));
    }

    @Test
    public void testIsEndOfFile() {
        final TestLexer lexer = createLexer("", CSVFormat.DEFAULT);

        assertTrue(lexer.isEndOfFile(END_OF_STREAM));
        assertFalse(lexer.isEndOfFile('\n'));
        assertFalse(lexer.isEndOfFile('0'));
        assertFalse(lexer.isEndOfFile(0));
    }

    @Test
    public void testTrimTrailingSpaces() {
        final TestLexer lexer = createLexer("", CSVFormat.DEFAULT);

        final StringBuilder sb = new StringBuilder("hello   \t  \r\n");
        lexer.trimTrailingSpaces(sb);
        assertEquals("hello", sb.toString());

        final StringBuilder emptySb = new StringBuilder("");
        lexer.trimTrailingSpaces(emptySb);
        assertEquals("", emptySb.toString());

        final StringBuilder allSpaces = new StringBuilder("   \t  ");
        lexer.trimTrailingSpaces(allSpaces);
        assertEquals("", allSpaces.toString());

        final StringBuilder noTrailing = new StringBuilder("no spaces");
        lexer.trimTrailingSpaces(noTrailing);
        assertEquals("no spaces", noTrailing.toString());

        final StringBuilder leadingOnly = new StringBuilder("   leading");
        lexer.trimTrailingSpaces(leadingOnly);
        assertEquals("   leading", leadingOnly.toString());
    }

    @Test
    public void testReadEndOfLine() throws IOException {
        // Test single LF
        TestLexer lexer = createLexer("abc", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(LF));
        assertEquals('a', lexer.in.read());

        // Test single CR followed by non-LF
        lexer = createLexer("abc", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(CR));
        assertEquals('a', lexer.in.read());

        // Test CR followed by LF: should consume the LF silently
        lexer = createLexer("\nabc", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(CR));
        assertEquals('a', lexer.in.read());

        // Test non-EOL character
        lexer = createLexer("abc", CSVFormat.DEFAULT);
        assertFalse(lexer.readEndOfLine('x'));
        assertEquals('a', lexer.in.read());
    }






    @Test
    public void testGetLineNumber() throws IOException {
        final TestLexer lexer = createLexer("line1\nline2\r\nline3", CSVFormat.DEFAULT);
        assertEquals(0, lexer.getLineNumber());

        while (lexer.in.read() != '\n') {
            // consume line 1
        }
        assertEquals(1, lexer.getLineNumber());
    }

}
