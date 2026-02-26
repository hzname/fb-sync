package com.fbsync.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(
    name = "config",
    description = "View or modify configuration"
)
public class ConfigCommand implements Callable<Integer> {

    @Option(names = {"-l", "--list"}, description = "List all configuration values")
    boolean list;

    @Option(names = {"-s", "--set"}, description = "Set configuration key=value")
    String[] setValues;

    @Override
    public Integer call() throws Exception {
        System.out.println("Configuration...");
        // TODO: Implement config logic
        return 0;
    }
}