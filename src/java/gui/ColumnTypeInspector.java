package gui;

import datatable.DataSet;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/*
 * Finds numeric and nonnumeric columns for plot and statistical-test menus.
 *
 * The class deliberately performs only data inspection. It does not change
 * the original table and it does not remove any observations.
 */
public final class ColumnTypeInspector {

    private final String[] allColumns;
    private final String[] numericColumns;
    private final String[] categoricalColumns;
    private final Object[][] dataMatrix;

    public ColumnTypeInspector(DataSet dataSet) {
        if (dataSet == null) {
            throw new IllegalArgumentException("A data set is required.");
        }

        allColumns = safeCopy(dataSet.getTitleStrings());
        Object[][] matrix = dataSet.getDataMatrix();
        dataMatrix = matrix == null ? new Object[0][0] : matrix;
        numericColumns = findColumns(allColumns, dataMatrix, true);
        categoricalColumns = findColumns(allColumns, dataMatrix, false);
    }

    public ColumnTypeInspector(Path csvFile, String[] fallbackColumns) {
        String[] headings = safeCopy(fallbackColumns);
        Object[][] matrix = new Object[0][0];

        if (csvFile != null && Files.isRegularFile(csvFile)) {
            try {
                List<String> lines = Files.readAllLines(
                        csvFile,
                        StandardCharsets.UTF_8
                );

                if (!lines.isEmpty()) {
                    List<String> header = parseCsvLine(lines.get(0));
                    if (!header.isEmpty()) {
                        headings = header.toArray(new String[0]);
                    }

                    matrix = new Object[Math.max(0, lines.size() - 1)][headings.length];
                    for (int row = 1; row < lines.size(); row++) {
                        List<String> values = parseCsvLine(lines.get(row));
                        for (int column = 0; column < headings.length; column++) {
                            matrix[row - 1][column] = column < values.size()
                                    ? values.get(column)
                                    : "";
                        }
                    }
                }
            } catch (IOException exception) {
                /*
                 * Plotting must still open if inspection fails. In that case
                 * the original column list is used for every selector.
                 */
                matrix = new Object[0][0];
            }
        }

        allColumns = headings;
        dataMatrix = matrix;
        numericColumns = findColumns(allColumns, dataMatrix, true);
        categoricalColumns = findColumns(allColumns, dataMatrix, false);
    }

    public String[] getAllColumns() {
        return safeCopy(allColumns);
    }

    public String[] getNumericColumns() {
        if (numericColumns.length == 0) {
            return safeCopy(allColumns);
        }
        return safeCopy(numericColumns);
    }

    public String[] getCategoricalColumns() {
        if (categoricalColumns.length == 0) {
            return safeCopy(allColumns);
        }
        return safeCopy(categoricalColumns);
    }

    public int getRowCount() {
        return dataMatrix.length;
    }

    public boolean hasNumericColumns() {
        return numericColumns.length > 0;
    }

    public boolean hasCategoricalColumns() {
        return categoricalColumns.length > 0;
    }

    public int nonMissingValueCount(String columnName) {
        int column = indexOf(columnName);
        int count = 0;
        if (column < 0) {
            return count;
        }

        for (Object[] row : dataMatrix) {
            Object value = row != null && column < row.length
                    ? row[column]
                    : null;
            if (!isMissing(value)) {
                count++;
            }
        }
        return count;
    }

    public int numericValueCount(String columnName) {
        int column = indexOf(columnName);
        int count = 0;
        if (column < 0) {
            return count;
        }

        for (Object[] row : dataMatrix) {
            Object value = row != null && column < row.length
                    ? row[column]
                    : null;
            if (isMissing(value)) {
                continue;
            }
            try {
                double parsed = Double.parseDouble(value.toString().trim());
                if (Double.isFinite(parsed)) {
                    count++;
                }
            } catch (NumberFormatException exception) {
                // Nonnumeric values are not included in the count.
            }
        }
        return count;
    }

    public int missingValueCount(String columnName) {
        int column = indexOf(columnName);
        int count = 0;
        if (column < 0) {
            return count;
        }

        for (Object[] row : dataMatrix) {
            Object value = row != null && column < row.length
                    ? row[column]
                    : null;
            if (isMissing(value)) {
                count++;
            }
        }
        return count;
    }

    public int pairedNumericValueCount(
            String firstColumnName,
            String secondColumnName
    ) {
        int firstColumn = indexOf(firstColumnName);
        int secondColumn = indexOf(secondColumnName);
        int count = 0;

        if (firstColumn < 0 || secondColumn < 0) {
            return count;
        }

        for (Object[] row : dataMatrix) {
            Object first = row != null && firstColumn < row.length
                    ? row[firstColumn]
                    : null;
            Object second = row != null && secondColumn < row.length
                    ? row[secondColumn]
                    : null;

            if (isFiniteNumber(first) && isFiniteNumber(second)) {
                count++;
            }
        }
        return count;
    }

    private static boolean isFiniteNumber(Object value) {
        if (isMissing(value)) {
            return false;
        }
        try {
            return Double.isFinite(
                    Double.parseDouble(value.toString().trim())
            );
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    public int uniqueValueCount(String columnName) {
        int column = indexOf(columnName);
        if (column < 0) {
            return 0;
        }

        java.util.LinkedHashSet<String> values =
                new java.util.LinkedHashSet<String>();
        for (Object[] row : dataMatrix) {
            Object value = row != null && column < row.length
                    ? row[column]
                    : null;
            if (!isMissing(value)) {
                values.add(value.toString().trim());
            }
        }
        return values.size();
    }

    public int maximumValueLength(String columnName) {
        int column = indexOf(columnName);
        int maximum = 0;
        if (column < 0) {
            return maximum;
        }

        for (Object[] row : dataMatrix) {
            Object value = row != null && column < row.length
                    ? row[column]
                    : null;
            if (!isMissing(value)) {
                maximum = Math.max(maximum, value.toString().trim().length());
            }
        }
        return maximum;
    }

    private int indexOf(String columnName) {
        for (int i = 0; i < allColumns.length; i++) {
            if (allColumns[i].equals(columnName)) {
                return i;
            }
        }
        return -1;
    }

    private static String[] findColumns(
            String[] headings,
            Object[][] matrix,
            boolean numericWanted
    ) {
        ArrayList<String> result = new ArrayList<String>();

        for (int column = 0; column < headings.length; column++) {
            int nonMissing = 0;
            int numeric = 0;

            for (Object[] row : matrix) {
                Object value = row != null && column < row.length
                        ? row[column]
                        : null;

                if (isMissing(value)) {
                    continue;
                }

                nonMissing++;
                try {
                    double parsed = Double.parseDouble(value.toString().trim());
                    if (Double.isFinite(parsed)) {
                        numeric++;
                    }
                } catch (NumberFormatException exception) {
                    // The value is intentionally counted as nonnumeric.
                }
            }

            boolean isNumeric = nonMissing > 0 && numeric == nonMissing;
            if (isNumeric == numericWanted) {
                result.add(headings[column]);
            }
        }

        return result.toArray(new String[0]);
    }

    private static boolean isMissing(Object value) {
        if (value == null) {
            return true;
        }

        String text = value.toString().trim();
        return text.isEmpty()
                || "NA".equalsIgnoreCase(text)
                || "N/A".equalsIgnoreCase(text)
                || "NaN".equalsIgnoreCase(text)
                || "null".equalsIgnoreCase(text);
    }

    private static String[] safeCopy(String[] values) {
        return values == null ? new String[0] : values.clone();
    }

    /*
     * Small RFC-4180 style parser used only for the temporary Stattool CSV.
     */
    private static List<String> parseCsvLine(String line) {
        ArrayList<String> values = new ArrayList<String>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < line.length(); i++) {
            char character = line.charAt(i);

            if (character == '"') {
                if (quoted && i + 1 < line.length()
                        && line.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (character == ',' && !quoted) {
                values.add(value.toString());
                value.setLength(0);
            } else {
                value.append(character);
            }
        }

        values.add(value.toString());
        return values;
    }
}
