package com.fbsync.cli;

import com.fbsync.core.SyncService;
import com.fbsync.core.impl.SyncServiceImpl;
import com.fbsync.model.FbStatus;
import com.fbsync.util.JsonUtils;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.Map;
import java.util.concurrent.Callable;

@Command(
    name = "status",
    description = "Show synchronization status of all function blocks"
)
public class StatusCommand implements Callable<Integer> {

    @Option(names = {"--json"}, description = "Output as JSON")
    boolean jsonOutput;

    @Option(names = {"-f", "--filter"}, description = "Filter by status (synced, modified, conflict, etc.)")
    String statusFilter;

    @Override
    public Integer call() throws Exception {
        try {
            SyncService syncService = new SyncServiceImpl();
            Map<String, FbStatus> statusMap = syncService.checkStatus();
            
            // Apply filter if specified
            if (statusFilter != null) {
                statusMap.entrySet().removeIf(e -> !e.getValue().name().equalsIgnoreCase(statusFilter));
            }
            
            if (jsonOutput) {
                System.out.println(JsonUtils.toJson(statusMap));
            } else {
                // Table output
                System.out.println("\nFunction Block Status");
                System.out.println("-".repeat(50));
                System.out.printf("%-30s %s%n", "Name", "Status");
                System.out.println("-".repeat(50));
                
                for (Map.Entry<String, FbStatus> entry : statusMap.entrySet()) {
                    String statusIcon = getStatusIcon(entry.getValue());
                    System.out.printf("%-30s %s %s%n", 
                        entry.getKey(), 
                        statusIcon,
                        entry.getValue());
                }
                
                System.out.println("-".repeat(50));
                long conflicts = statusMap.values().stream()
                        .filter(s -> s == FbStatus.CONFLICT).count();
                long canUpdate = statusMap.values().stream()
                        .filter(s -> s == FbStatus.CAN_UPDATE).count();
                
                if (conflicts > 0) {
                    System.out.println("⚠ " + conflicts + " conflict(s) require resolution");
                }
                if (canUpdate > 0) {
                    System.out.println("↑ " + canUpdate + " update(s) available");
                }
            }
            
            return 0;
        } catch (IllegalStateException e) {
            System.err.println("✗ Not initialized. Run 'sync-fb init <library-url>' first.");
            return 2;
        } catch (Exception e) {
            System.err.println("✗ Failed to check status: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }
    
    private String getStatusIcon(FbStatus status) {
        return switch (status) {
            case SYNCED -> "✓";
            case LOCAL_MODIFIED -> "~";
            case CAN_UPDATE -> "↑";
            case CONFLICT -> "⚠";
            case NOT_IN_LIBRARY -> "?";
            default -> " ";
        };
    }
}