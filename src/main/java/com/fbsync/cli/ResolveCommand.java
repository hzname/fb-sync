package com.fbsync.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.concurrent.Callable;

@Command(
    name = "resolve",
    description = "Interactively resolve merge conflicts"
)
public class ResolveCommand implements Callable<Integer> {

    @Parameters(index = "0", arity = "0..1", description = "Function block name to resolve")
    String fbName;

    @Override
    public Integer call() throws Exception {
        System.out.println("Resolving conflicts...");
        // TODO: Implement conflict resolution
        return 0;
    }
}