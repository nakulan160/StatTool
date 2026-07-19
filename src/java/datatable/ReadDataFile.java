package datatable;

/*
 * Reads CSV, tab-separated, and space-separated data files.
 *
 * Existing constructor and getter methods are preserved so that the
 * rest of Stattool continues to work without modification.
 */

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

class ReadDataFile {

    // Number of data rows, excluding the header row.
    private int numRows = 0;

    // Expected number of columns, taken from the first valid line.
    private int numColumns = 0;

    // Column names.
    private final ArrayList<String> titleStrings = new ArrayList<>();

    /*
     * Data values are stored row by row in one list.
     * getDataMatrix() converts this list to a two-dimensional array.
     */
    private final ArrayList<String> stringData = new ArrayList<>();

    /*
     * Actual file line number containing the first column mismatch.
     * A value of -1 means that no mismatch was found.
     */
    private int mismatched_data_line = -1;

    /*
     * Stores a file-reading error. This will later help us show
     * better error messages in the GUI.
     */
    private String errorMessage;

    /**
     * Identifies the basic type of every supplied value.
     *
     * Possible values:
     * EMPTY, INT, DOUBLE, STR
     */
    public ArrayList<String> getDataTypes(ArrayList<String> strarr) {

        ArrayList<String> datatypes = new ArrayList<>();

        if (strarr == null) {
            return datatypes;
        }

        for (String value : strarr) {

            if (value == null || value.trim().isEmpty()) {
                datatypes.add("EMPTY");
                continue;
            }

            String trimmedValue = value.trim();

            try {
                Long.parseLong(trimmedValue);
                datatypes.add("INT");
                continue;
            } catch (NumberFormatException ignored) {
                // It is not an integer. Check whether it is a decimal.
            }

            try {
                Double.parseDouble(trimmedValue);
                datatypes.add("DOUBLE");
            } catch (NumberFormatException ignored) {
                datatypes.add("STR");
            }
        }

        return datatypes;
    }

    /**
     * Constructs a data-file reader.
     *
     * @param fname          input file path
     * @param ftype          "csv" or "spacetab"
     * @param numLineSkip    number of physical lines to skip
     * @param titleRowStatus "header_yes" or "header_no"
     */
    public ReadDataFile(
            String fname,
            String ftype,
            int numLineSkip,
            String titleRowStatus
    ) {

        try {
            validateArguments(
                    fname,
                    ftype,
                    numLineSkip,
                    titleRowStatus
            );

            readFile(
                    fname,
                    ftype,
                    numLineSkip,
                    titleRowStatus
            );

        } catch (IOException | IllegalArgumentException exception) {

            errorMessage =
                    "Could not read data file: "
                    + exception.getMessage();

            resetData();

            System.err.println(errorMessage);
        }
    }

    /**
     * Reads and parses the supplied file.
     */
    private void readFile(
            String fname,
            String ftype,
            int numLineSkip,
            String titleRowStatus
    ) throws IOException {

        Path inputPath = Paths.get(fname);

        int physicalLineNumber = 0;
        boolean firstContentLine = true;

        try (
                BufferedReader reader = Files.newBufferedReader(
                        inputPath,
                        StandardCharsets.UTF_8
                )
        ) {
            String line;

            while ((line = reader.readLine()) != null) {

                physicalLineNumber++;

                // Skip the requested initial physical lines.
                if (physicalLineNumber <= numLineSkip) {
                    continue;
                }

                // Ignore completely blank lines inside the file.
                if (line.trim().isEmpty()) {
                    continue;
                }

                List<String> currentRow = parseLine(
                        line,
                        ftype,
                        physicalLineNumber
                );

                /*
                 * The first valid line establishes the expected
                 * number of columns.
                 */
                if (firstContentLine) {

                    numColumns = currentRow.size();

                    if ("header_yes".equals(titleRowStatus)) {
                        titleStrings.addAll(currentRow);
                    } else {
                        createDefaultColumnNames(numColumns);
                        addNormalizedDataRow(currentRow);
                        numRows++;
                    }

                    firstContentLine = false;
                    continue;
                }

                /*
                 * Record only the first mismatched physical line.
                 * The original code repeatedly overwrote this value.
                 */
                if (
                        currentRow.size() != numColumns
                        && mismatched_data_line == -1
                ) {
                    mismatched_data_line = physicalLineNumber;
                }

                /*
                 * Store exactly numColumns values. This keeps the
                 * internal data matrix safe even when a malformed
                 * file contains missing or additional values.
                 *
                 * The GUI will still reject the file when a mismatch
                 * has been detected.
                 */
                addNormalizedDataRow(currentRow);
                numRows++;
            }
        }
    }

    /**
     * Parses one line according to the selected file type.
     */
    private List<String> parseLine(
            String line,
            String fileType,
            int physicalLineNumber
    ) {

        if ("csv".equals(fileType)) {
            return parseCsvLine(line, physicalLineNumber);
        }

        return parseSpaceOrTabLine(line);
    }

    /**
     * Parses one CSV row.
     *
     * Supports:
     * - empty fields
     * - quoted fields
     * - commas inside quoted fields
     * - escaped double quotes
     */
    private List<String> parseCsvLine(
            String line,
            int physicalLineNumber
    ) {

        ArrayList<String> values = new ArrayList<>();
        StringBuilder currentValue = new StringBuilder();

        boolean insideQuotes = false;
        boolean quotedField = false;

        for (int index = 0; index < line.length(); index++) {

            char currentCharacter = line.charAt(index);

            if (currentCharacter == '"') {

                /*
                 * Two quotation marks inside a quoted field represent
                 * one literal quotation mark.
                 */
                if (
                        insideQuotes
                        && index + 1 < line.length()
                        && line.charAt(index + 1) == '"'
                ) {
                    currentValue.append('"');
                    index++;
                } else {
                    insideQuotes = !insideQuotes;
                    quotedField = true;
                }

            } else if (
                    currentCharacter == ','
                    && !insideQuotes
            ) {
                values.add(
                        prepareCsvValue(
                                currentValue.toString(),
                                quotedField
                        )
                );

                currentValue.setLength(0);
                quotedField = false;

            } else {
                currentValue.append(currentCharacter);
            }
        }

        if (insideQuotes) {
            throw new IllegalArgumentException(
                    "Unclosed quoted value at file line "
                    + physicalLineNumber
            );
        }

        // Add the final value, including an empty trailing value.
        values.add(
                prepareCsvValue(
                        currentValue.toString(),
                        quotedField
                )
        );

        return values;
    }

    /**
     * Quoted fields preserve their spaces. Unquoted fields are trimmed.
     */
    private String prepareCsvValue(
            String value,
            boolean quotedField
    ) {

        if (quotedField) {
            return value;
        }

        return value.trim();
    }

    /**
     * Parses tab-separated or ordinary whitespace-separated data.
     *
     * Tab-separated rows preserve empty tab fields.
     * Space-separated rows use one or more whitespace characters
     * as the delimiter.
     */
    private List<String> parseSpaceOrTabLine(String line) {

        ArrayList<String> values = new ArrayList<>();

        if (line.indexOf('\t') >= 0) {

            String[] parts = line.split("\\t", -1);

            for (String part : parts) {
                values.add(part.trim());
            }

        } else {

            String trimmedLine = line.trim();

            if (trimmedLine.isEmpty()) {
                return values;
            }

            String[] parts = trimmedLine.split("\\s+");

            for (String part : parts) {
                values.add(part);
            }
        }

        return values;
    }

    /**
     * Generates column names when the file has no header.
     */
    private void createDefaultColumnNames(int columnCount) {

        for (int column = 0; column < columnCount; column++) {
            titleStrings.add("Column " + (column + 1));
        }
    }

    /**
     * Adds one data row using exactly numColumns values.
     *
     * Missing values are stored as empty strings.
     * Additional values are ignored after a mismatch is recorded.
     */
    private void addNormalizedDataRow(List<String> rowValues) {

        for (int column = 0; column < numColumns; column++) {

            if (column < rowValues.size()) {
                stringData.add(rowValues.get(column));
            } else {
                stringData.add("");
            }
        }
    }

    /**
     * Validates constructor arguments before file reading begins.
     */
    private void validateArguments(
            String fname,
            String ftype,
            int numLineSkip,
            String titleRowStatus
    ) {

        if (fname == null || fname.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "The input file name is empty."
            );
        }

        if (
                !"csv".equals(ftype)
                && !"spacetab".equals(ftype)
        ) {
            throw new IllegalArgumentException(
                    "Unsupported file type: " + ftype
            );
        }

        if (numLineSkip < 0) {
            throw new IllegalArgumentException(
                    "The number of skipped lines cannot be negative."
            );
        }

        if (
                !"header_yes".equals(titleRowStatus)
                && !"header_no".equals(titleRowStatus)
        ) {
            throw new IllegalArgumentException(
                    "Invalid header option: " + titleRowStatus
            );
        }
    }

    /**
     * Clears partial data after a file-reading error.
     */
    private void resetData() {

        numRows = 0;
        numColumns = 0;
        titleStrings.clear();
        stringData.clear();
        mismatched_data_line = -1;
    }

    /**
     * Returns the number of data rows.
     */
    public int getNumberOfRows() {
        return numRows;
    }

    /**
     * Returns the number of columns.
     */
    public int getNumberOfColumns() {
        return numColumns;
    }

    /**
     * Returns the column names.
     */
    public String[] getTitleStrings() {
        return titleStrings.toArray(new String[0]);
    }

    /**
     * Returns the data as a two-dimensional Object array.
     */
    public Object[][] getDataMatrix() {

        Object[][] data2D =
                new Object[numRows][numColumns];

        for (int row = 0; row < numRows; row++) {
            for (int column = 0; column < numColumns; column++) {

                int flatIndex =
                        row * numColumns + column;

                if (flatIndex < stringData.size()) {
                    data2D[row][column] =
                            stringData.get(flatIndex);
                } else {
                    data2D[row][column] = "";
                }
            }
        }

        return data2D;
    }

    /**
     * Returns the first physical file line where the number of
     * columns differs from the first valid line.
     *
     * Returns -1 when all rows have equal column counts.
     */
    public int getMismatchedLine() {
        return mismatched_data_line;
    }

    /**
     * Returns a file-reading error message, or null when no reading
     * error occurred.
     */
    public String getErrorMessage() {
        return errorMessage;
    }
}