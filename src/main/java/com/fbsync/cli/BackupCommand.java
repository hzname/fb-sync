package com.fbsync.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(
    name = "backup",
    description = "Create backup of local FB modifications"
)
public class BackupCommand implements Callable<Integer> {

    @Option(names = {"-o", "--output"}, description = "Backup output path")
    String outputPath;

    @Override
    public Integer call() throws Exception {
        System.out.println("Creating backup...");
        // TODO: Implement backup logic
        return 0;
    }
}