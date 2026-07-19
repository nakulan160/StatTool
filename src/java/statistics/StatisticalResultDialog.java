package statistics;

import gui.PlotResultDialog;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.image.BufferedImage;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import javax.imageio.ImageIO;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;

/*
 * Common readable result window for Stattool statistical tests.
 *
 * Machine-readable markers printed by R are used to present the same
 * calculation in a clearer form. The cleaned R output and the exact generated
 * R code are also available, so the calculation remains transparent.
 */
public final class StatisticalResultDialog {

    private StatisticalResultDialog() {
    }

    public static void show(
            Component owner,
            String testName,
            String report,
            String parametersUsed
    ) {
        show(
                owner,
                testName,
                report,
                parametersUsed,
                null,
                null,
                null
        );
    }

    public static void show(
            Component owner,
            String testName,
            String report,
            String parametersUsed,
            Path scriptFile,
            Path plotImageFile,
            Path plotPdfFile
    ) {
        ParsedResult parsed = parse(report);

        JDialog dialog = new JDialog(
                JOptionPane.getFrameForComponent(owner),
                testName,
                true
        );
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setLayout(new BorderLayout(8, 8));

        JLabel heading = new JLabel(testName, SwingConstants.CENTER);
        heading.setFont(new Font("Serif", Font.BOLD, 18));
        heading.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        dialog.add(heading, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Summary", createSummaryPanel(testName, parsed));

        JPanel diagnosticsPanel = createDiagnosticsPanel(parsed);
        if (diagnosticsPanel != null) {
            tabs.addTab("Tables / diagnostics", diagnosticsPanel);
        }

        JPanel plotPanel = createPlotPanel(
                dialog,
                plotImageFile,
                plotPdfFile,
                scriptFile
        );
        if (plotPanel != null) {
            tabs.addTab("Regression plots", plotPanel);
        }

        tabs.addTab("R output", textPane(parsed.cleanReport, false));
        tabs.addTab(
                "Parameters used",
                textPane(
                        parametersUsed == null || parametersUsed.trim().isEmpty()
                                ? "Default parameters were used."
                                : parametersUsed,
                        true
                )
        );

        if (scriptFile != null && Files.isRegularFile(scriptFile)) {
            try {
                tabs.addTab(
                        "R code",
                        textPane(
                                Files.readString(
                                        scriptFile,
                                        StandardCharsets.UTF_8
                                ),
                                false
                        )
                );
            } catch (IOException exception) {
                tabs.addTab(
                        "R code",
                        textPane(
                                "The generated R code could not be read.\n"
                                        + exception.getMessage(),
                                true
                        )
                );
            }
        }

        dialog.add(tabs, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new java.awt.GridLayout(1, 3, 10, 6));
        JButton copyButton = new JButton("Copy Summary");
        JButton saveButton = new JButton("Save Result");
        JButton closeButton = new JButton("Close");
        buttons.add(copyButton);
        buttons.add(saveButton);
        buttons.add(closeButton);
        dialog.add(buttons, BorderLayout.SOUTH);

        String summaryText = buildSummaryText(testName, parsed, parametersUsed);
        copyButton.addActionListener(event -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new StringSelection(summaryText),
                    null
            );
            JOptionPane.showMessageDialog(
                    dialog,
                    "The result summary was copied to the clipboard.",
                    "Copy summary",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        saveButton.addActionListener(
                event -> saveResult(dialog, summaryText, parsed.cleanReport)
        );
        closeButton.addActionListener(event -> dialog.dispose());

        dialog.setSize(980, 720);
        dialog.setMinimumSize(new Dimension(760, 540));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    public static void showTable(
            Component owner,
            String title,
            JTable table,
            String note
    ) {
        JDialog dialog = new JDialog(
                JOptionPane.getFrameForComponent(owner),
                title,
                true
        );
        dialog.setLayout(new BorderLayout(8, 8));

        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(new Font("Serif", Font.BOLD, 18));
        heading.setBorder(BorderFactory.createEmptyBorder(10, 10, 4, 10));
        dialog.add(heading, BorderLayout.NORTH);

        table.setEnabled(false);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(24);
        table.setDefaultRenderer(Object.class, new javax.swing.table.DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
            ) {
                Object displayValue = value;
                if (value instanceof Number) {
                    displayValue = formatNumber(value.toString());
                }
                Component component = super.getTableCellRendererComponent(
                        table,
                        displayValue,
                        isSelected,
                        hasFocus,
                        row,
                        column
                );
                setHorizontalAlignment(column == 0
                        ? javax.swing.SwingConstants.LEFT
                        : javax.swing.SwingConstants.RIGHT);
                return component;
            }
        });
        for (int column = 0; column < table.getColumnCount(); column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(
                    column == 0 ? 210 : 150
            );
        }
        dialog.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(6, 6));
        if (note != null && !note.trim().isEmpty()) {
            JTextArea noteArea = new JTextArea(note);
            noteArea.setEditable(false);
            noteArea.setLineWrap(true);
            noteArea.setWrapStyleWord(true);
            noteArea.setBorder(BorderFactory.createTitledBorder("Information"));
            south.add(noteArea, BorderLayout.CENTER);
        }

        JPanel buttons = new JPanel(new java.awt.GridLayout(1, 3, 10, 6));
        JButton copyButton = new JButton("Copy Table");
        JButton saveButton = new JButton("Save Table CSV");
        JButton closeButton = new JButton("Close");
        buttons.add(copyButton);
        buttons.add(saveButton);
        buttons.add(closeButton);
        south.add(buttons, BorderLayout.SOUTH);
        dialog.add(south, BorderLayout.SOUTH);

        copyButton.addActionListener(event -> copyTable(dialog, table));
        saveButton.addActionListener(event -> saveTable(dialog, table));
        closeButton.addActionListener(event -> dialog.dispose());

        dialog.setSize(900, 620);
        dialog.setMinimumSize(new Dimension(680, 480));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    /*
     * Used by older calculations that already return a concise text result.
     */
    public static void showSimple(
            Component owner,
            String title,
            Map<String, String> values,
            String interpretation,
            String details
    ) {
        StringBuilder markerReport = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            markerReport.append("STATTOOL_")
                    .append(entry.getKey())
                    .append("=")
                    .append(entry.getValue())
                    .append(System.lineSeparator());
        }
        if (interpretation != null && !interpretation.trim().isEmpty()) {
            markerReport.append("STATTOOL_CUSTOM_INTERPRETATION=")
                    .append(interpretation.replace("\n", " ").replace("\r", " "))
                    .append(System.lineSeparator());
        }
        markerReport.append(details == null ? "" : details);

        show(
                owner,
                title,
                markerReport.toString(),
                "This result used the currently selected complete numeric data."
        );
    }


    private static JPanel createSummaryPanel(
            String testName,
            ParsedResult parsed
    ) {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] columns = {"Result", "Value"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Map.Entry<String, String> entry : parsed.values.entrySet()) {
            if (entry.getKey().startsWith("TOP_CONTRIBUTOR_")) {
                continue;
            }
            model.addRow(new Object[]{friendlyName(entry.getKey()), formatValue(entry)});
        }

        if (model.getRowCount() == 0) {
            model.addRow(new Object[]{"Result", "See R output tab"});
        }

        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setPreferredWidth(230);
        table.getColumnModel().getColumn(1).setPreferredWidth(450);
        JScrollPane tablePane = new JScrollPane(table);
        tablePane.setBorder(BorderFactory.createTitledBorder("Key results"));
        panel.add(tablePane, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout(6, 6));
        JTextArea interpretation = new JTextArea(
                parsed.customInterpretation == null
                        ? interpretation(testName, parsed)
                        : parsed.customInterpretation
        );
        interpretation.setEditable(false);
        interpretation.setLineWrap(true);
        interpretation.setWrapStyleWord(true);
        interpretation.setRows(4);
        interpretation.setBorder(BorderFactory.createTitledBorder("Interpretation"));
        lower.add(interpretation, BorderLayout.CENTER);

        String warningText = warningText(parsed);
        if (!warningText.isEmpty()) {
            JTextArea warning = new JTextArea(warningText);
            warning.setEditable(false);
            warning.setLineWrap(true);
            warning.setWrapStyleWord(true);
            warning.setRows(3);
            warning.setBackground(new java.awt.Color(255, 248, 220));
            warning.setBorder(BorderFactory.createTitledBorder("Warning / assumptions"));
            lower.add(warning, BorderLayout.SOUTH);
        }

        panel.add(lower, BorderLayout.SOUTH);
        return panel;
    }

    /*
     * Creates structured diagnostic tables when a test reports them through
     * machine-readable markers. The cleaned R output remains available in
     * the R output tab.
     */
    private static JPanel createDiagnosticsPanel(ParsedResult parsed) {
        DefaultTableModel contributorModel = new DefaultTableModel(
                new String[]{
                        "Row category",
                        "Column category",
                        "Observed",
                        "Expected",
                        "Standardized residual"
                },
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Map.Entry<String, String> entry : parsed.values.entrySet()) {
            if (!entry.getKey().startsWith("TOP_CONTRIBUTOR_")) {
                continue;
            }

            String[] values = entry.getValue().split(";", -1);
            if (values.length < 5) {
                continue;
            }

            contributorModel.addRow(new Object[]{
                    values[0],
                    values[1],
                    formatNumber(values[2]),
                    formatNumber(values[3]),
                    formatNumber(values[4])
            });
        }

        if (contributorModel.getRowCount() == 0) {
            return null;
        }

        JTable table = new JTable(contributorModel);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setPreferredWidth(170);
        table.getColumnModel().getColumn(1).setPreferredWidth(360);
        table.getColumnModel().getColumn(2).setPreferredWidth(100);
        table.getColumnModel().getColumn(3).setPreferredWidth(100);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);

        JTextArea note = new JTextArea(
                "These are the cells with the largest absolute standardized "
                        + "residuals. Positive values indicate more observations "
                        + "than expected; negative values indicate fewer. Values "
                        + "with an absolute magnitude above about 2 deserve "
                        + "attention."
        );
        note.setEditable(false);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setBorder(BorderFactory.createTitledBorder("How to read this table"));

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(note, BorderLayout.SOUTH);
        return panel;
    }


    private static JPanel createPlotPanel(
            Component owner,
            Path imageFile,
            Path pdfFile,
            Path scriptFile
    ) {
        if (imageFile == null || !Files.isRegularFile(imageFile)) {
            return null;
        }

        try {
            BufferedImage image = ImageIO.read(imageFile.toFile());
            if (image == null) {
                return null;
            }

            JLabel imageLabel = new JLabel(new ImageIcon(image));
            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);

            JScrollPane imagePane = new JScrollPane(imageLabel);
            imagePane.getVerticalScrollBar().setUnitIncrement(16);
            imagePane.getHorizontalScrollBar().setUnitIncrement(16);

            JPanel buttons = new JPanel(new java.awt.GridLayout(1, 3, 10, 6));
            JButton viewerButton = new JButton("Open Zoomable Viewer");
            JButton savePngButton = new JButton("Save PNG");
            JButton savePdfButton = new JButton("Save PDF");
            buttons.add(viewerButton);
            buttons.add(savePngButton);
            buttons.add(savePdfButton);

            viewerButton.addActionListener(event ->
                    PlotResultDialog.show(
                            owner,
                            "Regression diagnostic plots",
                            image,
                            imageFile,
                            pdfFile,
                            scriptFile,
                            "Four diagnostic panels generated from the fitted "
                                    + "regression model used in this test."
                    )
            );

            savePngButton.addActionListener(
                    event -> copyOutputFile(owner, imageFile, "png")
            );
            savePdfButton.addActionListener(event -> {
                if (pdfFile == null || !Files.isRegularFile(pdfFile)) {
                    JOptionPane.showMessageDialog(
                            owner,
                            "The regression PDF output is not available.",
                            "Save regression plot",
                            JOptionPane.WARNING_MESSAGE
                    );
                    return;
                }
                copyOutputFile(owner, pdfFile, "pdf");
            });

            JPanel panel = new JPanel(new BorderLayout(6, 6));
            panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            panel.add(imagePane, BorderLayout.CENTER);
            panel.add(buttons, BorderLayout.SOUTH);
            return panel;

        } catch (IOException exception) {
            return null;
        }
    }

    private static void copyOutputFile(
            Component owner,
            Path source,
            String extension
    ) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save regression plot as "
                + extension.toUpperCase(Locale.ROOT));
        chooser.setFileFilter(
                new FileNameExtensionFilter(
                        extension.toUpperCase(Locale.ROOT) + " files",
                        extension
                )
        );
        chooser.setSelectedFile(new File("stattool_regression_plot." + extension));

        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File output = chooser.getSelectedFile();
        if (!output.getName().toLowerCase(Locale.ROOT)
                .endsWith("." + extension)) {
            output = new File(
                    output.getParentFile(),
                    output.getName() + "." + extension
            );
        }

        try {
            Files.copy(
                    source,
                    output.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
            );
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    owner,
                    "The regression plot could not be saved.\n"
                            + exception.getMessage(),
                    "Save regression plot",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static JScrollPane textPane(String text, boolean wrap) {
        JTextArea area = new JTextArea(text == null ? "" : text, 30, 90);
        area.setEditable(false);
        area.setCaretPosition(0);
        area.setLineWrap(wrap);
        area.setWrapStyleWord(wrap);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        return new JScrollPane(area);
    }

    private static ParsedResult parse(String report) {
        ParsedResult result = new ParsedResult();
        StringBuilder clean = new StringBuilder();

        if (report == null) {
            result.cleanReport = "";
            return result;
        }

        for (String line : report.split("\\R", -1)) {
            if (line.startsWith("STATTOOL_")) {
                int equals = line.indexOf('=');
                if (equals > 9) {
                    String key = line.substring(9, equals).trim();
                    String value = line.substring(equals + 1).trim();
                    if ("CUSTOM_INTERPRETATION".equals(key)) {
                        result.customInterpretation = value;
                    } else {
                        result.values.put(key, value);
                    }
                    continue;
                }
            }

            if (line.toLowerCase(Locale.ROOT).contains("warning")) {
                result.warnings.append(line).append(System.lineSeparator());
            }

            clean.append(line).append(System.lineSeparator());
        }

        result.cleanReport = clean.toString().trim();
        return result;
    }

    private static String interpretation(String testName, ParsedResult parsed) {
        Double pValue = parseDouble(parsed.values.get("PVALUE"));
        Double alphaValue = parseDouble(parsed.values.get("ALPHA"));
        double alpha = alphaValue == null ? 0.05 : alphaValue;
        String statistic = parsed.values.get("STATISTIC");
        String effect = parsed.values.get("EFFECT");
        String effectName = parsed.values.get("EFFECT_NAME");

        if (pValue == null) {
            return "The calculation completed successfully. Review the key "
                    + "values and R output before drawing a scientific "
                    + "conclusion.";
        }

        boolean significant = pValue < alpha;
        String lowerName = testName == null
                ? ""
                : testName.toLowerCase(Locale.ROOT);

        StringBuilder text = new StringBuilder();
        text.append("Decision using the p-value method: p ")
                .append(significant ? "<" : ">=")
                .append(" alpha (")
                .append(formatNumber(Double.toString(alpha)))
                .append("). Therefore, ")
                .append(significant
                        ? "reject the null hypothesis (H0). "
                        : "fail to reject the null hypothesis (H0). ");

        if (lowerName.contains("shapiro")) {
            text.append(significant
                    ? "The selected variable shows evidence of departure from normality."
                    : "There is insufficient evidence of departure from normality.");
        } else if (lowerName.contains("kolmogorov-smirnov")) {
            text.append(significant
                    ? "The two selected samples show evidence of different continuous distributions."
                    : "There is insufficient evidence that the two continuous distributions differ.");
        } else if (lowerName.contains("chi-square")
                || lowerName.contains("fisher")) {
            text.append(significant
                    ? "The two categorical variables are associated."
                    : "There is insufficient evidence of association between the categorical variables.");
        } else if (lowerName.contains("correlation")) {
            String relationship = lowerName.contains("pearson")
                    ? "linear association"
                    : "monotonic association";
            text.append(significant
                    ? "A statistically significant " + relationship
                            + " was detected between the selected variables."
                    : "There is insufficient evidence of a " + relationship
                            + " between the selected variables.");
        } else if (lowerName.contains("regression")) {
            text.append(significant
                    ? "The fitted regression model is statistically significant overall."
                    : "The fitted regression model is not statistically significant overall at the selected alpha level.");
        } else if (lowerName.contains("anova")
                || lowerName.contains("kruskal")) {
            text.append(significant
                    ? "At least one group differs. This overall test does not identify which specific groups differ."
                    : "There is insufficient evidence of a difference among the groups.");
        } else if (lowerName.contains("t-test")
                || lowerName.contains("mann-whitney")
                || lowerName.contains("wilcoxon")) {
            text.append(significant
                    ? "A statistically significant difference was detected for the selected comparison."
                    : "There is insufficient evidence of a difference for the selected comparison.");
        } else {
            text.append(significant
                    ? "The result is statistically significant."
                    : "The result is not statistically significant.");
        }

        if (lowerName.contains("anova")) {
            Double fValue = parseDouble(statistic);
            Double numeratorDf = parseDouble(parsed.values.get("DF1"));
            Double denominatorDf = parseDouble(parsed.values.get("DF2"));
            if (fValue != null && numeratorDf != null && denominatorDf != null) {
                text.append(" The overall result was F(")
                        .append(formatNumber(Double.toString(numeratorDf)))
                        .append(", ")
                        .append(formatNumber(Double.toString(denominatorDf)))
                        .append(") = ")
                        .append(formatNumber(Double.toString(fValue)))
                        .append(", p = ")
                        .append(formatNumber(Double.toString(pValue)))
                        .append(".");
            }
        }

        /*
         * A confidence-interval decision is useful for tests with a defined
         * null value. It is not added to tests where a CI is not relevant.
         */
        Double ciLow = parseDouble(parsed.values.get("CI_LOW"));
        Double ciHigh = parseDouble(parsed.values.get("CI_HIGH"));
        Double nullValue = parseDouble(parsed.values.get("NULL_VALUE"));
        if (ciLow != null && ciHigh != null && nullValue != null
                && (lowerName.contains("t-test")
                || lowerName.contains("mann-whitney")
                || lowerName.contains("wilcoxon")
                || lowerName.contains("pearson")
                || lowerName.contains("fisher"))) {
            boolean excludesNull = ciHigh < nullValue || ciLow > nullValue;
            text.append(" The confidence interval ")
                    .append(excludesNull ? "excludes" : "includes")
                    .append(" the null value ")
                    .append(formatNumber(Double.toString(nullValue)))
                    .append(", which ")
                    .append(excludesNull ? "supports" : "does not support")
                    .append(" rejection by the confidence-interval method.");
        }

        if (lowerName.contains("correlation")) {
            Double coefficient = parseDouble(
                    parsed.values.get("CORRELATION_COEFFICIENT")
            );
            if (coefficient == null) {
                coefficient = parseDouble(effect);
            }
            if (coefficient != null) {
                String coefficientName = parsed.values.get("CORRELATION_NAME");
                text.append(" ")
                        .append(coefficientName == null
                                || coefficientName.trim().isEmpty()
                                ? "The correlation coefficient"
                                : coefficientName.trim())
                        .append(" was ")
                        .append(formatNumber(Double.toString(coefficient)))
                        .append(", indicating a ")
                        .append(correlationStrength(Math.abs(coefficient)))
                        .append(coefficient >= 0
                                ? " positive relationship."
                                : " negative relationship.");
            }
        } else if (effect != null && !effect.isEmpty()) {
            text.append(" The reported effect size")
                    .append(effectName == null || effectName.isEmpty()
                            ? ""
                            : " (" + effectName + ")")
                    .append(" is ")
                    .append(formatNumber(effect));

            String magnitude = effectMagnitude(effectName, effect);
            if (!magnitude.isEmpty()) {
                text.append(", commonly described as ")
                        .append(magnitude);
            }
            text.append(".");
        }

        String equation = parsed.values.get("REGRESSION_EQUATION");
        if (equation != null && !equation.trim().isEmpty()) {
            text.append(" The fitted equation is: ")
                    .append(equation.trim())
                    .append(".");
        }

        return text.toString();
    }

    private static String effectMagnitude(String effectName, String effect) {
        Double value = parseDouble(effect);
        if (value == null || effectName == null) {
            return "";
        }

        double absolute = Math.abs(value);
        String name = effectName.toLowerCase(Locale.ROOT);
        if (name.contains("cramer") || name.contains("rank-biserial")) {
            if (absolute < 0.10) return "very small";
            if (absolute < 0.30) return "small";
            if (absolute < 0.50) return "moderate";
            return "large";
        }
        if (name.contains("cohen")) {
            if (absolute < 0.20) return "very small";
            if (absolute < 0.50) return "small";
            if (absolute < 0.80) return "moderate";
            return "large";
        }
        if (name.contains("eta") || name.contains("epsilon")) {
            if (absolute < 0.01) return "very small";
            if (absolute < 0.06) return "small";
            if (absolute < 0.14) return "moderate";
            return "large";
        }
        return "";
    }


    private static String warningText(ParsedResult parsed) {
        StringBuilder warning = new StringBuilder(parsed.warnings.toString().trim());
        Double percent = parseDouble(parsed.values.get("EXPECTED_LT5_PERCENT"));
        Double minimum = parseDouble(parsed.values.get("MIN_EXPECTED"));

        if (percent != null && percent > 20.0) {
            if (warning.length() > 0) {
                warning.append(System.lineSeparator());
            }
            warning.append(String.format(
                    Locale.ROOT,
                    "%.1f%% of expected counts are below 5. The ordinary chi-square approximation may be unreliable; use a simulated p-value or combine scientifically appropriate rare categories.",
                    percent
            ));
        }

        if (minimum != null && minimum < 1.0) {
            if (warning.length() > 0) {
                warning.append(System.lineSeparator());
            }
            warning.append("The minimum expected count is ")
                    .append(formatNumber(Double.toString(minimum)))
                    .append(".");
        }

        return warning.toString().trim();
    }

    private static String buildSummaryText(
            String testName,
            ParsedResult parsed,
            String parameters
    ) {
        StringBuilder text = new StringBuilder();
        text.append(testName).append(System.lineSeparator());
        text.append("========================================")
                .append(System.lineSeparator());

        for (Map.Entry<String, String> entry : parsed.values.entrySet()) {
            if (entry.getKey().startsWith("TOP_CONTRIBUTOR_")) {
                continue;
            }
            text.append(friendlyName(entry.getKey()))
                    .append(": ")
                    .append(formatValue(entry))
                    .append(System.lineSeparator());
        }

        text.append(System.lineSeparator())
                .append("Interpretation")
                .append(System.lineSeparator())
                .append(interpretation(testName, parsed))
                .append(System.lineSeparator());

        String warnings = warningText(parsed);
        if (!warnings.isEmpty()) {
            text.append(System.lineSeparator())
                    .append("Warnings")
                    .append(System.lineSeparator())
                    .append(warnings)
                    .append(System.lineSeparator());
        }

        if (parameters != null && !parameters.trim().isEmpty()) {
            text.append(System.lineSeparator())
                    .append("Parameters used")
                    .append(System.lineSeparator())
                    .append(parameters.trim())
                    .append(System.lineSeparator());
        }
        return text.toString();
    }

    private static void copyTable(Component owner, JTable table) {
        javax.swing.table.TableModel model = table.getModel();
        StringBuilder text = new StringBuilder();

        for (int column = 0; column < model.getColumnCount(); column++) {
            if (column > 0) {
                text.append('	');
            }
            text.append(model.getColumnName(column));
        }
        text.append(System.lineSeparator());

        for (int row = 0; row < model.getRowCount(); row++) {
            for (int column = 0; column < model.getColumnCount(); column++) {
                if (column > 0) {
                    text.append('	');
                }
                Object value = model.getValueAt(row, column);
                text.append(value == null ? "" : value.toString());
            }
            text.append(System.lineSeparator());
        }

        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                new StringSelection(text.toString()),
                null
        );
        JOptionPane.showMessageDialog(
                owner,
                "The result table was copied to the clipboard.",
                "Copy table",
                JOptionPane.INFORMATION_MESSAGE
        );
    }


    private static void saveTable(Component owner, JTable table) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save result table");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        chooser.setSelectedFile(new File("stattool_result_table.csv"));

        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        StringBuilder csv = new StringBuilder();
        javax.swing.table.TableModel model = table.getModel();
        for (int column = 0; column < model.getColumnCount(); column++) {
            if (column > 0) {
                csv.append(',');
            }
            appendCsv(csv, model.getColumnName(column));
        }
        csv.append(System.lineSeparator());

        for (int row = 0; row < model.getRowCount(); row++) {
            for (int column = 0; column < model.getColumnCount(); column++) {
                if (column > 0) {
                    csv.append(',');
                }
                Object value = model.getValueAt(row, column);
                appendCsv(csv, value == null ? "" : value.toString());
            }
            csv.append(System.lineSeparator());
        }

        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    owner,
                    "The table could not be saved.\n" + exception.getMessage(),
                    "Save table",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static void appendCsv(StringBuilder csv, String value) {
        csv.append('"').append(value.replace("\"", "\"\"")).append('"');
    }

    private static void saveResult(
            Component owner,
            String summary,
            String rawReport
    ) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save statistical result");
        chooser.setFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        chooser.setSelectedFile(new File("stattool_statistical_result.txt"));

        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".txt")) {
            file = new File(file.getParentFile(), file.getName() + ".txt");
        }

        try {
            Files.writeString(
                    file.toPath(),
                    summary + System.lineSeparator()
                            + System.lineSeparator()
                            + "R output"
                            + System.lineSeparator()
                            + rawReport,
                    StandardCharsets.UTF_8
            );
        } catch (IOException exception) {
            JOptionPane.showMessageDialog(
                    owner,
                    "The result could not be saved.\n" + exception.getMessage(),
                    "Save result",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static String friendlyName(String key) {
        Map<String, String> names = new LinkedHashMap<String, String>();
        names.put("TEST", "Test");
        names.put("H0", "Null hypothesis (H0)");
        names.put("HA", "Alternative hypothesis (Ha)");
        names.put("ALPHA", "Significance level (alpha)");
        names.put("NULL_VALUE", "Null value");
        names.put("CRITICAL_NAME", "Critical-value name");
        names.put("CRITICAL_VALUE", "Critical value");
        names.put("N", "Complete observations");
        names.put("N1", "First sample size");
        names.put("N2", "Second sample size");
        names.put("GROUPS", "Number of groups");
        names.put("STATISTIC_NAME", "Statistic name");
        names.put("STATISTIC", "Test statistic");
        names.put("DF", "Degrees of freedom");
        names.put("DF1", "Numerator degrees of freedom");
        names.put("DF2", "Denominator degrees of freedom");
        names.put("PVALUE", "P-value");
        names.put("ESTIMATE_NAME", "Estimate name");
        names.put("ESTIMATE", "Estimate");
        names.put("CI_LOW", "Confidence interval lower");
        names.put("CI_HIGH", "Confidence interval upper");
        names.put("EFFECT_NAME", "Effect size");
        names.put("EFFECT", "Effect-size value");
        names.put("CORRELATION_NAME", "Correlation coefficient");
        names.put("CORRELATION_COEFFICIENT", "Correlation-coefficient value");
        names.put("R_SQUARED", "R-squared");
        names.put("ADJUSTED_R_SQUARED", "Adjusted R-squared");
        names.put("INTERCEPT", "Regression intercept");
        names.put("REGRESSION_EQUATION", "Fitted equation");
        names.put("EXPECTED_LT5", "Expected cells below 5");
        names.put("EXPECTED_LT5_PERCENT", "Expected cells below 5 (%)");
        names.put("MIN_EXPECTED", "Minimum expected count");
        names.put("DECISION", "Decision");

        String value = names.get(key);
        if (value != null) {
            return value;
        }

        if (key.matches("SLOPE_[0-9]+_NAME")) {
            return "Predictor name " + key.replaceAll("[^0-9]", "");
        }
        if (key.matches("SLOPE_[0-9]+")) {
            return "Regression slope " + key.replaceAll("[^0-9]", "");
        }

        String normal = key.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(normal.charAt(0)) + normal.substring(1);
    }

    private static String formatValue(Map.Entry<String, String> entry) {
        String key = entry.getKey();
        String value = entry.getValue();

        if ("PVALUE".equals(key)) {
            Double number = parseDouble(value);
            if (number != null && number < 0.0001) {
                return "< 0.0001";
            }
        }
        return formatNumber(value);
    }

    private static String formatNumber(String value) {
        Double number = parseDouble(value);
        if (number == null) {
            return value;
        }

        double absolute = Math.abs(number);
        if ((absolute > 0 && absolute < 0.0001) || absolute >= 1_000_000) {
            return String.format(Locale.ROOT, "%.4e", number);
        }
        if (Math.rint(number) == number && absolute < 1_000_000) {
            return Long.toString(number.longValue());
        }
        return String.format(Locale.ROOT, "%.4f", number)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }

    private static Double parseDouble(String value) {
        if (value == null || value.trim().isEmpty()
                || "NA".equalsIgnoreCase(value.trim())
                || "NaN".equalsIgnoreCase(value.trim())) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static String correlationStrength(double absoluteValue) {
        if (absoluteValue < 0.20) {
            return "very weak";
        }
        if (absoluteValue < 0.40) {
            return "weak";
        }
        if (absoluteValue < 0.60) {
            return "moderate";
        }
        if (absoluteValue < 0.80) {
            return "strong";
        }
        return "very strong";
    }

    private static final class ParsedResult {
        private final LinkedHashMap<String, String> values =
                new LinkedHashMap<String, String>();
        private final StringBuilder warnings = new StringBuilder();
        private String cleanReport = "";
        private String customInterpretation;
    }
}
