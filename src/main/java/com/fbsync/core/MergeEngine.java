package com.fbsync.core;

import com.fbsync.model.*;

/**
 * Performs 3-way semantic merge of Function Blocks
 */
public interface MergeEngine {
    
    /**
     * Perform 3-way merge:
     * - base: common ancestor version
     * - local: user's current version
     * - incoming: new version from library
     */
    MergeResult merge(FunctionBlock fb, 
                      String baseContent,
                      String localContent, 
                      String incomingContent);
    
    /**
     * Check if merge can be auto-resolved
     */
    boolean canAutoResolve(String baseContent, String localContent, String incomingContent);
    
    /**
     * Auto-resolve non-conflicting changes
     */
    String autoResolve(String baseContent, String localContent, String incomingContent);
}