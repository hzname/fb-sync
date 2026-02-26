package com.fbsync.cli;

import com.fbsync.core.SyncService;
import com.fbsync.core.impl.SyncServiceImpl;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.concurrent.Callable;

@Command(
    name = "init",
    description = "Initialize sync-fb in the current directory"
)
public class InitCommand implements Callable<Integer> {

    @Parameters(index = "0", description = "URL of the central FB library repository")
    String libraryUrl;

    @Option(names = {"-d", "--directory"}, description = "Working directory (default: current)")
    String workingDirectory = ".";

    @Option(names = {"-c", "--cache"}, description = "Cache directory for state storage")
    String cacheDirectory;

    @Override
    public Integer call() throws Exception {
        try {
            SyncService syncService = new SyncServiceImpl();
            syncService.init(libraryUrl, workingDirectory, cacheDirectory);
            
            System.out.println("✓ sync-fb initialized successfully");
            System.out.println("  Library: " + libraryUrl);
            System.out.println("  Working directory: " + workingDirectory);
            if (cacheDirectory != null) {
                System.out.println("  Cache directory: " + cacheDirectory);
            }
            return 0;
        } catch (Exception e) {
            System.err.println("✗ Initialization failed: " + e.getMessage());
            e.printStackTrace();
            return 2;
        }
    }
}