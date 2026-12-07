/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.codec.language;

import org.apache.commons.codec.EncoderException;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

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
    public void testDefaultConstructorAndUsEnglishInstance() {
        assertNotNull(Soundex.US_ENGLISH);
        assertEquals(Soundex.US_ENGLISH_MAPPING_STRING, "01230120022455012623010202");
        assertEquals("R163", Soundex.US_ENGLISH.soundex("Robert"));
    }

    @Test
    public void testSoundexNullAndEmpty() {
        assertNull(this.soundex.soundex(null));
        assertEquals("", this.soundex.soundex(""));
        assertEquals("", this.soundex.soundex("   "));
        assertEquals("", this.soundex.soundex("12345"));
        assertEquals("", this.soundex.soundex("!@#$%^&*()"));
    }

    @Test
    public void testSoundexBasicCodes() {
        assertEquals("R163", this.soundex.soundex("Robert"));
        assertEquals("R163", this.soundex.soundex("Rupert"));
        assertEquals("R150", this.soundex.soundex("Rubin"));
        assertEquals("A261", this.soundex.soundex("Ashcraft"));
        assertEquals("A261", this.soundex.soundex("Ashcroft"));
        assertEquals("T522", this.soundex.soundex("Tymczak"));
        assertEquals("P236", this.soundex.soundex("Pfister"));
        assertEquals("H555", this.soundex.soundex("Honeyman"));
        assertEquals("W252", this.soundex.soundex("Washington"));
    }

    @Test
    public void testSoundexShortStrings() {
        assertEquals("A000", this.soundex.soundex("A"));
        assertEquals("B000", this.soundex.soundex("B"));
        assertEquals("B200", this.soundex.soundex("BC"));
        assertEquals("B230", this.soundex.soundex("BCD"));
        assertEquals("B231", this.soundex.soundex("BCDF"));
    }

    @Test
    public void testSoundexCaseInsensitivityAndNonLetters() {
        assertEquals("R163", this.soundex.soundex("robert"));
        assertEquals("R163", this.soundex.soundex("rObErT"));
        assertEquals("R163", this.soundex.soundex("R-o-b-e-r-t"));
        assertEquals("R163", this.soundex.soundex("  Robert  123  "));
    }

    @Test
    public void testSoundexAdjacentSameCodeGroup() {
        // 'P' (1) and 'F' (1) are adjacent and in the same code group; 'F' should be ignored
        assertEquals("P236", this.soundex.soundex("Pfister"));
        // 'B' (1) and 'B' (1) adjacent
        assertEquals("B000", this.soundex.soundex("Bba"));
    }

    @Test
    public void testSoundexVowelSeparatedSameCodeGroup() {
        // When consonants from same code group are separated by vowels, they are encoded twice
        // 'B' (1), 'O' (0), 'B' (1) -> B100
        assertEquals("B100", this.soundex.soundex("Bob"));
        // 'T' (3), 'I' (0), 'T' (3) -> T300
        assertEquals("T300", this.soundex.soundex("Tit"));
    }

    @Test
    public void testSoundexHWBetweenSameCodeGroup() {
        // Consonants from the same code group separated by 'H' or 'W' are treated as one
        // 'S' (2), 'H', 'C' (2) -> C is treated as duplicate of S
        assertEquals("A261", this.soundex.soundex("Ashcraft"));

        // 'B' (1), 'W', 'B' (1) -> second B ignored
        assertEquals("B000", this.soundex.soundex("Bwb"));

        // 'B' (1), 'H', 'P' (1) -> P ignored
        assertEquals("B000", this.soundex.soundex("Bhp"));

        // Consecutive H/W: 'B' (1), 'H', 'W', 'B' (1) -> second B ignored
        assertEquals("B000", this.soundex.soundex("Bhwb"));
    }

    @Test
    public void testSoundexHWBetweenDifferentCodeGroups() {
        // 'B' (1), 'H', 'T' (3) -> T should still be encoded
        assertEquals("B300", this.soundex.soundex("Bht"));
        assertEquals("B300", this.soundex.soundex("Bwt"));
    }

    @Test
    public void testEncodeString() {
        assertEquals("R163", this.soundex.encode("Robert"));
        assertNull(this.soundex.encode((String) null));
        assertEquals("", this.soundex.encode(""));
    }

    @Test
    public void testEncodeObjectValid() throws EncoderException {
        final Object result = this.soundex.encode((Object) "Robert");
        assertTrue(result instanceof String);
        assertEquals("R163", result);
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectInvalidType() throws EncoderException {
        this.soundex.encode(Integer.valueOf(12345));
    }

    @Test(expected = EncoderException.class)
    public void testEncodeObjectNull() throws EncoderException {
        this.soundex.encode((Object) null);
    }

    @Test
    public void testDifference() throws EncoderException {
        // Identical sounds should yield difference of 4
        assertEquals(4, this.soundex.difference("Smith", "Smyth"));
        assertEquals(4, this.soundex.difference("Robert", "Rupert"));

        // Similar sounds yield high score
        assertTrue(this.soundex.difference("Smith", "Smithey") >= 3);

        // Completely different should yield 0 or low value
        assertEquals(1, this.soundex.difference("Smith", "Zul"));

	assertEquals(0, this.soundex.difference("Smith", "Robert"));

        // Empty / Null differences
        assertEquals(0, this.soundex.difference("", ""));
        assertEquals(0, this.soundex.difference(null, null));
        assertEquals(0, this.soundex.difference("Smith", null));
    }

    @Test
    @SuppressWarnings("deprecation")
    public void testGetAndSetMaxLength() {
        assertEquals(4, this.soundex.getMaxLength());
        this.soundex.setMaxLength(6);
        assertEquals(6, this.soundex.getMaxLength());
        // setMaxLength does not change soundex output length (it is deprecated/ignored)
        assertEquals("W252", this.soundex.soundex("Washington"));
    }

    @Test
    public void testCustomCharArrayConstructor() {
        final char[] customMapping = "01230120022455012623010202".toCharArray();
        final Soundex customSoundex = new Soundex(customMapping);
        assertEquals("R163", customSoundex.soundex("Robert"));

        // Mutating the passed array should not alter internal state (array is cloned in constructor)
        customMapping[0] = '9';
        assertEquals("R163", customSoundex.soundex("Robert"));
    }

    @Test
    public void testCustomStringConstructor() {
        final Soundex customSoundex = new Soundex("01230120022455012623010202");
        assertEquals("R163", customSoundex.soundex("Robert"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void testCharacterNotMappedThrowsIllegalArgumentException() {
        // Mapping string only covers 'A' to 'C' (length 3)
        final Soundex shortSoundex = new Soundex("012");
        // 'D' is out of bounds ('D' - 'A' = 3 >= 3)
        shortSoundex.soundex("D");
    }

    @Test
    public void testCustomMappingNonStandardCharacters() {
        // Custom 26-char mapping where all characters map to '1'
        final Soundex allOnes = new Soundex("11111111111111111111111111");
        // First char is retained as letter, rest are mapped to '1', but adjacent duplicates dropped
        // "ABC" -> A at index 0 (last='1'), B at index 1 (mapped='1' == last -> skipped), C -> skipped
        assertEquals("A000", allOnes.soundex("ABC"));
    }
}
