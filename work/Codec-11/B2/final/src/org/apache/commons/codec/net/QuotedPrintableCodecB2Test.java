package org.apache.commons.codec.net;

import org.junit.Test;
import static org.junit.Assert.*;

public class QuotedPrintableCodecB2Test {
    // write JUnit 4 tests for org.apache.commons.codec.net.QuotedPrintableCodec here\
    @Test
    public void testEncodeSimpleText() throws Exception {
	QuotedPrintableCodec codec = new QuotedPrintableCodec();
	String result = codec.encode("Hello");
	assertEquals("Hello", result);
    }
}
