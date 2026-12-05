package org.jsoup.helper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.DataNode;
import org.jsoup.parser.Parser;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class W3CDomLLMTest {

    private W3CDom w3cDom;

    @Before
    public void setUp() {
        w3cDom = new W3CDom();
    }

    @Test(expected = IllegalArgumentException.class)
    public void fromJsoupWithNullDocumentThrowsException() {
        w3cDom.fromJsoup(null);
    }

    @Test
    public void fromJsoupConvertsBasicHtmlStructure() {
        String html = "<!DOCTYPE html><html><head><title>Test Title</title></head><body><p>Hello World</p></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertNotNull(w3cDoc);
        Element root = w3cDoc.getDocumentElement();
        assertEquals("html", root.getTagName());

        NodeList heads = root.getElementsByTagName("head");
        assertEquals(1, heads.getLength());

        NodeList titles = root.getElementsByTagName("title");
        assertEquals(1, titles.getLength());
        assertEquals("Test Title", titles.item(0).getTextContent());

        NodeList paras = root.getElementsByTagName("p");
        assertEquals(1, paras.getLength());
        assertEquals("Hello World", paras.item(0).getTextContent());
    }

    @Test
    public void convertSetsDocumentUriWhenLocationIsPresent() {
        String location = "https://example.com/page.html";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><body></body></html>", location);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertEquals(location, w3cDoc.getDocumentURI());
    }

    @Test
    public void convertDoesNotSetDocumentUriWhenLocationIsBlank() {
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><body></body></html>");

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertNull(w3cDoc.getDocumentURI());
    }

    @Test
    public void handlesTextCommentAndDataNodes() {
        String html = "<html><head><script>var x = 10;</script></head>" +
                      "<body><!-- Sample Comment --><p>Text Content</p></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        NodeList scripts = w3cDoc.getElementsByTagName("script");
        assertEquals(1, scripts.getLength());
        assertEquals("var x = 10;", scripts.item(0).getTextContent());

        Element body = (Element) w3cDoc.getElementsByTagName("body").item(0);
        NodeList bodyChildren = body.getChildNodes();

        boolean foundComment = false;
        boolean foundText = false;
        for (int i = 0; i < bodyChildren.getLength(); i++) {
            Node child = bodyChildren.item(i);
            if (child.getNodeType() == Node.COMMENT_NODE) {
                foundComment = true;
                assertEquals(" Sample Comment ", child.getNodeValue());
            } else if (child.getNodeType() == Node.ELEMENT_NODE && "p".equals(child.getNodeName())) {
                foundText = true;
                assertEquals("Text Content", child.getTextContent());
            }
        }
        assertTrue("Comment node should be converted", foundComment);
        assertTrue("Paragraph element should be converted", foundText);
    }

    @Test
    public void handlesDefaultAndPrefixedNamespaces() {
        String xml = "<root xmlns=\"http://example.com/default\" xmlns:custom=\"http://example.com/custom\">" +
                     "<child>Default NS</child>" +
                     "<custom:item>Custom NS</custom:item>" +
                     "</root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);
        Element root = w3cDoc.getDocumentElement();

        assertEquals("http://example.com/default", root.getNamespaceURI());
        assertEquals("root", root.getLocalName());

        Element child = (Element) root.getElementsByTagNameNS("http://example.com/default", "child").item(0);
        assertNotNull(child);
        assertEquals("http://example.com/default", child.getNamespaceURI());
        assertEquals("child", child.getLocalName());

        Element customItem = (Element) root.getElementsByTagNameNS("http://example.com/custom", "item").item(0);
        assertNotNull(customItem);
        assertEquals("http://example.com/custom", customItem.getNamespaceURI());
        assertEquals("item", customItem.getLocalName());
        assertEquals("custom:item", customItem.getTagName());
    }

    @Test
    public void handlesUndefinedNamespacePrefixOnElement() {
        String xml = "<root><unknown:element>Content</unknown:element></root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);
        Element root = w3cDoc.getDocumentElement();

        NodeList elements = root.getElementsByTagName("unknown:element");
        assertEquals(1, elements.getLength());
        Element el = (Element) elements.item(0);
        assertEquals("unknown:element", el.getTagName());
        assertNull(el.getNamespaceURI());
    }

    @Test
    public void namespaceScopingIsPreservedAcrossElementNesting() {
        String xml = "<root xmlns:a=\"http://example.com/outer\">" +
                     "  <wrapper xmlns:a=\"http://example.com/inner\">" +
                     "    <a:tag>Inner</a:tag>" +
                     "  </wrapper>" +
                     "  <a:tag>Outer</a:tag>" +
                     "</root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        NodeList tags = w3cDoc.getElementsByTagName("a:tag");
        assertEquals(2, tags.getLength());

        Element innerTag = (Element) tags.item(0);
        assertEquals("http://example.com/inner", innerTag.getNamespaceURI());
        assertEquals("Inner", innerTag.getTextContent());

        Element outerTag = (Element) tags.item(1);
        assertEquals("http://example.com/outer", outerTag.getNamespaceURI());
        assertEquals("Outer", outerTag.getTextContent());
    }

    @Test
    public void attributeSanitizationAndFiltering() {
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<div></div>");
        org.jsoup.nodes.Element div = jsoupDoc.selectFirst("div");

        div.attr("valid-name_1", "val1");
        div.attr("name@with#invalid$chars", "val2");
        div.attr("1starts_with_digit", "val3");

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);
        Element w3cDiv = (Element) w3cDoc.getElementsByTagName("div").item(0);

        assertEquals("val1", w3cDiv.getAttribute("valid-name_1"));
        assertEquals("val2", w3cDiv.getAttribute("namewithinvalidchars"));
        assertFalse("Attribute starting with digit should not be set", w3cDiv.hasAttribute("1starts_with_digit"));
        assertFalse(w3cDiv.hasAttribute("starts_with_digit"));
    }

    @Test
    public void convertIntoExistingDocument() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document existingW3CDoc = factory.newDocumentBuilder().newDocument();

        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<p id=\"testP\">Paragraph</p>");
        w3cDom.convert(jsoupDoc, existingW3CDoc);

        Element root = existingW3CDoc.getDocumentElement();
        assertNotNull(root);
        assertEquals("html", root.getTagName());

        Element p = (Element) existingW3CDoc.getElementById("testP");
        if (p == null) {
            p = (Element) existingW3CDoc.getElementsByTagName("p").item(0);
        }
        assertNotNull(p);
        assertEquals("Paragraph", p.getTextContent());
        assertEquals("testP", p.getAttribute("id"));
    }

    @Test
    public void asStringSerializesDocumentToXml() {
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><head></head><body><p>Hello</p></body></html>");
        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        String serialized = w3cDom.asString(w3cDoc);

        assertNotNull(serialized);
        assertTrue(serialized.contains("<p>Hello</p>"));
        assertTrue(serialized.contains("<html") || serialized.contains("<html>"));
    }

    @Test
    public void unhandledNodeTypesAreIgnoredGracefully() {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document outDoc;
        try {
            outDoc = factory.newDocumentBuilder().newDocument();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        W3CDom.W3CBuilder builder = new W3CDom.W3CBuilder(outDoc);
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><body></body></html>");
        org.jsoup.nodes.Element htmlEl = jsoupDoc.child(0);

        builder.head(htmlEl, 0);

        org.jsoup.nodes.DocumentType docType = new org.jsoup.nodes.DocumentType("html", "", "");
        builder.head(docType, 1);
        builder.tail(docType, 1);

        builder.tail(htmlEl, 0);

        assertNotNull(outDoc.getDocumentElement());
        assertEquals("html", outDoc.getDocumentElement().getTagName());
    }

    @Test
    public void nestedElementsStructureMaintainsHierarchy() {
        String html = "<div id='outer'><div id='middle'><span id='inner'>Deep Text</span></div></div>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element outer = (Element) w3cDoc.getElementsByTagName("div").item(0);
        assertEquals("outer", outer.getAttribute("id"));

        Element middle = (Element) outer.getElementsByTagName("div").item(0);
        assertEquals("middle", middle.getAttribute("id"));

        Element inner = (Element) middle.getElementsByTagName("span").item(0);
        assertEquals("inner", inner.getAttribute("id"));
        assertEquals("Deep Text", inner.getTextContent());

        assertEquals(middle, inner.getParentNode());
        assertEquals(outer, middle.getParentNode());
    }
}
