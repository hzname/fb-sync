package com.fbsync.core.impl;

import com.fbsync.model.AncestorVersion;
import com.fbsync.model.MergeConflict;
import com.fbsync.core.SyncConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class StateStorageImplTest {

    @TempDir
    Path tempDir;

    private StateStorageImpl storage;

    @BeforeEach
    void setUp() {
        String dbPath = tempDir.resolve("test.db").toString();
        storage = new StateStorageImpl(dbPath);
        storage.initialize();
    }

    @AfterEach
    void tearDown() {
        storage.close();
    }

    @Test
    void testStoreAndGetAncestor() {
        AncestorVersion ancestor = new AncestorVersion("TestFB", "1.0.0", "abc123");
        ancestor.setContentHash("content456");

        storage.storeAncestor(ancestor);

        Optional<AncestorVersion> retrieved = storage.getAncestor("TestFB");
        assertTrue(retrieved.isPresent());
        assertEquals("1.0.0", retrieved.get().getVersion());
        assertEquals("abc123", retrieved.get().getHash());
    }

    @Test
    void testUpdateAncestor() {
        storage.storeAncestor(new AncestorVersion("TestFB", "1.0.0", "abc123"));
        storage.updateAncestor("TestFB", "1.1.0", "def456");

        Optional<AncestorVersion> retrieved = storage.getAncestor("TestFB");
        assertTrue(retrieved.isPresent());
        assertEquals("1.1.0", retrieved.get().getVersion());
    }

    @Test
    void testStoreAndLoadConfig() {
        SyncConfig config = new SyncConfig();
        config.setLibraryUrl("https://github.com/test/lib.git");
        config.setWorkingDirectory("/workspace");

        storage.storeConfig(config);
        SyncConfig loaded = storage.loadConfig();

        assertNotNull(loaded);
        assertEquals("https://github.com/test/lib.git", loaded.getLibraryUrl());
    }

    @Test
    void testStoreAndLoadConflict() {
        MergeConflict conflict = new MergeConflict(
            "TestFB",
            MergeConflict.ConflictType.ALGORITHM_CHANGED,
            "Alg1/Body",
            "local code",
            "incoming code",
            "base code",
            "Test conflict"
        );

        storage.storeConflict(conflict);
        List<MergeConflict> conflicts = storage.loadConflicts();

        assertEquals(1, conflicts.size());
        assertEquals("TestFB", conflicts.get(0).getFbName());
    }

    @Test
    void testResolveConflict() {
        MergeConflict conflict = new MergeConflict(
            "TestFB",
            MergeConflict.ConflictType.ALGORITHM_CHANGED,
            "Alg1/Body",
            "local", "incoming", "base", "desc"
        );

        storage.storeConflict(conflict);
        storage.resolveConflict("TestFB");

        List<MergeConflict> conflicts = storage.loadConflicts();
        assertTrue(conflicts.isEmpty());
    }
}