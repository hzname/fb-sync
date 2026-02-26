package com.fbsync.model;

import java.util.List;
import java.util.ArrayList;

/**
 * Represents a merge conflict that requires manual resolution
 */
public class MergeConflict {
    
    public enum ConflictType {
        INTERFACE_CHANGED,    // Input/output/event changes
        ECC_CHANGED,          // State machine changes
        ALGORITHM_CHANGED,    // Algorithm body changes
        STRUCTURAL_CHANGED,   // Major structural changes
        BOTH_MODIFIED         // Both versions modified same element
    }
    
    private final String fbName;
    private final ConflictType type;
    private final String elementPath;
    private final String localValue;
    private final String incomingValue;
    private final String baseValue;
    private final String description;
    
    public MergeConflict(String fbName, ConflictType type, String elementPath,
                         String localValue, String incomingValue, String baseValue,
                         String description) {
        this.fbName = fbName;
        this.type = type;
        this.elementPath = elementPath;
        this.localValue = localValue;
        this.incomingValue = incomingValue;
        this.baseValue = baseValue;
        this.description = description;
    }
    
    // Getters
    public String getFbName() { return fbName; }
    public ConflictType getType() { return type; }
    public String getElementPath() { return elementPath; }
    public String getLocalValue() { return localValue; }
    public String getIncomingValue() { return incomingValue; }
    public String getBaseValue() { return baseValue; }
    public String getDescription() { return description; }
    
    @Override
    public String toString() {
        return String.format("MergeConflict{fb='%s', type=%s, element='%s'}", 
                             fbName, type, elementPath);
    }
}