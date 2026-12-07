package org.apache.commons.codec.language;

import org.junit.Test;
import static org.junit.Assert.*;

public class CaverphoneB2Test {
    // write JUnit 4 tests for org.apache.commons.codec.language.Caverphone here
   
   private final Caverphone caverphone = new Caverphone();   

   @Test
   public void testDifferentWords() {
	assertNotEquals(caverphone.encode("cat"), caverphone.encode("dog"));
   }


}
