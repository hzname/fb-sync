package com.fbsync.model;

/**
 * Result of a merge operation
 */
public class MergeResult {
    
    public enum MergeStatus {
        SUCCESS,           // Clean merge
        AUTO_RESOLVED,     // Conflicts resolved automatically
        CONFLICT,          // Manual resolution required
        ERROR              // Merge failed
    }
    
    private final MergeStatus status;
    private final String fbName;
    private final String message;
    private final String mergedContent;
    private final MergeConflict conflict;
    
    private MergeResult(Builder builder) {
        this.status = builder.status;
        this.fbName = builder.fbName;
        this.message = builder.message;
        this.mergedContent = builder.mergedContent;
        this.conflict = builder.conflict;
    }
    
    // Getters
    public MergeStatus getStatus() { return status; }
    public String getFbName() { return fbName; }
    public String getMessage() { return message; }
    public String getMergedContent() { return mergedContent; }
    public MergeConflict getConflict() { return conflict; }
    
    public boolean isSuccess() {
        return status == MergeStatus.SUCCESS || status == MergeStatus.AUTO_RESOLVED;
    }
    
    // Builder
    public static class Builder {
        private MergeStatus status;
        private String fbName;
        private String message;
        private String mergedContent;
        private MergeConflict conflict;
        
        public Builder status(MergeStatus status) {
            this.status = status;
            return this;
        }
        
        public Builder fbName(String fbName) {
            this.fbName = fbName;
            return this;
        }
        
        public Builder message(String message) {
            this.message = message;
            return this;
        }
        
        public Builder mergedContent(String mergedContent) {
            this.mergedContent = mergedContent;
            return this;
        }
        
        public Builder conflict(MergeConflict conflict) {
            this.conflict = conflict;
            return this;
        }
        
        public MergeResult build() {
            return new MergeResult(this);
        }
    }
}