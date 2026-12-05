package org.jsoup.parser;

Document doc = tb.parse("<root><item id=\"1\"><item id=\"2\"/></item></root>", "http://example.com");
Element root = doc.child(0);
assertEquals(1, root.children().size());
Element item1 = root.child(0);
assertEquals("1", item1.attr("id"));
assertEquals(1, item1.children().size());
Element item2 = item1.child(0);
assertEquals("2", item2.attr("id"));
