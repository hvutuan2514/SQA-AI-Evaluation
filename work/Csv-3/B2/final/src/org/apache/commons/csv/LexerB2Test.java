package org.apache.commons.csv;

import org.junit.Test;
import static org.junit.Assert.*;

import java.io.IOException;
import java.io.StringReader;

public class LexerB2Test {
    // write JUnit 4 tests for org.apache.commons.csv.Lexer here

   private CSVLexer createLexer(String input){
	return new CSVLexer(
		CSVFormat.DEFAULT, 
		new ExtendedBufferedReader(new StringReader(input))
	);
  }

   @Test
   public void testEOF() throws Exception {
	CSVLexer lexer = createLexer("end");
	Token token = lexer.nextToken(new Token());

	assertEquals(Token.Type.EOF, token.type);
	assertEquals("end", token.content.toString());
   }

  @Test(expected = IOException.class)
  public void testUnclosedQuote() throws Exception {
	Lexer lexer = createLexer("\"abc");
	lexer.nextToken(new Token());
  }
   
}
