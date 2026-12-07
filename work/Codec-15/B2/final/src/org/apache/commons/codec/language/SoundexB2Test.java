package org.apache.commons.codec.language;

import org.junit.Test;
import static org.junit.Assert.*;

public class SoundexB2Test {
    // write JUnit 4 tests for org.apache.commons.codec.language.Soundex here
    @Test
    public void testBasicSoundex(){
	Soundex soundex = new Soundex();
	assertEquals("R163", soundex.soundex("Robert"));
	assertEquals("R163", soundex.soundex("Rupbert"));
	assertEquals("R150", soundex.soundex("Rubin"));
   }
}
