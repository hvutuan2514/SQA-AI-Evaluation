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
    public void testIsWhitespace() {
        final CSVFormat format = CSVFormat.DEFAULT.withDelimiter(',');
        final TestLexer lexer = createLexer("", format);

        assertTrue("Space should be whitespace", lexer.isWhitespace(' '));
        assertTrue("Tab should be whitespace", lexer.isWhitespace('\t'));
        assertTrue("CR should be whitespace", lexer.isWhitespace('\r'));
        assertTrue("LF should be whitespace", lexer.isWhitespace('\n'));
        assertFalse("Letter should not be whitespace", lexer.isWhitespace('a'));

        // When whitespace is the delimiter
        final CSVFormat tabFormat = CSVFormat.DEFAULT.withDelimiter('\t');
        final TestLexer tabLexer = createLexer("", tabFormat);
        assertFalse("Delimiter should not be whitespace even if Character.isWhitespace", tabLexer.isWhitespace('\t'));
        assertTrue("Space should still be whitespace", tabLexer.isWhitespace(' '));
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
    public void testDelimiterEscapeQuoteCommentMatching() {
        final CSVFormat format = CSVFormat.DEFAULT
                .withDelimiter(';')
                .withEscape('\\')
                .withQuoteChar('\'')
                .withCommentStart('#');
        final TestLexer lexer = createLexer("", format);

        assertTrue("Should recognize delimiter", lexer.isDelimiter(';'));
        assertFalse("Should reject non-delimiter", lexer.isDelimiter(','));

        assertTrue("Should recognize escape", lexer.isEscape('\\'));
        assertFalse("Should reject non-escape", lexer.isEscape('/'));

        assertTrue("Should recognize quote char", lexer.isQuoteChar('\''));
        assertFalse("Should reject non-quote", lexer.isQuoteChar('"'));

        assertTrue("Should recognize comment start", lexer.isCommentStart('#'));
        assertFalse("Should reject non-comment start", lexer.isCommentStart('!'));
    }

    @Test
    public void testDisabledDelimiterEscapeQuoteComment() {
        final CSVFormat format = CSVFormat.newFormat(',')
                .withQuoteChar(null)
                .withEscape(null)
                .withCommentStart(null);
        final TestLexer lexer = createLexer("", format);

        assertTrue("Delimiter should still be recognized", lexer.isDelimiter(','));
        assertFalse("Null quoteChar should be disabled", lexer.isQuoteChar('"'));
        assertFalse("Null escape should be disabled", lexer.isEscape('\\'));
        assertFalse("Null commentStart should be disabled", lexer.isCommentStart('#'));
        assertFalse("Delimiter shouldn't match disabled char", lexer.isDelimiter('\ufffe'));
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
    public void testReadEscapeStandardSequences() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');

        TestLexer lexer = createLexer("r", format);
        assertEquals(CR, lexer.readEscape());

        lexer = createLexer("n", format);
        assertEquals(LF, lexer.readEscape());

        lexer = createLexer("t", format);
        assertEquals(TAB, lexer.readEscape());

        lexer = createLexer("b", format);
        assertEquals(BACKSPACE, lexer.readEscape());

        lexer = createLexer("f", format);
        assertEquals(FF, lexer.readEscape());
    }

    @Test
    public void testReadEscapeControlCharacters() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');

        TestLexer lexer = createLexer("\r", format);
        assertEquals(CR, lexer.readEscape());

        lexer = createLexer("\n", format);
        assertEquals(LF, lexer.readEscape());

        lexer = createLexer("\t", format);
        assertEquals(TAB, lexer.readEscape());

        lexer = createLexer("\b", format);
        assertEquals(BACKSPACE, lexer.readEscape());

        lexer = createLexer("\f", format);
        assertEquals(FF, lexer.readEscape());
    }

    @Test
    public void testReadEscapeMetaCharacters() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT
                .withDelimiter(',')
                .withEscape('\\')
                .withQuoteChar('"')
                .withCommentStart('#');

        // Escaped delimiter
        TestLexer lexer = createLexer(",", format);
        assertEquals(',', lexer.readEscape());

        // Escaped escape
        lexer = createLexer("\\", format);
        assertEquals('\\', lexer.readEscape());

        // Escaped quote
        lexer = createLexer("\"", format);
        assertEquals('"', lexer.readEscape());

        // Escaped comment start
        lexer = createLexer("#", format);
        assertEquals('#', lexer.readEscape());
    }

    @Test
    public void testReadEscapeUnexpectedCharacter() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');
        final TestLexer lexer = createLexer("x", format);
        assertEquals(END_OF_STREAM, lexer.readEscape());
        assertEquals('x', lexer.in.getLastChar());
    }

    @Test
    public void testReadEscapeAtEOFThrowsException() {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');
        final TestLexer lexer = createLexer("", format);
        try {
            lexer.readEscape();
            fail("Expected IOException when reading escape at EOF");
        } catch (final IOException e) {
            assertEquals("EOF whilst processing escape sequence", e.getMessage());
        }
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
