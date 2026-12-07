
package org.jsoup.helper;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.InputStream;
import org.jsoup.nodes.Document;
import java.io.ByteArrayInputStream;

public class DataUtilB2Test {
    // write JUnit 4 tests for org.jsoup.helper.DataUtil here

   @Test
   public void testEmptyInput() throws Exception {
	InputStream input = new ByteArrayInputStream(new byte[0]);
	Document doc = DataUtil.load(input, "UTF-8", "");
	assertNotNull(doc);
   }

   @Test
   public void testReadToByteBuffer() throws Exception {
	InputStream input = new ByteArrayInputStream("Hello".getBytes("UTF-8"));
	assertNotNull(DataUtil.readToByteBuffer(input, 0));
   }
}
