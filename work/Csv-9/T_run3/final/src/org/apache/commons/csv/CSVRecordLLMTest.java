package org.apache.commons.csv;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;

import org.junit.Before;
import org.junit.Test;

public class CSVRecordLLMTest {

    private enum Header {
        FIRST, SECOND, THIRD
    }

    private String[] values;
    private Map<String, Integer> headerMap;
    private CSVRecord record;

    @Before
    public void setUp() {
        values = new String[]{"A", "B", "C"};
        headerMap = new HashMap<String, Integer>();
        headerMap.put("FIRST", 0);
        headerMap.put("SECOND", 1);
        headerMap.put("THIRD", 2);
        record = new CSVRecord(values, headerMap, "comment text", 100L);
    }

    @Test
    public void testConstructorWithNullValues() {
        final CSVRecord rec = new CSVRecord(null, headerMap, "comment", 1L);
        assertEquals(0, rec.size());
        assertNotNull(rec.values());
        assertEquals(0, rec.values().length);
        assertEquals("[]", rec.toString());
    }

    @Test
    public void testGetByIndex() {
        assertEquals("A", record.get(0));
        assertEquals("B", record.get(1));
        assertEquals("C", record.get(2));
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void testGetByIndexOutOfBoundsPositive() {
        record.get(3);
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void testGetByIndexNegative() {
        record.get(-1);
    }

    @Test
    public void testGetByNameSuccess() {
        assertEquals("A", record.get("FIRST"));
        assertEquals("B", record.get("SECOND"));
        assertEquals("C", record.get("THIRD"));
    }

    @Test(expected = IllegalStateException.class)
    public void testGetByNameWhenMappingIsNull() {
        final CSVRecord rec = new CSVRecord(values, null, null, 1L);
        rec.get("FIRST");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameWhenNameNotMapped() {
        record.get("UNKNOWN");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameWhenIndexBeyondValuesLength() {
        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("FIRST", 0);
        map.put("OUT_OF_BOUNDS", 5);
        final CSVRecord shortRecord = new CSVRecord(new String[]{"value0"}, map, null, 1L);

        shortRecord.get("OUT_OF_BOUNDS");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameWhenIndexIsNegative() {
        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("NEGATIVE", -1);
        final CSVRecord badRecord = new CSVRecord(new String[]{"value0"}, map, null, 1L);

        badRecord.get("NEGATIVE");
    }

    @Test
    public void testGetByEnumSuccess() {
        assertEquals("A", record.get(Header.FIRST));
        assertEquals("B", record.get(Header.SECOND));
        assertEquals("C", record.get(Header.THIRD));
    }

    @Test(expected = NullPointerException.class)
    public void testGetByEnumNull() {
        record.get((Enum<?>) null);
    }

    @Test
    public void testGetComment() {
        assertEquals("comment text", record.getComment());

        final CSVRecord noComment = new CSVRecord(values, headerMap, null, 1L);
        assertNull(noComment.getComment());
    }

    @Test
    public void testGetRecordNumber() {
        assertEquals(100L, record.getRecordNumber());

        final CSVRecord zeroRecord = new CSVRecord(values, headerMap, null, 0L);
        assertEquals(0L, zeroRecord.getRecordNumber());

        final CSVRecord negativeRecord = new CSVRecord(values, headerMap, null, -5L);
        assertEquals(-5L, negativeRecord.getRecordNumber());
    }

    @Test
    public void testIsConsistentWhenMappingIsNull() {
        final CSVRecord rec = new CSVRecord(values, null, null, 1L);
        assertTrue(rec.isConsistent());

        final CSVRecord emptyRec = new CSVRecord(new String[0], null, null, 1L);
        assertTrue(emptyRec.isConsistent());
    }

    @Test
    public void testIsConsistentWhenMappingMatchesValuesLength() {
        assertTrue(record.isConsistent());
    }

    @Test
    public void testIsConsistentWhenMappingDoesNotMatchValuesLength() {
        final Map<String, Integer> partialMap = new HashMap<String, Integer>();
        partialMap.put("FIRST", 0);
        final CSVRecord inconsistentRecord = new CSVRecord(values, partialMap, null, 1L);
        assertFalse(inconsistentRecord.isConsistent());

        partialMap.put("SECOND", 1);
        partialMap.put("THIRD", 2);
        partialMap.put("FOURTH", 3);
        final CSVRecord inconsistentRecord2 = new CSVRecord(values, partialMap, null, 1L);
        assertFalse(inconsistentRecord2.isConsistent());
    }

    @Test
    public void testIsMapped() {
        assertTrue(record.isMapped("FIRST"));
        assertTrue(record.isMapped("SECOND"));
        assertTrue(record.isMapped("THIRD"));
        assertFalse(record.isMapped("FOURTH"));
        assertFalse(record.isMapped(null));

        final CSVRecord recNoMap = new CSVRecord(values, null, null, 1L);
        assertFalse(recNoMap.isMapped("FIRST"));
    }

    @Test
    public void testIsSet() {
        assertTrue(record.isSet("FIRST"));
        assertTrue(record.isSet("SECOND"));
        assertTrue(record.isSet("THIRD"));
        assertFalse(record.isSet("UNKNOWN"));

        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("COL0", 0);
        map.put("COL1", 1);
        map.put("COL2", 2);
        final CSVRecord partialRecord = new CSVRecord(new String[]{"val0"}, map, null, 1L);

        assertTrue(partialRecord.isSet("COL0"));
        assertFalse(partialRecord.isSet("COL1"));
        assertFalse(partialRecord.isSet("COL2"));
        assertFalse(partialRecord.isSet("UNKNOWN"));

        final CSVRecord recNoMap = new CSVRecord(values, null, null, 1L);
        assertFalse(recNoMap.isSet("FIRST"));
    }

    @Test
    public void testIterator() {
        final Iterator<String> it = record.iterator();
        assertTrue(it.hasNext());
        assertEquals("A", it.next());
        assertTrue(it.hasNext());
        assertEquals("B", it.next());
        assertTrue(it.hasNext());
        assertEquals("C", it.next());
        assertFalse(it.hasNext());
    }

    @Test(expected = NoSuchElementException.class)
    public void testIteratorExhausted() {
        final Iterator<String> it = record.iterator();
        while (it.hasNext()) {
            it.next();
        }
        it.next();
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testIteratorRemoveUnsupported() {
        final Iterator<String> it = record.iterator();
        if (it.hasNext()) {
            it.next();
            it.remove();
        }
    }

    @Test
    public void testIteratorEmptyRecord() {
        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        final Iterator<String> it = emptyRecord.iterator();
        assertFalse(it.hasNext());
    }

    @Test
    public void testSize() {
        assertEquals(3, record.size());

        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        assertEquals(0, emptyRecord.size());

        final CSVRecord singleRecord = new CSVRecord(new String[]{"only"}, null, null, 1L);
        assertEquals(1, singleRecord.size());
    }

    @Test
    public void testToMap() {
        final Map<String, String> map = record.toMap();
        assertEquals(3, map.size());
        assertEquals("A", map.get("FIRST"));
        assertEquals("B", map.get("SECOND"));
        assertEquals("C", map.get("THIRD"));

        // Verify modifying the returned map does not affect record
        map.put("FIRST", "MODIFIED");
        assertEquals("A", record.get("FIRST"));
    }

    @Test
    public void testToMapWithNullMapping() {
        final CSVRecord recNoMap = new CSVRecord(values, null, null, 1L);
        final Map<String, String> map = recNoMap.toMap();
        assertNotNull(map);
        assertTrue(map.isEmpty());
    }

    @Test
    public void testToMapWithPartialValues() {
        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("FIRST", 0);
        map.put("SECOND", 1);
        map.put("THIRD", 2);
        final CSVRecord shortRecord = new CSVRecord(new String[]{"A"}, map, null, 1L);

        final Map<String, String> resultMap = shortRecord.toMap();
        assertEquals(1, resultMap.size());
        assertEquals("A", resultMap.get("FIRST"));
        assertFalse(resultMap.containsKey("SECOND"));
        assertFalse(resultMap.containsKey("THIRD"));
    }

    @Test
    public void testPutIn() {
        final Map<String, String> destination = new HashMap<String, String>();
        destination.put("PRE_EXISTING", "VAL");
        final Map<String, String> result = record.putIn(destination);

        assertEquals(destination, result);
        assertEquals(4, result.size());
        assertEquals("VAL", result.get("PRE_EXISTING"));
        assertEquals("A", result.get("FIRST"));
        assertEquals("B", result.get("SECOND"));
        assertEquals("C", result.get("THIRD"));
    }

    @Test
    public void testPutInWithNullMapping() {
        final CSVRecord recNoMap = new CSVRecord(values, null, null, 1L);
        final Map<String, String> destination = new HashMap<String, String>();
        destination.put("KEY", "VALUE");

        final Map<String, String> result = recNoMap.putIn(destination);
        assertEquals(destination, result);
        assertEquals(1, result.size());
        assertEquals("VALUE", result.get("KEY"));
    }

    @Test
    public void testToString() {
        assertEquals("[A, B, C]", record.toString());

        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        assertEquals("[]", emptyRecord.toString());
    }

    @Test
    public void testValues() {
        final String[] actual = record.values();
        assertArrayEquals(values, actual);
    }

    @Test
    public void testSerialization() throws Exception {
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        final ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(record);
        oos.flush();

        final ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        final ObjectInputStream ois = new ObjectInputStream(bais);
        final CSVRecord deserialized = (CSVRecord) ois.readObject();

        assertEquals(record.getRecordNumber(), deserialized.getRecordNumber());
        assertEquals(record.getComment(), deserialized.getComment());
        assertEquals(record.size(), deserialized.size());
        assertArrayEquals(record.values(), deserialized.values());
        assertEquals(record.get("FIRST"), deserialized.get("FIRST"));
        assertEquals(record.get("SECOND"), deserialized.get("SECOND"));
        assertEquals(record.get("THIRD"), deserialized.get("THIRD"));
    }
}
