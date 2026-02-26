package com.fbsync.util;

import java.io.IOException;
import java.nio.file.*;
import java.util.stream.Stream;

/**
 * File system utilities
 */
public class FileUtils {
    
    /**
     * Ensure directory exists
     */
    public static void ensureDirectory(Path path) throws IOException {
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
    }
    
    /**
     * Find all .fbt files in directory
     */
    public static Stream<Path> findFbtFiles(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return Stream.empty();
        }
        return Files.walk(directory)
                .filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(".fbt"));
    }
    
    /**
     * Read file content as string
     */
    public static String readFile(Path path) throws IOException {
        return Files.readString(path);
    }
    
    /**
     * Write file content
     */
    public static void writeFile(Path path, String content) throws IOException {
        ensureDirectory(path.getParent());
        Files.writeString(path, content);
    }
    
    /**
     * Copy file
     */
    public static void copyFile(Path source, Path target) throws IOException {
        ensureDirectory(target.getParent());
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
    }
    
    /**
     * Create backup file
     */
    public static Path createBackup(Path file) throws IOException {
        String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path backup = file.getParent().resolve(file.getFileName() + "." + timestamp + ".bak");
        copyFile(file, backup);
        return backup;
    }
}