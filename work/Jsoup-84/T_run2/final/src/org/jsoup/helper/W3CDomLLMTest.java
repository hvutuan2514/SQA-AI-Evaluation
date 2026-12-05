package org.jsoup.helper;

import org.jsoup.Jsoup;
import org.jsoup.parser.Parser;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.Text;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.Assert.assertEquals;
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
    public void testFromJsoupNullThrowsException() {
        w3cDom.fromJsoup(null);
    }

    @Test
    public void testSimpleDocumentConversion() {
        String html = "<html><head><title>Test Title</title></head><body><p id=\"p1\">Hello World</p></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertNotNull(w3cDoc);
        Element root = w3cDoc.getDocumentElement();
        assertEquals("html", root.getTagName());

        NodeList headList = root.getElementsByTagName("head");
        assertEquals(1, headList.getLength());
        NodeList titleList = root.getElementsByTagName("title");
        assertEquals(1, titleList.getLength());
        assertEquals("Test Title", titleList.item(0).getTextContent());

        NodeList pList = root.getElementsByTagName("p");
        assertEquals(1, pList.getLength());
        Element pElem = (Element) pList.item(0);
        assertEquals("Hello World", pElem.getTextContent());
        assertEquals("p1", pElem.getAttribute("id"));
    }

    @Test
    public void testDocumentUriPreserved() {
        String baseUri = "https://example.com/page.html";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><body></body></html>", baseUri);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertEquals(baseUri, w3cDoc.getDocumentURI());
    }

    @Test
    public void testBlankDocumentUriNotSet() {
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<html><body></body></html>");

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        assertNull(w3cDoc.getDocumentURI());
    }

    @Test
    public void testCommentNodeConversion() {
        String html = "<html><body><!-- This is a comment --><p>Text</p></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element body = (Element) w3cDoc.getElementsByTagName("body").item(0);
        Node firstChild = body.getFirstChild();
        assertTrue(firstChild instanceof Comment);
        Comment comment = (Comment) firstChild;
        assertEquals(" This is a comment ", comment.getData());
    }

    @Test
    public void testDataNodeConversion() {
        String html = "<html><head><script>var x = 10;</script><style>body { color: red; }</style></head><body></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element script = (Element) w3cDoc.getElementsByTagName("script").item(0);
        assertNotNull(script.getFirstChild());
        assertTrue(script.getFirstChild() instanceof Text);
        assertEquals("var x = 10;", script.getFirstChild().getNodeValue());

        Element style = (Element) w3cDoc.getElementsByTagName("style").item(0);
        assertNotNull(style.getFirstChild());
        assertTrue(style.getFirstChild() instanceof Text);
        assertEquals("body { color: red; }", style.getFirstChild().getNodeValue());
    }

    @Test
    public void testNamespaceDeclarationAndInheritance() {
        String xml = "<root xmlns=\"http://default.ns/\" xmlns:custom=\"http://custom.ns/\">" +
                "<child><custom:subChild>val</custom:subChild></child>" +
                "</root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element root = w3cDoc.getDocumentElement();
        assertEquals("http://default.ns/", root.getNamespaceURI());

        Element child = (Element) root.getElementsByTagName("child").item(0);
        assertEquals("http://default.ns/", child.getNamespaceURI());

        Element subChild = (Element) root.getElementsByTagName("custom:subChild").item(0);
        assertEquals("http://custom.ns/", subChild.getNamespaceURI());
        assertEquals("custom:subChild", subChild.getTagName());
    }

    @Test
    public void testUndeclaredNamespacePrefix() {
        String xml = "<root><unknown:elem>content</unknown:elem></root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element root = w3cDoc.getDocumentElement();
        NodeList list = root.getElementsByTagName("unknown:elem");
        assertEquals(1, list.getLength());
        Element elem = (Element) list.item(0);
        assertNull(elem.getNamespaceURI());
        assertEquals("unknown:elem", elem.getTagName());
    }

    @Test
    public void testNamespaceScopeDoesNotLeakToSibling() {
        String xml = "<root>" +
                "<item1 xmlns=\"http://scope.one/\"><child/></item1>" +
                "<item2><child/></item2>" +
                "</root>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(xml, "", Parser.xmlParser());

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element item1 = (Element) w3cDoc.getElementsByTagName("item1").item(0);
        Element child1 = (Element) item1.getElementsByTagName("child").item(0);
        assertEquals("http://scope.one/", child1.getNamespaceURI());

        Element item2 = (Element) w3cDoc.getElementsByTagName("item2").item(0);
        Element child2 = (Element) item2.getElementsByTagName("child").item(0);
        assertNull(child2.getNamespaceURI());
    }

    @Test
    public void testAttributeFiltering() {
        // Attributes containing characters not matching XML attribute name grammar
        // should have disallowed characters stripped or dropped if the result is invalid
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<div id=\"testId\" 123invalid=\"dropped\" attr#name=\"cleaned\"></div>");

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element div = (Element) w3cDoc.getElementsByTagName("div").item(0);
        assertEquals("testId", div.getAttribute("id"));
        // "attr#name" should have '#' stripped to become "attrname"
        assertEquals("cleaned", div.getAttribute("attrname"));
        // "123invalid" starts with a digit, which does not match [a-zA-Z_:][-a-zA-Z0-9_:.]*, so it is skipped
        assertEquals("", div.getAttribute("123invalid"));
    }

    @Test
    public void testConvertIntoExistingDocument() throws Exception {
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse("<div class=\"wrap\"><span>Text</span></div>");

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder builder = dbf.newDocumentBuilder();
        Document customDoc = builder.newDocument();

        w3cDom.convert(jsoupDoc, customDoc);

        assertNotNull(customDoc.getDocumentElement());
        assertEquals("html", customDoc.getDocumentElement().getTagName());
        NodeList spanList = customDoc.getElementsByTagName("span");
        assertEquals(1, spanList.getLength());
        assertEquals("Text", spanList.item(0).getTextContent());
    }

    @Test
    public void testAsString() {
        String html = "<html><head><title>Title</title></head><body><p>Hello</p></body></html>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);
        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        String serialized = w3cDom.asString(w3cDoc);

        assertNotNull(serialized);
        assertTrue(serialized.contains("<title>Title</title>"));
        assertTrue(serialized.contains("<p>Hello</p>"));
    }

    @Test
    public void testDeeplyNestedTree() {
        String html = "<div><ul><li><a href=\"#\"><span><b>deep text</b></span></a></li></ul></div>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        NodeList bElements = w3cDoc.getElementsByTagName("b");
        assertEquals(1, bElements.getLength());
        Element b = (Element) bElements.item(0);
        assertEquals("deep text", b.getTextContent());

        // Verify ancestry structure
        Element span = (Element) b.getParentNode();
        assertEquals("span", span.getTagName());
        Element a = (Element) span.getParentNode();
        assertEquals("a", a.getTagName());
        assertEquals("#", a.getAttribute("href"));
        Element li = (Element) a.getParentNode();
        assertEquals("li", li.getTagName());
        Element ul = (Element) li.getParentNode();
        assertEquals("ul", ul.getTagName());
        Element div = (Element) ul.getParentNode();
        assertEquals("div", div.getTagName());
    }

    @Test
    public void testMultipleTextNodesAndSiblings() {
        String html = "<p>Part 1 <span>and</span> Part 2</p>";
        org.jsoup.nodes.Document jsoupDoc = Jsoup.parse(html);

        Document w3cDoc = w3cDom.fromJsoup(jsoupDoc);

        Element p = (Element) w3cDoc.getElementsByTagName("p").item(0);
        NodeList children = p.getChildNodes();
        // Expect text ("Part 1 "), element (<span>), text (" Part 2")
        assertEquals(3, children.getLength());
        assertTrue(children.item(0) instanceof Text);
        assertEquals("Part 1 ", children.item(0).getNodeValue());
        assertTrue(children.item(1) instanceof Element);
        assertEquals("span", children.item(1).getNodeName());
        assertTrue(children.item(2) instanceof Text);
        assertEquals(" Part 2", children.item(2).getNodeValue());
    }
}
