package com.fbsync.core.impl;

import com.fbsync.core.LibraryRepository;
import com.fbsync.core.MergeEngine;
import com.fbsync.core.StateStorage;
import com.fbsync.core.SyncService;
import com.fbsync.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for SyncServiceImpl
 */
public class SyncServiceImplTest {
    
    @TempDir
    Path tempDir;
    
    @Mock
    private StateStorage mockStorage;
    
    @Mock
    private LibraryRepository mockRepository;
    
    @Mock
    private MergeEngine mockMergeEngine;
    
    private SyncServiceImpl syncService;
    private Path workingDir;
    private Path cacheDir;
    
    private static final String SAMPLE_FB = """
        <?xml version="1.0" encoding="UTF-8"?>
        <FBType Name="MotorControl" Version="1.0.0">
          <InterfaceList>
            <EventInputs>
              <Event Name="START" Type="Event"/>
            </EventInputs>
          </InterfaceList>
        </FBType>
        """;
    
    @BeforeEach
    void setUp() throws IOException {
        MockitoAnnotations.openMocks(this);
        workingDir = tempDir.resolve("working");
        cacheDir = tempDir.resolve("cache");
        Files.createDirectories(workingDir);
        Files.createDirectories(cacheDir);
    }
    
    @Test
    void testInit() {
        syncService = new SyncServiceImpl();
        
        String libraryUrl = "https://example.com/repo.git";
        
        syncService.init(libraryUrl, workingDir.toString(), cacheDir.toString());
        
        assertNotNull(syncService.getConfig());
        assertEquals(libraryUrl, syncService.getConfig().getLibraryUrl());
        assertTrue(Files.exists(workingDir));
        assertTrue(Files.exists(cacheDir));
    }
    
    @Test
    void testCheckStatusWithMock() throws IOException {
        // Create a local FB file
        Files.writeString(workingDir.resolve("MotorControl.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        // Setup mocks
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        // Setup config
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        // Setup library manifest
        LibraryManifest manifest = new LibraryManifest();
        FunctionBlock libFb = new FunctionBlock("MotorControl", "1.0.0", "different_hash");
        manifest.addFunctionBlock(libFb);
        when(mockRepository.getManifest()).thenReturn(manifest);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        // Setup ancestor
        AncestorVersion ancestor = new AncestorVersion();
        ancestor.setFbName("MotorControl");
        ancestor.setVersion("1.0.0");
        ancestor.setHash("stored_hash");
        ancestor.setContentHash("stored_content_hash");
        when(mockStorage.getAncestor("MotorControl")).thenReturn(Optional.of(ancestor));
        
        Map<String, FbStatus> status = syncService.checkStatus();
        
        assertNotNull(status);
        assertTrue(status.containsKey("MotorControl"));
    }
    
    @Test
    void testGetFunctionBlockStatus() throws IOException {
        // Create a local FB file
        Files.writeString(workingDir.resolve("TestFB.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        when(mockRepository.getManifest()).thenReturn(new LibraryManifest());
        when(mockStorage.getAncestor(anyString())).thenReturn(Optional.empty());
        
        FunctionBlock fb = syncService.getFunctionBlockStatus("TestFB");
        
        assertNotNull(fb);
        assertEquals("TestFB", fb.getName());
    }
    
    @Test
    void testGetFunctionBlockStatusNotFound() {
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        FunctionBlock fb = syncService.getFunctionBlockStatus("NonExistent");
        
        assertNull(fb);
    }
    
    @Test
    void testUpdateFunctionBlockSuccess() {
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        String incomingContent = SAMPLE_FB.replace("1.0.0", "1.1.0");
        when(mockRepository.getFunctionBlockContent("MotorControl")).thenReturn(incomingContent);
        when(mockStorage.getAncestor("MotorControl")).thenReturn(Optional.empty());
        
        MergeResult expectedResult = new MergeResult.Builder()
            .status(MergeResult.MergeStatus.SUCCESS)
            .fbName("MotorControl")
            .message("Merged successfully")
            .mergedContent(incomingContent)
            .build();
        
        when(mockMergeEngine.merge(any(), any(), any(), any())).thenReturn(expectedResult);
        
        MergeResult result = syncService.updateFunctionBlock("MotorControl", true);
        
        assertNotNull(result);
        assertTrue(result.isSuccess());
    }
    
    @Test
    void testUpdateFunctionBlockNotInLibrary() {
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        when(mockRepository.getFunctionBlockContent("NonExistent")).thenReturn(null);
        
        MergeResult result = syncService.updateFunctionBlock("NonExistent", true);
        
        assertNotNull(result);
        assertEquals(MergeResult.MergeStatus.ERROR, result.getStatus());
    }
    
    @Test
    void testResolveConflictKeepLocal() throws IOException {
        // Create local file
        Files.writeString(workingDir.resolve("TestFB.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        when(mockRepository.getFunctionBlockContent("TestFB")).thenReturn(SAMPLE_FB);
        
        syncService.resolveConflict("TestFB", SyncService.ResolutionStrategy.KEEP_LOCAL);
        
        verify(mockStorage).resolveConflict("TestFB");
    }
    
    @Test
    void testResolveConflictTakeIncoming() throws IOException {
        // Create local file
        Files.writeString(workingDir.resolve("TestFB.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        String incomingContent = SAMPLE_FB.replace("MotorControl", "MotorControl_v2");
        when(mockRepository.getFunctionBlockContent("TestFB")).thenReturn(incomingContent);
        
        syncService.resolveConflict("TestFB", SyncService.ResolutionStrategy.TAKE_INCOMING);
        
        // Verify file was updated
        String content = Files.readString(workingDir.resolve("TestFB.fbt"), StandardCharsets.UTF_8);
        assertTrue(content.contains("MotorControl_v2"));
        verify(mockStorage).resolveConflict("TestFB");
    }
    
    @Test
    void testResetFunctionBlock() throws IOException {
        // Create local file with modifications
        String modifiedContent = SAMPLE_FB.replace("MotorControl", "MotorControl_Modified");
        Files.writeString(workingDir.resolve("TestFB.fbt"), modifiedContent, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        String libraryContent = SAMPLE_FB.replace("MotorControl", "MotorControl_Library");
        when(mockRepository.getFunctionBlockContent("TestFB")).thenReturn(libraryContent);
        
        syncService.resetFunctionBlock("TestFB");
        
        String content = Files.readString(workingDir.resolve("TestFB.fbt"), StandardCharsets.UTF_8);
        assertTrue(content.contains("MotorControl_Library"));
        verify(mockStorage).resolveConflict("TestFB");
    }
    
    @Test
    void testResetFunctionBlockNotInLibrary() {
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        when(mockRepository.getFunctionBlockContent("NonExistent")).thenReturn(null);
        
        assertThrows(IllegalArgumentException.class, () -> {
            syncService.resetFunctionBlock("NonExistent");
        });
    }
    
    @Test
    void testCreateBackup() throws IOException {
        // Create local FB files
        Files.writeString(workingDir.resolve("FB1.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        Files.writeString(workingDir.resolve("FB2.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        
        // Mock status to show one modified FB
        Map<String, FbStatus> statusMap = new HashMap<>();
        statusMap.put("FB1", FbStatus.LOCAL_MODIFIED);
        statusMap.put("FB2", FbStatus.SYNCED);
        
        // We need to use real implementation for this test
        syncService = new SyncServiceImpl();
        syncService.init("https://example.com/repo.git", workingDir.toString(), cacheDir.toString());
        
        String backupPath = syncService.createBackup();
        
        assertNotNull(backupPath);
        assertTrue(Files.exists(Path.of(backupPath)));
    }
    
    @Test
    void testGetAndSetConfig() {
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setLibraryUrl("https://test.com/repo.git");
        config.setWorkingDirectory("/tmp/test");
        config.setAutoBackup(false);
        
        syncService.setConfig(config);
        
        verify(mockStorage).storeConfig(config);
        
        when(mockStorage.loadConfig()).thenReturn(config);
        
        SyncConfig retrieved = syncService.getConfig();
        assertEquals("https://test.com/repo.git", retrieved.getLibraryUrl());
    }
    
    @Test
    void testNotInitialized() {
        syncService = new SyncServiceImpl();
        
        assertThrows(IllegalStateException.class, () -> {
            syncService.checkStatus();
        });
        
        assertThrows(IllegalStateException.class, () -> {
            syncService.updateFunctionBlock("TestFB", true);
        });
        
        assertThrows(IllegalStateException.class, () -> {
            syncService.resolveConflict("TestFB", SyncService.ResolutionStrategy.KEEP_LOCAL);
        });
    }
    
    @Test
    void testUpdateDryRun() throws IOException {
        // Create local FB
        Files.writeString(workingDir.resolve("MotorControl.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        LibraryManifest manifest = new LibraryManifest();
        manifest.addFunctionBlock(new FunctionBlock("MotorControl", "1.1.0", "new_hash"));
        when(mockRepository.getManifest()).thenReturn(manifest);
        
        String incomingContent = SAMPLE_FB.replace("1.0.0", "1.1.0");
        when(mockRepository.getFunctionBlockContent("MotorControl")).thenReturn(incomingContent);
        when(mockStorage.getAncestor("MotorControl")).thenReturn(Optional.empty());
        
        MergeResult expectedResult = new MergeResult.Builder()
            .status(MergeResult.MergeStatus.SUCCESS)
            .fbName("MotorControl")
            .message("Merged successfully")
            .mergedContent(incomingContent)
            .build();
        
        when(mockMergeEngine.merge(any(), any(), any(), any())).thenReturn(expectedResult);
        
        List<MergeResult> results = syncService.update(true, true);
        
        assertNotNull(results);
        // In dry run, no actual file updates should happen
    }
    
    @Test
    void testUpdateWithConflict() throws IOException {
        // Create local FB
        Files.writeString(workingDir.resolve("MotorControl.fbt"), SAMPLE_FB, StandardCharsets.UTF_8);
        
        syncService = new SyncServiceImpl(mockStorage, mockRepository, mockMergeEngine);
        
        SyncConfig config = new SyncConfig();
        config.setWorkingDirectory(workingDir.toString());
        config.setCacheDirectory(cacheDir.toString());
        when(mockStorage.loadConfig()).thenReturn(config);
        when(mockRepository.getRepositoryPath()).thenReturn(cacheDir);
        
        LibraryManifest manifest = new LibraryManifest();
        manifest.addFunctionBlock(new FunctionBlock("MotorControl", "1.1.0", "new_hash"));
        when(mockRepository.getManifest()).thenReturn(manifest);
        
        String incomingContent = SAMPLE_FB.replace("1.0.0", "1.1.0");
        when(mockRepository.getFunctionBlockContent("MotorControl")).thenReturn(incomingContent);
        when(mockStorage.getAncestor("MotorControl")).thenReturn(Optional.empty());
        
        MergeConflict conflict = new MergeConflict(
            "MotorControl",
            MergeConflict.ConflictType.ALGORITHM_CHANGED,
            "Alg1",
            "local",
            "incoming",
            "base",
            "Conflict"
        );
        
        MergeResult expectedResult = new MergeResult.Builder()
            .status(MergeResult.MergeStatus.CONFLICT)
            .fbName("MotorControl")
            .message("Conflict detected")
            .conflict(conflict)
            .build();
        
        when(mockMergeEngine.merge(any(), any(), any(), any())).thenReturn(expectedResult);
        
        List<MergeResult> results = syncService.update(false, false);
        
        assertEquals(1, results.size());
        assertEquals(MergeResult.MergeStatus.CONFLICT, results.get(0).getStatus());
        verify(mockStorage).storeConflict(conflict);
    }
}
