package actions;

import datatable.DataSet;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/*
 * Inspects and handles missing values without changing the original DataSet.
 *
 * The processor contains no Swing code.  MissingValuesGUI uses it first for a
 * preview and then repeats the same operation when the user creates a new tab.
 */
public final class MissingValuesProcessor {

    public enum ColumnType {
        NUMERIC,
        CATEGORICAL,
        IDENTIFIER,
        EMPTY
    }

    public enum NumericMethod {
        LEAVE_UNCHANGED,
        REMOVE_ROWS,
        MEAN,
        MEDIAN,
        MICE,
        KNN,
        MINIMUM,
        MAXIMUM,
        ZERO,
        CUSTOM
    }

    public enum CategoricalMethod {
        LEAVE_UNCHANGED,
        REMOVE_ROWS,
        MODE,
        MISSING_CATEGORY,
        CUSTOM
    }

    public enum IdentifierMethod {
        LEAVE_UNCHANGED,
        REMOVE_ROWS,
        CUSTOM,
        GENERATED_ID
    }

    public static final class ColumnSummary {
        public final int columnIndex;
        public final String columnName;
        public final ColumnType type;
        public final int missingCount;
        public final int validCount;
        public final int uniqueCount;

        private ColumnSummary(
                int columnIndex,
                String columnName,
                ColumnType type,
                int missingCount,
                int validCount,
                int uniqueCount
        ) {
            this.columnIndex = columnIndex;
            this.columnName = columnName;
            this.type = type;
            this.missingCount = missingCount;
            this.validCount = validCount;
            this.uniqueCount = uniqueCount;
        }
    }

    public static final class InspectionResult {
        public final int rowCount;
        public final int columnCount;
        public final int rowsWithAnyMissing;
        public final int completelyEmptyRows;
        public final int completelyEmptyColumns;
        public final List<ColumnSummary> columns;

        private InspectionResult(
                int rowCount,
                int columnCount,
                int rowsWithAnyMissing,
                int completelyEmptyRows,
                int completelyEmptyColumns,
                List<ColumnSummary> columns
        ) {
            this.rowCount = rowCount;
            this.columnCount = columnCount;
            this.rowsWithAnyMissing = rowsWithAnyMissing;
            this.completelyEmptyRows = completelyEmptyRows;
            this.completelyEmptyColumns = completelyEmptyColumns;
            this.columns = Collections.unmodifiableList(columns);
        }
    }

    public static final class Settings {
        public int[] selectedColumns = new int[0];
        public NumericMethod numericMethod = NumericMethod.LEAVE_UNCHANGED;
        public CategoricalMethod categoricalMethod =
                CategoricalMethod.LEAVE_UNCHANGED;
        public IdentifierMethod identifierMethod =
                IdentifierMethod.LEAVE_UNCHANGED;
        public double customNumericValue = 0.0;
        public String customCategory = "Missing";
        public String customIdentifier = "Missing_ID";
    }

    public static final class ProcessingResult {
        public final Object[][] data;
        public final String[] columnNames;
        public final int originalRows;
        public final int finalRows;
        public final int rowsRemoved;
        public final int cellsReplaced;
        public final Map<String, String> replacements;
        public final String summary;

        private ProcessingResult(
                Object[][] data,
                String[] columnNames,
                int originalRows,
                int finalRows,
                int rowsRemoved,
                int cellsReplaced,
                Map<String, String> replacements,
                String summary
        ) {
            this.data = data;
            this.columnNames = columnNames;
            this.originalRows = originalRows;
            this.finalRows = finalRows;
            this.rowsRemoved = rowsRemoved;
            this.cellsReplaced = cellsReplaced;
            this.replacements = Collections.unmodifiableMap(replacements);
            this.summary = summary;
        }
    }

    private static final int DEFAULT_KNN_NEIGHBOURS = 5;
    private static final int DEFAULT_MICE_ITERATIONS = 5;
    private static final int R_IMPUTATION_TIMEOUT_SECONDS = 180;

    private MissingValuesProcessor() {
    }

    /*
     * Returns true for the missing-value forms recognised throughout the new
     * missing-value panel.  The full stop is intentionally not included,
     * because it can be a valid categorical value in some datasets.
     */
    public static boolean isMissing(Object value) {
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

    public static InspectionResult inspect(DataSet dataSet) {
        if (dataSet == null) {
            throw new IllegalArgumentException("A data set is required.");
        }

        Object[][] matrix = safeMatrix(dataSet.getDataMatrix());
        String[] names = safeNames(dataSet.getTitleStrings());
        int rowsWithAnyMissing = 0;
        int completelyEmptyRows = 0;
        int completelyEmptyColumns = 0;
        ArrayList<ColumnSummary> summaries = new ArrayList<ColumnSummary>();

        for (Object[] row : matrix) {
            boolean anyMissing = false;
            boolean allMissing = names.length > 0;

            for (int column = 0; column < names.length; column++) {
                Object value = valueAt(row, column);
                if (isMissing(value)) {
                    anyMissing = true;
                } else {
                    allMissing = false;
                }
            }

            if (anyMissing) {
                rowsWithAnyMissing++;
            }
            if (allMissing) {
                completelyEmptyRows++;
            }
        }

        for (int column = 0; column < names.length; column++) {
            int missing = 0;
            int valid = 0;
            Set<String> unique = new LinkedHashSet<String>();

            for (Object[] row : matrix) {
                Object value = valueAt(row, column);
                if (isMissing(value)) {
                    missing++;
                } else {
                    valid++;
                    unique.add(value.toString().trim());
                }
            }

            ColumnType type = detectType(matrix, column, valid, unique.size());
            if (valid == 0) {
                completelyEmptyColumns++;
            }

            summaries.add(new ColumnSummary(
                    column,
                    names[column],
                    type,
                    missing,
                    valid,
                    unique.size()
            ));
        }

        return new InspectionResult(
                matrix.length,
                names.length,
                rowsWithAnyMissing,
                completelyEmptyRows,
                completelyEmptyColumns,
                summaries
        );
    }

    public static ProcessingResult process(
            DataSet dataSet,
            Settings settings
    ) {
        if (dataSet == null || settings == null) {
            throw new IllegalArgumentException(
                    "A data set and missing-value settings are required."
            );
        }

        Object[][] original = safeMatrix(dataSet.getDataMatrix());
        String[] names = safeNames(dataSet.getTitleStrings());
        InspectionResult inspection = inspect(dataSet);

        boolean[] selected = new boolean[names.length];
        for (int column : settings.selectedColumns) {
            if (column >= 0 && column < selected.length) {
                selected[column] = true;
            }
        }

        boolean anySelected = false;
        for (boolean value : selected) {
            anySelected |= value;
        }
        if (!anySelected) {
            throw new IllegalArgumentException(
                    "Select at least one column for missing-value handling."
            );
        }

        Map<Integer, Object> replacementValues =
                new LinkedHashMap<Integer, Object>();
        Map<Integer, Object[]> advancedNumericValues =
                new LinkedHashMap<Integer, Object[]>();
        Map<String, String> replacementDescriptions =
                new LinkedHashMap<String, String>();

        boolean advancedNumericMethod = isAdvancedNumericMethod(
                settings.numericMethod
        );

        if (advancedNumericMethod) {
            advancedNumericValues = advancedNumericImputations(
                    original,
                    names,
                    inspection,
                    selected,
                    settings.numericMethod
            );

            String description = settings.numericMethod == NumericMethod.MICE
                    ? "R package mice: predictive mean matching"
                    : "R package VIM: KNN imputation (k = "
                    + DEFAULT_KNN_NEIGHBOURS + ")";

            for (Integer column : advancedNumericValues.keySet()) {
                replacementDescriptions.put(names[column], description);
            }
        }

        for (ColumnSummary summary : inspection.columns) {
            int column = summary.columnIndex;
            if (!selected[column]) {
                continue;
            }

            /*
             * MICE and KNN are multivariate numeric methods.  Their cell-wise
             * replacements are prepared above, so the older one-value-per-column
             * replacement logic is skipped only for selected numeric columns.
             */
            if (advancedNumericMethod && summary.type == ColumnType.NUMERIC) {
                continue;
            }

            Object replacement = replacementFor(
                    original,
                    summary,
                    settings
            );

            if (replacement != null) {
                replacementValues.put(column, replacement);
                replacementDescriptions.put(
                        summary.columnName,
                        replacement.toString()
                );
            }
        }

        ArrayList<Object[]> rows = new ArrayList<Object[]>();
        int rowsRemoved = 0;
        int cellsReplaced = 0;
        int generatedIdentifier = 1;

        for (int rowIndex = 0; rowIndex < original.length; rowIndex++) {
            Object[] originalRow = original[rowIndex];
            boolean removeRow = false;

            for (ColumnSummary summary : inspection.columns) {
                int column = summary.columnIndex;
                if (!selected[column]
                        || !isMissing(valueAt(originalRow, column))) {
                    continue;
                }

                if (shouldRemoveRow(summary.type, settings)) {
                    removeRow = true;
                    break;
                }
            }

            if (removeRow) {
                rowsRemoved++;
                continue;
            }

            Object[] copiedRow = new Object[names.length];
            for (int column = 0; column < names.length; column++) {
                Object value = valueAt(originalRow, column);

                if (selected[column] && isMissing(value)) {
                    ColumnSummary summary = inspection.columns.get(column);
                    Object replacement = replacementValues.get(column);

                    if (advancedNumericMethod
                            && summary.type == ColumnType.NUMERIC) {
                        Object[] replacements = advancedNumericValues.get(
                                column
                        );
                        if (replacements != null
                                && rowIndex < replacements.length) {
                            replacement = replacements[rowIndex];
                        }
                    }

                    if (summary.type == ColumnType.IDENTIFIER
                            && settings.identifierMethod
                            == IdentifierMethod.GENERATED_ID) {
                        replacement = normalizedText(
                                settings.customIdentifier,
                                "Missing_ID"
                        ) + "_" + generatedIdentifier++;
                    }

                    if (replacement != null) {
                        value = replacement;
                        cellsReplaced++;
                    }
                }

                copiedRow[column] = value;
            }
            rows.add(copiedRow);
        }

        Object[][] output = rows.toArray(new Object[0][]);
        StringBuilder summary = new StringBuilder();
        summary.append("Rows before: ").append(original.length)
                .append(System.lineSeparator())
                .append("Rows removed: ").append(rowsRemoved)
                .append(System.lineSeparator())
                .append("Cells replaced: ").append(cellsReplaced)
                .append(System.lineSeparator())
                .append("Rows after: ").append(output.length);

        if (!replacementDescriptions.isEmpty()) {
            summary.append(System.lineSeparator())
                    .append(System.lineSeparator())
                    .append("Replacement values:");
            for (Map.Entry<String, String> entry
                    : replacementDescriptions.entrySet()) {
                summary.append(System.lineSeparator())
                        .append(entry.getKey())
                        .append(" = ")
                        .append(entry.getValue());
            }
        }

        return new ProcessingResult(
                output,
                names,
                original.length,
                output.length,
                rowsRemoved,
                cellsReplaced,
                replacementDescriptions,
                summary.toString()
        );
    }

    private static Object replacementFor(
            Object[][] matrix,
            ColumnSummary summary,
            Settings settings
    ) {
        if (summary.type == ColumnType.NUMERIC) {
            switch (settings.numericMethod) {
                case MEAN:
                    return numericSummary(matrix, summary.columnIndex, "mean");
                case MEDIAN:
                    return numericSummary(matrix, summary.columnIndex, "median");
                case MINIMUM:
                    return numericSummary(matrix, summary.columnIndex, "minimum");
                case MAXIMUM:
                    return numericSummary(matrix, summary.columnIndex, "maximum");
                case ZERO:
                    return 0.0;
                case CUSTOM:
                    return settings.customNumericValue;
                default:
                    return null;
            }
        }

        if (summary.type == ColumnType.CATEGORICAL) {
            switch (settings.categoricalMethod) {
                case MODE:
                    return mode(matrix, summary.columnIndex);
                case MISSING_CATEGORY:
                    return "Missing";
                case CUSTOM:
                    return normalizedText(settings.customCategory, "Missing");
                default:
                    return null;
            }
        }

        if (summary.type == ColumnType.IDENTIFIER
                || summary.type == ColumnType.EMPTY) {
            if (settings.identifierMethod == IdentifierMethod.CUSTOM) {
                return normalizedText(settings.customIdentifier, "Missing_ID");
            }
        }

        return null;
    }

    private static boolean shouldRemoveRow(
            ColumnType type,
            Settings settings
    ) {
        if (type == ColumnType.NUMERIC) {
            return settings.numericMethod == NumericMethod.REMOVE_ROWS;
        }
        if (type == ColumnType.CATEGORICAL) {
            return settings.categoricalMethod
                    == CategoricalMethod.REMOVE_ROWS;
        }
        return settings.identifierMethod == IdentifierMethod.REMOVE_ROWS;
    }

    private static ColumnType detectType(
            Object[][] matrix,
            int column,
            int valid,
            int unique
    ) {
        if (valid == 0) {
            return ColumnType.EMPTY;
        }

        int numeric = 0;
        for (Object[] row : matrix) {
            Object value = valueAt(row, column);
            if (isMissing(value)) {
                continue;
            }
            try {
                double parsed = Double.parseDouble(value.toString().trim());
                if (Double.isFinite(parsed)) {
                    numeric++;
                }
            } catch (NumberFormatException exception) {
                // The column is classified as nonnumeric below.
            }
        }

        if (numeric == valid) {
            return ColumnType.NUMERIC;
        }

        /*
         * A nonnumeric column in which every complete value is different is
         * normally an identifier rather than a grouping variable.  This check
         * prevents small sample IDs and gene-name columns from being offered as
         * ordinary categorical variables merely because the table is short.
         */
        if (unique == valid && valid > 1) {
            return ColumnType.IDENTIFIER;
        }

        int categoricalLimit = Math.max(20, Math.min(50, valid / 5));
        if (unique <= categoricalLimit) {
            return ColumnType.CATEGORICAL;
        }

        return ColumnType.IDENTIFIER;
    }

    private static Double numericSummary(
            Object[][] matrix,
            int column,
            String method
    ) {
        ArrayList<Double> values = numericValues(matrix, column);
        if (values.isEmpty()) {
            throw new IllegalArgumentException(
                    "A numeric replacement cannot be calculated for an empty column."
            );
        }

        Collections.sort(values);
        if ("minimum".equals(method)) {
            return values.get(0);
        }
        if ("maximum".equals(method)) {
            return values.get(values.size() - 1);
        }
        if ("median".equals(method)) {
            int middle = values.size() / 2;
            if (values.size() % 2 == 1) {
                return values.get(middle);
            }
            return (values.get(middle - 1) + values.get(middle)) / 2.0;
        }

        double total = 0.0;
        for (double value : values) {
            total += value;
        }
        return total / values.size();
    }

    private static ArrayList<Double> numericValues(
            Object[][] matrix,
            int column
    ) {
        ArrayList<Double> values = new ArrayList<Double>();
        for (Object[] row : matrix) {
            Object value = valueAt(row, column);
            if (isMissing(value)) {
                continue;
            }
            try {
                double parsed = Double.parseDouble(value.toString().trim());
                if (Double.isFinite(parsed)) {
                    values.add(parsed);
                }
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "The selected numeric column contains a nonnumeric value."
                );
            }
        }
        return values;
    }

    private static String mode(Object[][] matrix, int column) {
        LinkedHashMap<String, Integer> counts =
                new LinkedHashMap<String, Integer>();
        for (Object[] row : matrix) {
            Object value = valueAt(row, column);
            if (isMissing(value)) {
                continue;
            }
            String text = value.toString().trim();
            counts.put(text, counts.getOrDefault(text, 0) + 1);
        }

        if (counts.isEmpty()) {
            return "Missing";
        }

        return counts.entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry::getValue))
                .get()
                .getKey();
    }


    private static boolean isAdvancedNumericMethod(NumericMethod method) {
        return method == NumericMethod.MICE || method == NumericMethod.KNN;
    }

    private static Map<Integer, Object[]> advancedNumericImputations(
            Object[][] matrix,
            String[] columnNames,
            InspectionResult inspection,
            boolean[] selected,
            NumericMethod method
    ) {
        ArrayList<Integer> targetColumns = new ArrayList<Integer>();
        ArrayList<Integer> numericColumns = new ArrayList<Integer>();

        for (ColumnSummary summary : inspection.columns) {
            if (summary.type != ColumnType.NUMERIC || summary.validCount == 0) {
                continue;
            }

            numericColumns.add(summary.columnIndex);

            if (selected[summary.columnIndex] && summary.missingCount > 0) {
                targetColumns.add(summary.columnIndex);
            }
        }

        if (targetColumns.isEmpty()) {
            return new LinkedHashMap<Integer, Object[]>();
        }

        for (ColumnSummary summary : inspection.columns) {
            if (selected[summary.columnIndex]
                    && summary.type == ColumnType.NUMERIC
                    && summary.validCount == 0
                    && summary.missingCount > 0) {
                throw new IllegalArgumentException(
                        "Column '" + summary.columnName
                                + "' has no valid numeric values. Use a custom "
                                + "value, zero replacement, or remove rows for "
                                + "that column."
                );
            }
        }

        if (numericColumns.size() < 2) {
            throw new IllegalArgumentException(
                    "R-package MICE/KNN imputation needs at least two numeric "
                            + "columns: one target column and at least one "
                            + "numeric predictor column."
            );
        }

        try {
            return runRPackageImputation(
                    matrix,
                    columnNames,
                    targetColumns,
                    numericColumns,
                    method
            );
        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "R-package imputation could not be completed.\n\n"
                            + friendlyRFailure(exception.getMessage())
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException(
                    "R-package imputation was interrupted. Please try again."
            );
        }
    }

    private static Map<Integer, Object[]> runRPackageImputation(
            Object[][] matrix,
            String[] columnNames,
            ArrayList<Integer> targetColumns,
            ArrayList<Integer> numericColumns,
            NumericMethod method
    ) throws IOException, InterruptedException {
        Path directory = Paths.get("Rscripts_tempFiles");
        Files.createDirectories(directory);

        String suffix = Long.toString(System.nanoTime());
        Path inputFile = directory.resolve(
                "missing_values_r_input_" + suffix + ".csv"
        );
        Path scriptFile = directory.resolve(
                "missing_values_r_impute_" + suffix + ".r"
        );
        Path outputFile = directory.resolve(
                "missing_values_r_output_" + suffix + ".csv"
        );

        new writeObjectData(
                matrix,
                matrix.length,
                columnNames.length,
                columnNames,
                inputFile.toString()
        );

        Files.writeString(
                scriptFile,
                buildRImputationScript(
                        targetColumns,
                        numericColumns,
                        columnNames,
                        method
                ),
                StandardCharsets.UTF_8
        );

        String rOutput = executeRScript(scriptFile, inputFile, outputFile);
        if (!Files.isRegularFile(outputFile)) {
            throw new IOException(
                    rOutput == null || rOutput.trim().isEmpty()
                            ? "R finished without creating the imputed output file."
                            : rOutput.trim()
            );
        }

        DataSet imputedDataSet = new DataSet(
                outputFile.toString(),
                "csv",
                0,
                "header_yes"
        );

        Object[][] imputed = imputedDataSet.getDataMatrix();
        if (imputed.length != matrix.length) {
            throw new IOException(
                    "R returned a different number of rows after imputation."
            );
        }

        Map<Integer, Object[]> replacements = new LinkedHashMap<Integer, Object[]>();
        for (int target : targetColumns) {
            Object[] values = new Object[matrix.length];
            for (int row = 0; row < matrix.length; row++) {
                if (!isMissing(valueAt(matrix[row], target))) {
                    continue;
                }

                Object rValue = valueAt(imputed[row], target);
                Double parsed = parseFiniteDouble(rValue);
                if (parsed == null) {
                    throw new IOException(
                            "R did not return a valid numeric imputed value for column '"
                                    + columnNames[target]
                                    + "' at row " + (row + 1) + "."
                    );
                }
                values[row] = cleanNumericReplacement(parsed);
            }
            replacements.put(target, values);
        }

        deleteQuietly(inputFile);
        deleteQuietly(scriptFile);
        deleteQuietly(outputFile);
        return replacements;
    }

    /*
     * MICE and KNN are intentionally handled by official R packages here.
     * Java only prepares the temporary CSV, runs Rscript, then reads the
     * completed values back into a new Stattool table.
     */
    private static String buildRImputationScript(
            ArrayList<Integer> targetColumns,
            ArrayList<Integer> numericColumns,
            String[] columnNames,
            NumericMethod method
    ) {
        String packageName = method == NumericMethod.MICE ? "mice" : "VIM";
        String methodName = method == NumericMethod.MICE ? "MICE" : "KNN";

        StringBuilder script = new StringBuilder();
        script.append("args <- commandArgs(trailingOnly=TRUE)\n")
                .append("input_file <- args[1]\n")
                .append("output_file <- args[2]\n")
                .append("missing_values <- c('', 'NA', 'N/A', 'NaN', 'null', 'NULL')\n")
                .append("target_names <- ")
                .append(rVector(columnNames, targetColumns))
                .append("\n")
                .append("numeric_names <- ")
                .append(rVector(columnNames, numericColumns))
                .append("\n")
                .append("if (!requireNamespace('")
                .append(packageName)
                .append("', quietly=TRUE)) {\n")
                .append("  stop(\"Required R package '")
                .append(packageName)
                .append("' is not installed. Install it in R, then run this option again.\", call.=FALSE)\n")
                .append("}\n")
                .append("data <- read.csv(input_file, header=TRUE, check.names=FALSE, ")
                .append("stringsAsFactors=FALSE, na.strings=missing_values)\n")
                .append("for (nm in numeric_names) {\n")
                .append("  data[[nm]] <- suppressWarnings(as.numeric(data[[nm]]))\n")
                .append("}\n")
                .append("work <- data[, numeric_names, drop=FALSE]\n")
                .append("if (ncol(work) < 2) {\n")
                .append("  stop(\"")
                .append(methodName)
                .append(" imputation requires at least two numeric columns.\", call.=FALSE)\n")
                .append("}\n")
                .append("if (!any(is.na(work[, target_names, drop=FALSE]))) {\n")
                .append("  write.csv(data, file=output_file, row.names=FALSE, na='')\n")
                .append("  quit(save='no', status=0)\n")
                .append("}\n");

        if (method == NumericMethod.MICE) {
            script.append("method <- rep('pmm', ncol(work))\n")
                    .append("names(method) <- colnames(work)\n")
                    .append("method[colSums(is.na(work)) == 0] <- ''\n")
                    .append("predictor <- mice::make.predictorMatrix(work)\n")
                    .append("diag(predictor) <- 0\n")
                    .append("imp <- mice::mice(work, m=1, maxit=")
                    .append(DEFAULT_MICE_ITERATIONS)
                    .append(", method=method, predictorMatrix=predictor, ")
                    .append("seed=123, printFlag=FALSE)\n")
                    .append("completed <- mice::complete(imp, 1)\n");
        } else {
            script.append("completed <- VIM::kNN(work, variable=target_names, k=")
                    .append(DEFAULT_KNN_NEIGHBOURS)
                    .append(", imp_var=FALSE)\n");
        }

        script.append("data[, target_names] <- completed[, target_names]\n")
                .append("if (any(is.na(data[, target_names, drop=FALSE]))) {\n")
                .append("  stop(\"The R package finished, but some selected missing values remain. Check whether enough complete numeric neighbours/predictors are available.\", call.=FALSE)\n")
                .append("}\n")
                .append("write.csv(data, file=output_file, row.names=FALSE, na='')\n");

        return script.toString();
    }

    private static String executeRScript(
            Path scriptFile,
            Path inputFile,
            Path outputFile
    ) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(
                "Rscript",
                scriptFile.toAbsolutePath().normalize().toString(),
                inputFile.toAbsolutePath().normalize().toString(),
                outputFile.toAbsolutePath().normalize().toString()
        );
        builder.redirectErrorStream(true);

        Process process = builder.start();
        StringBuilder output = new StringBuilder();
        Thread readerThread = new Thread(() -> {
            try (
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    process.getInputStream(),
                                    StandardCharsets.UTF_8
                            )
                    )
            ) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() > 0) {
                        output.append(System.lineSeparator());
                    }
                    output.append(line);
                }
            } catch (IOException exception) {
                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }
                output.append("Could not read R output: ")
                        .append(exception.getMessage());
            }
        }, "stattool-missing-value-r-output");

        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished = process.waitFor(
                R_IMPUTATION_TIMEOUT_SECONDS,
                TimeUnit.SECONDS
        );

        if (!finished) {
            process.destroyForcibly();
            readerThread.join(2000);
            throw new IOException(
                    "R imputation timed out after "
                            + R_IMPUTATION_TIMEOUT_SECONDS
                            + " seconds."
            );
        }

        readerThread.join(2000);
        String text = output.toString().trim();
        if (process.exitValue() != 0) {
            throw new IOException(
                    text.isEmpty()
                            ? "Rscript exited with code "
                            + process.exitValue()
                            + "."
                            : text
            );
        }
        return text;
    }

    private static String rVector(String[] names, ArrayList<Integer> columns) {
        StringBuilder builder = new StringBuilder("c(");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(rQuote(names[columns.get(i)]));
        }
        builder.append(")");
        return builder.toString();
    }

    private static String rQuote(String value) {
        String text = value == null ? "" : value;
        text = text.replace("\\", "\\\\").replace("'", "\\'");
        return "'" + text + "'";
    }

    private static String friendlyRFailure(String message) {
        if (message == null || message.trim().isEmpty()) {
            return "No additional R error message was returned.";
        }
        return message.trim()
                .replace("Execution halted", "")
                .trim();
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Temporary files are harmless if they cannot be deleted immediately.
        }
    }

    private static Double parseFiniteDouble(Object value) {
        if (isMissing(value)) {
            return null;
        }

        try {
            double parsed = Double.parseDouble(value.toString().trim());
            return Double.isFinite(parsed) ? parsed : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Double cleanNumericReplacement(double value) {
        if (!Double.isFinite(value)) {
            return null;
        }

        double rounded = Math.rint(value * 1.0e6) / 1.0e6;
        double nearestInteger = Math.rint(rounded);
        if (Math.abs(rounded - nearestInteger) < 1.0e-6) {
            return nearestInteger;
        }
        return rounded;
    }

    private static String normalizedText(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    private static Object[][] safeMatrix(Object[][] matrix) {
        return matrix == null ? new Object[0][0] : matrix;
    }

    private static String[] safeNames(String[] names) {
        return names == null ? new String[0] : Arrays.copyOf(names, names.length);
    }

    private static Object valueAt(Object[] row, int column) {
        if (row == null || column < 0 || column >= row.length) {
            return null;
        }
        return row[column];
    }
}
