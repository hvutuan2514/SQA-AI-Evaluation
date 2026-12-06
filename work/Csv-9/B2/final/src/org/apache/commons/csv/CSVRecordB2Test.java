package org.apache.commons.csv;

import org.junit.Test;
import static org.junit.Assert.*;

public class CSVRecordB2Test {
    // write JUnit 4 tests for org.apache.commons.csv.CSVRecord here

    // 1. Normal case: size()
    @Test
    public void testSizeNormal() throws Exception {
	CSVParser parser = CSVParser.parse("a,b,c", CSVFormat.DEFAULT);
	CSVRecord record = parser.getRecords().get(0);

	assertEquals(3, record.size());
    }

    // 2. Edge case: empty value
    @Test
    public void testEmptyValue() throws Exception {
	CSVParser parser = CSVParser.parse("a,,c", CSVFormat.DEFAULT);
	CSVRecord record = parser.getRecords().get(0);

	assertEquals(3, record.size());
	assertEquals("a", record.get(0));
	assertEquals("", record.get(1));

    }

    // 3. Exception case: asking for index that doesn't exist
    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void testGetBadIndex() throws Exception {
	CSVParser parser = CSVParser.parse("a,b", CSVFormat.DEFAULT);
	CSVRecord record = parser.getRecords().get(0);

	record.get(5);

    }
}
	

