package com.fbsync.core;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Configuration for sync-fb
 */
public class SyncConfig {
    
    @JsonProperty("library_url")
    private String libraryUrl;
    
    @JsonProperty("working_directory")
    private String workingDirectory;
    
    @JsonProperty("cache_directory")
    private String cacheDirectory;
    
    @JsonProperty("auto_backup")
    private boolean autoBackup = true;
    
    @JsonProperty("auto_resolve_simple")
    private boolean autoResolveSimple = true;
    
    @JsonProperty("git_username")
    private String gitUsername;
    
    @JsonProperty("git_password")
    private String gitPassword;
    
    // Default constructor
    public SyncConfig() {}
    
    public static SyncConfig createDefault() {
        return new SyncConfig();
    }
    
    // Getters and Setters
    public String getLibraryUrl() { return libraryUrl; }
    public void setLibraryUrl(String libraryUrl) { this.libraryUrl = libraryUrl; }
    
    public String getWorkingDirectory() { return workingDirectory; }
    public void setWorkingDirectory(String workingDirectory) { this.workingDirectory = workingDirectory; }
    
    public String getCacheDirectory() { return cacheDirectory; }
    public void setCacheDirectory(String cacheDirectory) { this.cacheDirectory = cacheDirectory; }
    
    public Path getWorkingPath() {
        return workingDirectory != null ? Paths.get(workingDirectory) : Paths.get(".");
    }
    
    public Path getCachePath() {
        return cacheDirectory != null ? Paths.get(cacheDirectory) : getWorkingPath().resolve(".sync-fb");
    }
    
    public Path getStateDbPath() {
        return getCachePath().resolve("state.db");
    }
    
    public Path getLibraryCachePath() {
        return getCachePath().resolve("library");
    }
    
    public boolean isAutoBackup() { return autoBackup; }
    public void setAutoBackup(boolean autoBackup) { this.autoBackup = autoBackup; }
    
    public boolean isAutoResolveSimple() { return autoResolveSimple; }
    public void setAutoResolveSimple(boolean autoResolveSimple) { this.autoResolveSimple = autoResolveSimple; }
    
    public String getGitUsername() { return gitUsername; }
    public void setGitUsername(String gitUsername) { this.gitUsername = gitUsername; }
    
    public String getGitPassword() { return gitPassword; }
    public void setGitPassword(String gitPassword) { this.gitPassword = gitPassword; }
}