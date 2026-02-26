package com.fbsync.core;

import com.fbsync.model.*;
import java.util.List;
import java.util.Optional;

/**
 * SQLite storage for sync state and ancestor tracking
 */
public interface StateStorage {
    
    /**
     * Initialize database schema
     */
    void initialize();
    
    /**
     * Store ancestor version for 3-way merge
     */
    void storeAncestor(AncestorVersion ancestor);
    
    /**
     * Get stored ancestor for a FB
     */
    Optional<AncestorVersion> getAncestor(String fbName);
    
    /**
     * Update stored ancestor after successful sync
     */
    void updateAncestor(String fbName, String version, String hash);
    
    /**
     * Get all stored ancestors
     */
    List<AncestorVersion> getAllAncestors();
    
    /**
     * Delete ancestor record
     */
    void deleteAncestor(String fbName);
    
    /**
     * Store sync configuration
     */
    void storeConfig(SyncConfig config);
    
    /**
     * Load sync configuration
     */
    SyncConfig loadConfig();
    
    /**
     * Store unresolved conflict
     */
    void storeConflict(MergeConflict conflict);
    
    /**
     * Load all unresolved conflicts
     */
    List<MergeConflict> loadConflicts();
    
    /**
     * Resolve (delete) a conflict
     */
    void resolveConflict(String fbName);
    
    /**
     * Close database connection
     */
    void close();
}