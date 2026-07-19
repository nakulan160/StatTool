package actions;

/*
 * Writes the supplied Object[][] data into a CSV file.
 */

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class writeObjectData {

    // Class constructor
    public writeObjectData(
            Object[][] dta,
            int nrows,
            int ncols,
            String[] colnames,
            String outfileName
    ) {

        if (outfileName == null || outfileName.trim().isEmpty()) {
            System.err.println(
                    "Output file name cannot be empty."
            );
            return;
        }

        if (nrows < 0 || ncols < 0) {
            System.err.println(
                    "Number of rows or columns cannot be negative."
            );
            return;
        }

        Path outputPath = Paths.get(outfileName);

        try (
                BufferedWriter file = Files.newBufferedWriter(
                        outputPath,
                        StandardCharsets.UTF_8
                )
        ) {

            // Write column names.
            for (int ii = 0; ii < ncols; ii++) {

                String columnName;

                if (
                        colnames != null
                        && ii < colnames.length
                        && colnames[ii] != null
                ) {
                    columnName = colnames[ii];
                } else {
                    columnName = "Column " + (ii + 1);
                }

                file.write(convertToCsvValue(columnName));

                if (ii < ncols - 1) {
                    file.write(",");
                }
            }

            file.newLine();

            // Write data rows.
            for (int i = 0; i < nrows; i++) {

                for (int j = 0; j < ncols; j++) {

                    Object value = "";

                    if (
                            dta != null
                            && i < dta.length
                            && dta[i] != null
                            && j < dta[i].length
                    ) {
                        value = dta[i][j];
                    }

                    file.write(convertToCsvValue(value));

                    if (j < ncols - 1) {
                        file.write(",");
                    }
                }

                file.newLine();
            }

        } catch (IOException ea) {

            System.err.println(
                    "Error while writing CSV file: "
                    + outfileName
            );

            ea.printStackTrace();
        }
    }

    /*
     * Converts one value into a safe CSV value.
     *
     * - null values become empty cells
     * - quotation marks are escaped
     * - values containing commas or quotes are enclosed in quotes
     * - line breaks are replaced with spaces so one table row remains
     *   one physical CSV line
     */
    private String convertToCsvValue(Object value) {

        if (value == null) {
            return "";
        }

        String text = value.toString();

        text = text
                .replace("\r", " ")
                .replace("\n", " ");

        boolean requiresQuotes =
                text.contains(",")
                || text.contains("\"")
                || startsOrEndsWithWhitespace(text);

        if (text.contains("\"")) {
            text = text.replace("\"", "\"\"");
        }

        if (requiresQuotes) {
            return "\"" + text + "\"";
        }

        return text;
    }

    /*
     * Quoting leading or trailing spaces prevents them from being
     * lost when the CSV is loaded again.
     */
    private boolean startsOrEndsWithWhitespace(String value) {

        if (value.isEmpty()) {
            return false;
        }

        return Character.isWhitespace(value.charAt(0))
                || Character.isWhitespace(
                        value.charAt(value.length() - 1)
                );
    }
}