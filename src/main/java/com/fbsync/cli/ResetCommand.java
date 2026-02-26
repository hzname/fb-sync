package com.fbsync.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.util.concurrent.Callable;

@Command(
    name = "reset",
    description = "Reset local FB to library version (discards local changes)"
)
public class ResetCommand implements Callable<Integer> {

    @Option(names = {"--all"}, description = "Reset all function blocks")
    boolean resetAll;

    @Override
    public Integer call() throws Exception {
        System.out.println("Resetting function blocks...");
        // TODO: Implement reset logic
        return 0;
    }
}