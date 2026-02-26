package com.fbsync.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for FunctionBlock model
 */
class FunctionBlockTest {
    
    @Test
    void testCreation() {
        FunctionBlock fb = new FunctionBlock("TestFB", "1.0.0", "abc123");
        
        assertEquals("TestFB", fb.getName());
        assertEquals("1.0.0", fb.getVersion());
        assertEquals("abc123", fb.getHash());
        assertEquals(FbStatus.UNKNOWN, fb.getStatus());
    }
    
    @Test
    void testStatus() {
        FunctionBlock fb = new FunctionBlock();
        fb.setStatus(FbStatus.SYNCED);
        
        assertEquals(FbStatus.SYNCED, fb.getStatus());
    }
}