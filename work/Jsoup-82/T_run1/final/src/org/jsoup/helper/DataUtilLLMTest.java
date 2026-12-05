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
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class DataUtilLLMTest {

    @Rule
    public TemporaryFolder tempFolder = new TemporaryFolder();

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
        assertTrue(Pattern.matches("^[-_1234567890abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ]+$", boundary));

        String boundary2 = DataUtil.mimeBoundary();
        assertFalse(boundary.equals(boundary2));
    }

    @Test
    public void testGetCharsetFromContentType() {
        assertNull(DataUtil.getCharsetFromContentType(null));
        assertNull(DataUtil.getCharsetFromContentType("text/html"));
        assertNull(DataUtil.getCharsetFromContentType("text/html; charset="));
        assertNull(DataUtil.getCharsetFromContentType("text/html; charset=invalid_charset_name"));

        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset=UTF-8"));
        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset=UTF-8"));
        assertEquals("ISO-8859-1", DataUtil.getCharsetFromContentType("text/html; charset=ISO-8859-1"));
        assertEquals("windows-1252", DataUtil.getCharsetFromContentType("text/html; charset=\"windows-1252\""));
        assertEquals("US-ASCII", DataUtil.getCharsetFromContentType("text/html; charset='US-ASCII'"));
        assertEquals("UTF-8", DataUtil.getCharsetFromContentType("text/html; charset=UTF-8; boundary=something"));
    }

    @Test
    public void testCrossStreams() throws IOException {
        byte[] inputData = new byte[DataUtil.bufferSize * 2 + 100];
        for (int i = 0; i < inputData.length; i++) {
            inputData[i] = (byte) (i % 128);
        }

        ByteArrayInputStream in = new ByteArrayInputStream(inputData);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        DataUtil.crossStreams(in, out);

        byte[] outputData = out.toByteArray();
        assertEquals(inputData.length, outputData.length);
        for (int i = 0; i < inputData.length; i++) {
            assertEquals(inputData[i], outputData[i]);
        }
    }

    @Test
    public void testCrossStreamsEmpty() throws IOException {
        ByteArrayInputStream in = new ByteArrayInputStream(new byte[0]);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        DataUtil.crossStreams(in, out);
        assertEquals(0, out.size());
    }

    @Test
    public void testReadToByteBufferUnlimited() throws IOException {
        byte[] data = "Hello, World!".getBytes(StandardCharsets.UTF_8);
        InputStream in = new ByteArrayInputStream(data);

        ByteBuffer byteBuffer = DataUtil.readToByteBuffer(in, 0);
        assertEquals(data.length, byteBuffer.remaining());

        byte[] result = new byte[byteBuffer.remaining()];
        byteBuffer.get(result);
        assertEquals("Hello, World!", new String(result, StandardCharsets.UTF_8));
    }

    @Test
    public void testReadToByteBufferMaxSize() throws IOException {
        byte[] data = "0123456789".getBytes(StandardCharsets.UTF_8);
        InputStream in = new ByteArrayInputStream(data);

        ByteBuffer byteBuffer = DataUtil.readToByteBuffer(in, 5);
        assertEquals(5, byteBuffer.remaining());

        byte[] result = new byte[byteBuffer.remaining()];
        byteBuffer.get(result);
        assertEquals("01234", new String(result, StandardCharsets.UTF_8));
    }

    @Test
    public void testReadToByteBufferNegativeMaxSize() throws IOException {
        InputStream in = new ByteArrayInputStream(new byte[0]);
        try {
            DataUtil.readToByteBuffer(in, -1);
            fail("Expected IllegalArgumentException for negative maxSize");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("maxSize must be 0 (unlimited) or larger"));
        }
    }

    @Test
    public void testParseInputStreamNullInput() throws IOException {
        Document doc = DataUtil.parseInputStream(null, "UTF-8", "http://example.com", Parser.htmlParser());
        assertNotNull(doc);
        assertEquals("http://example.com", doc.baseUri());
        assertEquals(0, doc.childNodeSize());
    }

    @Test
    public void testParseInputStreamEmptyCharsetNameThrows() throws IOException {
        InputStream in = new ByteArrayInputStream("<html><body>test</body></html>".getBytes(StandardCharsets.UTF_8));
        try {
            DataUtil.parseInputStream(in, "", "http://example.com", Parser.htmlParser());
            fail("Expected IllegalArgumentException for empty charsetName");
        } catch (IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("Must set charset arg to character set of file to parse"));
        }
    }

    @Test
    public void testLoadInputStreamWithExplicitCharset() throws IOException {
        String html = "<html><body><p>Test Content</p></body></html>";
        InputStream in = new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8));

        Document doc = DataUtil.load(in, "UTF-8", "http://example.com");
        assertEquals("Test Content", doc.select("p").text());
        assertEquals(Charset.forName("UTF-8"), doc.outputSettings().charset());
    }

    @Test
    public void testLoadFile() throws IOException {
        File file = tempFolder.newFile("test.html");
        String html = "<html><body><p>From File</p></body></html>";
        FileOutputStream fos = new FileOutputStream(file);
        fos.write(html.getBytes(StandardCharsets.UTF_8));
        fos.close();

        Document doc = DataUtil.load(file, "UTF-8", "http://example.com");
        assertEquals("From File", doc.select("p").text());
        assertEquals("http://example.com", doc.baseUri());
    }

    @Test
    public void testLoadWithXmlParser() throws IOException {
        String xml = "<root><item id=\"1\">Value</item></root>";
        InputStream in = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));

        Document doc = DataUtil.load(in, "UTF-8", "http://example.com", Parser.xmlParser());
        assertEquals("Value", doc.select("item").text());
        assertEquals("1", doc.select("item").attr("id"));
    }

    @Test
    public void testDetectCharsetFromBomUtf8() throws IOException {
        byte[] htmlBytes = "<html><body><p>BOM Test</p></body></html>".getBytes(StandardCharsets.UTF_8);
        byte[] bom = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] input = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, input, 0, bom.length);
        System.arraycopy(htmlBytes, 0, input, bom.length, htmlBytes.length);

        Document doc = DataUtil.load(new ByteArrayInputStream(input), null, "http://example.com");
        assertEquals("BOM Test", doc.select("p").text());
        assertEquals(Charset.forName("UTF-8"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromBomUtf16BE() throws IOException {
        String html = "<html><body><p>UTF-16 BE</p></body></html>";
        byte[] htmlBytes = html.getBytes(StandardCharsets.UTF_16BE);
        byte[] bom = new byte[]{(byte) 0xFE, (byte) 0xFF};
        byte[] input = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, input, 0, bom.length);
        System.arraycopy(htmlBytes, 0, input, bom.length, htmlBytes.length);

        Document doc = DataUtil.load(new ByteArrayInputStream(input), null, "http://example.com");
        assertEquals("UTF-16 BE", doc.select("p").text());
        assertEquals(Charset.forName("UTF-16"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromBomUtf16LE() throws IOException {
        String html = "<html><body><p>UTF-16 LE</p></body></html>";
        byte[] htmlBytes = html.getBytes(StandardCharsets.UTF_16LE);
        byte[] bom = new byte[]{(byte) 0xFF, (byte) 0xFE};
        byte[] input = new byte[bom.length + htmlBytes.length];
        System.arraycopy(bom, 0, input, 0, bom.length);
        System.arraycopy(htmlBytes, 0, input, bom.length, htmlBytes.length);

        Document doc = DataUtil.load(new ByteArrayInputStream(input), null, "http://example.com");
        assertEquals("UTF-16 LE", doc.select("p").text());
        assertEquals(Charset.forName("UTF-16"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromMetaHttpEquiv() throws IOException {
        String html = "<html><head><meta http-equiv=\"Content-Type\" content=\"text/html; charset=ISO-8859-1\"></head>"
                + "<body><p>Caf\u00E9</p></body></html>";
        byte[] bytes = html.getBytes(Charset.forName("ISO-8859-1"));

        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com");
        assertEquals("Caf\u00E9", doc.select("p").text());
        assertEquals(Charset.forName("ISO-8859-1"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromMetaCharset() throws IOException {
        String html = "<html><head><meta charset=\"ISO-8859-1\"></head>"
                + "<body><p>Caf\u00E9</p></body></html>";
        byte[] bytes = html.getBytes(Charset.forName("ISO-8859-1"));

        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com");
        assertEquals("Caf\u00E9", doc.select("p").text());
        assertEquals(Charset.forName("ISO-8859-1"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromXmlDeclarationHtmlParser() throws IOException {
        String html = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?><html><body><p>Caf\u00E9</p></body></html>";
        byte[] bytes = html.getBytes(Charset.forName("ISO-8859-1"));

        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com");
        assertEquals("Caf\u00E9", doc.select("p").text());
        assertEquals(Charset.forName("ISO-8859-1"), doc.outputSettings().charset());
    }

    @Test
    public void testDetectCharsetFromXmlDeclarationXmlParser() throws IOException {
        String xml = "<?xml version=\"1.0\" encoding=\"ISO-8859-1\"?><root><text>Caf\u00E9</text></root>";
        byte[] bytes = xml.getBytes(Charset.forName("ISO-8859-1"));

        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com", Parser.xmlParser());
        assertEquals("Caf\u00E9", doc.select("text").text());
        assertEquals(Charset.forName("ISO-8859-1"), doc.outputSettings().charset());
    }

    @Test
    public void testLargeStreamExceedingFirstReadBufferSize() throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<html><head><title>Large Doc</title></head><body>");
        while (sb.length() < 1024 * 10) {
            sb.append("<p>Long repeated text to test stream larger than first buffer size.</p>");
        }
        sb.append("<p id=\"tail\">End of body</p>");
        sb.append("</body></html>");

        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com");

        assertEquals("Large Doc", doc.title());
        assertEquals("End of body", doc.select("#tail").text());
    }

    @Test
    public void testDefaultCharsetFallbackWhenNoMetaAndFullyRead() throws IOException {
        String html = "<html><body><p>Hello world without charset meta</p></body></html>";
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);

        Document doc = DataUtil.load(new ByteArrayInputStream(bytes), null, "http://example.com");
        assertEquals("Hello world without charset meta", doc.select("p").text());
        assertEquals(Charset.forName("UTF-8"), doc.outputSettings().charset());
    }
}
