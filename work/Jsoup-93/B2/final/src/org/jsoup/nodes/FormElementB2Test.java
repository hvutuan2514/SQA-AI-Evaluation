package org.jsoup.nodes;

import org.junit.Test;
import static org.junit.Assert.*;
import org.jsoup.Jsoup;

public class FormElementB2Test {
    // write JUnit 4 tests for org.jsoup.nodes.FormElement here

   @Test
   public void testCreateForm() { 
	Document doc = Jsoup.parse("<form><input name='username'></form>");
	FormElement form = (FormElement) doc.select("form").first();
	assertNotNull(form);
  }

}
