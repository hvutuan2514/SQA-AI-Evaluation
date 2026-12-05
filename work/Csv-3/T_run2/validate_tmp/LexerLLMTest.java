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

/**
 * Unit tests for {@link Lexer}.
 */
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

        assertTrue("LF should be start of line", lexer.isStartOfLine(LF));
        assertTrue("CR should be start of line", lexer.isStartOfLine(CR));
        assertTrue("UNDEFINED should be start of line", lexer.isStartOfLine(UNDEFINED));
        assertFalse("Space should not be start of line", lexer.isStartOfLine(' '));
        assertFalse("Normal char should not be start of line", lexer.isStartOfLine('a'));
        assertFalse("EOF should not be start of line", lexer.isStartOfLine(END_OF_STREAM));
    }

    @Test
    public void testIsEndOfFile() {
        final TestLexer lexer = createLexer("", CSVFormat.DEFAULT);

        assertTrue("END_OF_STREAM should be EOF", lexer.isEndOfFile(END_OF_STREAM));
        assertFalse("Char should not be EOF", lexer.isEndOfFile('a'));
        assertFalse("CR should not be EOF", lexer.isEndOfFile(CR));
        assertFalse("LF should not be EOF", lexer.isEndOfFile(LF));
    }



    @Test
    public void testTrimTrailingSpaces() {
        final TestLexer lexer = createLexer("", CSVFormat.DEFAULT);

        final StringBuilder sb = new StringBuilder("hello   \t \r \n ");
        lexer.trimTrailingSpaces(sb);
        assertEquals("hello", sb.toString());

        sb.setLength(0);
        sb.append("no-spaces");
        lexer.trimTrailingSpaces(sb);
        assertEquals("no-spaces", sb.toString());

        sb.setLength(0);
        sb.append("   \t  ");
        lexer.trimTrailingSpaces(sb);
        assertEquals("", sb.toString());

        sb.setLength(0);
        lexer.trimTrailingSpaces(sb);
        assertEquals("", sb.toString());
    }

    @Test
    public void testReadEndOfLine() throws IOException {
        // Test single LF
        TestLexer lexer = createLexer("", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(LF));

        // Test CR followed by non-LF
        lexer = createLexer("a", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(CR));
        assertEquals('a', lexer.in.lookAhead());

        // Test CR followed by LF (CRLF)
        lexer = createLexer("\n", CSVFormat.DEFAULT);
        assertTrue(lexer.readEndOfLine(CR));
        assertEquals(END_OF_STREAM, lexer.in.lookAhead());

        // Test regular character
        lexer = createLexer("abc", CSVFormat.DEFAULT);
        assertFalse(lexer.readEndOfLine('a'));
    }






    @Test
    public void testGetLineNumber() throws IOException {
        final TestLexer lexer = createLexer("a\r\nb\nc\rd", CSVFormat.DEFAULT);
        assertEquals(0, lexer.getLineNumber());

        lexer.in.readLine();
        assertEquals(1, lexer.getLineNumber());

        lexer.in.readLine();
        assertEquals(2, lexer.getLineNumber());

        lexer.in.readLine();
        assertEquals(3, lexer.getLineNumber());
    }
}
