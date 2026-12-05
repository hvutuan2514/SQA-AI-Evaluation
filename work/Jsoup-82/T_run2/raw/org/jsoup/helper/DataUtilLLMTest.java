package org.jsoup.helper;

import org.jsoup.nodes.Document;
import org.jsoup.parser.Parser;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DataUtilLLMTest {

    @Rule
    public TemporaryFolder tempDir = new TemporaryFolder();

    @Test
    public void testEmptyByteBuffer() {
        ByteBuffer buffer = DataUtil.emptyByteBuffer();
        assertNotNull(buffer);
        assertEquals(0, buffer.capacity());
        assertEquals(0, buffer.remaining());
    }

    @Test
    public void testMimeBoundary() {
        String boundary = DataUtil.mimeBoundary();
        assertNotNull(boundary);
        assertEquals(DataUtil.boundaryLength, boundary.length());

        String validChars = "-_1234567890abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
        for (char c : boundary.toCharArray()) {
            assertTrue(validChars.indexOf(c) != -1);
        }

        // Two generated boundaries should not be identical
        String anotherBoundary = DataUtil.mimeBoundary();
        assertFalse(boundary.equals(anotherBoundary));
    }

    @Test
    public void testGetCharsetFromContentType() {
        assertNull(DataUtil.getCharsetFromContentType(null));
        assertNull(DataUtil.getCharsetFromContentType(""));
        assertNull(DataUtil.getCharsetFromContentType("text/html"));
        assertNull(DataUtil.getCharsetFromContentType("text/html; no-charset"));
        assertNull(DataUtil.getCharsetFromContentType("text/html; charset="));
        assertNull(DataUtil.getCharsetFromContentType("text/html; charset=unsupported-charset-name-xyz"));
        assertNull(DataUtil.getCharsetFromContentType("text/html; charset=[illegal-chars]"));

        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset=UTF-8"));
        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset=utf-8"));
        assertEquals("ISO-8859-1", DataUtil.getCharsetFromContentType("text/html; charset=\"ISO-8859-1\""));
        assertEquals("ISO-8859-1", DataUtil.getCharsetFromContentType("text/html; charset='ISO-8859-1'"));
        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset = UTF-8 ; other=param"));
    }

    @Test
    public void testCrossStreams() throws IOException {
        byte[] data = "Hello, World! Testing stream copying with DataUtil.".getBytes(StandardCharsets.UTF_8);
        ByteArrayInputStream in = new ByteArrayInputStream(data);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        DataUtil.crossStreams(in, out);
        assertEquals("Hello, World! Testing stream copying with DataUtil.", out.toString(StandardCharsets.UTF_8.name()));

        // Empty stream
        ByteArrayInputStream emptyIn = new ByteArrayInputStream(new byte[0]);
        ByteArrayOutputStream emptyOut = new ByteArrayOutputStream();
        DataUtil.crossStreams(emptyIn, emptyOut);
        assertEquals(0, emptyOut.size());

        // Stream larger than buffer size (32KB)
        byte[] largeData = new byte[DataUtil.bufferSize + 1024];
        for (int i = 0; i < largeData.length; i++) {
            largeData[i] = (byte) (i % 127);
        }
        ByteArrayInputStream largeIn = new ByteArrayInputStream(largeData);
        ByteArrayOutputStream largeOut = new ByteArrayOutputStream();
        DataUtil.crossStreams(largeIn, largeOut);
        assertEquals(largeData.length, largeOut.size());
    }

    @Test
    public void testReadToByteBuffer() throws IOException {
        byte[] data = "Sample bytes to buffer".getBytes(StandardCharsets.UTF_8);
        InputStream in = new ByteArrayInputStream(data);

        // Unlimited read (maxSize = 0)
        ByteBuffer buf = DataUtil.readToByteBuffer(in, 0);
        assertEquals(data.length, buf.remaining());

        // Limited read (maxSize > 0)
        in = new ByteArrayInputStream(data);
        ByteBuffer limitedBuf = DataUtil.readToByteBuffer(in, 6);
        assertEquals(6, limitedBuf.remaining());
        byte[] dest = new byte[6];
        limitedBuf.get(dest);
        assertEquals("Sample", new String(dest, StandardCharsets.UTF_8));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testReadToByteBufferNegativeMaxSize() throws IOException {
        InputStream in = new ByteArrayInputStream(new byte[10]);
        DataUtil.readToByteBuffer(in, -1);
    }

    @Test
    public void testParseInputStreamNull() throws IOException {
        Document doc = DataUtil.parseInputStream(null, "UTF-8", "http://example.com/", Parser.htmlParser());
        assertNotNull(doc);
        assertEquals("http://example.com/", doc.baseUri());
        assertEquals(0, doc.children().size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void testParseInputStreamEmptyCharsetNameThrows() throws IOException {
        InputStream in = new ByteArrayInputStream("<p>test</p>".getBytes(StandardCharsets.UTF_8));
        DataUtil.parseInputStream(in, "", "http://example.com/", Parser.htmlParser());
    }

    @Test
    public void testLoadInputStreamExplicitCharset() throws IOException {
        String html = "<html><head><title>Test</title></head><body><p>Hello</p></body></html>";
        InputStream in = new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8));

        Document doc = DataUtil.load(in, "UTF-8", "http://example.com/");
        assertNotNull(doc);
        assertEquals("Test", doc.title());
        assertEquals("Hello", doc.select("p").text());
        assertEquals("http://example.com/", doc.baseUri());
        assertEquals("UTF-8", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectUtf8Bom() throws IOException {
        // UTF-8 BOM is 0xEF, 0xBB, 0xBF
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] htmlBytes = "<p>BOM Test</p>".getBytes(StandardCharsets.UTF_8);
        byte[] fullBytes = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, fullBytes, 0, bom.length);
        System.arraycopy(htmlBytes, 0, fullBytes, bom.length, htmlBytes.length);

        InputStream in = new ByteArrayInputStream(fullBytes);
        Document doc = DataUtil.load(in, null, "http://example.com/");
        assertNotNull(doc);
        assertEquals("BOM Test", doc.select("p").text());
        assertEquals("UTF-8", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectUtf16BeBom() throws IOException {
        // UTF-16 BE BOM is 0xFE, 0xFF
        byte[] bom = new byte[]{(byte) 0xFE, (byte) 0xFF};
        byte[] htmlBytes = "<p>UTF-16 BE</p>".getBytes(StandardCharsets.UTF_16BE);
        byte[] fullBytes = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, fullBytes, 0, bom.length);
        System.arraycopy(htmlBytes, 0, fullBytes, bom.length, htmlBytes.length);

        InputStream in = new ByteArrayInputStream(fullBytes);
        Document doc = DataUtil.load(in, null, "http://example.com/");
        assertNotNull(doc);
        assertEquals("UTF-16 BE", doc.select("p").text());
        assertEquals("UTF-16", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectUtf16LeBom() throws IOException {
        // UTF-16 LE BOM is 0xFF, 0xFE
        byte[] bom = new byte[]{(byte) 0xFF, (byte) 0xFE};
        byte[] htmlBytes = "<p>UTF-16 LE</p>".getBytes(StandardCharsets.UTF_16LE);
        byte[] fullBytes = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, fullBytes, 0, bom.length);
        System.arraycopy(htmlBytes, 0, fullBytes, bom.length, htmlBytes.length);

        InputStream in = new ByteArrayInputStream(fullBytes);
        Document doc = DataUtil.load(in, null, "http://example.com/");
        assertNotNull(doc);
        assertEquals("UTF-16 LE", doc.select("p").text());
        assertEquals("UTF-16", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectMetaCharsetHtml5() throws IOException {
        String html = "<html><head><meta charset=\"ISO-8859-1\"></head><body><p>caf\u00e9</p></body></html>";
        byte[] bytes = html.getBytes(Charset.forName("ISO-8859-1"));

        InputStream in = new ByteArrayInputStream(bytes);
        Document doc = DataUtil.load(in, null, "http://example.com/");
        assertNotNull(doc);
        assertEquals("caf\u00e9", doc.select("p").text());
        assertEquals("ISO-8859-1", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectMetaHttpEquiv() throws IOException {
        String html = "<html><head><meta http-equiv=\"Content-Type\" content=\"text/html; charset=ISO-8859-1\"></head>" +
                      "<body><p>caf\u00e9</p></body></html>";
        byte[] bytes = html.getBytes(Charset.forName("ISO-8859-1"));

        InputStream in = new ByteArrayInputStream(bytes);
        Document doc = DataUtil.load(in, null, "http://example.com/");
        assertNotNull(doc);
        assertEquals("caf\u00e9", doc.select("p").text());
        assertEquals("ISO-8859-1", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamAutoDetectXmlDeclarationEncoding() throws IOException {
        String xml = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?><doc><item>caf\u00e9</item></doc>";
        byte[] bytes = xml.getBytes(Charset.forName("ISO-8859-1"));

        InputStream in = new ByteArrayInputStream(bytes);
        Document doc = DataUtil.load(in, null, "http://example.com/", Parser.xmlParser());
        assertNotNull(doc);
        assertEquals("caf\u00e9", doc.select("item").text());
        assertEquals("ISO-8859-1", doc.outputSettings().charset().name());
    }

    @Test
    public void testLoadInputStreamWithXmlParser() throws IOException {
        String xml = "<root><child id=\"1\">Value</child></root>";
        InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));

        Document doc = DataUtil.load(in, "UTF-8", "http://example.com/", Parser.xmlParser());
        assertNotNull(doc);
        assertEquals("Value", doc.select("child").text());
        assertEquals("1", doc.select("child").attr("id"));
    }

    @Test
    public void testLoadFile() throws IOException {
        File file = tempDir.newFile("test.html");
        String content = "<html><body><p>File content</p></body></html>";
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }

        Document doc = DataUtil.load(file, "UTF-8", "http://example.com/");
        assertNotNull(doc);
        assertEquals("File content", doc.select("p").text());
        assertEquals("http://example.com/", doc.baseUri());
    }

    @Test(expected = IOException.class)
    public void testLoadNonExistentFileThrows() throws IOException {
        File file = new File(tempDir.getRoot(), "does-not-exist.html");
        DataUtil.load(file, "UTF-8", "http://example.com/");
    }

    @Test
    public void testLoadLargeStreamWithoutMetaDefaultsToUtf8() throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><body><p>");
        for (int i = 0; i < 2000; i++) {
            sb.append("Large text segment ").append(i).append(" ");
        }
        sb.append("</p></body></html>");

        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        InputStream in = new ByteArrayInputStream(bytes);
        Document doc = DataUtil.load(in, null, "");

        assertNotNull(doc);
        assertTrue(doc.select("p").text().startsWith("Large text segment 0"));
        assertEquals("UTF-8", doc.outputSettings().charset().name());
    }
}
