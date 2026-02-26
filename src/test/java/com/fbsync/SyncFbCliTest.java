package com.fbsync;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Basic tests for CLI
 */
class SyncFbCliTest {
    
    @Test
    void testCliCreation() {
        SyncFbCli cli = new SyncFbCli();
        assertNotNull(cli);
    }
}