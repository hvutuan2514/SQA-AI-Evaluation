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
        values = new String[]{"first", "second", "third"};
        headerMap = new HashMap<String, Integer>();
        headerMap.put("first", 0);
        headerMap.put("second", 1);
        headerMap.put("third", 2);
        record = new CSVRecord(values, headerMap, "test comment", 1L);
    }

    @Test
    public void testGetByIndex() {
        assertEquals("first", record.get(0));
        assertEquals("second", record.get(1));
        assertEquals("third", record.get(2));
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
        assertEquals("first", record.get("first"));
        assertEquals("second", record.get("second"));
        assertEquals("third", record.get("third"));
    }

    @Test(expected = IllegalStateException.class)
    public void testGetByNameWithNullMapping() {
        CSVRecord recordNoHeader = new CSVRecord(values, null, null, 1L);
        recordNoHeader.get("first");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameUnmapped() {
        record.get("non_existent_column");
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByNameIndexOutOfBoundsInMapping() {
        Map<String, Integer> invalidMap = new HashMap<String, Integer>();
        invalidMap.put("out_of_bounds", 5);
        CSVRecord rec = new CSVRecord(values, invalidMap, null, 0L);
        rec.get("out_of_bounds");
    }

    @Test
    public void testGetByEnum() {
        Map<String, Integer> enumMap = new HashMap<String, Integer>();
        enumMap.put(Header.FIRST.name(), 0);
        enumMap.put(Header.SECOND.name(), 1);
        enumMap.put(Header.THIRD.name(), 2);
        CSVRecord enumRecord = new CSVRecord(values, enumMap, null, 1L);

        assertEquals("first", enumRecord.get(Header.FIRST));
        assertEquals("second", enumRecord.get(Header.SECOND));
        assertEquals("third", enumRecord.get(Header.THIRD));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testGetByEnumUnmapped() {
        record.get(Header.FIRST);
    }

    @Test
    public void testGetComment() {
        assertEquals("test comment", record.getComment());
        CSVRecord noCommentRecord = new CSVRecord(values, headerMap, null, 1L);
        assertNull(noCommentRecord.getComment());
    }

    @Test
    public void testGetRecordNumber() {
        assertEquals(1L, record.getRecordNumber());
        CSVRecord recWithHighNumber = new CSVRecord(values, headerMap, null, 9876543210L);
        assertEquals(9876543210L, recWithHighNumber.getRecordNumber());
    }

    @Test
    public void testIsConsistentWhenConsistent() {
        assertTrue(record.isConsistent());
    }

    @Test
    public void testIsConsistentWhenMappingIsNull() {
        CSVRecord rec = new CSVRecord(values, null, null, 1L);
        assertTrue(rec.isConsistent());
    }

    @Test
    public void testIsConsistentWhenInconsistent() {
        String[] shortValues = new String[]{"first", "second"};
        CSVRecord rec = new CSVRecord(shortValues, headerMap, null, 1L);
        assertFalse(rec.isConsistent());

        String[] longValues = new String[]{"first", "second", "third", "fourth"};
        CSVRecord rec2 = new CSVRecord(longValues, headerMap, null, 1L);
        assertFalse(rec2.isConsistent());
    }

    @Test
    public void testIsConsistentEmpty() {
        CSVRecord emptyRecord = new CSVRecord(new String[0], Collections.<String, Integer>emptyMap(), null, 0L);
        assertTrue(emptyRecord.isConsistent());
    }

    @Test
    public void testIsMapped() {
        assertTrue(record.isMapped("first"));
        assertTrue(record.isMapped("second"));
        assertTrue(record.isMapped("third"));
        assertFalse(record.isMapped("fourth"));
        assertFalse(record.isMapped(null));

        CSVRecord nullMapRecord = new CSVRecord(values, null, null, 1L);
        assertFalse(nullMapRecord.isMapped("first"));
    }

    @Test
    public void testIsSet() {
        assertTrue(record.isSet("first"));
        assertTrue(record.isSet("second"));
        assertTrue(record.isSet("third"));
        assertFalse(record.isSet("fourth"));

        Map<String, Integer> map = new HashMap<String, Integer>();
        map.put("first", 0);
        map.put("forthcoming", 3);
        CSVRecord rec = new CSVRecord(values, map, null, 1L);
        assertTrue(rec.isSet("first"));
        assertFalse(rec.isSet("forthcoming"));

        CSVRecord nullMapRecord = new CSVRecord(values, null, null, 1L);
        assertFalse(nullMapRecord.isSet("first"));
    }

    @Test
    public void testIterator() {
        List<String> list = new ArrayList<String>();
        for (String val : record) {
            list.add(val);
        }
        assertEquals(Arrays.asList(values), list);

        Iterator<String> it = record.iterator();
        assertTrue(it.hasNext());
        assertEquals("first", it.next());
        assertTrue(it.hasNext());
        assertEquals("second", it.next());
        assertTrue(it.hasNext());
        assertEquals("third", it.next());
        assertFalse(it.hasNext());

        try {
            it.next();
            fail("Expected NoSuchElementException");
        } catch (NoSuchElementException e) {
            // expected
        }
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testIteratorRemoveUnsupported() {
        Iterator<String> it = record.iterator();
        it.next();
        it.remove();
    }

    @Test
    public void testSize() {
        assertEquals(3, record.size());

        CSVRecord emptyRecord = new CSVRecord(new String[0], null, null, 0L);
        assertEquals(0, emptyRecord.size());

        CSVRecord nullValuesRecord = new CSVRecord(null, null, null, 0L);
        assertEquals(0, nullValuesRecord.size());
    }

    @Test
    public void testToMap() {
        Map<String, String> map = record.toMap();
        assertNotNull(map);
        assertEquals(3, map.size());
        assertEquals("first", map.get("first"));
        assertEquals("second", map.get("second"));
        assertEquals("third", map.get("third"));

        // Modifying the returned map must not affect the record
        map.put("first", "modified");
        assertEquals("first", record.get("first"));
    }

    @Test
    public void testToMapWithNullMapping() {
        CSVRecord rec = new CSVRecord(values, null, null, 1L);
        Map<String, String> map = rec.toMap();
        assertNotNull(map);
        assertTrue(map.isEmpty());
    }

    @Test
    public void testToMapWithInconsistentMapping() {
        Map<String, Integer> mapWithExtra = new HashMap<String, Integer>();
        mapWithExtra.put("first", 0);
        mapWithExtra.put("missing", 5);
        CSVRecord rec = new CSVRecord(values, mapWithExtra, null, 1L);

        Map<String, String> result = rec.toMap();
        assertEquals(1, result.size());
        assertEquals("first", result.get("first"));
        assertFalse(result.containsKey("missing"));
    }

    @Test
    public void testPutIn() {
        Map<String, String> customMap = new HashMap<String, String>();
        customMap.put("existing", "value");
        Map<String, String> returned = record.putIn(customMap);

        assertTrue(returned == customMap);
        assertEquals(4, returned.size());
        assertEquals("value", returned.get("existing"));
        assertEquals("first", returned.get("first"));
        assertEquals("second", returned.get("second"));
        assertEquals("third", returned.get("third"));

        CSVRecord nullMapRecord = new CSVRecord(values, null, null, 1L);
        Map<String, String> anotherMap = new HashMap<String, String>();
        anotherMap.put("a", "b");
        Map<String, String> returnedAnother = nullMapRecord.putIn(anotherMap);
        assertTrue(returnedAnother == anotherMap);
        assertEquals(1, returnedAnother.size());
    }

    @Test
    public void testToString() {
        assertEquals(Arrays.toString(values), record.toString());

        CSVRecord nullValues = new CSVRecord(null, null, null, 0L);
        assertEquals(Arrays.toString(new String[0]), nullValues.toString());
    }

    @Test
    public void testValues() {
        String[] actual = record.values();
        assertArrayEquals(values, actual);

        CSVRecord nullValuesRecord = new CSVRecord(null, null, null, 0L);
        assertNotNull(nullValuesRecord.values());
        assertEquals(0, nullValuesRecord.values().length);
    }

    @Test
    public void testSerialization() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ObjectOutputStream oos = new ObjectOutputStream(baos);
        oos.writeObject(record);
        oos.close();

        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        ObjectInputStream ois = new ObjectInputStream(bais);
        CSVRecord deserialized = (CSVRecord) ois.readObject();

        assertEquals(record.size(), deserialized.size());
        assertEquals(record.getComment(), deserialized.getComment());
        assertEquals(record.getRecordNumber(), deserialized.getRecordNumber());
        assertEquals(record.get("first"), deserialized.get("first"));
        assertEquals(record.get("second"), deserialized.get("second"));
        assertEquals(record.get("third"), deserialized.get("third"));
        assertEquals(record.toString(), deserialized.toString());
    }
}
