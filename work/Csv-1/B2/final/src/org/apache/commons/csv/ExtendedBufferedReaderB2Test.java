package org.apache.commons.csv;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.StringReader;
import java.io.IOException;

public class ExtendedBufferedReaderB2Test {
    // write JUnit 4 tests for org.apache.commons.csv.ExtendedBufferedReader here

    @Test
    public void testReadLineNormal() throws Exception {
	ExtendedBufferedReader reader = new ExtendedBufferedReader(new StringReader("hello\nworld"));

	String line = reader.readLine();

	assertEquals("hello", line);

    }


    @Test(expected = IOException.class)
    public void testReadAfterClose() throws Exception {
	ExtendedBufferedReader reader = new ExtendedBufferedReader(new StringReader("abc"));

	reader.close();
	reader.read();

    }
}
