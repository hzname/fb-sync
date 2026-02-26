package com.fbsync.core.impl;

import com.fbsync.model.LibraryManifest;
import com.fbsync.model.FunctionBlock;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LibraryRepositoryImpl
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class LibraryRepositoryImplTest {
    
    @TempDir
    Path tempDir;
    
    private Path remoteRepo;
    private Path cachePath;
    private LibraryRepositoryImpl repository;
    
    @BeforeEach
    void setUp() throws IOException, InterruptedException {
        remoteRepo = tempDir.resolve("remote.git");
        cachePath = tempDir.resolve("cache");
        
        // Create a bare git repository to simulate remote
        Files.createDirectories(remoteRepo);
        executeCommand(List.of("git", "init", "--bare"), remoteRepo);
        
        // Create a working repo to push content
        Path workingRepo = tempDir.resolve("working");
        Files.createDirectories(workingRepo);
        executeCommand(List.of("git", "clone", remoteRepo.toString(), "."), workingRepo);
        
        // Create initial content
        createManifest(workingRepo);
        createSampleFb(workingRepo, "MotorControl");
        createSampleFb(workingRepo, "ValveControl");
        
        // Commit and push
        executeCommand(List.of("git", "add", "."), workingRepo);
        executeCommand(List.of("git", "commit", "-m", "Initial commit"), workingRepo);
        executeCommand(List.of("git", "push", "origin", "HEAD"), workingRepo);
        
        // Initialize repository under test
        repository = new LibraryRepositoryImpl(remoteRepo.toString(), cachePath);
    }
    
    private void executeCommand(List<String> command, Path workingDir) 
            throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.directory(workingDir.toFile());
        pb.environment().put("GIT_AUTHOR_NAME", "Test User");
        pb.environment().put("GIT_AUTHOR_EMAIL", "test@example.com");
        pb.environment().put("GIT_COMMITTER_NAME", "Test User");
        pb.environment().put("GIT_COMMITTER_EMAIL", "test@example.com");
        pb.redirectErrorStream(true);
        
        Process process = pb.start();
        
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            while (reader.readLine() != null) {
                // Consume output
            }
        }
        
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IOException("Command failed: " + String.join(" ", command));
        }
    }
    
    private void createManifest(Path repo) throws IOException {
        String manifest = """
            {
              "name": "test-library",
              "version": "1.0.0",
              "created_at": "2024-01-15T10:30:00Z",
              "function_blocks": {
                "MotorControl": {
                  "name": "MotorControl",
                  "version": "1.0.0",
                  "hash": "abc123",
                  "file_path": "types/MotorControl.fbt"
                },
                "ValveControl": {
                  "name": "ValveControl",
                  "version": "1.0.0",
                  "hash": "def456",
                  "file_path": "types/ValveControl.fbt"
                }
              }
            }
            """;
        
        Files.writeString(repo.resolve("manifest.json"), manifest, StandardCharsets.UTF_8);
    }
    
    private void createSampleFb(Path repo, String name) throws IOException {
        Path typesDir = repo.resolve("types");
        Files.createDirectories(typesDir);
        
        String fbContent = String.format("""
            <?xml version="1.0" encoding="UTF-8"?>
            <FBType Name="%s" Version="1.0.0">
              <InterfaceList>
                <EventInputs>
                  <Event Name="START" Type="Event"/>
                </EventInputs>
              </InterfaceList>
            </FBType>
            """, name);
        
        Files.writeString(typesDir.resolve(name + ".fbt"), fbContent, StandardCharsets.UTF_8);
    }
    
    @Test
    @Order(1)
    void testSyncRepository() {
        assertFalse(repository.isAccessible());
        
        repository.syncRepository();
        
        assertTrue(repository.isAccessible());
        assertTrue(Files.exists(cachePath.resolve("manifest.json")));
    }
    
    @Test
    @Order(2)
    void testGetManifest() {
        repository.syncRepository();
        
        LibraryManifest manifest = repository.getManifest();
        assertNotNull(manifest);
        assertEquals("test-library", manifest.getName());
        assertEquals("1.0.0", manifest.getVersion());
        assertEquals(2, manifest.getFunctionBlocks().size());
    }
    
    @Test
    @Order(3)
    void testGetFunctionBlockContent() {
        repository.syncRepository();
        
        String content = repository.getFunctionBlockContent("MotorControl");
        assertNotNull(content);
        assertTrue(content.contains("MotorControl"));
        assertTrue(content.contains("START"));
    }
    
    @Test
    @Order(4)
    void testGetFunctionBlockContentNotFound() {
        repository.syncRepository();
        
        String content = repository.getFunctionBlockContent("NonExistent");
        assertNull(content);
    }
    
    @Test
    @Order(5)
    void testListFunctionBlocks() {
        repository.syncRepository();
        
        List<String> fbs = repository.listFunctionBlocks();
        assertEquals(2, fbs.size());
        assertTrue(fbs.contains("MotorControl"));
        assertTrue(fbs.contains("ValveControl"));
    }
    
    @Test
    @Order(6)
    void testGetRepositoryPath() {
        assertEquals(cachePath, repository.getRepositoryPath());
    }
    
    @Test
    @Order(7)
    void testGetCurrentCommitHash() {
        repository.syncRepository();
        
        String commitHash = repository.getCurrentCommitHash();
        assertNotNull(commitHash);
        assertEquals(40, commitHash.length()); // SHA-1 hash
    }
    
    @Test
    @Order(8)
    void testGetCurrentBranch() {
        repository.syncRepository();
        
        String branch = repository.getCurrentBranch();
        assertNotNull(branch);
        assertEquals("master", branch);
    }
    
    @Test
    @Order(9)
    void testPullUpdates() throws IOException, InterruptedException {
        // Initial sync
        repository.syncRepository();
        
        // Add new FB to remote
        Path workingRepo = tempDir.resolve("working2");
        Files.createDirectories(workingRepo);
        executeCommand(List.of("git", "clone", remoteRepo.toString(), "."), workingRepo);
        
        createSampleFb(workingRepo, "PumpControl");
        executeCommand(List.of("git", "add", "."), workingRepo);
        executeCommand(List.of("git", "commit", "-m", "Add PumpControl"), workingRepo);
        executeCommand(List.of("git", "push", "origin", "HEAD"), workingRepo);
        
        // Pull updates
        repository.syncRepository();
        
        // Verify new FB is available
        List<String> fbs = repository.listFunctionBlocks();
        assertTrue(fbs.contains("PumpControl"));
    }
}
