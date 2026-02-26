package com.fbsync;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import com.fbsync.cli.InitCommand;
import com.fbsync.cli.StatusCommand;
import com.fbsync.cli.UpdateCommand;
import com.fbsync.cli.ResolveCommand;
import com.fbsync.cli.ResetCommand;
import com.fbsync.cli.BackupCommand;
import com.fbsync.cli.ConfigCommand;

@Command(
    name = "sync-fb",
    mixinStandardHelpOptions = true,
    version = "1.0.0",
    description = "CLI tool for synchronizing IEC 61499 Function Blocks",
    subcommands = {
        InitCommand.class,
        StatusCommand.class,
        UpdateCommand.class,
        ResolveCommand.class,
        ResetCommand.class,
        BackupCommand.class,
        ConfigCommand.class
    }
)
public class SyncFbCli implements Runnable {

    @Option(names = {"-c", "--config"}, description = "Path to config file")
    String configPath;

    @Option(names = {"-v", "--verbose"}, description = "Verbose output")
    boolean verbose;

    public static void main(String[] args) {
        int exitCode = new CommandLine(new SyncFbCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public void run() {
        System.out.println("sync-fb: Function Block synchronization tool");
        System.out.println("Use --help for available commands");
    }
}