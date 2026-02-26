package com.fbsync.cli;

import com.fbsync.core.SyncService;
import com.fbsync.core.impl.SyncServiceImpl;
import com.fbsync.model.MergeResult;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.concurrent.Callable;

@Command(
    name = "update",
    description = "Update function blocks from the central library"
)
public class UpdateCommand implements Callable<Integer> {

    @Option(names = {"-n", "--dry-run"}, description = "Show what would be updated without applying")
    boolean dryRun;

    @Option(names = {"-a", "--auto-resolve"}, description = "Auto-resolve non-conflicting merges")
    boolean autoResolve;

    @Option(names = {"--force"}, description = "Force update, discarding local changes")
    boolean force;

    @Parameters(index = "0", arity = "0..1", description = "Specific FB to update (optional)")
    String fbName;

    @Override
    public Integer call() throws Exception {
        try {
            SyncService syncService = new SyncServiceImpl();
            
            if (dryRun) {
                System.out.println("Dry run - showing potential changes:");
                // In real implementation, show what would change
                return 0;
            }
            
            if (fbName != null) {
                // Update specific FB
                MergeResult result = syncService.updateFunctionBlock(fbName, autoResolve);
                printResult(result);
                return result.getStatus() == MergeResult.MergeStatus.ERROR ? 1 : 
                       result.getStatus() == MergeResult.MergeStatus.CONFLICT ? 3 : 0;
            } else {
                // Update all
                List<MergeResult> results = syncService.update(dryRun, autoResolve);
                
                int conflicts = 0;
                int errors = 0;
                int success = 0;
                
                for (MergeResult result : results) {
                    printResult(result);
                    switch (result.getStatus()) {
                        case SUCCESS, AUTO_RESOLVED -> success++;
                        case CONFLICT -> conflicts++;
                        case ERROR -> errors++;
                    }
                }
                
                System.out.println("\nSummary: " + success + " updated, " + 
                    conflicts + " conflict(s), " + errors + " error(s)");
                
                return errors > 0 ? 1 : conflicts > 0 ? 3 : 0;
            }
            
        } catch (IllegalStateException e) {
            System.err.println("✗ Not initialized. Run 'sync-fb init <library-url>' first.");
            return 2;
        } catch (Exception e) {
            System.err.println("✗ Update failed: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }
    
    private void printResult(MergeResult result) {
        String icon = switch (result.getStatus()) {
            case SUCCESS -> "✓";
            case AUTO_RESOLVED -> "✓~";
            case CONFLICT -> "⚠";
            case ERROR -> "✗";
        };
        System.out.printf("%s %s: %s%n", icon, result.getFbName(), result.getMessage());
    }
}