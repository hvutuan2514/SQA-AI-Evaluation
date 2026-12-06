package org.apache.commons.csv;

import org.junit.Test;
import static org.junit.Assert.*;
import java.io.StringWriter;


public class CSVPrinterB2Test {
    // write JUnit 4 tests for org.apache.commons.csv.CSVPrinter here
   // 1. Normal case: print a value
   @Test
   public void testPrint() throws Exception {
	StringWriter out = new StringWriter();
	CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT);
	
	printer.print("hello");

	assertEquals("hello", out.toString());
   }

   // 2. Edge case: null value
   @Test
   public void testNull() throws Exception {
	StringWriter out = new StringWriter();
	CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT);

	printer.printRecord("a", null, "b");

	assertEquals("a,,b\r\n", out.toString());
   }


   // 3. Exception case: null record array
   @Test(expected = NullPointerException.class)
   public void testNullRecordArray() throws Exception {
	StringWriter out = new StringWriter();
	CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT);

	printer.printRecord((Object[]) null);

   } 

}
