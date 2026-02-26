package com.fbsync.core.impl;

import com.fbsync.core.StateStorage;
import com.fbsync.core.SyncConfig;
import com.fbsync.model.AncestorVersion;
import com.fbsync.model.MergeConflict;
import com.fbsync.util.JsonUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * SQLite implementation of StateStorage
 */
public class StateStorageImpl implements StateStorage {
    
    private static final Logger logger = LoggerFactory.getLogger(StateStorageImpl.class);
    
    private final String dbPath;
    private Connection connection;
    
    public StateStorageImpl(String dbPath) {
        this.dbPath = dbPath;
    }
    
    @Override
    public void initialize() {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
            createTables();
            logger.info("StateStorage initialized at {}", dbPath);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize state storage", e);
        }
    }
    
    private void createTables() throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS config (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            );
            
            CREATE TABLE IF NOT EXISTS ancestors (
                fb_name TEXT PRIMARY KEY,
                version TEXT NOT NULL,
                hash TEXT NOT NULL,
                content_hash TEXT,
                stored_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE TABLE IF NOT EXISTS conflicts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fb_name TEXT NOT NULL,
                conflict_type TEXT NOT NULL,
                element_path TEXT NOT NULL,
                local_value TEXT,
                incoming_value TEXT,
                base_value TEXT,
                description TEXT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(fb_name, element_path)
            );
            
            CREATE TABLE IF NOT EXISTS sync_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                fb_name TEXT NOT NULL,
                operation TEXT NOT NULL,
                from_version TEXT,
                to_version TEXT,
                result TEXT NOT NULL,
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            );
            
            CREATE INDEX IF NOT EXISTS idx_ancestors_name ON ancestors(fb_name);
            CREATE INDEX IF NOT EXISTS idx_conflicts_fb ON conflicts(fb_name);
            CREATE INDEX IF NOT EXISTS idx_history_fb ON sync_history(fb_name);
            """;
        
        Statement stmt = connection.createStatement();
        for (String query : sql.split(";")) {
            if (!query.trim().isEmpty()) {
                stmt.execute(query);
            }
        }
    }
    
    @Override
    public void storeAncestor(AncestorVersion ancestor) {
        String sql = """
            INSERT INTO ancestors (fb_name, version, hash, content_hash, stored_at)
            VALUES (?, ?, ?, ?, ?)
            ON CONFLICT(fb_name) DO UPDATE SET
                version = excluded.version,
                hash = excluded.hash,
                content_hash = excluded.content_hash,
                stored_at = excluded.stored_at
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, ancestor.getFbName());
            stmt.setString(2, ancestor.getVersion());
            stmt.setString(3, ancestor.getHash());
            stmt.setString(4, ancestor.getContentHash());
            stmt.setTimestamp(5, Timestamp.from(ancestor.getStoredAt()));
            stmt.executeUpdate();
            logger.debug("Stored ancestor for {}@{}" , ancestor.getFbName(), ancestor.getVersion());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to store ancestor", e);
        }
    }
    
    @Override
    public Optional<AncestorVersion> getAncestor(String fbName) {
        String sql = "SELECT * FROM ancestors WHERE fb_name = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, fbName);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                AncestorVersion ancestor = new AncestorVersion();
                ancestor.setFbName(rs.getString("fb_name"));
                ancestor.setVersion(rs.getString("version"));
                ancestor.setHash(rs.getString("hash"));
                ancestor.setContentHash(rs.getString("content_hash"));
                ancestor.setStoredAt(rs.getTimestamp("stored_at").toInstant());
                return Optional.of(ancestor);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get ancestor", e);
        }
        return Optional.empty();
    }
    
    @Override
    public void updateAncestor(String fbName, String version, String hash) {
        AncestorVersion ancestor = new AncestorVersion(fbName, version, hash);
        storeAncestor(ancestor);
    }
    
    @Override
    public List<AncestorVersion> getAllAncestors() {
        List<AncestorVersion> ancestors = new ArrayList<>();
        String sql = "SELECT * FROM ancestors";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                AncestorVersion ancestor = new AncestorVersion();
                ancestor.setFbName(rs.getString("fb_name"));
                ancestor.setVersion(rs.getString("version"));
                ancestor.setHash(rs.getString("hash"));
                ancestor.setContentHash(rs.getString("content_hash"));
                ancestor.setStoredAt(rs.getTimestamp("stored_at").toInstant());
                ancestors.add(ancestor);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to get ancestors", e);
        }
        return ancestors;
    }
    
    @Override
    public void deleteAncestor(String fbName) {
        String sql = "DELETE FROM ancestors WHERE fb_name = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, fbName);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete ancestor", e);
        }
    }
    
    @Override
    public void storeConfig(SyncConfig config) {
        try {
            String json = JsonUtils.toJson(config);
            String sql = "INSERT INTO config (key, value) VALUES ('config', ?) " +
                        "ON CONFLICT(key) DO UPDATE SET value = excluded.value";
            
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, json);
                stmt.executeUpdate();
            }
            logger.debug("Stored configuration");
        } catch (Exception e) {
            throw new RuntimeException("Failed to store config", e);
        }
    }
    
    @Override
    public SyncConfig loadConfig() {
        String sql = "SELECT value FROM config WHERE key = 'config'";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            if (rs.next()) {
                String json = rs.getString("value");
                return JsonUtils.fromJson(json, SyncConfig.class);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load config", e);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse config", e);
        }
        return null;
    }
    
    @Override
    public void storeConflict(MergeConflict conflict) {
        String sql = """
            INSERT INTO conflicts (fb_name, conflict_type, element_path, local_value, 
                                   incoming_value, base_value, description)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(fb_name, element_path) DO UPDATE SET
                conflict_type = excluded.conflict_type,
                local_value = excluded.local_value,
                incoming_value = excluded.incoming_value,
                base_value = excluded.base_value,
                description = excluded.description
            """;
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, conflict.getFbName());
            stmt.setString(2, conflict.getType().name());
            stmt.setString(3, conflict.getElementPath());
            stmt.setString(4, conflict.getLocalValue());
            stmt.setString(5, conflict.getIncomingValue());
            stmt.setString(6, conflict.getBaseValue());
            stmt.setString(7, conflict.getDescription());
            stmt.executeUpdate();
            logger.debug("Stored conflict for {}: {}", conflict.getFbName(), conflict.getElementPath());
        } catch (SQLException e) {
            throw new RuntimeException("Failed to store conflict", e);
        }
    }
    
    @Override
    public List<MergeConflict> loadConflicts() {
        List<MergeConflict> conflicts = new ArrayList<>();
        String sql = "SELECT * FROM conflicts";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                MergeConflict conflict = new MergeConflict(
                    rs.getString("fb_name"),
                    MergeConflict.ConflictType.valueOf(rs.getString("conflict_type")),
                    rs.getString("element_path"),
                    rs.getString("local_value"),
                    rs.getString("incoming_value"),
                    rs.getString("base_value"),
                    rs.getString("description")
                );
                conflicts.add(conflict);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load conflicts", e);
        }
        return conflicts;
    }
    
    @Override
    public void resolveConflict(String fbName) {
        String sql = "DELETE FROM conflicts WHERE fb_name = ?";
        
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, fbName);
            stmt.executeUpdate();
            logger.debug("Resolved conflicts for {}", fbName);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to resolve conflict", e);
        }
    }
    
    @Override
    public void close() {
        if (connection != null) {
            try {
                connection.close();
                logger.info("StateStorage closed");
            } catch (SQLException e) {
                logger.error("Error closing connection", e);
            }
        }
    }
}