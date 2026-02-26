package com.fbsync.core.impl;

import com.fbsync.core.LibraryRepository;
import com.fbsync.model.FunctionBlock;
import com.fbsync.model.LibraryManifest;
import com.fbsync.util.FileUtils;
import com.fbsync.util.JsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Git-based implementation of LibraryRepository
 */
public class LibraryRepositoryImpl implements LibraryRepository {
    
    private static final Logger logger = LoggerFactory.getLogger(LibraryRepositoryImpl.class);
    private static final String MANIFEST_FILE = "manifest.json";
    
    private final String repositoryUrl;
    private final Path repositoryPath;
    private final String username;
    private final String password;
    
    public LibraryRepositoryImpl(String repositoryUrl, Path cachePath) {
        this(repositoryUrl, cachePath, null, null);
    }
    
    public LibraryRepositoryImpl(String repositoryUrl, Path cachePath, 
                                  String username, String password) {
        this.repositoryUrl = repositoryUrl;
        this.repositoryPath = cachePath.resolve("library");
        this.username = username;
        this.password = password;
    }
    
    @Override
    public void syncRepository() {
        if (Files.exists(repositoryPath.resolve(".git"))) {
            pullRepository();
        } else {
            cloneRepository();
        }
    }
    
    private void cloneRepository() {
        logger.info("Cloning repository from {}", maskUrl(repositoryUrl));
        
        try {
            FileUtils.ensureDirectory(repositoryPath.getParent());
            
            String url = buildAuthUrl();
            ProcessBuilder pb = new ProcessBuilder("git", "clone", url, repositoryPath.toString());
            pb.inheritIO();
            
            Process process = pb.start();
            int exitCode = process.waitFor();
            
            if (exitCode != 0) {
                throw new RuntimeException("Git clone failed with exit code: " + exitCode);
            }
            
            logger.info("Repository cloned successfully");
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Failed to clone repository", e);
        }
    }
    
    private void pullRepository() {
        logger.info("Pulling latest changes from repository");
        
        try {
            ProcessBuilder pb = new ProcessBuilder("git", "pull");
            pb.directory(repositoryPath.toFile());
            pb.inheritIO();
            
            Process process = pb.start();
            int exitCode = process.waitFor();
            
            if (exitCode != 0) {
                throw new RuntimeException("Git pull failed with exit code: " + exitCode);
            }
            
            logger.info("Repository updated successfully");
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException("Failed to pull repository", e);
        }
    }
    
    @Override
    public LibraryManifest getManifest() {
        Path manifestPath = repositoryPath.resolve(MANIFEST_FILE);
        
        if (!Files.exists(manifestPath)) {
            throw new RuntimeException("Manifest file not found: " + manifestPath);
        }
        
        try {
            String content = FileUtils.readFile(manifestPath);
            return JsonUtils.fromJson(content, LibraryManifest.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse manifest", e);
        }
    }
    
    @Override
    public String getFunctionBlockContent(String fbName) {
        Path fbPath = findFunctionBlockPath(fbName);
        
        if (fbPath == null || !Files.exists(fbPath)) {
            throw new RuntimeException("Function block not found: " + fbName);
        }
        
        try {
            return FileUtils.readFile(fbPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read function block: " + fbName, e);
        }
    }
    
    @Override
    public List<String> listFunctionBlocks() {
        try {
            return Files.walk(repositoryPath)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".fbt"))
                    .map(p -> p.getFileName().toString().replace(".fbt", ""))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            throw new RuntimeException("Failed to list function blocks", e);
        }
    }
    
    @Override
    public Path getRepositoryPath() {
        return repositoryPath;
    }
    
    @Override
    public boolean isAccessible() {
        try {
            ProcessBuilder pb = new ProcessBuilder("git", "ls-remote", repositoryUrl);
            Process process = pb.start();
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            return false;
        }
    }
    
    private Path findFunctionBlockPath(String fbName) {
        // Try manifest first
        try {
            LibraryManifest manifest = getManifest();
            FunctionBlock fb = manifest.getFunctionBlock(fbName);
            if (fb != null && fb.getFilePath() != null) {
                return repositoryPath.resolve(fb.getFilePath());
            }
        } catch (Exception e) {
            logger.debug("Could not get path from manifest, searching filesystem");
        }
        
        // Search filesystem
        try {
            return Files.walk(repositoryPath)
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().equals(fbName + ".fbt"))
                    .findFirst()
                    .orElse(null);
        } catch (IOException e) {
            return null;
        }
    }
    
    private String buildAuthUrl() {
        if (username == null || password == null) {
            return repositoryUrl;
        }
        
        // Insert credentials into URL
        // https://user:pass@github.com/org/repo.git
        if (repositoryUrl.startsWith("https://")) {
            return repositoryUrl.replace("https://", 
                "https://" + encode(username) + ":" + encode(password) + "@");
        }
        return repositoryUrl;
    }
    
    private String maskUrl(String url) {
        if (url.contains("@")) {
            return url.replaceAll("https://[^@]+@", "https://***@");
        }
        return url;
    }
    
    private String encode(String value) {
        return value.replace("@", "%40").replace(":", "%3A");
    }
}