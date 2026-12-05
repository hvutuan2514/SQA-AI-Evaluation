package org.apache.commons.csv;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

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
import java.util.LinkedHashSet;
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

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullReader() throws IOException {
        new CSVParser(null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testConstructorNullFormat() throws IOException {
        new CSVParser(new StringReader("a,b"), null);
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
        final File file = temporaryFolder.newFile("test.csv");
        CSVParser.parse(file, StandardCharsets.UTF_8, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullURL() throws IOException {
        CSVParser.parse((URL) null, StandardCharsets.UTF_8, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullCharset() throws IOException {
        final URL url = temporaryFolder.newFile("test.csv").toURI().toURL();
        CSVParser.parse(url, null, CSVFormat.DEFAULT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseURLNullFormat() throws IOException {
        final URL url = temporaryFolder.newFile("test.csv").toURI().toURL();
        CSVParser.parse(url, StandardCharsets.UTF_8, null);
    }

    @Test
    public void testParseFileAndURL() throws IOException {
        final File file = temporaryFolder.newFile("data.csv");
        final OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
        writer.write("A,B,C\n1,2,3\n4,5,6");
        writer.close();

        // Parse File
        CSVParser parserFile = CSVParser.parse(file, StandardCharsets.UTF_8, CSVFormat.DEFAULT.withHeader());
        List<CSVRecord> records = parserFile.getRecords();
        assertEquals(2, records.size());
        assertEquals("1", records.get(0).get("A"));
        assertEquals("6", records.get(1).get("C"));
        parserFile.close();

        // Parse URL
        CSVParser parserUrl = CSVParser.parse(file.toURI().toURL(), StandardCharsets.UTF_8, CSVFormat.DEFAULT.withHeader());
        records = parserUrl.getRecords();
        assertEquals(2, records.size());
        assertEquals("2", records.get(0).get("B"));
        assertEquals("4", records.get(1).get("A"));
        parserUrl.close();
    }

    @Test
    public void testEmptyInput() throws IOException {
        final CSVParser parser = CSVParser.parse("", CSVFormat.DEFAULT);
        assertNull(parser.nextRecord());
        assertEquals(0, parser.getRecords().size());
        assertNull(parser.getHeaderMap());
        assertEquals(0, parser.getRecordNumber());
        parser.close();
    }

    @Test
    public void testSingleRecordNoNewline() throws IOException {
        final CSVParser parser = CSVParser.parse("a,b,c", CSVFormat.DEFAULT);
        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertEquals(1, parser.getRecordNumber());
        assertEquals(1, record.getRecordNumber());
        assertEquals(3, record.size());
        assertEquals("a", record.get(0));
        assertEquals("b", record.get(1));
        assertEquals("c", record.get(2));
        assertNull(parser.nextRecord());
        parser.close();
    }

    @Test
    public void testMultipleRecords() throws IOException {
        final String csv = "r1c1,r1c2\r\nr2c1,r2c2\nr3c1,r3c2";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);
        final List<CSVRecord> records = parser.getRecords();
        assertEquals(3, records.size());
        assertEquals("r1c1", records.get(0).get(0));
        assertEquals("r2c2", records.get(1).get(1));
        assertEquals("r3c1", records.get(2).get(0));
        assertEquals(3, parser.getRecordNumber());
        parser.close();
    }

    @Test
    public void testGetRecordsWithCustomCollection() throws IOException {
        final CSVParser parser = CSVParser.parse("a,b\nc,d", CSVFormat.DEFAULT);
        final LinkedHashSet<CSVRecord> set = new LinkedHashSet<CSVRecord>();
        final LinkedHashSet<CSVRecord> returned = parser.getRecords(set);
        assertTrue(returned == set);
        assertEquals(2, set.size());
        parser.close();
    }

    @Test
    public void testHeaderPredefinedNoSkipHeaderRecord() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("Col1", "Col2");
        final CSVParser parser = CSVParser.parse("a,b\nc,d", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(2, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("Col1"));
        assertEquals(Integer.valueOf(1), headerMap.get("Col2"));

        final List<CSVRecord> records = parser.getRecords();
        assertEquals(2, records.size());
        assertEquals("a", records.get(0).get("Col1"));
        assertEquals("b", records.get(0).get("Col2"));
        parser.close();
    }

    @Test
    public void testHeaderPredefinedWithSkipHeaderRecord() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("Col1", "Col2").withSkipHeaderRecord(true);
        final CSVParser parser = CSVParser.parse("h1,h2\na,b", format);

        final List<CSVRecord> records = parser.getRecords();
        assertEquals(1, records.size());
        assertEquals("a", records.get(0).get("Col1"));
        assertEquals("b", records.get(0).get("Col2"));
        parser.close();
    }

    @Test
    public void testHeaderAutodetectionFromFirstRecord() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader();
        final CSVParser parser = CSVParser.parse("h1,h2,h3\nv1,v2,v3", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(3, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("h1"));
        assertEquals(Integer.valueOf(1), headerMap.get("h2"));
        assertEquals(Integer.valueOf(2), headerMap.get("h3"));

        final List<CSVRecord> records = parser.getRecords();
        assertEquals(1, records.size());
        assertEquals("v1", records.get(0).get("h1"));
        assertEquals("v2", records.get(0).get("h2"));
        assertEquals("v3", records.get(0).get("h3"));
        parser.close();
    }

    @Test
    public void testHeaderAutodetectionOnEmptyInput() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader();
        final CSVParser parser = CSVParser.parse("", format);

        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertTrue(headerMap.isEmpty());
        assertTrue(parser.getRecords().isEmpty());
        parser.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDuplicateHeaderThrowsException() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "B", "A");
        CSVParser.parse("1,2,3", format);
    }

    @Test
    public void testDuplicateEmptyHeadersWithIgnoreEmptyHeaders() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "", "B", "")
                .withIgnoreEmptyHeaders(true);
        final CSVParser parser = CSVParser.parse("1,2,3,4", format);
        final Map<String, Integer> headerMap = parser.getHeaderMap();
        assertNotNull(headerMap);
        assertEquals(3, headerMap.size());
        assertEquals(Integer.valueOf(0), headerMap.get("A"));
        assertEquals(Integer.valueOf(3), headerMap.get(""));
        assertEquals(Integer.valueOf(2), headerMap.get("B"));
        parser.close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void testDuplicateEmptyHeadersWithoutIgnoreEmptyHeadersThrows() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "", "B", "")
                .withIgnoreEmptyHeaders(false);
        CSVParser.parse("1,2,3,4", format);
    }

    @Test
    public void testGetHeaderMapReturnsDefensiveCopy() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withHeader("A", "B");
        final CSVParser parser = CSVParser.parse("1,2", format);

        final Map<String, Integer> map1 = parser.getHeaderMap();
        final Map<String, Integer> map2 = parser.getHeaderMap();
        assertNotNull(map1);
        map1.clear();
        assertFalse(map2.isEmpty());
        assertEquals(2, parser.getHeaderMap().size());
        parser.close();
    }

    @Test
    public void testNullStringReplacement() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withNullString("NULL");
        final CSVParser parser = CSVParser.parse("null,NULL,Other", format);

        final CSVRecord record = parser.nextRecord();
        assertNotNull(record);
        assertNull(record.get(0));
        assertNull(record.get(1));
        assertEquals("Other", record.get(2));
        parser.close();
    }

    @Test
    public void testCommentsAcrossRecords() throws IOException {
        final CSVFormat format = CSVFormat.DEFAULT.withCommentMarker('#');
        final String csv = "# First comment\n# Second comment\na,b\n# Third comment\nc,d";
        final CSVParser parser = CSVParser.parse(csv, format);

        final CSVRecord record1 = parser.nextRecord();
        assertNotNull(record1);
        assertEquals("a", record1.get(0));
        assertEquals("First comment\nSecond comment", record1.getComment());

        final CSVRecord record2 = parser.nextRecord();
        assertNotNull(record2);
        assertEquals("c", record2.get(0));
        assertEquals("Third comment", record2.getComment());

        assertNull(parser.nextRecord());
        parser.close();
    }

    @Test
    public void testLineNumberTracking() throws IOException {
        final String csv = "a,b\nc,d\n\ne,f";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);

        assertEquals(0, parser.getCurrentLineNumber());
        parser.nextRecord();
        assertEquals(1, parser.getCurrentLineNumber());
        parser.nextRecord();
        assertEquals(2, parser.getCurrentLineNumber());
        parser.nextRecord();
        assertEquals(4, parser.getCurrentLineNumber());
        assertNull(parser.nextRecord());
        parser.close();
    }

    @Test
    public void testLineNumberWithMultilineValues() throws IOException {
        final String csv = "\"line1\nline2\",b\nc,d";
        final CSVParser parser = CSVParser.parse(csv, CSVFormat.DEFAULT);

        parser.nextRecord();
        assertEquals(2, parser.getCurrentLineNumber());
        assertEquals(1, parser.getRecordNumber());

        parser.nextRecord();
        assertEquals(3, parser.getCurrentLineNumber());
        assertEquals(2, parser.getRecordNumber());

        parser.close();
    }

    @Test
    public void testIterator() throws IOException {
        final CSVParser parser = CSVParser.parse("1,2\n3,4\n5,6", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> it = parser.iterator();

        assertTrue(it.hasNext());
        assertTrue(it.hasNext());
        final CSVRecord r1 = it.next();
        assertEquals("1", r1.get(0));

        final CSVRecord r2 = it.next();
        assertEquals("3", r2.get(0));

        assertTrue(it.hasNext());
        final CSVRecord r3 = it.next();
        assertEquals("5", r3.get(0));

        assertFalse(it.hasNext());
        try {
            it.next();
            fail("Expected NoSuchElementException");
        } catch (NoSuchElementException e) {
            // Expected
        }

        parser.close();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testIteratorRemove() throws IOException {
        final CSVParser parser = CSVParser.parse("1,2", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> it = parser.iterator();
        it.next();
        it.remove();
    }

    @Test
    public void testCloseAndIsClosed() throws IOException {
        final CSVParser parser = CSVParser.parse("a,b\nc,d", CSVFormat.DEFAULT);
        assertFalse(parser.isClosed());
        parser.close();
        assertTrue(parser.isClosed());

        // Redundant close should not fail
        parser.close();
        assertTrue(parser.isClosed());
    }

    @Test
    public void testIteratorOnClosedParser() throws IOException {
        final CSVParser parser = CSVParser.parse("a,b\nc,d", CSVFormat.DEFAULT);
        final Iterator<CSVRecord> it = parser.iterator();

        parser.close();
        assertFalse(it.hasNext());

        try {
            it.next();
            fail("Expected NoSuchElementException when parser is closed");
        } catch (NoSuchElementException e) {
            assertTrue(e.getMessage().contains("closed"));
        }
    }

    @Test
    public void testIteratorWrapsIOException() {
        final Reader failingReader = new Reader() {
            @Override
            public int read(char[] cbuf, int off, int len) throws IOException {
                throw new IOException("Simulated read failure");
            }

            @Override
            public void close() throws IOException {
            }
        };

        try {
            final CSVParser parser = new CSVParser(failingReader, CSVFormat.DEFAULT);
            final Iterator<CSVRecord> it = parser.iterator();
            it.hasNext();
            fail("Expected RuntimeException wrapping IOException");
        } catch (RuntimeException e) {
            assertTrue(e.getCause() instanceof IOException);
            assertEquals("Simulated read failure", e.getCause().getMessage());
        } catch (IOException e) {
            fail("IOException was thrown instead of RuntimeException: " + e.getMessage());
        }
    }

    @Test(expected = IOException.class)
    public void testInvalidParseSequenceThrowsIOException() throws IOException {
        // Unterminated quote sequence triggers an invalid sequence in Lexer
        final CSVParser parser = CSVParser.parse("a,\"b\nc", CSVFormat.RFC4180);
        parser.getRecords();
    }
}
