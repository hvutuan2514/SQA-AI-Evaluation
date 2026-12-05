package org.apache.commons.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class CSVPrinterLLMTest {

    private static class TrackingAppendable implements Appendable, Flushable, Closeable {
        private final StringBuilder sb = new StringBuilder();
        private boolean flushed = false;
        private boolean closed = false;

        public Appendable append(CharSequence csq) {
            sb.append(csq);
            return this;
        }

        public Appendable append(CharSequence csq, int start, int end) {
            sb.append(csq, start, end);
            return this;
        }

        public Appendable append(char c) {
            sb.append(c);
            return this;
        }

        public void flush() {
            flushed = true;
        }

        public void close() {
            closed = true;
        }

        public String toString() {
            return sb.toString();
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullOut() {
        new CSVPrinter(null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullFormat() {
        new CSVPrinter(new StringWriter(), null);
    }

    @Test
    public void testGetOut() {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        assertSame(sw, printer.getOut());
    }

    @Test
    public void testCloseAndFlushDelegation() throws IOException {
        TrackingAppendable out = new TrackingAppendable();
        CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT);

        assertFalse(out.flushed);
        printer.flush();
        assertTrue(out.flushed);

        assertFalse(out.closed);
        printer.close();
        assertTrue(out.closed);
    }

    @Test
    public void testCloseAndFlushNonCloseableNonFlushable() throws IOException {
        StringBuilder sb = new StringBuilder();
        CSVPrinter printer = new CSVPrinter(sb, CSVFormat.DEFAULT);
        // StringBuilder implements Appendable, but not Flushable or Closeable
        printer.flush();
        printer.close();
    }

    @Test
    public void testPrintRecordVarargs() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        printer.printRecord("a", "b", "c");
        assertEquals("a,b,c\r\n", sw.toString());
    }

    @Test
    public void testPrintRecordIterable() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        printer.printRecord(Arrays.asList("x", "y", "z"));
        assertEquals("x,y,z\r\n", sw.toString());
    }

    @Test
    public void testPrintEmptyRecord() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        printer.printRecord();
        assertEquals("\r\n", sw.toString());
    }

    @Test
    public void testPrintEmptyValues() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        // First empty token should be quoted under Quote.MINIMAL
        printer.print("");
        printer.print("");
        printer.println();
        assertEquals("\"\"," + "\r\n", sw.toString());
    }

    @Test
    public void testPrintNullValueDefaultFormat() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        // When nullString is null, null value becomes EMPTY ("").
        // First token being empty is quoted.
        printer.print(null);
        printer.print("val");
        printer.println();
        assertEquals("\"\",val\r\n", sw.toString());
    }

    @Test
    public void testPrintNullValueWithCustomNullString() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withNullString("NULL");
        CSVPrinter printer = new CSVPrinter(sw, format);
        printer.print(null);
        printer.print("val");
        printer.println();
        assertEquals("NULL,val\r\n", sw.toString());
    }

    @Test
    public void testQuoteMinimalLeadingAndTrailingChars() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);

        // Leading char < '0' or > 'z' on new record triggers quote
        // e.g., starts with space or special character
        printer.print("!exclaim");
        // Second value in record: leading char <= COMMENT ('#') triggers quote
        printer.print(" normal");
        // Value ending with char <= SP (' ') triggers quote
        printer.print("endspace ");
        printer.println();

        assertEquals("\"!exclaim\",\" normal\",\"endspace \"\r\n", sw.toString());
    }

    @Test
    public void testQuoteMinimalContainsDelimiterOrNewline() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);

        printer.print("a,b");
        printer.print("line\nbreak");
        printer.print("line\rbreak");
        printer.print("say \"hello\"");
        printer.println();

        assertEquals("\"a,b\",\"line\nbreak\",\"line\rbreak\",\"say \"\"hello\"\"\"\r\n", sw.toString());
    }

    @Test
    public void testQuotePolicyAll() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.ALL);
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printRecord("a", 123, "c");
        assertEquals("\"a\",\"123\",\"c\"\r\n", sw.toString());
    }

    @Test
    public void testQuotePolicyNonNumeric() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.NON_NUMERIC);
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printRecord("text", 42, 3.14, "moreText");
        assertEquals("\"text\",42,3.14,\"moreText\"\r\n", sw.toString());
    }

    @Test
    public void testQuotePolicyNoneWithEscape() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withQuotePolicy(Quote.NONE).withEscape('\\');
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("hello,world");
        printer.print("line1\nline2");
        printer.print("cr\rhere");
        printer.print("esc\\char");
        printer.println();

        assertEquals("hello\\,world,line1\\nline2,cr\\rhere,esc\\\\char\r\n", sw.toString());
    }

    @Test
    public void testPureEscapeFormatNoQuotes() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.newFormat(',').withEscape('\\').withRecordSeparator("\n");
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("a,b");
        printer.print("slash\\test");
        printer.println();

        assertEquals("a\\,b,slash\\\\test\n", sw.toString());
    }

    @Test
    public void testPrintCommentDisabled() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT; // commenting disabled by default
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printComment("This comment should not appear");
        assertEquals("", sw.toString());
    }

    @Test
    public void testPrintCommentSingleLine() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#');
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printComment("Single line comment");
        assertEquals("# Single line comment\r\n", sw.toString());
    }

    @Test
    public void testPrintCommentMultiLine() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#');
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printComment("Line1\nLine2\rLine3\r\nLine4");
        assertEquals("# Line1\r\n# Line2\r\n# Line3\r\n# Line4\r\n", sw.toString());
    }

    @Test
    public void testPrintCommentOnExistingRecordStartsNewLine() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withCommentStart('#');
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("data");
        printer.printComment("comment");
        assertEquals("data\r\n# comment\r\n", sw.toString());
    }

    @Test
    public void testPrintRecordsObjectArray() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);

        Object[] records = new Object[] {
            new Object[] { "r1c1", "r1c2" },
            Arrays.asList("r2c1", "r2c2"),
            "singleValue"
        };
        printer.printRecords(records);

        String expected = "r1c1,r1c2\r\n" +
                          "r2c1,r2c2\r\n" +
                          "singleValue\r\n";
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testPrintRecordsIterable() throws IOException {
        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);

        List<Object> records = new ArrayList<Object>();
        records.add(new Object[] { "a", "b" });
        records.add(Arrays.asList("c", "d"));
        records.add("single");

        printer.printRecords(records);

        String expected = "a,b\r\n" +
                          "c,d\r\n" +
                          "single\r\n";
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testPrintRecordsResultSet() throws SQLException, IOException {
        final List<String[]> rows = Arrays.asList(
            new String[] { "Alice", "30" },
            new String[] { "Bob", "25" }
        );

        InvocationHandler handler = new InvocationHandler() {
            private int cursor = -1;

            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                String name = method.getName();
                if ("getMetaData".equals(name)) {
                    return Proxy.newProxyInstance(
                        ResultSetMetaData.class.getClassLoader(),
                        new Class<?>[] { ResultSetMetaData.class },
                        new InvocationHandler() {
                            public Object invoke(Object proxy, Method m, Object[] a) {
                                if ("getColumnCount".equals(m.getName())) {
                                    return 2;
                                }
                                return null;
                            }
                        }
                    );
                } else if ("next".equals(name)) {
                    cursor++;
                    return cursor < rows.size();
                } else if ("getString".equals(name)) {
                    int colIndex = ((Integer) args[0]).intValue() - 1;
                    return rows.get(cursor)[colIndex];
                }
                return null;
            }
        };

        ResultSet rs = (ResultSet) Proxy.newProxyInstance(
            ResultSet.class.getClassLoader(),
            new Class<?>[] { ResultSet.class },
            handler
        );

        StringWriter sw = new StringWriter();
        CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT);
        printer.printRecords(rs);

        String expected = "Alice,30\r\nBob,25\r\n";
        assertEquals(expected, sw.toString());
    }

    @Test
    public void testNoRecordSeparator() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.withRecordSeparator((String) null);
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.printRecord("a", "b");
        printer.printRecord("c", "d");
        assertEquals("a,bc,d", sw.toString());
    }

    @Test
    public void testNoQuotingNoEscaping() throws IOException {
        StringWriter sw = new StringWriter();
        CSVFormat format = CSVFormat.newFormat(',').withRecordSeparator("\n");
        CSVPrinter printer = new CSVPrinter(sw, format);

        printer.print("a");
        printer.print("b,c");
        printer.println();

        assertEquals("a,b,c\n", sw.toString());
    }
}
