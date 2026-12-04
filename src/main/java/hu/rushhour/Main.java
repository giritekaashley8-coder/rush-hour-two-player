package hu.rushhour;

import hu.rushhour.cli.CliApplication;

/**
 * Delegate entry point forwarding execution to {@link CliApplication}.
 */
public class Main {
    /**
     * Launches the command-line Rush Hour application.
     *
     * @param args optional command-line arguments
     * @throws Exception if startup fails
     */
    public static void main(String[] args) throws Exception {
        CliApplication.main(args);
    }
}