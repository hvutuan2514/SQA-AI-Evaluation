package org.jsoup.helper;

import org.junit.Test;
import static org.junit.Assert.*;
import org.jsoup.nodes.Document;
import org.jsoup.Jsoup;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

public class W3CDomB2Test {
    // write JUnit 4 tests for org.jsoup.helper.W3CDom here

   @Test
   public void testConvertHtmlToDocument(){
	Document doc = Jsoup.parse("<p>Hello World</p>");
	org.w3c.dom.Document result = new W3CDom().fromJsoup(doc);
	assertNotNull(result);
  }
}
