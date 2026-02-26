package com.fbsync.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

/**
 * Represents a stored version of a Function Block (for 3-way merge)
 */
public class AncestorVersion {
    
    @JsonProperty("fb_name")
    private String fbName;
    
    @JsonProperty("version")
    private String version;
    
    @JsonProperty("hash")
    private String hash;
    
    @JsonProperty("content_hash")
    private String contentHash;
    
    @JsonProperty("stored_at")
    private Instant storedAt;
    
    // Constructors
    public AncestorVersion() {}
    
    public AncestorVersion(String fbName, String version, String hash) {
        this.fbName = fbName;
        this.version = version;
        this.hash = hash;
        this.storedAt = Instant.now();
    }
    
    // Getters and Setters
    public String getFbName() { return fbName; }
    public void setFbName(String fbName) { this.fbName = fbName; }
    
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    
    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }
    
    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }
    
    public Instant getStoredAt() { return storedAt; }
    public void setStoredAt(Instant storedAt) { this.storedAt = storedAt; }
}