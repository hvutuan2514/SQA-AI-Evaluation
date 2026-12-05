package org.jsoup.parser;

import org.jsoup.nodes.CDataNode;
import org.jsoup.nodes.Comment;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.DocumentType;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.nodes.XmlDeclaration;
import org.junit.Before;
import org.junit.Test;

import java.io.StringReader;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class XmlTreeBuilderLLMTest {

    private XmlTreeBuilder treeBuilder;

    @Before
    public void setUp() {
        treeBuilder = new XmlTreeBuilder();
    }

    @Test
    public void testDefaultSettingsPreservesCase() {
        ParseSettings settings = treeBuilder.defaultSettings();
        assertEquals(ParseSettings.preserveCase, settings);
        assertTrue(settings.preserveTagCase());
        assertTrue(settings.preserveAttributeCase());
    }

    @Test
    public void testParseStringBasicXml() {
        String xml = "<root id=\"1\"><child>Hello World</child></root>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        assertEquals(Document.OutputSettings.Syntax.xml, doc.outputSettings().syntax());
        assertEquals("http://example.com/", doc.baseUri());

        Element root = doc.child(0);
        assertEquals("root", root.tagName());
        assertEquals("1", root.attr("id"));

        Element child = root.child(0);
        assertEquals("child", child.tagName());
        assertEquals("Hello World", child.text());
    }

    @Test
    public void testParseReaderBasicXml() {
        String xml = "<note><to>User</to></note>";
        Document doc = treeBuilder.parse(new StringReader(xml), "http://example.com/");

        assertNotNull(doc);
        assertEquals(1, doc.children().size());
        Element note = doc.child(0);
        assertEquals("note", note.tagName());
        assertEquals("User", note.child(0).text());
    }

    @Test
    public void testCasePreservationInTagsAndAttributes() {
        String xml = "<CamelCase TagAttr=\"Value\"><ChildElement childAttr=\"childVal\"/></CamelCase>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element camelCase = doc.child(0);
        assertEquals("CamelCase", camelCase.tagName());
        assertEquals("Value", camelCase.attr("TagAttr"));

        Element child = camelCase.child(0);
        assertEquals("ChildElement", child.tagName());
        assertEquals("childVal", child.attr("childAttr"));
    }

    @Test
    public void testSelfClosingUnknownTags() {
        String xml = "<root><customSelfClosing attr=\"val\"/><normal>text</normal></root>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element root = doc.child(0);
        assertEquals(2, root.children().size());

        Element custom = root.child(0);
        assertEquals("customSelfClosing", custom.tagName());
        assertTrue(custom.tag().isSelfClosing());
        assertEquals("val", custom.attr("attr"));

        Element normal = root.child(1);
        assertEquals("normal", normal.tagName());
        assertEquals("text", normal.text());
    }

    @Test
    public void testCDataNodeParsed() {
        String xml = "<data><![CDATA[<unescaped> & \"data\" here]]></data>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element data = doc.child(0);
        assertEquals(1, data.childNodeSize());
        Node child = data.childNode(0);

        assertTrue("Expected CDataNode but got " + child.getClass().getName(), child instanceof CDataNode);
        CDataNode cdata = (CDataNode) child;
        assertEquals("<unescaped> & \"data\" here", cdata.text());
    }

    @Test
    public void testCommentNodeParsed() {
        String xml = "<root><!-- This is a comment --></root>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element root = doc.child(0);
        assertEquals(1, root.childNodeSize());
        Node child = root.childNode(0);

        assertTrue(child instanceof Comment);
        Comment comment = (Comment) child;
        assertEquals(" This is a comment ", comment.getData());
        assertFalse(comment.asXmlDeclaration() != null && !(child instanceof Comment));
    }

    @Test
    public void testXmlDeclarationFromBogusCommentStartingWithQuestionMark() {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><root/>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        assertEquals(2, doc.childNodeSize());
        Node firstNode = doc.childNode(0);

        assertTrue("Expected XmlDeclaration but got " + firstNode.getClass().getName(), firstNode instanceof XmlDeclaration);
        XmlDeclaration decl = (XmlDeclaration) firstNode;
        assertEquals("xml", decl.name());
        assertEquals("1.0", decl.attr("version"));
        assertEquals("UTF-8", decl.attr("encoding"));
        assertFalse(decl.toString().startsWith("<!"));
    }

    @Test
    public void testProcessingInstructionFromBogusCommentStartingWithExclamation() {
        String xml = "<!instruction key=\"val\"?><root/>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Node firstNode = doc.childNode(0);
        assertTrue("Expected XmlDeclaration but got " + firstNode.getClass().getName(), firstNode instanceof XmlDeclaration);
        XmlDeclaration decl = (XmlDeclaration) firstNode;
        assertEquals("instruction", decl.name());
        assertEquals("val", decl.attr("key"));
    }

    @Test
    public void testShortBogusCommentsNotConvertedToDeclaration() {
        Token.Comment shortBogusComment = new Token.Comment();
        shortBogusComment.bogus = true;
        shortBogusComment.getData().append("?");

        treeBuilder.initialiseParse(new StringReader(""), "http://example.com/", ParseErrorList.noTracking(), ParseSettings.preserveCase);
        treeBuilder.process(shortBogusComment);

        Document doc = treeBuilder.doc;
        assertEquals(1, doc.childNodeSize());
        assertTrue("Expected Comment node for short bogus comment", doc.childNode(0) instanceof Comment);
        assertEquals("?", ((Comment) doc.childNode(0)).getData());
    }

    @Test
    public void testDoctypeParsed() {
        String xml = "<!DOCTYPE html PUBLIC \"-//W3C//DTD XHTML 1.0 Strict//EN\" \"http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd\"><root/>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Node firstNode = doc.childNode(0);
        assertTrue("Expected DocumentType but got " + firstNode.getClass().getName(), firstNode instanceof DocumentType);

        DocumentType doctype = (DocumentType) firstNode;
        assertEquals("html", doctype.name());
        assertEquals("-//W3C//DTD XHTML 1.0 Strict//EN", doctype.publicId());
        assertEquals("http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd", doctype.systemId());
    }

    @Test
    public void testPopStackToCloseOutOfOrderClosingTags() {
        // Closing an outer tag early should pop elements above it on the stack
        String xml = "<a><b><c></a><d/>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        // After </a> closes <a>, <b> and <c> are popped as well. <d> should then attach to doc.
        assertEquals(2, doc.children().size());
        Element a = doc.child(0);
        assertEquals("a", a.tagName());
        Element d = doc.child(1);
        assertEquals("d", d.tagName());

        Element b = a.child(0);
        assertEquals("b", b.tagName());
        Element c = b.child(0);
        assertEquals("c", c.tagName());
        assertEquals(0, c.children().size());
    }

    @Test
    public void testPopStackToCloseUnmatchedEndTagIgnored() {
        String xml = "<root><child></unmatched></child></root>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element root = doc.child(0);
        assertEquals("root", root.tagName());
        assertEquals(1, root.children().size());
        assertEquals("child", root.child(0).tagName());
    }

    @Test
    public void testParseFragment() {
        String fragment = "<item id=\"1\">One</item><item id=\"2\">Two</item>";
        List<Node> nodes = treeBuilder.parseFragment(fragment, "http://example.com/", ParseErrorList.noTracking(), ParseSettings.preserveCase);

        assertEquals(2, nodes.size());
        assertTrue(nodes.get(0) instanceof Element);
        assertTrue(nodes.get(1) instanceof Element);

        Element item1 = (Element) nodes.get(0);
        assertEquals("item", item1.tagName());
        assertEquals("1", item1.attr("id"));
        assertEquals("One", item1.text());

        Element item2 = (Element) nodes.get(1);
        assertEquals("item", item2.tagName());
        assertEquals("2", item2.attr("id"));
        assertEquals("Two", item2.text());
    }

    @Test
    public void testProcessEofToken() {
        treeBuilder.initialiseParse(new StringReader("<root/>"), "http://example.com/", ParseErrorList.noTracking(), ParseSettings.preserveCase);
        Token.EOF eof = new Token.EOF();
        boolean result = treeBuilder.process(eof);
        assertTrue(result);
    }

    @Test
    public void testEmptyXmlProducesEmptyDocWithXmlSyntax() {
        Document doc = treeBuilder.parse("", "http://example.com/");
        assertNotNull(doc);
        assertEquals(0, doc.childNodeSize());
        assertEquals(Document.OutputSettings.Syntax.xml, doc.outputSettings().syntax());
    }

    @Test
    public void testConsecutiveTextAndWhitespacePreserved() {
        String xml = "<p>Line 1\n  Line 2</p>";
        Document doc = treeBuilder.parse(xml, "http://example.com/");

        Element p = doc.child(0);
        assertEquals(1, p.childNodeSize());
        assertTrue(p.childNode(0) instanceof TextNode);
        assertEquals("Line 1\n  Line 2", ((TextNode) p.childNode(0)).getWholeText());
    }
}
