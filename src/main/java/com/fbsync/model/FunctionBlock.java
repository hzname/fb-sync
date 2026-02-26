package com.fbsync.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Map;
import java.util.HashMap;

/**
 * Function Block metadata and state
 */
public class FunctionBlock {
    
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("version")
    private String version;
    
    @JsonProperty("hash")
    private String hash;
    
    @JsonProperty("file_path")
    private String filePath;
    
    @JsonProperty("dependencies")
    private Map<String, String> dependencies = new HashMap<>();
    
    @JsonProperty("status")
    private FbStatus status = FbStatus.UNKNOWN;
    
    @JsonProperty("last_synced")
    private Instant lastSynced;
    
    @JsonProperty("local_modified")
    private boolean localModified;
    
    // Constructors
    public FunctionBlock() {}
    
    public FunctionBlock(String name, String version, String hash) {
        this.name = name;
        this.version = version;
        this.hash = hash;
    }
    
    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    
    public String getHash() { return hash; }
    public void setHash(String hash) { this.hash = hash; }
    
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    
    public Map<String, String> getDependencies() { return dependencies; }
    public void setDependencies(Map<String, String> dependencies) { this.dependencies = dependencies; }
    
    public FbStatus getStatus() { return status; }
    public void setStatus(FbStatus status) { this.status = status; }
    
    public Instant getLastSynced() { return lastSynced; }
    public void setLastSynced(Instant lastSynced) { this.lastSynced = lastSynced; }
    
    public boolean isLocalModified() { return localModified; }
    public void setLocalModified(boolean localModified) { this.localModified = localModified; }
    
    @Override
    public String toString() {
        return String.format("FunctionBlock{name='%s', version='%s', status=%s}", name, version, status);
    }
}