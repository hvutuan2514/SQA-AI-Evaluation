package org.apache.commons.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.IOException;
import java.io.StringReader;

import org.junit.Test;

public class ExtendedBufferedReaderLLMTest {

    private ExtendedBufferedReaderLLMTest(StringReader input){
        
    }

    private ExtendedBufferedReaderLLMTest createReader(String input) {
        return new ExtendedBufferedReaderLLMTest(new StringReader(input));
    }





















}
