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
    public void testIsDelimiter() {
        final CSVFormat format = CSVFormat.DEFAULT.withDelimiter(';');
        final TestLexer lexer = createLexer("", format);

        assertTrue(lexer.isDelimiter(';'));
        assertFalse(lexer.isDelimiter(','));
        assertFalse(lexer.isDelimiter('a'));
        assertFalse(lexer.isDelimiter(END_OF_STREAM));
    }

    @Test
    public void testIsEscape() {
        final CSVFormat formatWithEscape = CSVFormat.DEFAULT.withEscape('\\');
        final TestLexer lexerWithEscape = createLexer("", formatWithEscape);

        assertTrue(lexerWithEscape.isEscape('\\'));
        assertFalse(lexerWithEscape.isEscape('/'));

        final CSVFormat formatNoEscape = CSVFormat.DEFAULT.withEscape(null);
        final TestLexer lexerNoEscape = createLexer("", formatNoEscape);

        assertFalse(lexerNoEscape.isEscape('\\'));
        assertFalse(lexerNoEscape.isEscape(END_OF_STREAM));
        // '\ufffe' is mapped when null, but caller shouldn't match normal characters
        assertTrue(lexerNoEscape.isEscape('\ufffe'));
    }

    @Test
    public void testIsQuoteChar() {
        final CSVFormat formatWithQuote = CSVFormat.DEFAULT.withQuoteChar('\'');
        final TestLexer lexerWithQuote = createLexer("", formatWithQuote);

        assertTrue(lexerWithQuote.isQuoteChar('\''));
        assertFalse(lexerWithQuote.isQuoteChar('"'));

        final CSVFormat formatNoQuote = CSVFormat.DEFAULT.withQuoteChar(null);
        final TestLexer lexerNoQuote = createLexer("", formatNoQuote);

        assertFalse(lexerNoQuote.isQuoteChar('"'));
        assertFalse(lexerNoQuote.isQuoteChar('\''));
        assertTrue(lexerNoQuote.isQuoteChar('\ufffe'));
    }

    @Test
    public void testIsCommentStart() {
        final CSVFormat formatWithComment = CSVFormat.DEFAULT.withCommentStart('#');
        final TestLexer lexerWithComment = createLexer("", formatWithComment);

        assertTrue(lexerWithComment.isCommentStart('#'));
        assertFalse(lexerWithComment.isCommentStart(';'));

        final CSVFormat formatNoComment = CSVFormat.DEFAULT.withCommentStart(null);
        final TestLexer lexerNoComment = createLexer("", formatNoComment);

        assertFalse(lexerNoComment.isCommentStart('#'));
        assertTrue(lexerNoComment.isCommentStart('\ufffe'));
    }

    @Test
    public void testIsWhitespace() {
        final CSVFormat format = CSVFormat.DEFAULT.withDelimiter(',');
        final TestLexer lexer = createLexer("", format);

        assertTrue(lexer.isWhitespace(' '));
        assertTrue(lexer.isWhitespace('\t'));
        assertTrue(lexer.isWhitespace('\n'));
        assertTrue(lexer.isWhitespace('\r'));
        assertTrue(lexer.isWhitespace('\f'));
        assertFalse(lexer.isWhitespace('a'));
        assertFalse(lexer.isWhitespace(','));

        // If delimiter is itself a whitespace character, it should not be considered whitespace
        final CSVFormat tabFormat = CSVFormat.DEFAULT.withDelimiter('\t');
        final TestLexer tabLexer = createLexer("", tabFormat);
        assertFalse(tabLexer.isWhitespace('\t'));
        assertTrue(tabLexer.isWhitespace(' '));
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
    public void testReadEscapeStandardCharacters() throws IOException {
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
    public void testReadEscapeLiteralControlChars() throws IOException {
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

        TestLexer lexer = createLexer(",", format);
        assertEquals(',', lexer.readEscape());

        lexer = createLexer("\\", format);
        assertEquals('\\', lexer.readEscape());

        lexer = createLexer("\"", format);
        assertEquals('"', lexer.readEscape());

        lexer = createLexer("#", format);
        assertEquals('#', lexer.readEscape());
    }

    @Test
    public void testReadEscapeUnexpectedCharacter() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');
        final TestLexer lexer = createLexer("xyz", format);

        // 'x' is not a standard escape nor meta char -> returns END_OF_STREAM (-1)
        assertEquals(END_OF_STREAM, lexer.readEscape());
        assertEquals('x', lexer.in.getLastChar());
    }

    @Test
    public void testReadEscapeAtEOFThrowsException() {
        final CSVFormat format = CSVFormat.DEFAULT.withEscape('\\');
        final TestLexer lexer = createLexer("", format);

        try {
            lexer.readEscape();
            fail("Expected IOException when escape is at EOF");
        } catch (final IOException e) {
            assertTrue(e.getMessage().contains("EOF whilst processing escape sequence"));
        }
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

    @Test
    public void testLexerFormatConfiguration() {
        final CSVFormat format = CSVFormat.DEFAULT
                .withIgnoreSurroundingSpaces(true)
                .withIgnoreEmptyLines(false);
        final TestLexer lexer = createLexer("", format);

        assertTrue(lexer.ignoreSurroundingSpaces);
        assertFalse(lexer.ignoreEmptyLines);
        assertEquals(format, lexer.format);
    }
}
