package org.apache.commons.codec.binary;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

public class Base64InputStreamB2Test {
    // write JUnit 4 tests for org.apache.commons.codec.binary.Base64InputStream here

   @Test
   public void testDecodeBase64() throws Exception {
	byte[] input = "SGVsbG8=".getBytes("UTF-8");
	Base64InputStream stream = new Base64InputStream(new ByteArrayInputStream(input));

	ByteArrayOutputStream output = new ByteArrayOutputStream();
	int value;

	while ((value = stream.read()) != -1) {
		output.write(value);
        }
        assertEquals("Hello", output.toString("UTF-8"));
   }
}
