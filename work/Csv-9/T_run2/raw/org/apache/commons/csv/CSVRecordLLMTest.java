package org.apache.commons.csv;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.TreeMap;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for {@link CSVRecord}.
 */
public class CSVRecordLLMTest {

    private enum TestHeaders {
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
        record = new CSVRecord(values, headerMap, "test comment", 42L);
    }

    @Test
    public void testGetByIndex() {
        assertEquals("A", record.get(0));
        assertEquals("B", record.get(1));
        assertEquals("C", record.get(2));
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void testGetByIndexNegative() {
        record.get(-1);
    }

    @Test(expected = ArrayIndexOutOfBoundsException.class)
    public void testGetByIndexOutOfBounds() {
        record.get(3);
    }

    @Test
    public void testGetByName() {
        assertEquals("A", record.get("FIRST"));
        assertEquals("B", record.get("SECOND"));
        assertEquals("C", record.get("THIRD"));
    }

    @Test(expected = IllegalStateException.class)
    public void testGetByNameWhenMappingIsNull() {
        final CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        recordNoHeader.get("FIRST");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameNotFound() {
        record.get("NON_EXISTENT");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameNullHeader() {
        record.get((String) null);
    }

    @Test
    public void testGetByNameIndexOutOfBoundsInValues() {
        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("FIRST", 0);
        map.put("OUT_OF_BOUNDS", 5);
        final CSVRecord rec = new CSVRecord(new String[]{"val0"}, map, null, 1L);

        try {
            rec.get("OUT_OF_BOUNDS");
            fail("Expected IllegalArgumentException when column index is out of bounds in values array");
        } catch (final IllegalArgumentException e) {
            assertTrue(e.getMessage().contains("OUT_OF_BOUNDS"));
            assertTrue(e.getMessage().contains("5"));
        }
    }

    @Test
    public void testGetByEnum() {
        assertEquals("A", record.get(TestHeaders.FIRST));
        assertEquals("B", record.get(TestHeaders.SECOND));
        assertEquals("C", record.get(TestHeaders.THIRD));
    }

    @Test(expected = NullPointerException.class)
    public void testGetByEnumNull() {
        record.get((Enum<?>) null);
    }

    @Test
    public void testGetComment() {
        assertEquals("test comment", record.getComment());
        final CSVRecord recordWithoutComment = new CSVRecord(values, headerMap, null, 1L);
        assertNull(recordWithoutComment.getComment());
    }

    @Test
    public void testGetRecordNumber() {
        assertEquals(42L, record.getRecordNumber());
        final CSVRecord recordZero = new CSVRecord(values, headerMap, null, 0L);
        assertEquals(0L, recordZero.getRecordNumber());
        final CSVRecord recordNegative = new CSVRecord(values, headerMap, null, -5L);
        assertEquals(-5L, recordNegative.getRecordNumber());
    }

    @Test
    public void testSize() {
        assertEquals(3, record.size());

        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        assertEquals(0, emptyRecord.size());

        final CSVRecord nullValuesRecord = new CSVRecord(null, null, null, 1L);
        assertEquals(0, nullValuesRecord.size());
    }

    @Test
    public void testIsConsistent() {
        // Equal sizes
        assertTrue(record.isConsistent());

        // Null mapping is considered consistent per code: mapping == null || mapping.size() == values.length
        final CSVRecord noMappingRecord = new CSVRecord(values, null, null, 1L);
        assertTrue(noMappingRecord.isConsistent());

        // Mapping smaller than values
        final Map<String, Integer> smallerMap = new HashMap<String, Integer>();
        smallerMap.put("FIRST", 0);
        final CSVRecord inconsistentRecord1 = new CSVRecord(values, smallerMap, null, 1L);
        assertFalse(inconsistentRecord1.isConsistent());

        // Mapping larger than values
        final Map<String, Integer> largerMap = new HashMap<String, Integer>();
        largerMap.put("A", 0);
        largerMap.put("B", 1);
        largerMap.put("C", 2);
        largerMap.put("D", 3);
        final CSVRecord inconsistentRecord2 = new CSVRecord(values, largerMap, null, 1L);
        assertFalse(inconsistentRecord2.isConsistent());

        // Both empty
        final CSVRecord emptyBoth = new CSVRecord(new String[0], new HashMap<String, Integer>(), null, 1L);
        assertTrue(emptyBoth.isConsistent());
    }

    @Test
    public void testIsMapped() {
        assertTrue(record.isMapped("FIRST"));
        assertTrue(record.isMapped("SECOND"));
        assertTrue(record.isMapped("THIRD"));
        assertFalse(record.isMapped("FOURTH"));
        assertFalse(record.isMapped(null));

        final CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        assertFalse(recordNoHeader.isMapped("FIRST"));
    }

    @Test
    public void testIsSet() {
        assertTrue(record.isSet("FIRST"));
        assertTrue(record.isSet("SECOND"));
        assertTrue(record.isSet("THIRD"));
        assertFalse(record.isSet("NON_EXISTING"));

        // When mapping points beyond values array length
        final Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("VALID", 0);
        map.put("OUT_OF_BOUNDS", 5);
        final CSVRecord partialRecord = new CSVRecord(new String[]{"val0"}, map, null, 1L);

        assertTrue(partialRecord.isSet("VALID"));
        assertFalse(partialRecord.isSet("OUT_OF_BOUNDS"));

        // When mapping is null
        final CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        assertFalse(recordNoHeader.isSet("FIRST"));
    }

    @Test
    public void testIterator() {
        final Iterator<String> it = record.iterator();
        assertNotNull(it);
        final List<String> list = new ArrayList<String>();
        while (it.hasNext()) {
            list.add(it.next());
        }
        assertEquals(Arrays.asList("A", "B", "C"), list);
        assertFalse(it.hasNext());

        try {
            it.next();
            fail("Expected NoSuchElementException when iterator is exhausted");
        } catch (final NoSuchElementException expected) {
            // expected
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testIteratorRemoveNotSupported() {
        final Iterator<String> it = record.iterator();
        it.next();
        it.remove();
    }

    @Test
    public void testIteratorEmpty() {
        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        final Iterator<String> it = emptyRecord.iterator();
        assertFalse(it.hasNext());
    }

    @Test
    public void testToMap() {
        final Map<String, String> map = record.toMap();
        assertEquals(3, map.size());
        assertEquals("A", map.get("FIRST"));
        assertEquals("B", map.get("SECOND"));
        assertEquals("C", map.get("THIRD"));

        // Modifying the returned map should not alter the record
        map.put("FIRST", "MODIFIED");
        assertEquals("A", record.get("FIRST"));
    }

    @Test
    public void testToMapWithoutHeaders() {
        final CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        final Map<String, String> map = recordNoHeader.toMap();
        assertNotNull(map);
        assertTrue(map.isEmpty());
    }

    @Test
    public void testToMapWithPartialHeader() {
        final Map<String, Integer> mapWithExtra = new HashMap<String, Integer>();
        mapWithExtra.put("FIRST", 0);
        mapWithExtra.put("SECOND", 1);
        mapWithExtra.put("THIRD", 5); // index 5 is out of bounds for values length 2
        final CSVRecord partial = new CSVRecord(new String[]{"v0", "v1"}, mapWithExtra, null, 1L);

        final Map<String, String> resultMap = partial.toMap();
        assertEquals(2, resultMap.size());
        assertEquals("v0", resultMap.get("FIRST"));
        assertEquals("v1", resultMap.get("SECOND"));
        assertFalse(resultMap.containsKey("THIRD"));
    }

    @Test
    public void testPutIn() {
        final Map<String, String> targetMap = new TreeMap<String, String>();
        targetMap.put("EXISTING", "OLD");

        final Map<String, String> returnedMap = record.putIn(targetMap);
        assertTrue(returnedMap == targetMap); // Same instance returned
        assertEquals(4, returnedMap.size());
        assertEquals("OLD", returnedMap.get("EXISTING"));
        assertEquals("A", returnedMap.get("FIRST"));
        assertEquals("B", returnedMap.get("SECOND"));
        assertEquals("C", returnedMap.get("THIRD"));
    }

    @Test
    public void testPutInWithoutHeaders() {
        final CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        final Map<String, String> targetMap = new HashMap<String, String>();
        targetMap.put("EXISTING", "VALUE");

        final Map<String, String> returnedMap = recordNoHeader.putIn(targetMap);
        assertEquals(1, returnedMap.size());
        assertEquals("VALUE", returnedMap.get("EXISTING"));
    }

    @Test
    public void testValues() {
        final String[] actualValues = record.values();
        assertArrayEquals(new String[]{"A", "B", "C"}, actualValues);

        final CSVRecord nullValuesRecord = new CSVRecord(null, null, null, 1L);
        assertArrayEquals(new String[0], nullValuesRecord.values());
    }

    @Test
    public void testToString() {
        assertEquals(Arrays.toString(values), record.toString());

        final CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 1L);
        assertEquals("[]", emptyRecord.toString());
    }

    @Test
    public void testSerialization() throws Exception {
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        final ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(record);
        oos.flush();
        oos.close();

        final ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        final ObjectInputStream ois = new ObjectInputStream(bais);
        final Object deserialized = ois.readObject();
        ois.close();

        assertTrue(deserialized instanceof CSVRecord);
        final CSVRecord readRecord = (CSVRecord) deserialized;
        assertEquals(record.getRecordNumber(), readRecord.getRecordNumber());
        assertEquals(record.getComment(), readRecord.getComment());
        assertEquals(record.size(), readRecord.size());
        assertEquals(record.get(0), readRecord.get(0));
        assertEquals(record.get(1), readRecord.get(1));
        assertEquals(record.get(2), readRecord.get(2));
        assertEquals(record.get("FIRST"), readRecord.get("FIRST"));
        assertEquals(record.get("SECOND"), readRecord.get("SECOND"));
        assertEquals(record.get("THIRD"), readRecord.get("THIRD"));
    }
}
