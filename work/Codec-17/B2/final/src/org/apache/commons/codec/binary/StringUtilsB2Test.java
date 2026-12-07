package org.apache.commons.codec.binary;

import org.junit.Test;
import static org.junit.Assert.*;

public class StringUtilsB2Test {
    // write JUnit 4 tests for org.apache.commons.codec.binary.StringUtils here
    @Test 
    public void testNewStringUtf8() throws Exception {
	byte[] bytes = "Hello".getBytes("UTF8");
	assertEquals("Hello", StringUtils.newStringUtf8(bytes));
   }

   @Test
   public void testGetBytesUtf8() throws Exception {
	byte[] expected = "Hello".getBytes("UTF8");
	assertArrayEquals(expected, StringUtils.getBytesUtf8("Hello"));
  }
}
