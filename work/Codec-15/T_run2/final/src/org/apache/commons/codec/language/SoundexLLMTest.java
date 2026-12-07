package org.apache.commons.codec.language;

import org.apache.commons.codec.EncoderException;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for {@link Soundex}.
 */
public class SoundexLLMTest {

    private Soundex soundex;

    @Before
    public void setUp() {
        this.soundex = new Soundex();
    }

    @Test
    public void testSoundexNullAndEmpty() {
        Assert.assertNull(this.soundex.soundex(null));
        Assert.assertEquals("", this.soundex.soundex(""));
        Assert.assertEquals("", this.soundex.soundex(" "));
        Assert.assertEquals("", this.soundex.soundex("12345"));
        Assert.assertEquals("", this.soundex.soundex("!@#$%^&*()"));
    }

    @Test
    public void testEncodeStringNullAndEmpty() {
        Assert.assertNull(this.soundex.encode((String) null));
        Assert.assertEquals("", this.soundex.encode(""));
        Assert.assertEquals("", this.soundex.encode(" "));
    }

    @Test
    public void testSoundexBasicCases() {
        // Classic Soundex examples
        Assert.assertEquals("R163", this.soundex.soundex("Robert"));
        Assert.assertEquals("R163", this.soundex.soundex("Rupert"));
        Assert.assertEquals("R150", this.soundex.soundex("Rubin"));
        Assert.assertEquals("A261", this.soundex.soundex("Ashcraft"));
        Assert.assertEquals("A261", this.soundex.soundex("Ashcroft"));
        Assert.assertEquals("T522", this.soundex.soundex("Tymczak"));
        Assert.assertEquals("P236", this.soundex.soundex("Pfister"));
        Assert.assertEquals("J250", this.soundex.soundex("Jackson"));
        Assert.assertEquals("W252", this.soundex.soundex("Washington"));
        Assert.assertEquals("H555", this.soundex.soundex("Honeyman"));
    }

    @Test
    public void testSoundexPaddingWithZeroes() {
        Assert.assertEquals("A000", this.soundex.soundex("A"));
        Assert.assertEquals("B000", this.soundex.soundex("B"));
        Assert.assertEquals("B000", this.soundex.soundex("Ba"));
        Assert.assertEquals("B000", this.soundex.soundex("Bb"));
        Assert.assertEquals("B200", this.soundex.soundex("Bbc"));
        Assert.assertEquals("B230", this.soundex.soundex("Bbcd"));
    }

    @Test
    public void testSoundexIgnoresNonLetters() {
        Assert.assertEquals("O256", this.soundex.soundex("O'Connor"));
        Assert.assertEquals("R163", this.soundex.soundex("R-o-b-e-r-t"));
        Assert.assertEquals("R163", this.soundex.soundex("Robert123"));
        Assert.assertEquals("R163", this.soundex.soundex("123Robert"));
    }

    @Test
    public void testSoundexCaseInsensitivity() {
        Assert.assertEquals(this.soundex.soundex("robert"), this.soundex.soundex("ROBERT"));
        Assert.assertEquals(this.soundex.soundex("Ashcraft"), this.soundex.soundex("aShCrAfT"));
    }

    @Test
    public void testAdjacentDuplicateCodesAreMerged() {
        // 'B' and 'P' both map to 1; adjacent codes are collapsed
        Assert.assertEquals("B000", this.soundex.soundex("BP"));
        Assert.assertEquals("B000", this.soundex.soundex("BB"));
        Assert.assertEquals("J250", this.soundex.soundex("Jackson")); // C=2, K=2 merged
    }

    @Test
    public void testVowelsSeparateIdenticalConsonantCodes() {
        // Vowels are mapped to '0', and when between two consonants of the same code group,
        // the second consonant code is preserved rather than merged.
        Assert.assertEquals("S420", this.soundex.soundex("Silos")); // S(2), i(0), l(4), o(0), s(2) -> S420
        Assert.assertEquals("T522", this.soundex.soundex("Tymczak")); // C(2), z(2), a(0), k(2) -> T522
    }

    @Test
    public void testHWRuleConsonantsSeparatedByHW() {
        // Consonants from the same code group separated by 'W' or 'H' are treated as one.
        // S and C both map to '2'. S-H-C -> C is skipped.
        Assert.assertEquals("A261", this.soundex.soundex("Ashcraft"));

        // S and S separated by W: S (2), W, S (2) -> second S skipped -> S000
        Assert.assertEquals("S000", this.soundex.soundex("Sws"));

        // Multiple H/W letters in between
        Assert.assertEquals("S000", this.soundex.soundex("Swhs"));
        Assert.assertEquals("S000", this.soundex.soundex("Shws"));

        // When consonants separated by H/W are from different code groups, both are kept
        // B=1, W, D=3 -> B300
        Assert.assertEquals("B300", this.soundex.soundex("Bwd"));
    }

    @Test
    public void testDifference() throws EncoderException {
        Assert.assertEquals(4, this.soundex.difference("Smith", "Smythe"));
        Assert.assertEquals(4, this.soundex.difference("Robert", "Rupert"));
        Assert.assertEquals(4, this.soundex.difference("Smith", "Smith"));
        Assert.assertEquals(3, this.soundex.difference("A", "Z9999"));
        Assert.assertEquals(0, this.soundex.difference("", ""));
        Assert.assertEquals(0, this.soundex.difference(null, null));
    }

    @Test
    public void testEncodeObjectValidString() throws EncoderException {
        final Object result = this.soundex.encode((Object) "Robert");
        Assert.assertTrue(result instanceof String);
        Assert.assertEquals("R163", result);
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectNonStringThrowsEncoderException() throws EncoderException {
        this.soundex.encode(Integer.valueOf(42));
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectNullThrowsEncoderException() throws EncoderException {
        this.soundex.encode((Object) null);
    }

    @Test
    public void testEncodeStringDelegatesToSoundex() {
        Assert.assertEquals(this.soundex.soundex("Washington"), this.soundex.encode("Washington"));
        Assert.assertEquals(this.soundex.soundex(""), this.soundex.encode(""));
        Assert.assertNull(this.soundex.encode((String) null));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void testMaxLengthField() {
        Assert.assertEquals(4, this.soundex.getMaxLength());
        this.soundex.setMaxLength(6);
        Assert.assertEquals(6, this.soundex.getMaxLength());
        // Soundex output length remains 4 despite changing maxLength
        Assert.assertEquals("R163", this.soundex.soundex("Robert"));
    }

    @Test
    public void testCustomMappingCharArrayConstructor() {
        final char[] customMapping = "01230120022455012623010202".toCharArray();
        final Soundex customSoundex = new Soundex(customMapping);

        // Verify defensive copy: modifying original array should not affect customSoundex
        customMapping[1] = '9'; // 'B' was 1, now mutated in array
        Assert.assertEquals("B000", customSoundex.soundex("Bb"));
    }

    @Test
    public void testCustomMappingStringConstructor() {
        // Swap mapping of 'B' to '9'
        final String customMapping = "09230120022455012623010202";
        final Soundex customSoundex = new Soundex(customMapping);

        // 'A' followed by 'B' -> should encode B as 9
        Assert.assertEquals("A900", customSoundex.soundex("Ab"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCustomMappingTooShortThrowsIllegalArgumentException() {
        // Mapping of only 3 characters ('A', 'B', 'C')
        final Soundex shortSoundex = new Soundex("012");
        // 'D' is the 4th letter (index 3), which exceeds the mapping length
        shortSoundex.soundex("D");
    }

    @Test
    public void testUsEnglishConstants() {
        Assert.assertEquals("01230120022455012623010202", Soundex.US_ENGLISH_MAPPING_STRING);
        Assert.assertNotNull(Soundex.US_ENGLISH);
        Assert.assertEquals("R163", Soundex.US_ENGLISH.soundex("Robert"));
    }
}
