package statistics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

import java.nio.charset.StandardCharsets;

import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/*
 * Calculates the Pearson correlation coefficient between two
 * numeric data lists using R.
 */
public class PearsonCorrelation {

    /*
     * NaN is used as the initial value because a valid Pearson
     * correlation must be between -1 and 1.
     */
    private float correlation = Float.NaN;

    private ArrayList<Float> data1;
    private ArrayList<Float> data2;

    /*
     * Stores a useful error message if the R calculation fails.
     */
    private String errorMessage;

    public PearsonCorrelation(
            ArrayList<Float> data1,
            ArrayList<Float> data2
    ) {

        validateInput(data1, data2);

        /*
         * Store copies so that later changes to the caller's lists
         * do not change the values used by this object.
         */
        this.data1 = new ArrayList<Float>(data1);
        this.data2 = new ArrayList<Float>(data2);

        /*
         * Pearson correlation is undefined when either data list
         * contains only one repeated value.
         */
        if (
                hasConstantValues(this.data1)
                || hasConstantValues(this.data2)
        ) {

            errorMessage =
                    "Pearson correlation is undefined when "
                    + "one of the selected columns has no variation.";

            return;
        }

        /*
         * Execute the R command and initialize the correlation.
         */
        exec();
    }

    /*
     * Executes the R correlation command.
     */
    private void exec() {

        String vec1 = getStringFor(data1);
        String vec2 = getStringFor(data2);

        /*
         * cat() prints only the correlation value, making the output
         * safer and easier to parse than the normal R console output.
         */
        String rExpression =
                "vec1 <- c"
                + vec1
                + "; vec2 <- c"
                + vec2
                + "; cat(cor(vec1, vec2))";

        ProcessBuilder processBuilder =
                new ProcessBuilder(
                        "Rscript",
                        "-e",
                        rExpression
                );

        /*
         * Combine standard error with standard output so that the
         * process cannot block while one stream remains unread.
         */
        processBuilder.redirectErrorStream(true);

        try {

            Process process =
                    processBuilder.start();

            StringBuilder output =
                    new StringBuilder();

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

                    if (output.length() > 0) {
                        output.append(
                                System.lineSeparator()
                        );
                    }

                    output.append(line);
                }
            }

            /*
             * Do not allow a failed R process to wait forever.
             */
            boolean finished =
                    process.waitFor(
                            30,
                            TimeUnit.SECONDS
                    );

            if (!finished) {

                process.destroyForcibly();

                errorMessage =
                        "Pearson correlation calculation timed out.";

                return;
            }

            int exitCode =
                    process.exitValue();

            String result =
                    output.toString().trim();

            if (exitCode != 0) {

                errorMessage =
                        "R could not calculate Pearson correlation.";

                if (!result.isEmpty()) {
                    errorMessage =
                            errorMessage
                            + System.lineSeparator()
                            + result;
                }

                return;
            }

            if (result.isEmpty()) {

                errorMessage =
                        "R returned no Pearson correlation value.";

                return;
            }

            /*
             * R may return NA or NaN when the correlation is not
             * mathematically defined.
             */
            if (
                    "NA".equalsIgnoreCase(result)
                    || "NaN".equalsIgnoreCase(result)
            ) {

                correlation = Float.NaN;

                errorMessage =
                        "Pearson correlation is undefined "
                        + "for the selected data.";

                return;
            }

            correlation =
                    Float.parseFloat(result);

        } catch (IOException exception) {

            errorMessage =
                    "Could not start Rscript. "
                    + "Check that R is installed and available "
                    + "in the system PATH.";

            exception.printStackTrace();

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            errorMessage =
                    "Pearson correlation calculation "
                    + "was interrupted.";

            exception.printStackTrace();

        } catch (NumberFormatException exception) {

            errorMessage =
                    "The Pearson correlation result returned by R "
                    + "could not be interpreted.";

            exception.printStackTrace();
        }
    }

    /*
     * Returns an ArrayList in the form required by R:
     *
     * (value1,value2,value3)
     */
    private String getStringFor(
            ArrayList<Float> data1
    ) {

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
     * Checks whether every value in a list is identical.
     */
    private boolean hasConstantValues(
            ArrayList<Float> data
    ) {

        float firstValue =
                data.get(0);

        for (int i = 1; i < data.size(); i++) {

            if (
                    Float.compare(
                            firstValue,
                            data.get(i)
                    ) != 0
            ) {
                return false;
            }
        }

        return true;
    }

    /*
     * Validates the two supplied numeric data lists.
     */
    private void validateInput(
            ArrayList<Float> data1,
            ArrayList<Float> data2
    ) {

        if (data1 == null || data2 == null) {
            throw new IllegalArgumentException(
                    "The correlation data lists cannot be null."
            );
        }

        if (data1.size() != data2.size()) {
            throw new IllegalArgumentException(
                    "Both columns must contain the same "
                    + "number of values."
            );
        }

        if (data1.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two paired values are required "
                    + "for Pearson correlation."
            );
        }

        for (int i = 0; i < data1.size(); i++) {

            Float value1 = data1.get(i);
            Float value2 = data2.get(i);

            if (value1 == null || value2 == null) {
                throw new IllegalArgumentException(
                        "The correlation data contains a null value "
                        + "at index "
                        + i
                        + "."
                );
            }

            if (
                    Float.isNaN(value1)
                    || Float.isInfinite(value1)
                    || Float.isNaN(value2)
                    || Float.isInfinite(value2)
            ) {
                throw new IllegalArgumentException(
                        "The correlation data contains an invalid "
                        + "numeric value at index "
                        + i
                        + "."
                );
            }
        }
    }

    /*
     * Returns the Pearson correlation value.
     *
     * Float.NaN is returned when correlation is undefined or when
     * the R calculation fails.
     */
    public float getPearsonCorrelation() {
        return correlation;
    }

    /*
     * Returns null when no error occurred.
     */
    public String getErrorMessage() {
        return errorMessage;
    }
}