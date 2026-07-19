package statistics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;


/*
 * Helper class used for executing R commands.
 */
class Ttests {

    ArrayList<String> result;
    String error = "";

    /*
     * Executes the supplied command.
     *
     * Successful output is stored in result.
     * Failed-process output is stored in error.
     */
    public void exec(String[] command) {

        result = null;
        error = "";

        if (
                command == null
                || command.length == 0
        ) {
            error = "No R command was supplied.";
            return;
        }

        Process process = null;

        try {

            ProcessBuilder processBuilder =
                    new ProcessBuilder(command);

            /*
             * Combining the two streams prevents the process from
             * blocking because one stream remains unread.
             */
            processBuilder.redirectErrorStream(true);

            process = processBuilder.start();

            boolean finished =
                    process.waitFor(
                            30,
                            TimeUnit.SECONDS
                    );

            if (!finished) {

                process.destroyForcibly();

                error =
                        "The R t-test calculation timed out.";

                return;
            }

            ArrayList<String> outputLines =
                    new ArrayList<String>();

            try (
                    BufferedReader reader =
                            new BufferedReader(
                                    new InputStreamReader(
                                            process.getInputStream(),
                                            StandardCharsets.UTF_8
                                    )
                            )
            ) {

                String line;

                while ((line = reader.readLine()) != null) {
                    outputLines.add(line);
                }
            }

            if (process.exitValue() == 0) {

                result = outputLines;

            } else {

                StringBuilder errorBuilder =
                        new StringBuilder();

                for (int i = 0; i < outputLines.size(); i++) {

                    if (i > 0) {
                        errorBuilder.append(
                                System.lineSeparator()
                        );
                    }

                    errorBuilder.append(
                            outputLines.get(i)
                    );
                }

                error = errorBuilder.toString().trim();

                if (error.isEmpty()) {
                    error =
                            "R exited with code "
                            + process.exitValue()
                            + ".";
                }
            }

        } catch (IOException exception) {

            error =
                    "Could not start Rscript. "
                    + "Check that R is installed and available "
                    + "in the system PATH.";

            exception.printStackTrace();

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            error =
                    "The R t-test calculation was interrupted.";

            if (process != null) {
                process.destroyForcibly();
            }

            exception.printStackTrace();
        }
    }

    /*
     * Returns the command used to execute the generated R file.
     */
    public String[] getFileCommand() {

        return new String[]{
                "Rscript",
                "execute.r"
        };
    }

    public ArrayList<String> getResult() {
        return result;
    }

    public String getError() {
        return error;
    }

    /*
     * Returns an ArrayList in the vector form required by R:
     *
     * (value1,value2,value3)
     */
    public String getStringFor(
            ArrayList<Float> data1
    ) {

        if (
                data1 == null
                || data1.isEmpty()
        ) {
            throw new IllegalArgumentException(
                    "The data list cannot be null or empty."
            );
        }

        StringBuilder dataString =
                new StringBuilder("(");

        for (int i = 0; i < data1.size(); i++) {

            if (i > 0) {
                dataString.append(",");
            }

            dataString.append(
                    data1.get(i)
            );
        }

        dataString.append(")");

        return dataString.toString();
    }

    /*
     * Returns true when both datasets are small enough to place
     * directly in one command.
     */
    public boolean isSizeExecutable(
            ArrayList<Float> data1,
            ArrayList<Float> data2
    ) {

        if (data1 == null || data2 == null) {
            return false;
        }

        /*
         * The original code used OR. That returned true even when
         * one dataset contained 2000 or more values.
         */
        return (
                data1.size() < 2000
                && data2.size() < 2000
        );
    }
}


/*
 * Base class for hypothesis-test result values.
 */
abstract class HypothesisTesting {

    String statistics;
    String pValue;
    String df;

    /*
     * Extracts the marked values generated by execute.r.
     */
    public void setOutput(String results) {

        statistics = null;
        pValue = null;
        df = null;

        if (results == null) {
            return;
        }

        String[] resultLines =
                results.split("\\R");

        for (String line : resultLines) {

            String trimmedLine =
                    line.trim();

            if (
                    trimmedLine.startsWith(
                            "STATISTIC="
                    )
            ) {

                String value =
                        trimmedLine.substring(
                                "STATISTIC=".length()
                        ).trim();

                statistics =
                        "t = " + value;

            } else if (
                    trimmedLine.startsWith(
                            "DF="
                    )
            ) {

                String value =
                        trimmedLine.substring(
                                "DF=".length()
                        ).trim();

                df =
                        "df = " + value;

            } else if (
                    trimmedLine.startsWith(
                            "PVALUE="
                    )
            ) {

                String value =
                        trimmedLine.substring(
                                "PVALUE=".length()
                        ).trim();

                pValue =
                        "p-value = " + value;
            }
        }
    }

    public String getStatistics() {
        return statistics;
    }

    public String getPValue() {
        return pValue;
    }

    public String df() {
        return df;
    }
}


/*
 * Performs paired or independent two-sample t-tests using R.
 */
public class TTest extends HypothesisTesting {

    String vec1;
    String vec2;

    private boolean isPaired;

    ArrayList<String> results;
    Ttests rj;

    String result_string = "";

    private String errorMessage = "";
    private String scriptWriteError = "";

    private static final Path SCRIPT_PATH =
            Path.of("execute.r");

    /*
     * isPaired = true:
     *     paired t-test
     *
     * isPaired = false:
     *     independent Welch two-sample t-test, which preserves
     *     the original R t.test() default behaviour.
     */
    public TTest(
            boolean isPaired,
            ArrayList<Float> data1,
            ArrayList<Float> data2
    ) {

        this.isPaired = isPaired;

        validateInput(
                data1,
                data2
        );

        rj = new Ttests();

        vec1 =
                rj.getStringFor(data1);

        vec2 =
                rj.getStringFor(data2);

        try {

            execFile();

            if (!scriptWriteError.isEmpty()) {

                errorMessage =
                        scriptWriteError;

                return;
            }

            rj.exec(
                    rj.getFileCommand()
            );

            String error =
                    rj.getError();

            if (
                    error == null
                    || error.isEmpty()
            ) {

                results =
                        rj.getResult();

                if (
                        results == null
                        || results.isEmpty()
                ) {

                    errorMessage =
                            "R returned no t-test results.";

                    return;
                }

                StringBuilder completeOutput =
                        new StringBuilder();

                for (int i = 0; i < results.size(); i++) {

                    if (i > 0) {
                        completeOutput.append(
                                System.lineSeparator()
                        );
                    }

                    completeOutput.append(
                            results.get(i)
                    );
                }

                setOutput(
                        completeOutput.toString()
                );

                if (
                        statistics == null
                        || pValue == null
                        || df == null
                ) {

                    errorMessage =
                            "The t-test results returned by R "
                            + "could not be interpreted.";
                }

            } else {

                errorMessage = error;
            }

        } finally {

            /*
             * Remove the generated temporary R file after execution.
             */
            try {

                Files.deleteIfExists(
                        SCRIPT_PATH
                );

            } catch (IOException exception) {

                /*
                 * Failure to remove a temporary file should not
                 * discard an otherwise successful calculation.
                 */
                exception.printStackTrace();
            }
        }
    }

    /*
     * Creates the R script used for the t-test.
     */
    public void execFile() {

        scriptWriteError = "";

        String testCommand;

        if (isPaired) {

            testCommand =
                    "test_result <- "
                    + "t.test(vec1, vec2, paired=TRUE)";

        } else {

            /*
             * var.equal is intentionally FALSE to retain the
             * behaviour of the original unpaired test.
             */
            testCommand =
                    "test_result <- "
                    + "t.test(vec1, vec2, "
                    + "paired=FALSE, var.equal=FALSE)";
        }

        StringBuilder script =
                new StringBuilder();

        script.append(
                "vec1 <- c"
        );

        script.append(vec1);
        script.append("\n");

        script.append(
                "vec2 <- c"
        );

        script.append(vec2);
        script.append("\n");

        script.append(testCommand);
        script.append("\n");

        /*
         * Produce stable machine-readable values for the Java
         * getters before printing the normal R result.
         */
        script.append(
                "cat(\"STATISTIC=\", "
        );

        script.append(
                "unname(test_result$statistic), "
        );

        script.append(
                "\"\\n\", sep=\"\")\n"
        );

        script.append(
                "df_value <- "
        );

        script.append(
                "if (is.null(test_result$parameter)) "
        );

        script.append(
                "NA_real_ else "
        );

        script.append(
                "unname(test_result$parameter)\n"
        );

        script.append(
                "cat(\"DF=\", df_value, "
        );

        script.append(
                "\"\\n\", sep=\"\")\n"
        );

        script.append(
                "cat(\"PVALUE=\", "
        );

        script.append(
                "test_result$p.value, "
        );

        script.append(
                "\"\\n\", sep=\"\")\n"
        );

        script.append(
                "cat(\"---RESULT---\\n\")\n"
        );

        script.append(
                "print(test_result)\n"
        );

        try {

            Files.writeString(
                    SCRIPT_PATH,
                    script.toString(),
                    StandardCharsets.UTF_8
            );

        } catch (IOException exception) {

            scriptWriteError =
                    "Could not create the temporary R script: "
                    + exception.getMessage();

            exception.printStackTrace();
        }
    }

    /*
     * Displays the unformatted process output in the terminal.
     *
     * The method is retained for compatibility and debugging,
     * but it is no longer automatically called by the constructor.
     */
    public void showResults() {

        if (results == null) {
            return;
        }

        for (int i = 0; i < results.size(); i++) {
            System.out.println(
                    results.get(i)
            );
        }
    }

    /*
     * Returns a direct Rscript command.
     *
     * The current constructor uses the temporary-file command,
     * but this method is retained and corrected for compatibility.
     */
    private String[] getRCommand() {

        String testExpression;

        if (isPaired) {

            testExpression =
                    "vec1<-c"
                    + vec1
                    + ";vec2<-c"
                    + vec2
                    + ";print(t.test("
                    + "vec1,vec2,paired=TRUE))";

        } else {

            testExpression =
                    "vec1<-c"
                    + vec1
                    + ";vec2<-c"
                    + vec2
                    + ";print(t.test("
                    + "vec1,vec2,"
                    + "paired=FALSE,"
                    + "var.equal=FALSE))";
        }

        return new String[]{
                "Rscript",
                "-e",
                testExpression
        };
    }

    /*
     * Returns the normal human-readable R t-test report.
     *
     * Repeated calls return the same string. The original method
     * appended the report again on every call.
     */
    public String getResultString() {

        if (
                results == null
                || results.isEmpty()
        ) {
            return "";
        }

        StringBuilder resultBuilder =
                new StringBuilder();

        boolean resultSectionStarted =
                false;

        for (int i = 0; i < results.size(); i++) {

            String line =
                    results.get(i);

            if (
                    "---RESULT---".equals(
                            line.trim()
                    )
            ) {

                resultSectionStarted = true;
                continue;
            }

            if (!resultSectionStarted) {
                continue;
            }

            if (resultBuilder.length() > 0) {
                resultBuilder.append(
                        System.lineSeparator()
                );
            }

            resultBuilder.append(line);
        }

        result_string =
                resultBuilder.toString();

        return result_string;
    }

    /*
     * Returns an empty string when no error occurred.
     */
    public String getError() {
        return errorMessage;
    }

    /*
     * Alias provided for consistency with PearsonCorrelation.
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /*
     * Validates t-test input.
     */
    private void validateInput(
            ArrayList<Float> data1,
            ArrayList<Float> data2
    ) {

        if (data1 == null || data2 == null) {
            throw new IllegalArgumentException(
                    "The t-test data lists cannot be null."
            );
        }

        if (
                data1.size() < 2
                || data2.size() < 2
        ) {
            throw new IllegalArgumentException(
                    "Each t-test dataset must contain "
                    + "at least two values."
            );
        }

        /*
         * Paired testing requires a one-to-one observation match.
         * Independent testing does not require equal sample sizes.
         */
        if (
                isPaired
                && data1.size() != data2.size()
        ) {
            throw new IllegalArgumentException(
                    "Paired t-test datasets must contain "
                    + "the same number of values."
            );
        }

        validateValues(
                data1,
                "first"
        );

        validateValues(
                data2,
                "second"
        );
    }

    /*
     * Rejects null, NaN and infinite observations.
     */
    private void validateValues(
            ArrayList<Float> data,
            String datasetName
    ) {

        for (int i = 0; i < data.size(); i++) {

            Float value =
                    data.get(i);

            if (value == null) {
                throw new IllegalArgumentException(
                        "The "
                        + datasetName
                        + " dataset contains a null value "
                        + "at index "
                        + i
                        + "."
                );
            }

            if (
                    Float.isNaN(value)
                    || Float.isInfinite(value)
            ) {
                throw new IllegalArgumentException(
                        "The "
                        + datasetName
                        + " dataset contains an invalid "
                        + "numeric value at index "
                        + i
                        + "."
                );
            }
        }
    }
}