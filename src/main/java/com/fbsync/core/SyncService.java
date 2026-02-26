package com.fbsync.core;

import com.fbsync.model.*;
import java.util.List;
import java.util.Map;

/**
 * Main synchronization service coordinating all operations
 */
public interface SyncService {
    
    /**
     * Initialize sync-fb in the working directory
     */
    void init(String libraryUrl, String workingDir, String cacheDir);
    
    /**
     * Check synchronization status of all FBs
     */
    Map<String, FbStatus> checkStatus();
    
    /**
     * Get detailed status of a specific FB
     */
    FunctionBlock getFunctionBlockStatus(String fbName);
    
    /**
     * Update all FBs from the library
     * @param dryRun if true, only preview changes
     * @param autoResolve if true, auto-resolve non-conflicting merges
     * @return list of merge results
     */
    List<MergeResult> update(boolean dryRun, boolean autoResolve);
    
    /**
     * Update a specific FB
     */
    MergeResult updateFunctionBlock(String fbName, boolean autoResolve);
    
    /**
     * Resolve a conflict by choosing a resolution strategy
     */
    void resolveConflict(String fbName, ResolutionStrategy strategy);
    
    /**
     * Reset FB to library version (discard local changes)
     */
    void resetFunctionBlock(String fbName);
    
    /**
     * Create backup of local modifications
     */
    String createBackup();
    
    /**
     * Get current configuration
     */
    SyncConfig getConfig();
    
    /**
     * Update configuration
     */
    void setConfig(SyncConfig config);
    
    enum ResolutionStrategy {
        KEEP_LOCAL,      // Keep local version
        TAKE_INCOMING,   // Take library version
        MERGE_MANUAL     // Manual merge (opens editor)
    }
}