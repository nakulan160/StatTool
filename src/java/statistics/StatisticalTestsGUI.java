package statistics;

import gui.ColumnTypeInspector;
import gui.ParameterHelp;

import datatable.DataSet;

import java.awt.Color;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;

/*
 * Configuration dialogs for the additional statistical tests in Stattool.
 *
 * Each calculation is performed by base R. The selected data set is written
 * to a temporary CSV file, Rscript is run outside the Swing event thread,
 * and the complete R report is displayed in a read-only window.
 */
public class StatisticalTestsGUI {

    public static final String SHAPIRO_WILK = "Shapiro-Wilk normality test";
    public static final String KOLMOGOROV_SMIRNOV = "Kolmogorov-Smirnov test";
    public static final String ONE_SAMPLE_T = "One-sample t-test";
    public static final String PAIRED_T_TEST = "Paired t-test";
    public static final String INDEPENDENT_T_TEST = "Independent Welch t-test";
    public static final String POOLED_T_TEST = "Independent pooled-variance t-test";
    public static final String MANN_WHITNEY = "Mann-Whitney U test";
    public static final String WILCOXON_PAIRED = "Wilcoxon signed-rank test";
    public static final String PEARSON = "Pearson correlation";
    public static final String SPEARMAN = "Spearman correlation";
    public static final String KENDALL = "Kendall correlation";
    public static final String ONE_WAY_ANOVA = "One-way ANOVA";
    public static final String WELCH_ANOVA = "Welch one-way ANOVA";
    public static final String KRUSKAL_WALLIS = "Kruskal-Wallis test";
    public static final String CHI_SQUARE = "Chi-square test of independence";
    public static final String FISHER_EXACT = "Fisher's exact test";
    public static final String SIMPLE_REGRESSION = "Simple linear regression";
    public static final String MULTIPLE_REGRESSION = "Multiple linear regression";

    private static final Font LABEL_FONT =
            new Font("Serif", Font.PLAIN, 13);

    private static final Font CONTROL_FONT =
            new Font("Serif", Font.BOLD, 13);

    private final JFrame owner;
    private final DataSet dataSet;
    private final String testName;
    private final String[] columnNames;
    private final String[] numericColumns;
    private final String[] categoricalColumns;
    private final ColumnTypeInspector columnInspector;

    private final Path rDirectory = Paths.get("Rscripts_tempFiles");
    private final Path dataFile = rDirectory.resolve("statistical_test_table.csv");
    private final Path scriptFile = rDirectory.resolve("statistical_test.r");
    private final Path regressionImageFile =
            rDirectory.resolve("regression_diagnostic_plots.png");
    private final Path regressionPdfFile =
            rDirectory.resolve("regression_diagnostic_plots.pdf");

    private JDialog dialog;
    private JPanel panel;
    private GridBagConstraints gbc;
    private JButton runButton;
    private JComboBox<String> parameterModeBox;
    private JTextArea parameterHelpArea;
    private final ArrayList<Component> advancedComponents =
            new ArrayList<Component>();

    private JComboBox<String> firstColumnBox;
    private JComboBox<String> secondColumnBox;
    private JComboBox<String> responseColumnBox;
    private JComboBox<String> groupColumnBox;
    private JComboBox<String> alternativeBox;
    private JComboBox<String> exactBox;

    private JTextField hypothesizedValueText;
    private JTextField confidenceLevelText;
    private JTextField simulationsText;
    private JTextField workspaceText;

    private JCheckBox confidenceIntervalCheck;
    private JCheckBox continuityCorrectionCheck;
    private JCheckBox simulatePValueCheck;
    private JCheckBox interceptCheck;

    private JList<String> predictorList;

    public StatisticalTestsGUI(
            JFrame owner,
            DataSet dataSet,
            String testName
    ) {
        this(owner, dataSet, testName, true);
    }

    /* Package-level constructor retained for automated command tests. */
    StatisticalTestsGUI(
            JFrame owner,
            DataSet dataSet,
            String testName,
            boolean showDialog
    ) {

        if (dataSet == null) {
            throw new IllegalArgumentException("A data set is required.");
        }

        if (testName == null || testName.trim().isEmpty()) {
            throw new IllegalArgumentException("A statistical test is required.");
        }

        this.owner = owner;
        this.dataSet = dataSet;
        this.testName = testName;
        this.columnNames = dataSet.getTitleStrings().clone();

        this.columnInspector = new ColumnTypeInspector(dataSet);
        this.numericColumns = columnInspector.getNumericColumns();
        this.categoricalColumns = columnInspector.getCategoricalColumns();

        createDialog(showDialog);
    }

    private void createDialog(boolean showDialog) {

        dialog = new JDialog(owner, testName, true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createLineBorder(Color.GRAY));

        gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(7, 12, 7, 12);

        JPanel headingPanel = new JPanel(new BorderLayout(12, 0));
        headingPanel.setOpaque(false);

        JLabel heading = new JLabel(testName);
        heading.setFont(new Font("Serif", Font.BOLD, 17));
        headingPanel.add(heading, BorderLayout.WEST);

        parameterModeBox = combo(new String[]{"Advanced"});
        parameterModeBox.setSelectedItem("Advanced");

        JLabel requiredNote = new JLabel("* Required field");
        requiredNote.setFont(new Font("Serif", Font.ITALIC, 12));
        requiredNote.setForeground(new Color(150, 0, 0));
        headingPanel.add(requiredNote, BorderLayout.EAST);
        addWide(headingPanel, 0);

        if (SHAPIRO_WILK.equals(testName)) {
            createShapiroControls();
        } else if (KOLMOGOROV_SMIRNOV.equals(testName)) {
            createKolmogorovSmirnovControls();
        } else if (ONE_SAMPLE_T.equals(testName)) {
            createOneSampleTControls();
        } else if (PAIRED_T_TEST.equals(testName)) {
            createTTestControls(true);
        } else if (INDEPENDENT_T_TEST.equals(testName)
                || POOLED_T_TEST.equals(testName)) {
            createTTestControls(false);
        } else if (MANN_WHITNEY.equals(testName)) {
            createTwoSampleControls(false);
        } else if (WILCOXON_PAIRED.equals(testName)) {
            createTwoSampleControls(true);
        } else if (PEARSON.equals(testName)
                || SPEARMAN.equals(testName)
                || KENDALL.equals(testName)) {
            createCorrelationControls();
        } else if (ONE_WAY_ANOVA.equals(testName)
                || WELCH_ANOVA.equals(testName)
                || KRUSKAL_WALLIS.equals(testName)) {
            createGroupedControls();
        } else if (CHI_SQUARE.equals(testName)) {
            createChiSquareControls();
        } else if (FISHER_EXACT.equals(testName)) {
            createFisherControls();
        } else if (SIMPLE_REGRESSION.equals(testName)) {
            createSimpleRegressionControls();
        } else if (MULTIPLE_REGRESSION.equals(testName)) {
            createMultipleRegressionControls();
        } else {
            throw new IllegalArgumentException(
                    "Unsupported statistical test: " + testName
            );
        }

        selectRecommendedColumns();

        parameterHelpArea = new JTextArea(4, 70);
        parameterHelpArea.setEditable(false);
        parameterHelpArea.setLineWrap(true);
        parameterHelpArea.setWrapStyleWord(true);
        parameterHelpArea.setFont(LABEL_FONT);
        parameterHelpArea.setBackground(new Color(248, 248, 248));
        parameterHelpArea.setBorder(
                BorderFactory.createTitledBorder("Parameter help")
        );
        parameterHelpArea.setText(
                "All supported parameters are shown. Fields marked with * are "
                        + "required. Move the pointer over a parameter label or "
                        + "control to see what it means."
        );
        addWide(parameterHelpArea, 10);

        runButton = new JButton("Run Test");
        runButton.setFont(CONTROL_FONT);
        runButton.setPreferredSize(new Dimension(180, 31));
        runButton.addActionListener(event -> runTest());

        JButton closeButton = new JButton("Close");
        closeButton.setFont(CONTROL_FONT);
        closeButton.setPreferredSize(new Dimension(140, 31));
        closeButton.addActionListener(event -> dialog.dispose());

        /*
         * Statistical-test defaults are already shown directly in the input
         * fields. A separate Recommended Settings button duplicated those
         * values, so the test dialogs now keep only the two useful actions.
         */
        JPanel buttonPanel = new JPanel(new java.awt.GridLayout(1, 2, 12, 8));
        buttonPanel.setOpaque(false);
        buttonPanel.add(runButton);
        buttonPanel.add(closeButton);
        addWide(buttonPanel, 11);

        installDynamicListeners();
        updateParameterMode();
        updateDynamicControls();

        JScrollPane scrollPane = new JScrollPane(panel);
        scrollPane.setPreferredSize(new Dimension(1000, 680));

        dialog.add(scrollPane);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(900, 620));
        dialog.setSize(1040, 740);
        dialog.setLocationRelativeTo(owner);

        if (showDialog) {
            dialog.setVisible(true);
        }
    }

    /*
     * Chooses valid starting columns when two different variables are
     * required. The user can still change every selection before running.
     */
    private void selectRecommendedColumns() {
        /*
         * For grouped tests, avoid selecting an identifier column in which
         * every observation has a different label. Such a column leaves no
         * residual degrees of freedom for ANOVA. A repeated grouping column
         * is selected when one is available; the user can still change it.
         */
        if (groupColumnBox != null) {
            for (int index = 0; index < groupColumnBox.getItemCount(); index++) {
                String column = groupColumnBox.getItemAt(index);
                int complete = columnInspector.nonMissingValueCount(column);
                int groups = columnInspector.uniqueValueCount(column);
                if (groups >= 2 && groups < complete) {
                    groupColumnBox.setSelectedIndex(index);
                    break;
                }
            }
        }

        if (firstColumnBox != null && secondColumnBox != null
                && firstColumnBox.getItemCount() > 1
                && selected(firstColumnBox).equals(selected(secondColumnBox))) {
            secondColumnBox.setSelectedIndex(1);
        }

        if (responseColumnBox != null && firstColumnBox != null
                && firstColumnBox.getItemCount() > 1
                && selected(responseColumnBox).equals(selected(firstColumnBox))) {
            firstColumnBox.setSelectedIndex(1);
        }

        if (predictorList != null && predictorList.getModel().getSize() > 0) {
            int selectedIndex = 0;
            if (responseColumnBox != null
                    && predictorList.getModel().getSize() > 1
                    && selected(responseColumnBox).equals(
                            predictorList.getModel().getElementAt(0)
                    )) {
                selectedIndex = 1;
            }
            predictorList.setSelectedIndex(selectedIndex);
        }
    }


    private void createShapiroControls() {
        firstColumnBox = combo(numericColumns);
        addPair(requiredLabel("Numeric column"), firstColumnBox,
                new JLabel(""), new JLabel(""), 1);

        JLabel note = new JLabel(
                "R's Shapiro-Wilk test accepts between 3 and 5000 complete numeric observations."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWide(note, 2);
    }

    /*
     * Two-sample Kolmogorov-Smirnov test.  It compares the complete numeric
     * observations in two columns without imputing missing values.
     */
    private void createKolmogorovSmirnovControls() {
        firstColumnBox = combo(numericColumns);
        secondColumnBox = combo(numericColumns);
        alternativeBox = alternativeCombo();
        exactBox = combo(new String[]{"Automatic", "TRUE", "FALSE"});

        addPair(requiredLabel("First numeric column"), firstColumnBox,
                requiredLabel("Second numeric column"), secondColumnBox, 1);
        addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                label("Exact p-value"), exactBox, 2);

        JLabel note = new JLabel(
                "H0: the two complete numeric samples come from the same continuous distribution."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWide(note, 3);
    }

    private void createOneSampleTControls() {
        firstColumnBox = combo(numericColumns);
        hypothesizedValueText = text("0", 10);
        alternativeBox = alternativeCombo();
        confidenceLevelText = text("0.95", 10);

        addPair(requiredLabel("Numeric column"), firstColumnBox,
                label("Hypothesized mean"), hypothesizedValueText, 1);
        addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                label("Confidence level"), confidenceLevelText, 2);
    }

    /*
     * Builds a uniform two-column panel for paired and independent t-tests.
     * The older TTest class is retained unchanged; this panel uses the same
     * base-R t.test calculation through the newer statistical-test pipeline.
     */
    private void createTTestControls(boolean paired) {
        firstColumnBox = combo(numericColumns);
        secondColumnBox = combo(numericColumns);
        alternativeBox = alternativeCombo();
        hypothesizedValueText = text("0", 10);
        confidenceLevelText = text("0.95", 10);

        addPair(
                requiredLabel(paired
                        ? "First paired column"
                        : "First sample column"),
                firstColumnBox,
                requiredLabel(paired
                        ? "Second paired column"
                        : "Second sample column"),
                secondColumnBox,
                1
        );

        addAdvancedPair(
                label("Alternative hypothesis"),
                alternativeBox,
                label("Null mean difference"),
                hypothesizedValueText,
                2
        );

        addAdvancedPair(
                label("Confidence level"),
                confidenceLevelText,
                new JLabel(""),
                new JLabel(""),
                3
        );

        JLabel note = new JLabel(
                paired
                        ? "Paired difference is calculated as: first column - second column."
                        : (POOLED_T_TEST.equals(testName)
                        ? "The samples are independent and are assumed to have equal population variances."
                        : "The samples are independent; Welch's unequal-variance correction is used.")
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWide(note, 4);
    }

    private void createTwoSampleControls(boolean paired) {
        firstColumnBox = combo(numericColumns);
        secondColumnBox = combo(numericColumns);
        alternativeBox = alternativeCombo();
        exactBox = combo(new String[]{"Automatic", "TRUE", "FALSE"});
        confidenceIntervalCheck = check("Return confidence interval", true);
        confidenceLevelText = text("0.95", 10);
        continuityCorrectionCheck = check("Continuity correction", true);
        hypothesizedValueText = text("0", 10);

        addPair(label(paired ? "First paired column" : "First sample column"),
                firstColumnBox,
                label(paired ? "Second paired column" : "Second sample column"),
                secondColumnBox,
                1);
        addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                label("Exact p-value"), exactBox, 2);
        addAdvancedPair(confidenceIntervalCheck, new JLabel(""),
                label("Confidence level"), confidenceLevelText, 3);
        addAdvancedPair(continuityCorrectionCheck, new JLabel(""),
                label("Null location difference"), hypothesizedValueText, 4);
    }

    private void createCorrelationControls() {
        firstColumnBox = combo(numericColumns);
        secondColumnBox = combo(numericColumns);
        alternativeBox = alternativeCombo();

        addPair(requiredLabel("First numeric column"), firstColumnBox,
                requiredLabel("Second numeric column"), secondColumnBox, 1);

        if (PEARSON.equals(testName)) {
            confidenceLevelText = text("0.95", 10);
            addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                    label("Confidence level"), confidenceLevelText, 2);
        } else {
            exactBox = combo(new String[]{"Automatic", "TRUE", "FALSE"});
            addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                    label("Exact p-value"), exactBox, 2);
        }
    }

    /*
     * Overall group tests only.  Post-hoc controls were removed as requested;
     * the result therefore reports the global ANOVA or Kruskal-Wallis test.
     */
    private void createGroupedControls() {
        responseColumnBox = combo(numericColumns);
        groupColumnBox = combo(categoricalColumns);

        addPair(requiredLabel("Numeric response column"), responseColumnBox,
                requiredLabel("Grouping column"), groupColumnBox, 1);

        JLabel note = new JLabel(
                "This panel reports whether an overall group difference is present."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWide(note, 2);
    }

    private void createChiSquareControls() {
        firstColumnBox = combo(categoricalColumns);
        secondColumnBox = combo(categoricalColumns);
        continuityCorrectionCheck = check("Yates continuity correction", true);
        simulatePValueCheck = check("Simulate p-value", false);
        simulationsText = text("2000", 10);

        addPair(requiredLabel("First categorical column"), firstColumnBox,
                requiredLabel("Second categorical column"), secondColumnBox, 1);
        addAdvancedPair(continuityCorrectionCheck, new JLabel(""),
                simulatePValueCheck, new JLabel(""), 2);
        addAdvancedPair(label("Simulation replicates"), simulationsText,
                new JLabel(""), new JLabel(""), 3);
    }

    private void createFisherControls() {
        firstColumnBox = combo(categoricalColumns);
        secondColumnBox = combo(categoricalColumns);
        alternativeBox = alternativeCombo();
        simulatePValueCheck = check("Simulate p-value", false);
        simulationsText = text("2000", 10);
        workspaceText = text("200000", 10);

        addPair(requiredLabel("First categorical column"), firstColumnBox,
                requiredLabel("Second categorical column"), secondColumnBox, 1);
        addAdvancedPair(label("Alternative hypothesis"), alternativeBox,
                simulatePValueCheck, new JLabel(""), 2);
        addAdvancedPair(label("Simulation replicates"), simulationsText,
                label("R workspace"), workspaceText, 3);
    }

    private void createSimpleRegressionControls() {
        responseColumnBox = combo(numericColumns);
        firstColumnBox = combo(numericColumns);
        confidenceLevelText = text("0.95", 10);
        interceptCheck = check("Include intercept", true);

        addPair(requiredLabel("Numeric response column"), responseColumnBox,
                requiredLabel("Numeric predictor column"), firstColumnBox, 1);
        addAdvancedPair(label("Confidence level"), confidenceLevelText,
                interceptCheck, new JLabel(""), 2);
    }

    private void createMultipleRegressionControls() {
        responseColumnBox = combo(numericColumns);
        predictorList = new JList<String>(numericColumns);
        predictorList.setSelectionMode(
                ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
        );
        predictorList.setVisibleRowCount(7);
        predictorList.setFont(CONTROL_FONT);
        confidenceLevelText = text("0.95", 10);
        interceptCheck = check("Include intercept", true);

        addPair(requiredLabel("Numeric response column"), responseColumnBox,
                requiredLabel("Predictor columns"), new JScrollPane(predictorList), 1);
        addAdvancedPair(label("Confidence level"), confidenceLevelText,
                interceptCheck, new JLabel(""), 2);
    }

    private void runTest() {

        try {
            if (SIMPLE_REGRESSION.equals(testName)
                    || MULTIPLE_REGRESSION.equals(testName)) {
                Files.deleteIfExists(regressionImageFile);
                Files.deleteIfExists(regressionPdfFile);
            }

            String script = buildScript();
            writeDataFile();
            Files.createDirectories(rDirectory);
            Files.writeString(scriptFile, script, StandardCharsets.UTF_8);

            runButton.setEnabled(false);
            runButton.setText("Running...");

            SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
                @Override
                protected String doInBackground() throws Exception {
                    return executeRScript();
                }

                @Override
                protected void done() {
                    runButton.setEnabled(true);
                    runButton.setText("Run Test");

                    try {
                        showReport(get());
                    } catch (InterruptedException exception) {
                        Thread.currentThread().interrupt();
                        showError("The statistical test was interrupted.");
                    } catch (ExecutionException exception) {
                        Throwable cause = exception.getCause();
                        showError(
                                cause == null
                                        ? exception.getMessage()
                                        : cause.getMessage()
                        );
                    }
                }
            };

            worker.execute();

        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        } catch (IOException exception) {
            showError(
                    "The statistical test files could not be created.\n"
                            + exception.getMessage()
            );
        }
    }

    private String buildScript() {

        StringBuilder script = new StringBuilder();
        script.append("options(warn=1)\n")
                .append("data <- read.csv(")
                .append(rQuote(toRPath(dataFile)))
                .append(", check.names=FALSE, stringsAsFactors=FALSE, ")
                .append("na.strings=c('', 'NA', 'N/A', 'NaN', 'null', 'NULL'))\n")
                .append("stattool_marker <- function(key, value) { cat('STATTOOL_', key, '=', paste(value, collapse=';'), '\\n', sep='') }\n")
                .append("stattool_marker('TEST', ")
                .append(rQuote(testName))
                .append(")\n")
                .append("cat('STATTOOL TEST: ")
                .append(escapeForSingleQuotedR(testName))
                .append("\\n')\n")
                .append("cat('========================================\\n')\n");

        appendHypothesisMarkers(script);

        if (SHAPIRO_WILK.equals(testName)) {
            buildShapiroScript(script);
        } else if (KOLMOGOROV_SMIRNOV.equals(testName)) {
            buildKolmogorovSmirnovScript(script);
        } else if (ONE_SAMPLE_T.equals(testName)) {
            buildOneSampleTScript(script);
        } else if (PAIRED_T_TEST.equals(testName)) {
            buildPairedTTestScript(script);
        } else if (INDEPENDENT_T_TEST.equals(testName)) {
            buildIndependentTTestScript(script);
        } else if (POOLED_T_TEST.equals(testName)) {
            buildPooledTTestScript(script);
        } else if (MANN_WHITNEY.equals(testName)) {
            buildMannWhitneyScript(script);
        } else if (WILCOXON_PAIRED.equals(testName)) {
            buildWilcoxonPairedScript(script);
        } else if (PEARSON.equals(testName)
                || SPEARMAN.equals(testName)
                || KENDALL.equals(testName)) {
            buildCorrelationScript(script);
        } else if (ONE_WAY_ANOVA.equals(testName)) {
            buildOneWayAnovaScript(script);
        } else if (WELCH_ANOVA.equals(testName)) {
            buildWelchAnovaScript(script);
        } else if (KRUSKAL_WALLIS.equals(testName)) {
            buildKruskalWallisScript(script);
        } else if (CHI_SQUARE.equals(testName)) {
            buildChiSquareScript(script);
        } else if (FISHER_EXACT.equals(testName)) {
            buildFisherScript(script);
        } else if (SIMPLE_REGRESSION.equals(testName)) {
            buildSimpleRegressionScript(script);
        } else if (MULTIPLE_REGRESSION.equals(testName)) {
            buildMultipleRegressionScript(script);
        }

        return script.toString();
    }

    /*
     * Prints the null and alternative hypotheses in machine-readable form.
     * The result window uses these markers to explain the decision without
     * changing the underlying R test.
     */
    private void appendHypothesisMarkers(StringBuilder script) {
        String h0;
        String ha;
        String selectedAlternative = alternative();

        if (SHAPIRO_WILK.equals(testName)) {
            h0 = "The selected variable follows a normal distribution.";
            ha = "The selected variable does not follow a normal distribution.";
        } else if (KOLMOGOROV_SMIRNOV.equals(testName)) {
            h0 = "The two samples come from the same continuous distribution.";
            ha = directionalDistributionStatement(selectedAlternative);
        } else if (ONE_SAMPLE_T.equals(testName)) {
            double mu = finiteDouble(
                    hypothesizedValueText.getText(),
                    "Hypothesized mean"
            );
            h0 = "The population mean equals " + number(mu) + ".";
            ha = directionalStatement(
                    "population mean",
                    number(mu),
                    selectedAlternative
            );
            script.append("stattool_marker('NULL_VALUE', ")
                    .append(number(mu)).append(")\n");
        } else if (PAIRED_T_TEST.equals(testName)) {
            double mu = finiteDouble(
                    hypothesizedValueText.getText(),
                    "Null mean difference"
            );
            h0 = "The population mean paired difference equals "
                    + number(mu) + ".";
            ha = directionalStatement(
                    "population mean paired difference",
                    number(mu),
                    selectedAlternative
            );
            script.append("stattool_marker('NULL_VALUE', ")
                    .append(number(mu)).append(")\n");
        } else if (INDEPENDENT_T_TEST.equals(testName)
                || POOLED_T_TEST.equals(testName)) {
            double mu = finiteDouble(
                    hypothesizedValueText.getText(),
                    "Null mean difference"
            );
            h0 = "The population mean difference (first sample - second sample) equals "
                    + number(mu) + ".";
            ha = directionalStatement(
                    "population mean difference (first sample - second sample)",
                    number(mu),
                    selectedAlternative
            );
            script.append("stattool_marker('NULL_VALUE', ")
                    .append(number(mu)).append(")\n");
        } else if (MANN_WHITNEY.equals(testName)
                || WILCOXON_PAIRED.equals(testName)) {
            double mu = finiteDouble(
                    hypothesizedValueText.getText(),
                    "Null location difference"
            );
            h0 = "The population location difference equals "
                    + number(mu) + ".";
            ha = directionalStatement(
                    "population location difference",
                    number(mu),
                    selectedAlternative
            );
            script.append("stattool_marker('NULL_VALUE', ")
                    .append(number(mu)).append(")\n");
        } else if (PEARSON.equals(testName)
                || SPEARMAN.equals(testName)
                || KENDALL.equals(testName)) {
            h0 = "The population correlation equals 0.";
            ha = directionalStatement(
                    "population correlation",
                    "0",
                    selectedAlternative
            );
            script.append("stattool_marker('NULL_VALUE', 0)\n");
        } else if (ONE_WAY_ANOVA.equals(testName)
                || WELCH_ANOVA.equals(testName)) {
            h0 = "All population group means are equal.";
            ha = "At least one population group mean is different.";
        } else if (KRUSKAL_WALLIS.equals(testName)) {
            h0 = "The compared groups have the same distribution.";
            ha = "At least one compared group has a different distribution.";
        } else if (CHI_SQUARE.equals(testName)
                || FISHER_EXACT.equals(testName)) {
            h0 = "The two categorical variables are independent.";
            ha = "The two categorical variables are associated.";
            if (FISHER_EXACT.equals(testName)) {
                script.append("stattool_marker('NULL_VALUE', 1)\n");
            }
        } else {
            h0 = "All regression slope coefficients equal 0.";
            ha = "At least one regression slope coefficient is not 0.";
        }

        double alpha = 0.05;
        if (confidenceLevelText != null) {
            alpha = 1.0 - confidenceLevel();
        }

        script.append("stattool_marker('H0', ")
                .append(rQuote(h0)).append(")\n")
                .append("stattool_marker('HA', ")
                .append(rQuote(ha)).append(")\n")
                .append("stattool_marker('ALPHA', ")
                .append(number(alpha)).append(")\n");
    }

    private String directionalStatement(
            String quantity,
            String nullValue,
            String selectedAlternative
    ) {
        if ("less".equals(selectedAlternative)) {
            return "The " + quantity + " is less than " + nullValue + ".";
        }
        if ("greater".equals(selectedAlternative)) {
            return "The " + quantity + " is greater than " + nullValue + ".";
        }
        return "The " + quantity + " is different from " + nullValue + ".";
    }

    private String directionalDistributionStatement(
            String selectedAlternative
    ) {
        if ("less".equals(selectedAlternative)) {
            return "The first sample distribution tends to be shifted to larger values than the second sample distribution.";
        }
        if ("greater".equals(selectedAlternative)) {
            return "The first sample distribution tends to be shifted to smaller values than the second sample distribution.";
        }
        return "The two sample distributions are different.";
    }

    private void buildShapiroScript(StringBuilder script) {
        String column = selected(firstColumnBox);
        script.append(numericVector("x", column))
                .append("if (length(x) < 3 || length(x) > 5000) stop('Shapiro-Wilk test requires 3 to 5000 complete numeric observations.')\n")
                .append("cat('Column: ").append(escapeForSingleQuotedR(column)).append("\\n')\n")
                .append("cat('Complete observations: ', length(x), '\\n\\n', sep='')\n")
                .append("test <- shapiro.test(x)\n")
                .append("print(test)\n")
                .append("stattool_marker('N', length(x))\n")
                .append("stattool_marker('STATISTIC_NAME', 'W')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n");
    }

    private void buildKolmogorovSmirnovScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "numeric columns");

        script.append(numericVector("x", first))
                .append(numericVector("y", second))
                .append("if (length(x) < 2 || length(y) < 2) stop('Each sample requires at least two complete numeric observations.')\n")
                .append("test <- ks.test(x, y, alternative=")
                .append(rQuote(alternative()))
                .append(", exact=").append(exactValue()).append(")\n")
                .append("cat('First column: ").append(escapeForSingleQuotedR(first)).append("\\n')\n")
                .append("cat('Second column: ").append(escapeForSingleQuotedR(second)).append("\\n')\n")
                .append("cat('Sample sizes: ', length(x), ' and ', length(y), '\\n\\n', sep='')\n")
                .append("print(test)\n")
                .append("stattool_marker('N1', length(x))\n")
                .append("stattool_marker('N2', length(y))\n")
                .append("stattool_marker('STATISTIC_NAME', 'D')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n");
    }

    private void buildOneSampleTScript(StringBuilder script) {
        String column = selected(firstColumnBox);
        double mu = finiteDouble(hypothesizedValueText.getText(), "Hypothesized mean");
        double confidence = confidenceLevel();

        script.append(numericVector("x", column))
                .append("if (length(x) < 2) stop('At least two numeric observations are required.')\n")
                .append("test <- t.test(x, mu=").append(number(mu))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", conf.level=").append(number(confidence)).append(")\n")
                .append("print(test)\n")
                .append("effect <- if (sd(x) == 0) NA_real_ else (mean(x)-")
                .append(number(mu)).append(")/sd(x)\n")
                .append("cat('\\nComplete observations: ', length(x), '\\n', sep='')\n")
                .append("cat(\"Cohen's d: \", effect, '\\n', sep='')\n")
                .append("stattool_marker('N', length(x))\n")
                .append("stattool_marker('STATISTIC_NAME', 't')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF', unname(test$parameter))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('ESTIMATE_NAME', 'Sample mean')\n")
                .append("stattool_marker('ESTIMATE', unname(test$estimate))\n")
                .append("stattool_marker('CI_LOW', test$conf.int[1])\n")
                .append("stattool_marker('CI_HIGH', test$conf.int[2])\n")
                .append("stattool_marker('EFFECT_NAME', \"Cohen's d\")\n")
                .append("stattool_marker('EFFECT', effect)\n");
    }

    /*
     * Paired t-test. Complete rows are retained pairwise so the matching
     * between the first and second measurement is never broken.
     */
    private void buildPairedTTestScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "paired columns");

        double mu = finiteDouble(
                hypothesizedValueText.getText(),
                "Null mean difference"
        );
        double confidence = confidenceLevel();

        script.append(pairedData(first, second))
                .append("if (length(x) < 2) stop('At least two complete numeric pairs are required.')\n")
                .append("paired_difference <- x-y\n")
                .append("if (!is.finite(sd(paired_difference)) || sd(paired_difference) == 0) stop('The paired differences must contain variation.')\n")
                .append("test <- t.test(x, y, paired=TRUE, mu=")
                .append(number(mu))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", conf.level=").append(number(confidence)).append(")\n")
                .append("effect <- (mean(paired_difference)-")
                .append(number(mu)).append(")/sd(paired_difference)\n")
                .append("cat('Difference definition: first column - second column\\n')\n")
                .append("cat('First column: ").append(escapeForSingleQuotedR(first)).append("\\n')\n")
                .append("cat('Second column: ").append(escapeForSingleQuotedR(second)).append("\\n')\n")
                .append("cat('Complete pairs: ', length(x), '\\n\\n', sep='')\n")
                .append("print(test)\n")
                .append("cat('\\nFirst-column mean: ', mean(x), '\\n', sep='')\n")
                .append("cat('Second-column mean: ', mean(y), '\\n', sep='')\n")
                .append("cat('Mean paired difference: ', mean(paired_difference), '\\n', sep='')\n")
                .append("cat('SD of paired differences: ', sd(paired_difference), '\\n', sep='')\n")
                .append("cat(\"Cohen's dz: \", effect, '\\n', sep='')\n")
                .append("stattool_marker('N', length(x))\n")
                .append("stattool_marker('FIRST_MEAN', mean(x))\n")
                .append("stattool_marker('SECOND_MEAN', mean(y))\n")
                .append("stattool_marker('MEAN_DIFFERENCE', mean(paired_difference))\n")
                .append("stattool_marker('DIFFERENCE_SD', sd(paired_difference))\n")
                .append("stattool_marker('STATISTIC_NAME', 't')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF', unname(test$parameter))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('CI_LOW', test$conf.int[1])\n")
                .append("stattool_marker('CI_HIGH', test$conf.int[2])\n")
                .append("stattool_marker('EFFECT_NAME', \"Cohen's dz\")\n")
                .append("stattool_marker('EFFECT', effect)\n");
    }

    /*
     * Independent two-sample Welch t-test. Missing values are removed from
     * each independent sample separately and equal variances are not assumed.
     */
    private void buildIndependentTTestScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "sample columns");

        double mu = finiteDouble(
                hypothesizedValueText.getText(),
                "Null mean difference"
        );
        double confidence = confidenceLevel();

        script.append(numericVector("x", first))
                .append(numericVector("y", second))
                .append("if (length(x) < 2 || length(y) < 2) stop('Each independent sample requires at least two numeric observations.')\n")
                .append("if (sd(x) == 0 && sd(y) == 0) stop('At least one independent sample must contain variation.')\n")
                .append("test <- t.test(x, y, paired=FALSE, var.equal=FALSE, mu=")
                .append(number(mu))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", conf.level=").append(number(confidence)).append(")\n")
                .append("pooled_sd <- sqrt(((length(x)-1)*var(x)+(length(y)-1)*var(y))/(length(x)+length(y)-2))\n")
                .append("cohen_d <- if (!is.finite(pooled_sd) || pooled_sd == 0) NA_real_ else ((mean(x)-mean(y))-")
                .append(number(mu)).append(")/pooled_sd\n")
                .append("hedges_correction <- 1-(3/(4*(length(x)+length(y))-9))\n")
                .append("hedges_g <- hedges_correction*cohen_d\n")
                .append("cat('Independent samples; Welch unequal-variance correction\\n')\n")
                .append("cat('First column: ").append(escapeForSingleQuotedR(first)).append("\\n')\n")
                .append("cat('Second column: ").append(escapeForSingleQuotedR(second)).append("\\n')\n")
                .append("cat('Sample sizes: ', length(x), ' and ', length(y), '\\n\\n', sep='')\n")
                .append("print(test)\n")
                .append("cat('\\nFirst-sample mean: ', mean(x), '\\n', sep='')\n")
                .append("cat('Second-sample mean: ', mean(y), '\\n', sep='')\n")
                .append("cat('Observed mean difference: ', mean(x)-mean(y), '\\n', sep='')\n")
                .append("cat(\"Hedges' g: \", hedges_g, '\\n', sep='')\n")
                .append("stattool_marker('N1', length(x))\n")
                .append("stattool_marker('N2', length(y))\n")
                .append("stattool_marker('FIRST_MEAN', mean(x))\n")
                .append("stattool_marker('SECOND_MEAN', mean(y))\n")
                .append("stattool_marker('MEAN_DIFFERENCE', mean(x)-mean(y))\n")
                .append("stattool_marker('STATISTIC_NAME', 't')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF', unname(test$parameter))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('CI_LOW', test$conf.int[1])\n")
                .append("stattool_marker('CI_HIGH', test$conf.int[2])\n")
                .append("stattool_marker('EFFECT_NAME', \"Hedges' g\")\n")
                .append("stattool_marker('EFFECT', hedges_g)\n");
    }

    /*
     * Independent two-sample t-test with a pooled variance estimate.  This
     * method assumes equal population variances and therefore uses
     * var.equal=TRUE in R's t.test function.
     */
    private void buildPooledTTestScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "sample columns");

        double mu = finiteDouble(
                hypothesizedValueText.getText(),
                "Null mean difference"
        );
        double confidence = confidenceLevel();

        script.append(numericVector("x", first))
                .append(numericVector("y", second))
                .append("if (length(x) < 2 || length(y) < 2) stop('Each independent sample requires at least two numeric observations.')\n")
                .append("if (sd(x) == 0 && sd(y) == 0) stop('At least one independent sample must contain variation.')\n")
                .append("test <- t.test(x, y, paired=FALSE, var.equal=TRUE, mu=")
                .append(number(mu))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", conf.level=").append(number(confidence)).append(")\n")
                .append("pooled_sd <- sqrt(((length(x)-1)*var(x)+(length(y)-1)*var(y))/(length(x)+length(y)-2))\n")
                .append("cohen_d <- if (!is.finite(pooled_sd) || pooled_sd == 0) NA_real_ else ((mean(x)-mean(y))-")
                .append(number(mu)).append(")/pooled_sd\n")
                .append("hedges_correction <- 1-(3/(4*(length(x)+length(y))-9))\n")
                .append("hedges_g <- hedges_correction*cohen_d\n")
                .append("cat('Independent samples; pooled equal-variance t-test\\n')\n")
                .append("cat('First column: ").append(escapeForSingleQuotedR(first)).append("\\n')\n")
                .append("cat('Second column: ").append(escapeForSingleQuotedR(second)).append("\\n')\n")
                .append("cat('Sample sizes: ', length(x), ' and ', length(y), '\\n\\n', sep='')\n")
                .append("print(test)\n")
                .append("cat('\\nFirst-sample mean: ', mean(x), '\\n', sep='')\n")
                .append("cat('Second-sample mean: ', mean(y), '\\n', sep='')\n")
                .append("cat('Observed mean difference: ', mean(x)-mean(y), '\\n', sep='')\n")
                .append("cat(\"Hedges' g: \", hedges_g, '\\n', sep='')\n")
                .append("stattool_marker('N1', length(x))\n")
                .append("stattool_marker('N2', length(y))\n")
                .append("stattool_marker('FIRST_MEAN', mean(x))\n")
                .append("stattool_marker('SECOND_MEAN', mean(y))\n")
                .append("stattool_marker('MEAN_DIFFERENCE', mean(x)-mean(y))\n")
                .append("stattool_marker('STATISTIC_NAME', 't')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF', unname(test$parameter))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('CI_LOW', test$conf.int[1])\n")
                .append("stattool_marker('CI_HIGH', test$conf.int[2])\n")
                .append("stattool_marker('EFFECT_NAME', \"Hedges' g\")\n")
                .append("stattool_marker('EFFECT', hedges_g)\n");
    }

    private void buildMannWhitneyScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "sample columns");
        double confidence = confidenceLevel();

        script.append(numericVector("x", first))
                .append(numericVector("y", second))
                .append("if (length(x) < 1 || length(y) < 1) stop('Both samples require numeric observations.')\n")
                .append("test <- wilcox.test(x, y, paired=FALSE, mu=")
                .append(number(finiteDouble(hypothesizedValueText.getText(), "Null location difference")))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", exact=").append(exactValue())
                .append(", conf.int=").append(confidenceIntervalCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", conf.level=").append(number(confidence))
                .append(", correct=").append(continuityCorrectionCheck.isSelected() ? "TRUE" : "FALSE")
                .append(")\n")
                .append("print(test)\n")
                .append("U <- unname(test$statistic)\n")
                .append("rank_biserial <- 2*U/(length(x)*length(y)) - 1\n")
                .append("cat('\\nSample sizes: ', length(x), ' and ', length(y), '\\n', sep='')\n")
                .append("cat('Mann-Whitney U: ', U, '\\n', sep='')\n")
                .append("cat('Rank-biserial correlation: ', rank_biserial, '\\n', sep='')\n")
                .append("stattool_marker('N1', length(x))\n")
                .append("stattool_marker('N2', length(y))\n")
                .append("stattool_marker('STATISTIC_NAME', names(test$statistic))\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("if (!is.null(test$conf.int)) { stattool_marker('CI_LOW', test$conf.int[1]); stattool_marker('CI_HIGH', test$conf.int[2]) }\n")
                .append("stattool_marker('EFFECT_NAME', 'Rank-biserial correlation')\n")
                .append("stattool_marker('EFFECT', rank_biserial)\n");
    }

    private void buildWilcoxonPairedScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "paired columns");
        double confidence = confidenceLevel();
        double mu = finiteDouble(hypothesizedValueText.getText(), "Null location difference");

        script.append(pairedData(first, second))
                .append("if (length(x) < 1) stop('At least one complete numeric pair is required.')\n")
                .append("test <- wilcox.test(x, y, paired=TRUE, mu=")
                .append(number(mu))
                .append(", alternative=").append(rQuote(alternative()))
                .append(", exact=").append(exactValue())
                .append(", conf.int=").append(confidenceIntervalCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", conf.level=").append(number(confidence))
                .append(", correct=").append(continuityCorrectionCheck.isSelected() ? "TRUE" : "FALSE")
                .append(")\n")
                .append("print(test)\n")
                .append("difference <- x-y-").append(number(mu)).append("\n")
                .append("difference <- difference[difference != 0]\n")
                .append("if (length(difference) > 0) {\n")
                .append("  ranks <- rank(abs(difference))\n")
                .append("  wplus <- sum(ranks[difference > 0])\n")
                .append("  wminus <- sum(ranks[difference < 0])\n")
                .append("  rank_biserial <- (wplus-wminus)/(wplus+wminus)\n")
                .append("} else rank_biserial <- NA_real_\n")
                .append("cat('\\nComplete pairs: ', length(x), '\\n', sep='')\n")
                .append("cat('Matched-pairs rank-biserial correlation: ', rank_biserial, '\\n', sep='')\n")
                .append("stattool_marker('N', length(x))\n")
                .append("stattool_marker('STATISTIC_NAME', names(test$statistic))\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("if (!is.null(test$conf.int)) { stattool_marker('CI_LOW', test$conf.int[1]); stattool_marker('CI_HIGH', test$conf.int[2]) }\n")
                .append("stattool_marker('EFFECT_NAME', 'Matched-pairs rank-biserial correlation')\n")
                .append("stattool_marker('EFFECT', rank_biserial)\n");
    }

    private void buildCorrelationScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "correlation columns");

        String method;
        String coefficientName;
        if (PEARSON.equals(testName)) {
            method = "pearson";
            coefficientName = "Pearson r";
        } else if (SPEARMAN.equals(testName)) {
            method = "spearman";
            coefficientName = "Spearman rho";
        } else {
            method = "kendall";
            coefficientName = "Kendall tau";
        }

        script.append(pairedData(first, second))
                .append("if (length(x) < 3) stop('At least three complete numeric pairs are required.')\n")
                .append("test <- cor.test(x, y, method=").append(rQuote(method))
                .append(", alternative=").append(rQuote(alternative()));

        if (PEARSON.equals(testName)) {
            script.append(", conf.level=")
                    .append(number(confidenceLevel()));
        } else {
            script.append(", exact=").append(exactValue());
        }

        script.append(")\n")
                .append("print(test)\n")
                .append("cat('\\nComplete pairs: ', length(x), '\\n', sep='')\n")
                .append("stattool_marker('N', length(x))\n")
                .append("stattool_marker('STATISTIC_NAME', names(test$statistic))\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('CORRELATION_NAME', ")
                .append(rQuote(coefficientName)).append(")\n")
                .append("stattool_marker('CORRELATION_COEFFICIENT', unname(test$estimate))\n")
                .append("if (!is.null(test$conf.int)) { stattool_marker('CI_LOW', test$conf.int[1]); stattool_marker('CI_HIGH', test$conf.int[2]) }\n");
    }

    private void buildOneWayAnovaScript(StringBuilder script) {
        String response = selected(responseColumnBox);
        String group = selected(groupColumnBox);
        requireDifferent(response, group, "response and grouping columns");

        script.append(groupedData(response, group))
                .append("if (nlevels(test_data$group) < 2) stop('At least two groups are required.')\n")
                .append("if (nrow(test_data) <= nlevels(test_data$group)) stop('One-way ANOVA cannot be calculated because there is no within-group residual variation. Choose a grouping column with repeated group labels.')\n")
                .append("fit <- aov(response ~ group, data=test_data)\n")
                .append("anova_table <- anova(fit)\n")
                .append("print(anova_table)\n")
                .append("numerator_df <- unname(anova_table[1,'Df'])\n")
                .append("denominator_df <- df.residual(fit)\n")
                .append("f_value <- unname(anova_table[1,'F value'])\n")
                .append("p_value <- unname(anova_table[1,'Pr(>F)'])\n")
                .append("if (!is.finite(f_value) || !is.finite(p_value) || denominator_df <= 0) stop('One-way ANOVA could not estimate a valid F statistic. Check that the grouping column contains repeated groups and that the response varies within groups.')\n")
                .append("eta_squared <- anova_table[1,'Sum Sq']/sum(anova_table[,'Sum Sq'], na.rm=TRUE)\n")
                .append("cat('\\nEta-squared: ', eta_squared, '\\n', sep='')\n")
                .append("cat('Groups: ', nlevels(test_data$group), '; observations: ', nrow(test_data), '\\n', sep='')\n")
                .append("stattool_marker('N', nrow(test_data))\n")
                .append("stattool_marker('GROUPS', nlevels(test_data$group))\n")
                .append("stattool_marker('STATISTIC_NAME', 'F')\n")
                .append("stattool_marker('STATISTIC', f_value)\n")
                .append("stattool_marker('DF1', numerator_df)\n")
                .append("stattool_marker('DF2', denominator_df)\n")
                .append("stattool_marker('PVALUE', p_value)\n")
                .append("stattool_marker('EFFECT_NAME', 'Eta-squared')\n")
                .append("stattool_marker('EFFECT', eta_squared)\n");
    }

    private void buildWelchAnovaScript(StringBuilder script) {
        String response = selected(responseColumnBox);
        String group = selected(groupColumnBox);
        requireDifferent(response, group, "response and grouping columns");

        script.append(groupedData(response, group))
                .append("if (nlevels(test_data$group) < 2) stop('At least two groups are required.')\n")
                .append("if (nrow(test_data) <= nlevels(test_data$group)) stop('Welch ANOVA cannot be calculated because every complete observation is in its own group. Choose a grouping column with repeated group labels.')\n")
                .append("test <- oneway.test(response ~ group, data=test_data, var.equal=FALSE)\n")
                .append("print(test)\n")
                .append("cat('\\nGroups: ', nlevels(test_data$group), '; observations: ', nrow(test_data), '\\n', sep='')\n")
                .append("if (!is.finite(unname(test$statistic)) || !is.finite(test$p.value)) stop('Welch ANOVA could not estimate a valid F statistic. Check the selected response and grouping columns.')\n")
                .append("stattool_marker('N', nrow(test_data))\n")
                .append("stattool_marker('GROUPS', nlevels(test_data$group))\n")
                .append("stattool_marker('STATISTIC_NAME', 'F')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF1', unname(test$parameter[1]))\n")
                .append("stattool_marker('DF2', unname(test$parameter[2]))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n");
    }

    private void buildKruskalWallisScript(StringBuilder script) {
        String response = selected(responseColumnBox);
        String group = selected(groupColumnBox);
        requireDifferent(response, group, "response and grouping columns");

        script.append(groupedData(response, group))
                .append("if (nlevels(test_data$group) < 2) stop('At least two groups are required.')\n")
                .append("test <- kruskal.test(response ~ group, data=test_data)\n")
                .append("print(test)\n")
                .append("H <- unname(test$statistic)\n")
                .append("n <- nrow(test_data); k <- nlevels(test_data$group)\n")
                .append("epsilon_squared <- max(0, (H-k+1)/(n-k))\n")
                .append("cat('\\nEpsilon-squared: ', epsilon_squared, '\\n', sep='')\n")
                .append("stattool_marker('N', n)\n")
                .append("stattool_marker('GROUPS', k)\n")
                .append("stattool_marker('STATISTIC_NAME', 'Kruskal-Wallis chi-squared')\n")
                .append("stattool_marker('STATISTIC', H)\n")
                .append("stattool_marker('DF', unname(test$parameter))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('EFFECT_NAME', 'Epsilon-squared')\n")
                .append("stattool_marker('EFFECT', epsilon_squared)\n");

    }

    private void buildChiSquareScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "categorical columns");
        int simulations = positiveInteger(simulationsText.getText(), "Simulation replicates");

        script.append(contingencyData(first, second))
                .append("test <- chisq.test(contingency_table, correct=")
                .append(continuityCorrectionCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", simulate.p.value=")
                .append(simulatePValueCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", B=").append(simulations).append(")\n")
                .append("cat('Observed contingency table\\n')\n")
                .append("print(contingency_table)\n")
                .append("cat('\\nTest result\\n')\n")
                .append("print(test)\n")
                .append("cat('\\nExpected counts\\n')\n")
                .append("print(test$expected)\n")
                .append("n <- sum(contingency_table)\n")
                .append("cramers_v <- sqrt(unname(test$statistic)/(n*min(nrow(contingency_table)-1,ncol(contingency_table)-1)))\n")
                .append("cat('\\nCramer V: ', cramers_v, '\\n', sep='')\n")
                .append("expected_lt5 <- sum(test$expected < 5)\n")
                .append("expected_lt5_percent <- 100 * expected_lt5 / length(test$expected)\n")
                .append("stattool_marker('N', n)\n")
                .append("stattool_marker('STATISTIC_NAME', 'Chi-squared')\n")
                .append("stattool_marker('STATISTIC', unname(test$statistic))\n")
                .append("stattool_marker('DF', ifelse(is.null(test$parameter), NA, unname(test$parameter)))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("stattool_marker('EFFECT_NAME', 'Cramer V')\n")
                .append("stattool_marker('EFFECT', cramers_v)\n")
                .append("stattool_marker('EXPECTED_LT5', expected_lt5)\n")
                .append("stattool_marker('EXPECTED_LT5_PERCENT', expected_lt5_percent)\n")
                .append("stattool_marker('MIN_EXPECTED', min(test$expected))\n")
                .append("std_residuals <- test$stdres\n")
                .append("ordered_cells <- order(abs(std_residuals), decreasing=TRUE)\n")
                .append("top_count <- min(20, length(ordered_cells))\n")
                .append("if (top_count > 0) {\n")
                .append("  for (i in seq_len(top_count)) {\n")
                .append("    cell <- arrayInd(ordered_cells[i], dim(std_residuals))\n")
                .append("    row_index <- cell[1,1]; column_index <- cell[1,2]\n")
                .append("    stattool_marker(paste0('TOP_CONTRIBUTOR_', i), c(rownames(contingency_table)[row_index], colnames(contingency_table)[column_index], contingency_table[row_index,column_index], test$expected[row_index,column_index], std_residuals[row_index,column_index]))\n")
                .append("  }\n")
                .append("}\n");
    }

    private void buildFisherScript(StringBuilder script) {
        String first = selected(firstColumnBox);
        String second = selected(secondColumnBox);
        requireDifferent(first, second, "categorical columns");
        int simulations = positiveInteger(simulationsText.getText(), "Simulation replicates");
        int workspace = positiveInteger(workspaceText.getText(), "R workspace");

        script.append(contingencyData(first, second))
                .append("cat('Observed contingency table\\n')\n")
                .append("print(contingency_table)\n")
                .append("cat('\\nTest result\\n')\n")
                .append("test <- fisher.test(contingency_table, alternative=")
                .append(rQuote(alternative()))
                .append(", simulate.p.value=")
                .append(simulatePValueCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", B=").append(simulations)
                .append(", workspace=").append(workspace).append(")\n")
                .append("print(test)\n")
                .append("stattool_marker('N', sum(contingency_table))\n")
                .append("stattool_marker('STATISTIC_NAME', 'Odds ratio')\n")
                .append("stattool_marker('STATISTIC', ifelse(is.null(test$estimate), NA, unname(test$estimate)))\n")
                .append("stattool_marker('PVALUE', test$p.value)\n")
                .append("if (!is.null(test$conf.int)) { stattool_marker('CI_LOW', test$conf.int[1]); stattool_marker('CI_HIGH', test$conf.int[2]) }\n");
    }

    private void buildSimpleRegressionScript(StringBuilder script) {
        String response = selected(responseColumnBox);
        String predictor = selected(firstColumnBox);
        requireDifferent(response, predictor, "response and predictor columns");
        double confidence = confidenceLevel();

        script.append(regressionData(response, List.of(predictor)))
                .append("cat('Response column: ").append(escapeForSingleQuotedR(response)).append("\\n')\n")
                .append("cat('Predictor column: ").append(escapeForSingleQuotedR(predictor)).append("\\n\\n')\n")
                .append("fit <- lm(response ~ ")
                .append(interceptCheck.isSelected() ? "predictor_1" : "predictor_1 - 1")
                .append(", data=model_data)\n")
                .append("print(summary(fit))\n")
                .append("cat('\\nCoefficient confidence intervals\\n')\n")
                .append("print(confint(fit, level=").append(number(confidence)).append("))\n")
                .append("cat('\\nANOVA table\\n')\n")
                .append("print(anova(fit))\n")
                .append("fit_summary <- summary(fit)\n")
                .append("fstat <- fit_summary$fstatistic\n")
                .append("model_p <- if (is.null(fstat)) NA_real_ else pf(fstat[1], fstat[2], fstat[3], lower.tail=FALSE)\n")
                .append("stattool_marker('N', nrow(model_data))\n")
                .append("stattool_marker('STATISTIC_NAME', 'Model F')\n")
                .append("stattool_marker('STATISTIC', ifelse(is.null(fstat), NA, unname(fstat[1])))\n")
                .append("stattool_marker('DF', ifelse(is.null(fstat), NA, unname(fstat[2])))\n")
                .append("stattool_marker('DF2', ifelse(is.null(fstat), NA, unname(fstat[3])))\n")
                .append("stattool_marker('PVALUE', model_p)\n")
                .append("stattool_marker('R_SQUARED', fit_summary$r.squared)\n")
                .append("stattool_marker('ADJUSTED_R_SQUARED', fit_summary$adj.r.squared)\n")
                .append("model_coefficients <- coef(fit)\n")
                .append("intercept_value <- if ('(Intercept)' %in% names(model_coefficients)) unname(model_coefficients['(Intercept)']) else 0\n")
                .append("slope_value <- unname(model_coefficients[length(model_coefficients)])\n")
                .append("equation_text <- paste0(")
                .append(rQuote(response + " = "))
                .append(", format(intercept_value, digits=6), ifelse(slope_value >= 0, ' + ', ' - '), format(abs(slope_value), digits=6), '*', ")
                .append(rQuote(predictor))
                .append(")\n")
                .append("stattool_marker('INTERCEPT', intercept_value)\n")
                .append("stattool_marker('SLOPE_1_NAME', ")
                .append(rQuote(predictor)).append(")\n")
                .append("stattool_marker('SLOPE_1', slope_value)\n")
                .append("stattool_marker('REGRESSION_EQUATION', equation_text)\n");

        appendRegressionPlotScript(script, true);
    }

    private void buildMultipleRegressionScript(StringBuilder script) {
        String response = selected(responseColumnBox);
        List<String> predictors = predictorList.getSelectedValuesList();

        if (predictors.isEmpty()) {
            throw new IllegalArgumentException(
                    "Select at least one predictor column."
            );
        }

        if (predictors.contains(response)) {
            throw new IllegalArgumentException(
                    "The response column cannot also be a predictor."
            );
        }

        double confidence = confidenceLevel();
        script.append(regressionData(response, predictors));
        script.append("cat('Response column: ")
                .append(escapeForSingleQuotedR(response))
                .append("\\n')\n");
        script.append("cat('Predictor columns: ");
        for (int i = 0; i < predictors.size(); i++) {
            if (i > 0) {
                script.append(", ");
            }
            script.append(escapeForSingleQuotedR(predictors.get(i)));
        }
        script.append("\\n\\n')\n");

        StringBuilder formula = new StringBuilder("response ~ ");
        for (int i = 0; i < predictors.size(); i++) {
            if (i > 0) {
                formula.append(" + ");
            }
            formula.append("predictor_").append(i + 1);
        }
        if (!interceptCheck.isSelected()) {
            formula.append(" - 1");
        }

        script.append("fit <- lm(").append(formula).append(", data=model_data)\n")
                .append("print(summary(fit))\n")
                .append("cat('\\nCoefficient confidence intervals\\n')\n")
                .append("print(confint(fit, level=").append(number(confidence)).append("))\n")
                .append("cat('\\nANOVA table\\n')\n")
                .append("print(anova(fit))\n")
                .append("fit_summary <- summary(fit)\n")
                .append("fstat <- fit_summary$fstatistic\n")
                .append("model_p <- if (is.null(fstat)) NA_real_ else pf(fstat[1], fstat[2], fstat[3], lower.tail=FALSE)\n")
                .append("stattool_marker('N', nrow(model_data))\n")
                .append("stattool_marker('STATISTIC_NAME', 'Model F')\n")
                .append("stattool_marker('STATISTIC', ifelse(is.null(fstat), NA, unname(fstat[1])))\n")
                .append("stattool_marker('DF', ifelse(is.null(fstat), NA, unname(fstat[2])))\n")
                .append("stattool_marker('DF2', ifelse(is.null(fstat), NA, unname(fstat[3])))\n")
                .append("stattool_marker('PVALUE', model_p)\n")
                .append("stattool_marker('R_SQUARED', fit_summary$r.squared)\n")
                .append("stattool_marker('ADJUSTED_R_SQUARED', fit_summary$adj.r.squared)\n")
                .append("model_coefficients <- coef(fit)\n")
                .append("intercept_value <- if ('(Intercept)' %in% names(model_coefficients)) unname(model_coefficients['(Intercept)']) else 0\n")
                .append("stattool_marker('INTERCEPT', intercept_value)\n")
                .append("equation_text <- paste0(")
                .append(rQuote(response + " = "))
                .append(", format(intercept_value, digits=6))\n");

        for (int i = 0; i < predictors.size(); i++) {
            String coefficientName = "predictor_" + (i + 1);
            String originalName = predictors.get(i);
            script.append("slope_value <- unname(model_coefficients[")
                    .append(rQuote(coefficientName)).append("])\n")
                    .append("stattool_marker(")
                    .append(rQuote("SLOPE_" + (i + 1) + "_NAME"))
                    .append(", ").append(rQuote(originalName)).append(")\n")
                    .append("stattool_marker(")
                    .append(rQuote("SLOPE_" + (i + 1)))
                    .append(", slope_value)\n")
                    .append("equation_text <- paste0(equation_text, ifelse(slope_value >= 0, ' + ', ' - '), format(abs(slope_value), digits=6), '*', ")
                    .append(rQuote(originalName)).append(")\n");
        }

        script.append("stattool_marker('REGRESSION_EQUATION', equation_text)\n");

        appendRegressionPlotScript(script, false);
    }

    /*
     * Produces a formal four-panel PNG and PDF for regression interpretation.
     * The same fitted model is used for the numerical and graphical results.
     * A plotting error is reported without discarding the numerical result.
     */
    private void appendRegressionPlotScript(
            StringBuilder script,
            boolean simpleRegression
    ) {
        script.append("draw_regression_plots <- function() {\n")
                .append("  par(mfrow=c(2,2), mar=c(4.5,4.5,3.5,1)+0.1, bg='white', fg='grey20', col.axis='grey20', col.lab='grey20')\n");

        if (simpleRegression) {
            script.append("  plot(model_data$predictor_1, model_data$response, pch=19, col=adjustcolor('steelblue4', alpha.f=0.75), xlab=")
                    .append(rQuote("Predictor"))
                    .append(", ylab=").append(rQuote("Response"))
                    .append(", main='Observed data and fitted line')\n")
                    .append("  grid(col='grey90', lty='dotted')\n");

            if (interceptCheck.isSelected()) {
                script.append("  abline(fit, col='firebrick3', lwd=2.4)\n");
            } else {
                script.append("  abline(a=0, b=unname(coef(fit)[1]), col='firebrick3', lwd=2.4)\n");
            }

            script.append("  mtext(equation_text, side=3, line=0.25, cex=0.75, col='grey30')\n")
                    .append("  plot(fit, which=1, col='steelblue4', pch=19, main='Residuals vs fitted')\n")
                    .append("  plot(fit, which=2, col='steelblue4', pch=19, main='Normal Q-Q')\n")
                    .append("  plot(fit, which=4, col='steelblue4', pch=19, main=\"Cook's distance\")\n");
        } else {
            script.append("  fitted_values <- fitted(fit)\n")
                    .append("  observed_values <- model_data$response\n")
                    .append("  plot(fitted_values, observed_values, pch=19, col=adjustcolor('steelblue4', alpha.f=0.75), xlab='Fitted values', ylab='Observed response', main='Observed vs fitted')\n")
                    .append("  grid(col='grey90', lty='dotted')\n")
                    .append("  abline(0, 1, col='firebrick3', lwd=2.4, lty=2)\n")
                    .append("  mtext(equation_text, side=3, line=0.25, cex=0.63, col='grey30')\n")
                    .append("  plot(fit, which=1, col='steelblue4', pch=19, main='Residuals vs fitted')\n")
                    .append("  plot(fit, which=2, col='steelblue4', pch=19, main='Normal Q-Q')\n")
                    .append("  plot(fit, which=4, col='steelblue4', pch=19, main=\"Cook's distance\")\n");
        }

        script.append("}\n")
                .append("regression_plot_warning <- tryCatch({\n")
                .append("  png(filename=")
                .append(rQuote(toRPath(regressionImageFile)))
                .append(", width=1400, height=1000, res=120, bg='white')\n")
                .append("  draw_regression_plots()\n")
                .append("  dev.off()\n")
                .append("  pdf(file=")
                .append(rQuote(toRPath(regressionPdfFile)))
                .append(", width=11.5, height=8.5, onefile=TRUE, bg='white')\n")
                .append("  draw_regression_plots()\n")
                .append("  dev.off()\n")
                .append("  NULL\n")
                .append("}, error=function(e) {\n")
                .append("  while (dev.cur() > 1) dev.off()\n")
                .append("  conditionMessage(e)\n")
                .append("})\n")
                .append("if (!is.null(regression_plot_warning)) {\n")
                .append("  warning(paste('Regression diagnostic plots could not be created:', regression_plot_warning))\n")
                .append("  stattool_marker('PLOT_WARNING', regression_plot_warning)\n")
                .append("}\n");
    }

    private String numericVector(String variable, String column) {
        return variable + " <- suppressWarnings(as.numeric(data[["
                + rQuote(column) + "]]))\n"
                + variable + " <- " + variable + "[is.finite(" + variable + ")]\n";
    }

    private String pairedData(String first, String second) {
        return "x <- suppressWarnings(as.numeric(data[[" + rQuote(first) + "]]))\n"
                + "y <- suppressWarnings(as.numeric(data[[" + rQuote(second) + "]]))\n"
                + "keep <- is.finite(x) & is.finite(y)\n"
                + "x <- x[keep]\n"
                + "y <- y[keep]\n";
    }

    private String groupedData(String response, String group) {
        return "response <- suppressWarnings(as.numeric(data[[" + rQuote(response) + "]]))\n"
                + "group <- as.character(data[[" + rQuote(group) + "]])\n"
                + "keep <- is.finite(response) & !is.na(group) & nzchar(group)\n"
                + "test_data <- data.frame(response=response[keep], group=factor(group[keep]))\n"
                + "if (nrow(test_data) < 3) stop('At least three complete observations are required.')\n";
    }

    private String contingencyData(String first, String second) {
        return "first <- as.character(data[[" + rQuote(first) + "]])\n"
                + "second <- as.character(data[[" + rQuote(second) + "]])\n"
                + "keep <- !is.na(first) & nzchar(first) & !is.na(second) & nzchar(second)\n"
                + "contingency_table <- table(first[keep], second[keep])\n"
                + "if (nrow(contingency_table) < 2 || ncol(contingency_table) < 2) stop('Both categorical columns must contain at least two levels.')\n";
    }

    private String regressionData(String response, List<String> predictors) {
        StringBuilder result = new StringBuilder();
        result.append("response <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(response)).append("]]))\n");

        for (int i = 0; i < predictors.size(); i++) {
            result.append("predictor_").append(i + 1)
                    .append(" <- suppressWarnings(as.numeric(data[[")
                    .append(rQuote(predictors.get(i))).append("]]))\n");
        }

        result.append("keep <- is.finite(response)");
        for (int i = 0; i < predictors.size(); i++) {
            result.append(" & is.finite(predictor_").append(i + 1).append(")");
        }
        result.append("\nmodel_data <- data.frame(response=response[keep]");
        for (int i = 0; i < predictors.size(); i++) {
            result.append(", predictor_").append(i + 1)
                    .append("=predictor_").append(i + 1).append("[keep]");
        }
        result.append(")\n")
                .append("if (nrow(model_data) <= ncol(model_data)) stop('Regression requires more complete observations than model parameters.')\n");
        return result.toString();
    }

    private String executeRScript() throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(
                "Rscript",
                scriptFile.toAbsolutePath().normalize().toString()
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
        }, "stattool-statistics-output");

        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished = process.waitFor(90, TimeUnit.SECONDS);

        if (!finished) {
            process.destroyForcibly();
            readerThread.join(2000);
            throw new IOException(
                    "R statistical calculation timed out after 90 seconds."
            );
        }

        readerThread.join(2000);
        String result = output.toString().trim();

        if (process.exitValue() != 0) {
            if (result.isEmpty()) {
                result = "Rscript exited with code " + process.exitValue() + ".";
            }
            throw new IOException(result);
        }

        if (result.isEmpty()) {
            throw new IOException("R returned no statistical-test output.");
        }

        return result;
    }

    private void writeDataFile() throws IOException {
        Files.createDirectories(rDirectory);

        StringBuilder csv = new StringBuilder();
        appendCsvRow(csv, columnNames);

        Object[][] matrix = dataSet.getDataMatrix();
        for (Object[] row : matrix) {
            String[] values = new String[columnNames.length];
            for (int column = 0; column < columnNames.length; column++) {
                Object value = row != null && column < row.length
                        ? row[column] : "";
                values[column] = value == null ? "" : value.toString();
            }
            appendCsvRow(csv, values);
        }

        Files.writeString(dataFile, csv.toString(), StandardCharsets.UTF_8);
    }

    private void appendCsvRow(StringBuilder csv, String[] values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                csv.append(',');
            }
            String value = values[i] == null ? "" : values[i];
            csv.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append(System.lineSeparator());
    }

    private void showReport(String report) {
        boolean regression = SIMPLE_REGRESSION.equals(testName)
                || MULTIPLE_REGRESSION.equals(testName);

        StatisticalResultDialog.show(
                dialog,
                testName,
                report,
                parametersUsed(),
                scriptFile,
                regression ? regressionImageFile : null,
                regression ? regressionPdfFile : null
        );
    }

    private double confidenceLevel() {
        if (confidenceLevelText == null) {
            return 0.95;
        }
        double value = finiteDouble(
                confidenceLevelText.getText(), "Confidence level"
        );
        if (value <= 0 || value >= 1) {
            throw new IllegalArgumentException(
                    "Confidence level must be greater than 0 and less than 1."
            );
        }
        return value;
    }

    private String exactValue() {
        if (exactBox == null || "Automatic".equals(selected(exactBox))) {
            return "NULL";
        }
        return selected(exactBox);
    }

    private String alternative() {
        if (alternativeBox == null) {
            return "two.sided";
        }
        String value = selected(alternativeBox);
        if ("Less".equals(value)) {
            return "less";
        }
        if ("Greater".equals(value)) {
            return "greater";
        }
        return "two.sided";
    }

    private void requireDifferent(String first, String second, String description) {
        if (first.equals(second)) {
            throw new IllegalArgumentException(
                    "Choose different " + description + "."
            );
        }
    }

    private double finiteDouble(String value, String fieldName) {
        try {
            double result = Double.parseDouble(value.trim());
            if (!Double.isFinite(result)) {
                throw new NumberFormatException();
            }
            return result;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be a valid number."
            );
        }
    }

    private int positiveInteger(String value, String fieldName) {
        try {
            int result = Integer.parseInt(value.trim());
            if (result <= 0) {
                throw new NumberFormatException();
            }
            return result;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive whole number."
            );
        }
    }

    private String number(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return BigDecimal.valueOf(value)
                .stripTrailingZeros()
                .toPlainString();
    }

    private String selected(JComboBox<String> box) {
        Object value = box.getSelectedItem();
        return value == null ? "" : value.toString();
    }

    private String rQuote(String value) {
        String safe = value == null ? "" : value;
        safe = safe.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
        return "\"" + safe + "\"";
    }

    private String escapeForSingleQuotedR(String value) {
        return value.replace("\\", "\\\\")
                .replace("'", "\\'")
                .replace("\r", "")
                .replace("\n", "\\n");
    }

    private String toRPath(Path path) {
        return path.toAbsolutePath().normalize().toString()
                .replace('\\', '/');
    }

    private JComboBox<String> alternativeCombo() {
        return combo(new String[]{"Two-sided", "Less", "Greater"});
    }

    private JComboBox<String> combo(String[] values) {
        JComboBox<String> box = new JComboBox<String>(values);
        box.setFont(CONTROL_FONT);
        box.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXXXXXX");
        box.setPreferredSize(new Dimension(250, 27));
        return box;
    }

    private JTextField text(String value, int columns) {
        JTextField field = new JTextField(value, columns);
        field.setFont(LABEL_FONT);
        field.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        field.setPreferredSize(new Dimension(250, 26));
        return field;
    }

    private JCheckBox check(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setFont(CONTROL_FONT);
        String helpKey = text.endsWith(" *")
                ? text.substring(0, text.length() - 2)
                : text;
        String help = ParameterHelp.text(helpKey);
        box.setToolTipText(help);
        box.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                if (parameterHelpArea != null) {
                    parameterHelpArea.setText(text + ": " + help);
                }
            }
        });
        return box;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setPreferredSize(new Dimension(165, 24));
        String helpKey = text.endsWith(" *")
                ? text.substring(0, text.length() - 2)
                : text;
        String help = ParameterHelp.text(helpKey);
        label.setToolTipText(help);
        label.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                if (parameterHelpArea != null) {
                    parameterHelpArea.setText(text + ": " + help);
                }
            }
        });
        return label;
    }

    /* Creates a standard label for a compulsory selection. */
    private JLabel requiredLabel(String text) {
        JLabel label = label(text + " *");
        label.setForeground(new Color(120, 0, 0));
        return label;
    }

    private void addWide(java.awt.Component component, int row) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        panel.add(component, gbc);
    }

    private void addPair(
            java.awt.Component firstLabel,
            java.awt.Component firstControl,
            java.awt.Component secondLabel,
            java.awt.Component secondControl,
            int row
    ) {
        gbc.gridy = row;
        gbc.gridwidth = 1;

        gbc.gridx = 0;
        gbc.weightx = 0.0;
        panel.add(firstLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.5;
        panel.add(firstControl, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        panel.add(secondLabel, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.5;
        panel.add(secondControl, gbc);

        copyHelpToControl(firstLabel, firstControl);
        copyHelpToControl(secondLabel, secondControl);
    }

    /*
     * Use the same explanation on the label and input component. This keeps
     * the interface understandable without changing any test calculation.
     */
    private void copyHelpToControl(Component labelComponent, Component control) {
        if (!(labelComponent instanceof JLabel)
                || !(control instanceof javax.swing.JComponent)) {
            return;
        }

        String help = ((JLabel) labelComponent).getToolTipText();
        if (help != null && !help.trim().isEmpty()) {
            ((javax.swing.JComponent) control).setToolTipText(help);
        }
    }

    private void addAdvancedPair(
            Component firstLabel,
            Component firstControl,
            Component secondLabel,
            Component secondControl,
            int row
    ) {
        addPair(firstLabel, firstControl, secondLabel, secondControl, row);
        registerAdvanced(
                firstLabel,
                firstControl,
                secondLabel,
                secondControl
        );
    }

    private void registerAdvanced(Component... components) {
        for (Component component : components) {
            if (component != null && !advancedComponents.contains(component)) {
                advancedComponents.add(component);
            }
        }
    }

    private void updateParameterMode() {
        /* Every available parameter is kept visible. */
        for (Component component : advancedComponents) {
            component.setVisible(true);
        }
        panel.revalidate();
        panel.repaint();
    }

    private void installDynamicListeners() {
        if (confidenceIntervalCheck != null) {
            confidenceIntervalCheck.addActionListener(
                    event -> updateDynamicControls()
            );
        }
        if (simulatePValueCheck != null) {
            simulatePValueCheck.addActionListener(
                    event -> updateDynamicControls()
            );
        }
    }

    private void updateDynamicControls() {
        if (confidenceLevelText != null && confidenceIntervalCheck != null
                && (MANN_WHITNEY.equals(testName)
                || WILCOXON_PAIRED.equals(testName))) {
            confidenceLevelText.setEnabled(confidenceIntervalCheck.isSelected());
        }

        if (simulationsText != null && simulatePValueCheck != null) {
            simulationsText.setEnabled(simulatePValueCheck.isSelected());
        }

    }

    private void applyRecommendedSettings() {
        if (parameterModeBox != null) {
            parameterModeBox.setSelectedItem("Advanced");
        }
        if (alternativeBox != null) {
            alternativeBox.setSelectedItem("Two-sided");
        }
        if (exactBox != null) {
            exactBox.setSelectedItem("Automatic");
        }
        if (confidenceLevelText != null) {
            confidenceLevelText.setText("0.95");
        }
        if (hypothesizedValueText != null) {
            hypothesizedValueText.setText("0");
        }
        if (confidenceIntervalCheck != null) {
            confidenceIntervalCheck.setSelected(true);
        }
        if (continuityCorrectionCheck != null) {
            continuityCorrectionCheck.setSelected(true);
        }
        if (simulatePValueCheck != null) {
            boolean recommendSimulation = CHI_SQUARE.equals(testName);
            simulatePValueCheck.setSelected(recommendSimulation);
        }
        if (simulationsText != null) {
            simulationsText.setText(CHI_SQUARE.equals(testName) ? "10000" : "2000");
        }
        if (workspaceText != null) {
            workspaceText.setText("200000");
        }
        if (interceptCheck != null) {
            interceptCheck.setSelected(true);
        }
        selectRecommendedColumns();
        updateDynamicControls();
        updateParameterMode();
    }

    private String parametersUsed() {
        StringBuilder values = new StringBuilder();
        values.append("Test: ").append(testName).append(System.lineSeparator());

        appendParameter(values, "First column", firstColumnBox);
        appendParameter(values, "Second column", secondColumnBox);
        appendParameter(values, "Response column", responseColumnBox);
        appendParameter(values, "Grouping column", groupColumnBox);
        appendParameter(values, "Alternative", alternativeBox);
        appendParameter(values, "Exact p-value", exactBox);

        if (hypothesizedValueText != null) {
            String valueLabel = (PAIRED_T_TEST.equals(testName)
                    || INDEPENDENT_T_TEST.equals(testName)
                    || POOLED_T_TEST.equals(testName))
                    ? "Null mean difference"
                    : "Hypothesized value";
            values.append(valueLabel).append(": ")
                    .append(hypothesizedValueText.getText().trim())
                    .append(System.lineSeparator());
        }
        if (confidenceLevelText != null) {
            values.append("Confidence level: ")
                    .append(confidenceLevelText.getText().trim())
                    .append(System.lineSeparator());
        }
        if (simulatePValueCheck != null) {
            values.append("Simulated p-value: ")
                    .append(simulatePValueCheck.isSelected())
                    .append(System.lineSeparator());
        }
        if (simulationsText != null) {
            values.append("Simulation replicates: ")
                    .append(simulationsText.getText().trim())
                    .append(System.lineSeparator());
        }
        if (continuityCorrectionCheck != null) {
            values.append("Continuity correction: ")
                    .append(continuityCorrectionCheck.isSelected())
                    .append(System.lineSeparator());
        }
        if (interceptCheck != null) {
            values.append("Include intercept: ")
                    .append(interceptCheck.isSelected())
                    .append(System.lineSeparator());
        }
        if (predictorList != null) {
            values.append("Predictors: ")
                    .append(String.join(", ", predictorList.getSelectedValuesList()))
                    .append(System.lineSeparator());
        }
        return values.toString().trim();
    }

    private void appendParameter(
            StringBuilder values,
            String label,
            JComboBox<String> box
    ) {
        if (box != null) {
            values.append(label).append(": ")
                    .append(selected(box))
                    .append(System.lineSeparator());
        }
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(
                dialog,
                message,
                "Invalid statistical-test settings",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                dialog,
                message == null || message.trim().isEmpty()
                        ? "The statistical test could not be completed."
                        : message,
                "Statistical test error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
