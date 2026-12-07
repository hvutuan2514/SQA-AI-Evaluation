package org.jsoup.parser;

import org.junit.Test;
import static org.junit.Assert.*;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

public class XmlTreeBuilderB2Test {
    // write JUnit 4 tests for org.jsoup.parser.XmlTreeBuilder here
   
    @Test
    public void testParseSimpleXml() {
	Document doc = Parser.xmlParser().parseInput("<name>John</name>", "");
	assertEquals("John", doc.select("name").text());
    }

    @Test
    public void testParseMultipleElements() {
	Document doc = Parser.xmlParser().parseInput("<person><name>John</name><age>22</age></person>", "");
	assertEquals("John", doc.select("name").text());
	assertEquals("22", doc.select("age").text());
   }
}
