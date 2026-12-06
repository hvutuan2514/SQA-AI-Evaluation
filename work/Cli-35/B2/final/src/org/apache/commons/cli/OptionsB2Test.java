package org.apache.commons.cli;

import org.junit.Test;
import static org.junit.Assert.*;

public class OptionsB2Test {
    // write JUnit 4 tests for org.apache.commons.cli.Options here
   
   @Test 
   public void testAddOption() {
	Options options = new Options();
        options.addOption("a", "option a");

	assertTrue(options.hasOption("a"));
   }

   @Test
   public void testUnknownOption() {
	Options options = new Options();
	options.addOption("a", "option a");

	assertFalse(options.hasOption("unknown"));

   }


  @Test(expected = IllegalArgumentException.class)
  public void testInvalidOption() {
	Options options = new Options();
	options.addOption("a b", "bad option name");

  }


}

