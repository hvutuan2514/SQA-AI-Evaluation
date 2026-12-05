package org.apache.commons.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.StringWriter;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

/**
 * Unit tests for {@link CSVPrinter}.
 */
public class CSVPrinterLLMTest {

    private static final String RECORD_SEP = "\r\n";

    @Test
    public void testConstructorNullValidation() {
        try {
            new CSVPrinter(null, CSVFormat.DEFAULT);
            fail("Expected IllegalArgumentException for null Appendable");
        } catch (final IllegalArgumentException e) {
            // expected
        }

        try {
            new CSVPrinter(new StringWriter(), null);
            fail("Expected IllegalArgumentException for null CSVFormat");
        } catch (final IllegalArgumentException e) {
            // expected
        }
    }

    @Test
    public void testGetOut() {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        assertSame(sw, printer.getOut());
    }

    @Test
    public void testCloseAndFlushOnFlushableCloseable() throws IOException {
        class CustomAppendable implements Appendable, Closeable, Flushable {
            boolean closed = false;
            boolean flushed = false;

            @Override
            public Appendable append(final CharSequence csq) {
                return this;
            }

            @Override
            public Appendable append(final CharSequence csq, final int start, final int end) {
                return this;
            }

            @Override
            public Appendable append(final char c) {
                return this;
            }

            @Override
            public void flush() {
                flushed = true;
            }

            @Override
            public void close() {
                closed = true;
            }
        }

        final CustomAppendable out = new CustomAppendable();
        final CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT);

        assertFalse(out.flushed);
        printer.flush();
        assertTrue(out.flushed);

        assertFalse(out.closed);
        printer.close();
        assertTrue(out.closed);
    }

    @Test
    public void testCloseAndFlushOnNonFlushable() throws IOException {
        final StringBuilder sb = new StringBuilder();
        final CSVPrinter printer = new CSVPrinter(sb, CSVFormat.DEFAULT);
        printer.flush(); // Should do nothing and not throw exception
        printer.close(); // Should do nothing and not throw exception
    }

    @Test
    public void testPrintNullValueDefaultFormat() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));
        printer.print(null);
        printer.println();
        // Null with default format outputs quoted empty string if minimal and beginning of record
        assertEquals("\"\"" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintNullValueWithCustomNullString() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withNullString("NULL").withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);
        printer.print(null);
        printer.print("b");
        printer.println();
        assertEquals("NULL,b" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintMinimalQuoteSpecialChars() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        // Starts with char <= COMMENT ('#') e.g. ' ' or '!'
        printer.print("!hello");
        // Contains delimiter
        printer.print("a,b");
        // Contains quote
        printer.print("a\"b");
        // Contains LF and CR
        printer.print("a\nb");
        printer.print("a\rb");
        // Ends with char <= SP (' ')
        printer.print("hello ");
        printer.println();

        assertEquals("\"!hello\",\"a,b\",\"a\"\"b\",\"a\nb\",\"a\rb\",\"hello \"" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintQuotePolicyAll() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.ALL).withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("hello");
        printer.print(123);
        printer.println();

        assertEquals("\"hello\",\"123\"" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintQuotePolicyNonNumeric() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.NON_NUMERIC).withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("hello");
        printer.print(123);
        printer.print(45.67);
        printer.println();

        assertEquals("\"hello\",123,45.67" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintQuotePolicyNoneWithEscape() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.NONE).withEscape('\\').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("a,b");
        printer.print("line1\nline2\rline3");
        printer.print("backslash\\char");
        printer.println();

        assertEquals("a\\,b,line1\\nline2\\rline3,backslash\\\\char" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintEscapingWithoutQuotes() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.newFormat(',').withEscape('\\').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("normal");
        printer.print("a,b");
        printer.print("a\\b");
        printer.print("a\nb");
        printer.print("a\rb");
        printer.println();

        assertEquals("normal,a\\,b,a\\\\b,a\\nb,a\\rb" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintNoQuoteNoEscape() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.newFormat(',').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("hello");
        printer.print("world");
        printer.println();

        assertEquals("hello,world" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintRecordVarArgs() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        printer.printRecord("A", "B", "C");
        printer.printRecord("D", "E");

        assertEquals("A,B,C" + RECORD_SEP + "D,E" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintRecordIterable() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        final List<String> record = Arrays.asList("r1", "r2", "r3");
        printer.printRecord(record);

        assertEquals("r1,r2,r3" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintRecordsObjectArray() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        final Object[] values = new Object[] {
            new Object[] {"a1", "b1"},
            Arrays.asList("a2", "b2"),
            "singleValue"
        };
        printer.printRecords(values);

        assertEquals("a1,b1" + RECORD_SEP + "a2,b2" + RECORD_SEP + "singleValue" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintRecordsIterable() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        final List<Object> values = Arrays.asList(
            new Object[] {"row1_col1", "row1_col2"},
            Arrays.asList("row2_col1", "row2_col2"),
            "row3_single"
        );
        printer.printRecords(values);

        assertEquals("row1_col1,row1_col2" + RECORD_SEP + "row2_col1,row2_col2" + RECORD_SEP + "row3_single" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintCommentDisabled() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        printer.printComment("This should not be printed");
        assertEquals("", sw.toString());
    }

    @Test
    public void testPrintCommentEnabled() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printComment("Single line comment");
        assertEquals("# Single line comment" + RECORD_SEP, sw.toString());
    }

    @Test
    public void testPrintCommentMultiLine() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printComment("Line 1\r\nLine 2\nLine 3\rLine 4");
        final String expected = "# Line 1" + RECORD_SEP +
                                "# Line 2" + RECORD_SEP +
                                "# Line 3" + RECORD_SEP +
                                "# Line 4" + RECORD_SEP;
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testPrintCommentMidRecordForcesNewline() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#').withRecordSeparator(RECORD_SEP);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("val1");
        // Print comment when newRecord is false
        printer.printComment("Mid-record comment");
        printer.print("val2");
        printer.println();

        final String expected = "val1" + RECORD_SEP +
                                "# Mid-record comment" + RECORD_SEP +
                                "val2" + RECORD_SEP;
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testPrintlnWithNullRecordSeparator() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVFormat format = CSVFormat.DEFAULT.withRecordSeparator((String) null);
        final CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("a");
        printer.println();
        printer.print("b");

        // Null separator means nothing appended on println(), but newRecord is reset
        assertEquals("ab", sw.toString());
    }

    @Test
    public void testPrintRecordsResultSet() throws SQLException, IOException {
        final String[][] data = {
            {"c1_r1", "c2_r1"},
            {"c1_r2", "c2_r2"}
        };

        final ResultSetMetaData metaData = (ResultSetMetaData) Proxy.newProxyInstance(
            ResultSetMetaData.class.getClassLoader(),
            new Class<?>[] {ResultSetMetaData.class},
            new InvocationHandler() {
                @Override
                public Object invoke(final Object proxy, final Method method, final Object[] args) {
                    if ("getColumnCount".equals(method.getName())) {
                        return 2;
                    }
                    return null;
                }
            }
        );

        final ResultSet resultSet = (ResultSet) Proxy.newProxyInstance(
            ResultSet.class.getClassLoader(),
            new Class<?>[] {ResultSet.class},
            new InvocationHandler() {
                private int cursor = -1;

                @Override
                public Object invoke(final Object proxy, final Method method, final Object[] args) {
                    final String name = method.getName();
                    if ("getMetaData".equals(name)) {
                        return metaData;
                    } else if ("next".equals(name)) {
                        cursor++;
                        return cursor < data.length;
                    } else if ("getString".equals(name)) {
                        final int colIndex = (Integer) args[0];
                        return data[cursor][colIndex - 1];
                    }
                    return null;
                }
            }
        );

        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));
        printer.printRecords(resultSet);

        final String expected = "c1_r1,c2_r1" + RECORD_SEP + "c1_r2,c2_r2" + RECORD_SEP;
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testEmptyAndSingleTokensQuotingRules() throws IOException {
        final StringWriter sw = new StringWriter();
        final CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.withRecordSeparator(RECORD_SEP));

        // First token empty -> quoted
        printer.print("");
        // Second token empty on same line -> not quoted
        printer.print("");
        printer.println();

        assertEquals("\"\",", RECORD_SEP.equals(sw.toString().substring(3)) ? "\"\"," + RECORD_SEP : sw.toString());
    }
}
