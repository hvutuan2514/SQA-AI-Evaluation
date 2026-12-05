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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.apache.commons.codec.EncoderException;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for {@link Caverphone}.
 */
public class CaverphoneLLMTest {

    private Caverphone caverphone;

    @Before
    public void setUp() {
        this.caverphone = new Caverphone();
    }

    @Test
    public void testCaverphoneNullAndEmpty() {
        assertEquals("1111111111", this.caverphone.caverphone(null));
        assertEquals("1111111111", this.caverphone.caverphone(""));
    }

    @Test
    public void testCaverphoneNonAlphabeticalCharacters() {
        // Non-letter characters should be stripped; if only non-letters remain, result is ten 1s
        assertEquals("1111111111", this.caverphone.caverphone("1234567890"));
        assertEquals("1111111111", this.caverphone.caverphone("!@#$%^&*()_+"));
        assertEquals("1111111111", this.caverphone.caverphone("   "));

        // Non-letters mixed with valid letters should be ignored
        assertEquals(this.caverphone.caverphone("peter"), this.caverphone.caverphone("p-e-t-e-r"));
        assertEquals(this.caverphone.caverphone("peter"), this.caverphone.caverphone("123peter456"));
    }

    @Test
    public void testCaverphoneCaseInsensitive() {
        assertEquals(this.caverphone.caverphone("peter"), this.caverphone.caverphone("PETER"));
        assertEquals(this.caverphone.caverphone("peter"), this.caverphone.caverphone("Peter"));
        assertEquals(this.caverphone.caverphone("peter"), this.caverphone.caverphone("PeTeR"));
    }

    @Test
    public void testCaverphoneOutputLengthIsAlwaysTen() {
        String[] samples = {
            "", "a", "ab", "abc", "peter", "stevenson", "stephenson",
            "supercalifragilisticexpialidocious", "cough", "rough"
        };
        for (String sample : samples) {
            String code = this.caverphone.caverphone(sample);
            assertNotNull(code);
            assertEquals("Length of code for '" + sample + "' must be 10", 10, code.length());
        }
    }

    @Test
    public void testSpecialPrefixes() {
        assertEquals("KF11111111", this.caverphone.caverphone("cough"));
        assertEquals("RF11111111", this.caverphone.caverphone("rough"));
        assertEquals("TF11111111", this.caverphone.caverphone("tough"));
        assertEquals("ANF1111111", this.caverphone.caverphone("enough"));
        assertEquals("TRF1111111", this.caverphone.caverphone("trough"));
        assertEquals("NM11111111", this.caverphone.caverphone("gnome"));
    }

    @Test
    public void testSpecialEndings() {
        // "mb" at the end should be replaced with "m2" -> "m"
        assertEquals("KM11111111", this.caverphone.caverphone("climb"));

        // final "e" removal in step 2.5
        assertEquals(this.caverphone.caverphone("make"), this.caverphone.caverphone("mak"));
    }

    @Test
    public void testIsCaverphoneEqual() {
        // Equivalent pairs in Caverphone 2.0
        assertTrue(this.caverphone.isCaverphoneEqual("Lee", "Leigh"));
        assertTrue(this.caverphone.isCaverphoneEqual("Stevenson", "Stephenson"));
        assertTrue(this.caverphone.isCaverphoneEqual("Smith", "Smyth"));

        // Null and empty strings should both produce "1111111111"
        assertTrue(this.caverphone.isCaverphoneEqual(null, ""));
        assertTrue(this.caverphone.isCaverphoneEqual(null, null));
        assertTrue(this.caverphone.isCaverphoneEqual("", ""));

        // Non-matching pairs
        assertFalse(this.caverphone.isCaverphoneEqual("Peter", "John"));
        assertFalse(this.caverphone.isCaverphoneEqual("Smith", "Jones"));
    }

    @Test
    public void testEncodeString() {
        assertEquals(this.caverphone.caverphone("Lee"), this.caverphone.encode("Lee"));
        assertEquals(this.caverphone.caverphone("Leigh"), this.caverphone.encode("Leigh"));
        assertEquals("1111111111", this.caverphone.encode((String) null));
        assertEquals("1111111111", this.caverphone.encode(""));
    }

    @Test
    public void testEncodeObjectWithString() throws EncoderException {
        Object result = this.caverphone.encode((Object) "Lee");
        assertTrue(result instanceof String);
        assertEquals(this.caverphone.caverphone("Lee"), result);
    }

    @Test
    public void testEncodeObjectWithNonStringThrowsException() {
        try {
            this.caverphone.encode(Integer.valueOf(42));
            fail("Expected EncoderException for Integer input");
        } catch (EncoderException e) {
            // expected
        }

        try {
            this.caverphone.encode(new Object());
            fail("Expected EncoderException for Object input");
        } catch (EncoderException e) {
            // expected
        }

        try {
            this.caverphone.encode(null);
            fail("Expected EncoderException for null Object input");
        } catch (EncoderException e) {
            // expected
        }
    }
}
