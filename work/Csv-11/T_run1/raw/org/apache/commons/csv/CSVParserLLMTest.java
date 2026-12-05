package org.apache.commons.csv;

import org.junit.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.StringReader;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CSVParserLLMTest {

    @Test
    public void testParseStringNormal() throws IOException {
        final String csv = "a,b,c\n1,2,3";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);

        final List<CSVRecord> records = parser.getRecords();
        assertEquals(2, records.size());

        assertEquals("a", records.get(0).get(0));
        assertEquals("b", records.get(0).get(1));
        assertEquals("c", records.get(0).get(2));

        assertEquals("1", records.get(1).get(0));
        assertEquals("2", records.get(1).get(1));
        assertEquals("3", records.get(1).get(2));

        parser.close();
    }

    @Test
    public void testParseFile() throws IOException {
        final File tempFile = File.createTempFile("csv_test", ".csv");
        tempFile.deleteOnExit();

        final OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(tempFile), StandardCharsets.UTF_8);
        writer.write("x,y\n4,5\n");
        writer.close();

        final CSVParser parser = CSVParser.parse(tempFile, StandardCharsets.UTF_8, CSVFormat.DEFAULT);
        final List<CSVRecord> records = parser.getRecords();
        assertEquals(2, records.size());
        assertEquals("x", records.get(0).get(0));
        assertEquals("y", records.get(0).get(1));
        assertEquals("4", records.get(1).get(0));
        assertEquals("5", records.get(1).get(1));

        parser.close();
    }

    @Test
    public void testParseURL() throws IOException {
        final File tempFile = File.createTempFile("csv_url_test", ".csv");
        tempFile.deleteOnExit();

        final OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(tempFile), StandardCharsets.UTF_8);
        writer.write("val1,val2\n");
        writer.close();

        final URL url = tempFile.toURI().toURL();
        final CSVParser parser = CSVParser.parse(url, StandardCharsets.UTF_8, CSVFormat.DEFAULT);
        final List<CSVRecord> records = parser.getRecords();
        assertEquals(1, records.size());
        assertEquals("val1", records.get(0).get(0));
        assertEquals("val2", records.get(0).get(1));

        parser.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseStringNullString() throws IOException {
        CSVParser.parse((String) null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseStringNullFormat() throws IOException {
        CSVParser.parse("a,b", null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseFileNullFile() throws IOException {
        CSVParser.parse((File) null, StandardCharsets.UTF_8, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseFileNullFormat() throws IOException {
        final File tempFile = File.createTempFile("csv_test", ".csv");
        tempFile.deleteOnExit();
        CSVParser.parse(tempFile, StandardCharsets.UTF_8, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullURL() throws IOException {
        CSVParser.parse((URL) null, StandardCharsets.UTF_8, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullCharset() throws IOException {
        final URL url = new URL("file://dummy");
        CSVParser.parse(url, null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullFormat() throws IOException {
        final URL url = new URL("file://dummy");
        CSVParser.parse(url, StandardCharsets.UTF_8, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullReader() throws IOException {
        new CSVParser(null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullFormat() throws IOException {
        new CSVParser(new StringReader(""), null);
    }

    @Test
    public void testEmptyInput() throws IOException {
        final CSVParser parser = CSVParser.parse("", CSVFormat.DEFAULT);
        assertNull(parser.nextRecord());
        assertTrue(parser.getRecords().isEmpty());
        assertEquals(0, parser.getRecordNumber());
        parser.close();
    }

    @Test
    public void testRecordNumberAndLineNumberTracking() throws IOException {
        final String csv = "a,b\n\"multi\nline\",c\n1,2";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);

        assertEquals(0, parser.getRecordNumber());
        final CSVRecord rec1 = parser.nextRecord();
        assertNotNull(rec1);
        assertEquals(1, parser.getRecordNumber());
        assertEquals(1, rec1.getRecordNumber());

        final CSVRecord rec2 = parser.nextRecord();
        assertNotNull(rec2);
        assertEquals(2, parser.getRecordNumber());
        assertEquals(2, rec2.getRecordNumber());
        assertEquals("multi\nline", rec2.get(0));
        assertEquals("c", rec2.get(1));

        final CSVRecord rec3 = parser.nextRecord();
        assertNotNull(rec3);
        assertEquals(3, parser.getRecordNumber());
        assertEquals(3, rec3.getRecordNumber());

        assertNull(parser.nextRecord());
        assertEquals(3, parser.getRecordNumber());

        parser.close();
    }

    @Test
    public void testGetRecordsWithCustomCollection() throws IOException {
        final String csv = "1,2\n3,4";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);
        final List<CSVRecord> customList = new ArrayList<CSVRecord>();

        final List<CSVRecord> result = parser.getRecords(customList);
        assertTrue(result == customList);
        assertEquals(2, result.size());
        assertEquals("1", result.get(0).get(0));
        assertEquals("3", result.get(1).get(0));

        parser.close();
    }

    @Test
    public void testNullStringReplacement() throws IOException {
        final String csv = "a,NULL,c\nnull,b,";
        final CSVFormat format = CSVFormat.DEFAULT.withNullString("NULL");
        final CSVParser parser = CSVParser.parse(csv, format);

        final CSVRecord r1 = parser.nextRecord();
        assertEquals("a", r1.get(0));
        assertNull(r1.get(1));
        assertEquals("c", r1.get(2));

        final CSVRecord r2 = parser.nextRecord();
        // Case-insensitive match check: "null".equalsIgnoreCase("NULL") is true
        assertNull(r2.get(0));
        assertEquals("b", r2.get(1));
        assertEquals("", r2.get(2));

        parser.close();
    }

    @Test
    public void testHeaderProvidedInFormatWithoutSkip() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("Col1", "Col2");
        final CSVParser parser = CSVParser.parse("val1,val2", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(2, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("Col1"));
        assertEquals(Integer.valueOf(1), headerMap.get("Col2"));

        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertEquals("val1", record.get("Col1"));
        assertEquals("val2", record.get("Col2"));

        parser.close();
    }

    @Test
    public void testHeaderProvidedInFormatWithSkipHeaderRecord() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("Col1", "Col2").withSkipHeaderRecord(true);
        final CSVParser parser = CSVParser.parse("h1,h2\nval1,val2", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(Integer.valueOf(0), headerMap.get("Col1"));
        assertEquals(Integer.valueOf(1), headerMap.get("Col2"));

        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertEquals("val1", record.get("Col1"));
        assertEquals("val2", record.get("Col2"));
        // Record number should be 2 because the header row was parsed as record 1
        assertEquals(2, record.getRecordNumber());

        parser.close();
    }

    @Test
    public void testHeaderReadFromFirstLine() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader();
        final CSVParser parser = CSVParser.parse("h1,h2\nv1,v2", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(2, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("h1"));
        assertEquals(Integer.valueOf(1), headerMap.get("h2"));

        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertEquals("v1", record.get("h1"));
        assertEquals("v2", record.get("h2"));
        // Header line counts as record 1, so the next is record 2
        assertEquals(2, record.getRecordNumber());

        parser.close();
    }

    @Test
    public void testHeaderReadFromEmptyFirstLine() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader();
        final CSVParser parser = CSVParser.parse("", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertTrue(headerMap.isEmpty());
        assertNull(parser.nextRecord());

        parser.close();
    }

    @Test
    public void testHeaderMapIsACopy() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "B");
        final CSVParser parser = CSVParser.parse("1,2", format);

        final Map<String, Integer> headerMap1 = parser.getHeaderMap();
        final Map<String, Integer> headerMap2 = parser.getHeaderMap();
        assertNotNull(headerMap1);
        assertNotNull(headerMap2);
        assertTrue(headerMap1 != headerMap2);

        headerMap1.put("C", 2);
        assertFalse(parser.getHeaderMap().containsKey("C"));

        parser.close();
    }

    @Test
    public void testNoHeaderMapReturnsNull() throws IOException {
        final CSVParser parser = CSVParser.parse("1,2", CSVFormat.DEFAULT);
        assertNull(parser.getHeaderMap());
        parser.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDuplicateHeaderThrowsException() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "B", "A");
        CSVParser.parse("1,2,3", format);
    }

    @Test
    public void testDuplicateEmptyHeadersWithIgnoreEmptyHeaders() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "", " ").withIgnoreEmptyHeaders(true);
        final CSVParser parser = CSVParser.parse("1,2,3", format);
        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(2, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("A"));
        assertEquals(Integer.valueOf(2), headerMap.get(" "));
        parser.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDuplicateEmptyHeadersWithoutIgnoreEmptyHeaders() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "", "").withIgnoreEmptyHeaders(false);
        CSVParser.parse("1,2,3", format);
    }

    @Test
    public void testIterator() throws IOException {
        final CSVParser parser = CSVParser.parse("a\nb\nc", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> iter = parser.iterator();

        assertTrue(iter.hasNext());
        assertTrue(iter.hasNext()); // multiple calls shouldn't advance
        assertEquals("a", iter.next().get(0));

        assertEquals("b", iter.next().get(0)); // calling next without hasNext
        assertTrue(iter.hasNext());
        assertEquals("c", iter.next().get(0));

        assertFalse(iter.hasNext());
        try {
            iter.next();
            fail("Expected NoSuchElementException");
        } catch (final NoSuchElementException e) {
            // expected
        }

        parser.close();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testIteratorRemoveThrowsException() throws IOException {
        final CSVParser parser = CSVParser.parse("a", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> iter = parser.iterator();
        iter.remove();
    }

    @Test
    public void testIteratorWhenClosed() throws IOException {
        final CSVParser parser = CSVParser.parse("a\nb", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> iter = parser.iterator();
        parser.close();

        assertTrue(parser.isClosed());
        assertFalse(iter.hasNext());
        try {
            iter.next();
            fail("Expected NoSuchElementException when calling next() on closed parser");
        } catch (final NoSuchElementException e) {
            assertEquals("CSVParser has been closed", e.getMessage());
        }
    }

    @Test
    public void testClose() throws IOException {
        final CSVParser parser = CSVParser.parse("a,b,c", CSVFormat.DEFAULT);
        assertFalse(parser.isClosed());
        parser.close();
        assertTrue(parser.isClosed());
        // Idempotent close
        parser.close();
        assertTrue(parser.isClosed());
    }

    @Test
    public void testCommentsIgnoredAndStoredInRecord() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withCommentMarker('#');
        final String csv = "# comment 1\n# comment 2\na,b\nc,d";
        final CSVParser parser = CSVParser.parse(csv, format);

        final CSVRecord rec1 = parser.nextRecord();
        assertNotNull(rec1);
        assertEquals("a", rec1.get(0));
        assertEquals("b", rec1.get(1));
        assertEquals("comment 1\ncomment 2", rec1.getComment());

        final CSVRecord rec2 = parser.nextRecord();
        assertNotNull(rec2);
        assertEquals("c", rec2.get(0));
        assertEquals("d", rec2.get(1));
        assertNull(rec2.getComment());

        assertNull(parser.nextRecord());
        parser.close();
    }

    @Test(expected = IOException.class)
    public void testInvalidTokenSequenceThrowsIOException() throws IOException {
        // Unterminated quote triggers Token.Type.INVALID in Lexer
        final String csv = "a,\"b,c";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);
        parser.getRecords();
    }

    @Test
    public void testIteratorWrapsIOExceptionInRuntimeException() {
        final Reader failingReader = new Reader() {
            @Override
            public int read(char[] cbuf, int off, int len) throws IOException {
                throw new IOException("Simulated I/O failure");
            }

            @Override
            public void close() throws IOException {
            }
        };

        try {
            final CSVParser parser = new CSVParser(failingReader, CSVFormat.DEFAULT);
            final Iterator<CSVRecord> iter = parser.iterator();
            iter.hasNext();
            fail("Expected RuntimeException wrapping IOException");
        } catch (final RuntimeException e) {
            assertTrue(e.getCause() instanceof IOException);
            assertEquals("Simulated I/O failure", e.getCause().getMessage());
        } catch (final IOException e) {
            fail("Unexpected IOException at parser creation: " + e.getMessage());
        }
    }

    @Test
    public void testTrailingDelimiter() throws IOException {
        final String csv = "a,b,\n";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);
        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertEquals(3, record.size());
        assertEquals("a", record.get(0));
        assertEquals("b", record.get(1));
        assertEquals("", record.get(2));
        assertNull(parser.nextRecord());
        parser.close();
    }
}
