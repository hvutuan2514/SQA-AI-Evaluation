package org.jsoup.nodes;

import org.junit.Test;
import static org.junit.Assert.*;

public class AttributeB2Test {
    // write JUnit 4 tests for org.jsoup.nodes.Attribute here
   @Test
   public void testCreateAttribute() {
	Attribute attr = new Attribute("name", "John");
	assertEquals("name", attr.getKey());
	assertEquals("John", attr.getValue());
   }

   @Test
   public void testChangeValue() {
	Attribute attr = new Attribute("color", "red");
	attr.setValue("blue");
	assertEquals("blue", attr.getValue());
   }
}
