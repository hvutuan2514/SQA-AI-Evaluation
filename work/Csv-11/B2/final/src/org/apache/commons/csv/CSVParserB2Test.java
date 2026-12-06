package org.apache.commons.csv;

import org.junit.Test;
import static org.junit.Assert.*;

public class CSVParserB2Test {
    // write JUnit 4 tests for org.apache.commons.csv.CSVParser here

   @Test
   public void testClose() throws Exception {
	CSVParser parser = CSVParser.parse("a,b", CSVFormat.DEFAULT);
	parser.close();

	assertTrue(parser.isClosed());
   }

   @Test
   public void testEmptyCase() throws Exception {
	CSVParser parser = CSVParser.parse("", CSVFormat.DEFAULT);

	assertEquals(0, parser.getRecords().size());
   }

   @Test(expected = java.io.IOException.class)
   public void testQuotes() throws Exception {
	CSVParser.parse("\"abc", CSVFormat.DEFAULT).getRecords();
   }
}
