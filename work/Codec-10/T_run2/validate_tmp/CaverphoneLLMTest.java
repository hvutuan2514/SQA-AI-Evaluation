package org.apache.commons.codec.language;

import org.apache.commons.codec.EncoderException;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link Caverphone}.
 */
public class CaverphoneLLMTest {

    private Caverphone caverphone;

    @Before
    public void setUp() {
        caverphone = new Caverphone();
    }

    @Test
    public void testCaverphoneNullAndEmptyInput() {
        assertEquals("1111111111", caverphone.caverphone(null));
        assertEquals("1111111111", caverphone.caverphone(""));
    }

    @Test
    public void testCaverphoneNonAlphaInput() {
        // Non-alpha characters should be removed, leaving empty string -> "1111111111"
        assertEquals("1111111111", caverphone.caverphone("123456"));
        assertEquals("1111111111", caverphone.caverphone("   "));
        assertEquals("1111111111", caverphone.caverphone("!@#$%^&*()_+"));
    }

    @Test
    public void testCaverphoneOutputLengthIsAlwaysTen() {
        String[] samples = {
            "a", "Peter", "Stevenson", "Washington", "Alexander",
            "hyperbolic", "internationalization", "123abc456"
        };
        for (String sample : samples) {
            String encoded = caverphone.caverphone(sample);
            assertNotNull("Encoded result should not be null", encoded);
            assertEquals("Encoded result length must be 10 for: " + sample, 10, encoded.length());
        }
    }

    @Test
    public void testCaverphoneCaseInsensitivity() {
        assertEquals(caverphone.caverphone("stevenson"), caverphone.caverphone("STEVENSON"));
        assertEquals(caverphone.caverphone("Peter"), caverphone.caverphone("pETEr"));
    }

    @Test
    public void testCaverphonePhoneticEquivalence() {
        // Known homophones or equivalent sound patterns
        assertEquals(caverphone.caverphone("Stevenson"), caverphone.caverphone("Stephenson"));
        assertEquals(caverphone.caverphone("Smith"), caverphone.caverphone("Smyth"));
    }

    @Test
    public void testCaverphoneSpecificRules() {
        // Final 'e' dropped: "face" becomes "fac"
        assertEquals("FK11111111", caverphone.caverphone("face"));

        // Special prefix rules
        assertEquals("cou2f".replaceAll("2", "").replaceAll("ou", "").toUpperCase().charAt(0) + "...",
                "KF11111111", caverphone.caverphone("cough"));
        assertEquals("RF11111111", caverphone.caverphone("rough"));
        assertEquals("TF11111111", caverphone.caverphone("tough"));
        assertEquals("ANF1111111", caverphone.caverphone("enough"));
        assertEquals("TRF1111111", caverphone.caverphone("trough"));
        assertEquals("NM11111111", caverphone.caverphone("gnome"));

        // End replacement mb$ -> m2
        assertEquals("KLM1111111", caverphone.caverphone("climb"));

        // Regular word "Peter"
        assertEquals("PTA1111111", caverphone.caverphone("Peter"));
    }

    @Test
    public void testEncodeString() {
        assertEquals(caverphone.caverphone("test"), caverphone.encode("test"));
        assertEquals("1111111111", caverphone.encode((String) null));
        assertEquals("1111111111", caverphone.encode(""));
    }

    @Test
    public void testEncodeObjectWithString() throws EncoderException {
        Object result = caverphone.encode((Object) "Stevenson");
        assertTrue("Result must be a String", result instanceof String);
        assertEquals(caverphone.caverphone("Stevenson"), result);
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectWithNonStringThrowsException() throws EncoderException {
        caverphone.encode(Integer.valueOf(42));
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectWithNullThrowsException() throws EncoderException {
        caverphone.encode((Object) null);
    }

    @Test
    public void testIsCaverphoneEqual() {
        assertTrue(caverphone.isCaverphoneEqual("Stevenson", "Stephenson"));
        assertTrue(caverphone.isCaverphoneEqual("Peter", "PETER"));
        assertTrue(caverphone.isCaverphoneEqual("", ""));
        assertTrue(caverphone.isCaverphoneEqual(null, null));
        assertTrue(caverphone.isCaverphoneEqual(null, ""));

        assertFalse(caverphone.isCaverphoneEqual("Peter", "Stevenson"));
        assertFalse(caverphone.isCaverphoneEqual("David", "Goliath"));
        assertFalse(caverphone.isCaverphoneEqual("Peter", null));
    }
}
