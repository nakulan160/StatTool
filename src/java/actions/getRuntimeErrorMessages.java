package actions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

import java.nio.charset.StandardCharsets;

/*
 * Reads standard output and standard error from an external process.
 */
public class getRuntimeErrorMessages {

    /*
     * Remains null when the process produced no output or error.
     * Existing maingui.java code depends on this behaviour.
     */
    private String lines;

    public getRuntimeErrorMessages(Process pr) {

        if (pr == null) {
            lines = "The external process is not available.";
            return;
        }

        StringBuilder collectedLines =
                new StringBuilder();

        try {

            /*
             * Preserve the original behaviour by collecting both
             * standard output and standard error.
             */
            appendStream(
                    pr.getInputStream(),
                    collectedLines
            );

            appendStream(
                    pr.getErrorStream(),
                    collectedLines
            );

            /*
             * When the process fails without printing a message,
             * provide its exit code.
             */
            try {

                int exitCode = pr.exitValue();

                if (
                        exitCode != 0
                        && collectedLines.length() == 0
                ) {
                    collectedLines.append(
                            "The external process exited with code "
                    );

                    collectedLines.append(exitCode);
                    collectedLines.append(".");
                }

            } catch (IllegalThreadStateException exception) {

                /*
                 * The process has not finished yet.
                 * Existing code normally calls this class after
                 * waitFor(), so this situation should be uncommon.
                 */
                if (collectedLines.length() == 0) {
                    collectedLines.append(
                            "The external process is still running."
                    );
                }
            }

            String result =
                    collectedLines.toString().trim();

            if (!result.isEmpty()) {
                lines = result;
            }

        } catch (IOException exception) {

            lines =
                    "Could not read the external process output: "
                    + exception.getMessage();

            exception.printStackTrace();
        }
    }

    /*
     * Reads one process stream and appends it line by line.
     */
    private void appendStream(
            InputStream stream,
            StringBuilder output
    ) throws IOException {

        try (
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        stream,
                                        StandardCharsets.UTF_8
                                )
                        )
        ) {

            String currentLine;

            while (
                    (currentLine = reader.readLine()) != null
            ) {

                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }

                output.append(currentLine);
            }
        }
    }

    /*
     * Returns process output/error text.
     * Returns null when no message was produced.
     */
    public String getLines() {
        return lines;
    }
}