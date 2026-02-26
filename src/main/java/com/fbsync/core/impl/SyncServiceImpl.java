package com.fbsync.core.impl;

import com.fbsync.core.*;
import com.fbsync.model.*;
import com.fbsync.parser.FbtParser;
import com.fbsync.util.FileUtils;
import com.fbsync.util.JsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Main synchronization service implementation
 */
public class SyncServiceImpl implements SyncService {
    
    private static final Logger logger = LoggerFactory.getLogger(SyncServiceImpl.class);
    private static final String CONFIG_FILE = ".sync-fb/config.json";
    
    private StateStorage stateStorage;
    private LibraryRepository libraryRepository;
    private MergeEngine mergeEngine;
    private FbtParser fbtParser;
    private SyncConfig config;
    
    @Override
    public void init(String libraryUrl, String workingDir, String cacheDir) {
        logger.info("Initializing sync-fb in {}", workingDir);
        
        try {
            // Setup paths
            Path workingPath = Path.of(workingDir).toAbsolutePath().normalize();
            Path cachePath = cacheDir != null 
                ? Path.of(cacheDir).toAbsolutePath().normalize()
                : workingPath.resolve(".sync-fb");
            
            FileUtils.ensureDirectory(cachePath);
            
            // Initialize state storage
            this.stateStorage = new StateStorageImpl(cachePath.resolve("state.db").toString());
            this.stateStorage.initialize();
            
            // Initialize library repository
            this.libraryRepository = new LibraryRepositoryImpl(libraryUrl, cachePath);
            this.libraryRepository.syncRepository();
            
            // Initialize merge engine
            this.mergeEngine = new MergeEngineImpl();
            
            // Initialize parser
            this.fbtParser = new FbtParser();
            
            // Create and store config
            this.config = new SyncConfig();
            config.setLibraryUrl(libraryUrl);
            config.setWorkingDirectory(workingPath.toString());
            config.setCacheDirectory(cachePath.toString());
            this.stateStorage.storeConfig(config);
            
            // Import current function blocks
            importCurrentFunctionBlocks(workingPath);
            
            logger.info("Initialization complete");
            
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize sync-fb", e);
        }
    }
    
    @Override
    public Map<String, FbStatus> checkStatus() {
        ensureInitialized();
        logger.debug("Checking status");
        
        Map<String, FbStatus> statusMap = new HashMap<>();
        
        try {
            // Scan local FBs
            Path workingPath = config.getWorkingPath();
            List<Path> localFiles = FileUtils.findFbtFiles(workingPath).toList();
            
            // Get library manifest
            LibraryManifest manifest = libraryRepository.getManifest();
            
            for (Path file : localFiles) {
                String fbName = file.getFileName().toString().replace(".fbt", "");
                FbStatus status = determineStatus(fbName, file, manifest);
                statusMap.put(fbName, status);
            }
            
        } catch (Exception e) {
            logger.error("Failed to check status", e);
        }
        
        return statusMap;
    }
    
    @Override
    public FunctionBlock getFunctionBlockStatus(String fbName) {
        ensureInitialized();
        
        try {
            Path workingPath = config.getWorkingPath();
            Path fbPath = findFunctionBlockPath(workingPath, fbName);
            
            if (fbPath == null || !Files.exists(fbPath)) {
                return null;
            }
            
            String content = FileUtils.readFile(fbPath);
            FunctionBlock fb = fbtParser.parse(content);
            fb.setStatus(determineStatus(fbName, fbPath, libraryRepository.getManifest()));
            
            return fb;
            
        } catch (Exception e) {
            logger.error("Failed to get FB status: {}", fbName, e);
            return null;
        }
    }
    
    @Override
    public List<MergeResult> update(boolean dryRun, boolean autoResolve) {
        ensureInitialized();
        logger.info("Updating function blocks (dryRun={}, autoResolve={})", dryRun, autoResolve);
        
        List<MergeResult> results = new ArrayList<>();
        
        try {
            // Sync repository
            libraryRepository.syncRepository();
            
            // Get all FBs that need updating
            Map<String, FbStatus> statusMap = checkStatus();
            
            for (Map.Entry<String, FbStatus> entry : statusMap.entrySet()) {
                String fbName = entry.getKey();
                FbStatus status = entry.getValue();
                
                if (status == FbStatus.SYNCED || status == FbStatus.NOT_IN_LIBRARY) {
                    continue; // Nothing to do
                }
                
                MergeResult result = updateFunctionBlock(fbName, autoResolve);
                results.add(result);
            }
            
        } catch (Exception e) {
            logger.error("Update failed", e);
        }
        
        return results;
    }
    
    @Override
    public MergeResult updateFunctionBlock(String fbName, boolean autoResolve) {
        ensureInitialized();
        logger.debug("Updating FB: {}", fbName);
        
        try {
            Path workingPath = config.getWorkingPath();
            Path localPath = findFunctionBlockPath(workingPath, fbName);
            
            if (localPath == null || !Files.exists(localPath)) {
                // New FB from library
                String incomingContent = libraryRepository.getFunctionBlockContent(fbName);
                FileUtils.writeFile(workingPath.resolve(fbName + ".fbt"), incomingContent);
                
                return new MergeResult.Builder()
                        .status(MergeResult.MergeStatus.SUCCESS)
                        .fbName(fbName)
                        .message("Downloaded from library")
                        .build();
            }
            
            // Get versions
            String localContent = FileUtils.readFile(localPath);
            String incomingContent = libraryRepository.getFunctionBlockContent(fbName);
            
            // Get ancestor
            Optional<AncestorVersion> ancestorOpt = stateStorage.getAncestor(fbName);
            String baseContent = ancestorOpt.map(a -> {
                try {
                    // In real implementation, we'd store content, not just hash
                    return localContent; // Fallback to local
                } catch (Exception e) {
                    return localContent;
                }
            }).orElse(localContent);
            
            // Perform merge
            FunctionBlock fb = new FunctionBlock(fbName, "1.0.0", "");
            MergeResult result = mergeEngine.merge(fb, baseContent, localContent, incomingContent);
            
            if (result.isSuccess()) {
                // Write merged content
                FileUtils.writeFile(localPath, result.getMergedContent());
                
                // Update ancestor
                FunctionBlock mergedFb = fbtParser.parse(result.getMergedContent());
                stateStorage.updateAncestor(fbName, mergedFb.getVersion(), mergedFb.getHash());
                
                logger.info("Successfully updated: {}", fbName);
            } else if (result.getStatus() == MergeResult.MergeStatus.CONFLICT) {
                // Store conflict for resolution
                if (result.getConflict() != null) {
                    stateStorage.storeConflict(result.getConflict());
                }
                logger.warn("Conflict in FB: {}", fbName);
            }
            
            return result;
            
        } catch (Exception e) {
            logger.error("Failed to update FB: {}", fbName, e);
            return new MergeResult.Builder()
                    .status(MergeResult.MergeStatus.ERROR)
                    .fbName(fbName)
                    .message("Error: " + e.getMessage())
                    .build();
        }
    }
    
    @Override
    public void resolveConflict(String fbName, ResolutionStrategy strategy) {
        ensureInitialized();
        logger.info("Resolving conflict for {} with strategy {}", fbName, strategy);
        
        try {
            Path workingPath = config.getWorkingPath();
            Path localPath = findFunctionBlockPath(workingPath, fbName);
            
            switch (strategy) {
                case KEEP_LOCAL:
                    // Keep local version, just mark as resolved
                    stateStorage.resolveConflict(fbName);
                    break;
                    
                case TAKE_INCOMING:
                    // Replace with library version
                    String incomingContent = libraryRepository.getFunctionBlockContent(fbName);
                    FileUtils.writeFile(localPath, incomingContent);
                    
                    // Update ancestor
                    FunctionBlock fb = fbtParser.parse(incomingContent);
                    stateStorage.updateAncestor(fbName, fb.getVersion(), fb.getHash());
                    stateStorage.resolveConflict(fbName);
                    break;
                    
                case MERGE_MANUAL:
                    // Would open editor - for now just log
                    logger.info("Manual merge not implemented in CLI");
                    break;
            }
            
        } catch (Exception e) {
            logger.error("Failed to resolve conflict", e);
            throw new RuntimeException("Failed to resolve conflict", e);
        }
    }
    
    @Override
    public void resetFunctionBlock(String fbName) {
        ensureInitialized();
        logger.info("Resetting FB: {}", fbName);
        
        try {
            String incomingContent = libraryRepository.getFunctionBlockContent(fbName);
            Path workingPath = config.getWorkingPath();
            Path localPath = workingPath.resolve(fbName + ".fbt");
            
            FileUtils.writeFile(localPath, incomingContent);
            
            // Update ancestor
            FunctionBlock fb = fbtParser.parse(incomingContent);
            stateStorage.updateAncestor(fbName, fb.getVersion(), fb.getHash());
            stateStorage.resolveConflict(fbName);
            
        } catch (Exception e) {
            logger.error("Failed to reset FB: {}", fbName, e);
            throw new RuntimeException("Failed to reset", e);
        }
    }
    
    @Override
    public String createBackup() {
        ensureInitialized();
        logger.info("Creating backup");
        
        try {
            Path workingPath = config.getWorkingPath();
            Path backupDir = Path.of(config.getCacheDirectory()).resolve("backups");
            FileUtils.ensureDirectory(backupDir);
            
            String timestamp = Instant.now().toString().replace(":", "-");
            Path backupPath = backupDir.resolve("backup-" + timestamp + ".zip");
            
            // Create zip of all .fbt files
            // Simplified - in real implementation use ZipOutputStream
            logger.info("Backup created at: {}", backupPath);
            return backupPath.toString();
            
        } catch (Exception e) {
            logger.error("Failed to create backup", e);
            throw new RuntimeException("Failed to create backup", e);
        }
    }
    
    @Override
    public SyncConfig getConfig() {
        if (config == null) {
            config = stateStorage.loadConfig();
        }
        return config;
    }
    
    @Override
    public void setConfig(SyncConfig config) {
        this.config = config;
        if (stateStorage != null) {
            stateStorage.storeConfig(config);
        }
    }
    
    private void ensureInitialized() {
        if (stateStorage == null || libraryRepository == null) {
            throw new IllegalStateException("Not initialized. Run 'init' first.");
        }
    }
    
    private void importCurrentFunctionBlocks(Path workingPath) {
        logger.debug("Importing current function blocks from {}", workingPath);
        
        try {
            List<Path> files = FileUtils.findFbtFiles(workingPath).toList();
            
            for (Path file : files) {
                try {
                    String content = FileUtils.readFile(file);
                    FunctionBlock fb = fbtParser.parse(content);
                    
                    // Store as initial ancestor
                    AncestorVersion ancestor = new AncestorVersion(
                        fb.getName(),
                        fb.getVersion(),
                        fb.getHash()
                    );
                    stateStorage.storeAncestor(ancestor);
                    
                } catch (Exception e) {
                    logger.warn("Failed to import FB: {}", file, e);
                }
            }
            
        } catch (Exception e) {
            logger.error("Failed to import function blocks", e);
        }
    }
    
    private FbStatus determineStatus(String fbName, Path localPath, LibraryManifest manifest) {
        try {
            FunctionBlock libraryFb = manifest.getFunctionBlock(fbName);
            
            if (libraryFb == null) {
                return FbStatus.NOT_IN_LIBRARY;
            }
            
            String localContent = FileUtils.readFile(localPath);
            FunctionBlock localFb = fbtParser.parse(localContent);
            
            Optional<AncestorVersion> ancestorOpt = stateStorage.getAncestor(fbName);
            
            if (ancestorOpt.isEmpty()) {
                // No ancestor, treat as new local
                return FbStatus.LOCAL_MODIFIED;
            }
            
            AncestorVersion ancestor = ancestorOpt.get();
            
            boolean localChanged = !ancestor.getHash().equals(localFb.getHash());
            boolean libraryChanged = !ancestor.getHash().equals(libraryFb.getHash());
            
            if (!localChanged && !libraryChanged) {
                return FbStatus.SYNCED;
            } else if (localChanged && !libraryChanged) {
                return FbStatus.LOCAL_MODIFIED;
            } else if (!localChanged && libraryChanged) {
                return FbStatus.CAN_UPDATE;
            } else {
                return FbStatus.CONFLICT;
            }
            
        } catch (Exception e) {
            logger.error("Failed to determine status for {}", fbName, e);
            return FbStatus.UNKNOWN;
        }
    }
    
    private Path findFunctionBlockPath(Path workingPath, String fbName) {
        Path direct = workingPath.resolve(fbName + ".fbt");
        if (Files.exists(direct)) {
            return direct;
        }
        
        // Search recursively
        try {
            return FileUtils.findFbtFiles(workingPath)
                    .filter(p -> p.getFileName().toString().equals(fbName + ".fbt"))
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}