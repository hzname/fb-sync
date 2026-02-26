package com.fbsync.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

/**
 * Manifest of the FB library
 */
public class LibraryManifest {
    
    @JsonProperty("name")
    private String name;
    
    @JsonProperty("version")
    private String version;
    
    @JsonProperty("created_at")
    private Instant createdAt;
    
    @JsonProperty("function_blocks")
    private Map<String, FunctionBlock> functionBlocks = new HashMap<>();
    
    @JsonProperty("metadata")
    private Map<String, Object> metadata = new HashMap<>();
    
    // Constructors
    public LibraryManifest() {
        this.createdAt = Instant.now();
    }
    
    public LibraryManifest(String name, String version) {
        this();
        this.name = name;
        this.version = version;
    }
    
    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    
    public Map<String, FunctionBlock> getFunctionBlocks() { return functionBlocks; }
    public void setFunctionBlocks(Map<String, FunctionBlock> functionBlocks) { 
        this.functionBlocks = functionBlocks; 
    }
    
    public void addFunctionBlock(FunctionBlock fb) {
        this.functionBlocks.put(fb.getName(), fb);
    }
    
    public FunctionBlock getFunctionBlock(String name) {
        return this.functionBlocks.get(name);
    }
    
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}