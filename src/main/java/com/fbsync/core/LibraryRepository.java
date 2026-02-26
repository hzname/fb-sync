package com.fbsync.core;

import com.fbsync.model.LibraryManifest;
import java.nio.file.Path;
import java.util.List;

/**
 * Interface to the central FB library Git repository
 */
public interface LibraryRepository {
    
    /**
     * Clone or pull the library repository
     */
    void syncRepository();
    
    /**
     * Get the current manifest
     */
    LibraryManifest getManifest();
    
    /**
     * Get FB content by name
     */
    String getFunctionBlockContent(String fbName);
    
    /**
     * Get list of all available FBs
     */
    List<String> listFunctionBlocks();
    
    /**
     * Get local cache path
     */
    Path getRepositoryPath();
    
    /**
     * Check if repository is accessible
     */
    boolean isAccessible();
}