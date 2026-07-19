import actions.*;
import datatable.*;
import plotter.*;
import statistics.*;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.table.JTableHeader;

import java.awt.*;
import java.awt.event.*;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;

import java.net.URL;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import java.util.regex.Pattern;


/*
 * Main graphical interface for Stattool.
 *
 * The original menu structure, table lists, action classes and R-based
 * workflow are retained. Corrections in this file focus on validation,
 * process handling, selection consistency, and avoiding accidental changes
 * to already loaded datasets.
 */
public class maingui {

    protected JSplitPane split;

    private boolean DEBUG = false;
    int numLineSkip = 0;
    int titleRowPresence = 1;

    private JFrame mainframe = new JFrame("Stattool at IBAB");

    private ArrayList<JTable> table = new ArrayList<JTable>();
    private ArrayList<JTable> row_table = new ArrayList<JTable>();
    private ArrayList<JTableHeader> header = new ArrayList<JTableHeader>();
    private ArrayList<JScrollPane> scroll_pane = new ArrayList<JScrollPane>();
    private ArrayList<JScrollPane> table_pane = new ArrayList<JScrollPane>();

    private JTextArea output_page;
    private JSplitPane spLeft;
    private JSplitPane spRight;
    private JScrollPane mainlistScroller;
    private JScrollPane bottomlistScroller;
    private JScrollPane outputpageScroller;
    private JToolBar jtbar;
    private JTabbedPane tabbed_pane;

    /*
     * The rows and columns selected in the active table. Multiple rows or
     * columns can be selected by holding Ctrl while selecting.
     */
    public ArrayList<Integer> selectedRows = new ArrayList<Integer>();
    public ArrayList<Integer> selectedColumns = new ArrayList<Integer>();

    int selectedColumn;

    public ArrayList<DataSet> dset = new ArrayList<DataSet>();
    public ArrayList<String> tabbed_pane_names = new ArrayList<String>();

    /*
     * The application starts in ordinary cell-browsing mode.  Row or column
     * selection is enabled only when the user explicitly chooses it from the
     * menu-bar selector.
     */
    public boolean ALLOW_COLUMN_SELECTION = false;
    public boolean ALLOW_ROW_SELECTION = false;
    public boolean ALLOW_CELL_SELECTION = true;

    /*
     * These fields existed in the original class and are retained for source
     * compatibility. Actual loaded tables are stored in the table list.
     */
    public JTable temp_table = new JTable();
    public JTableHeader temp_header = temp_table.getTableHeader();
    JTable temp_row_table = new RowNumberTable(temp_table);

    private static final Path R_DIRECTORY = Path.of("Rscripts_tempFiles");
    private static final Path TEMP_TABLE_FILE =
            R_DIRECTORY.resolve("temp_table.csv");
    private static final Path FILTERED_OUTPUT_FILE =
            R_DIRECTORY.resolve("filtered_outfile.csv");
    private static final Path FILTER_SCRIPT =
            R_DIRECTORY.resolve("filter.r");
    private static final Path SORT_SCRIPT =
            R_DIRECTORY.resolve("sort.r");
    private static final Path GROUP_SCRIPT =
            R_DIRECTORY.resolve("group.r");

    private static final Pattern ROUNDING_PATTERN =
            Pattern.compile("0(?:\\.0+)?");


    public void setJMenuProperties(JMenuItem jmitem) {

        if (jmitem == null) {
            return;
        }

        jmitem.setForeground(Color.BLACK);
        jmitem.setFont(new Font("Times", Font.PLAIN, 12));
    }


    /*
     * Constructor function of maingui.
     */
    public maingui() {

        mainframe.getContentPane().setLayout(new BorderLayout());
        mainframe.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainframe.setMinimumSize(new Dimension(700, 450));

        tabbed_pane = new JTabbedPane();

        JMenuBar file_menubar = new JMenuBar();

        /* File menu. */
        JMenu file = new JMenu("File");
        file.setMnemonic(KeyEvent.VK_F);

        JMenuItem load_file = new JMenuItem(
                "Load New File",
                loadIcon("images/texttableicon16.gif")
        );

        JMenuItem save_current_set = new JMenuItem(
                "Save Current Data Set",
                loadIcon("images/exceltableicon16.gif")
        );

        setJMenuProperties(load_file);
        setJMenuProperties(save_current_set);

        file.add(load_file);
        file.add(save_current_set);
        file_menubar.add(file);

        /* Filter menu. */
        JMenu filter = new JMenu("Filter");
        filter.setMnemonic(KeyEvent.VK_L);

        JMenuItem save_selected_cols =
                new JMenuItem("Save Selected Columns");
        JMenuItem remove_selected_cols =
                new JMenuItem("Remove Selected Columns");
        JMenuItem save_selected_rows =
                new JMenuItem("Save Selected Rows");
        JMenuItem remove_selected_rows =
                new JMenuItem("Remove Selected Rows");
        JMenuItem subset_table =
                new JMenuItem("Subset current table");
        JMenuItem roundup =
                new JMenuItem("Roundup numbers in selected columns");
        JMenuItem sort_table =
                new JMenuItem("Sort table by selected columns");
        JMenuItem group_table =
                new JMenuItem("Group and summarize data by a selected column");

        /* Missing values are inspected and handled through a separate submenu. */
        JMenu missingValuesMenu = new JMenu("Missing Values");
        JMenuItem inspectMissingValues =
                new JMenuItem("Inspect Missing Values");
        JMenuItem handleMissingValues =
                new JMenuItem("Handle Missing Values");

        setJMenuProperties(save_selected_cols);
        setJMenuProperties(remove_selected_cols);
        setJMenuProperties(save_selected_rows);
        setJMenuProperties(remove_selected_rows);
        setJMenuProperties(subset_table);
        setJMenuProperties(roundup);
        setJMenuProperties(sort_table);
        setJMenuProperties(group_table);
        setJMenuProperties(inspectMissingValues);
        setJMenuProperties(handleMissingValues);

        missingValuesMenu.add(inspectMissingValues);
        missingValuesMenu.add(handleMissingValues);

        filter.add(save_selected_cols);
        filter.add(remove_selected_cols);
        filter.add(save_selected_rows);
        filter.add(remove_selected_rows);
        filter.addSeparator();
        filter.add(subset_table);
        filter.add(roundup);
        filter.add(sort_table);
        filter.add(group_table);
        filter.addSeparator();
        filter.add(missingValuesMenu);

        file_menubar.add(filter);

        /* Compute menu. */
        JMenu compute = new JMenu("Compute");
        compute.setMnemonic(KeyEvent.VK_C);

        JMenuItem compute_on_cols =
                new JMenuItem("Computations on columns");
        setJMenuProperties(compute_on_cols);
        compute.add(compute_on_cols);
        file_menubar.add(compute);

        /* Plotting menu. */
        JMenu Plotting = new JMenu("Plotting");
        Plotting.setMnemonic(KeyEvent.VK_P);
        JMenuItem plot_panel = new JMenuItem("Open Plot Panel");
        setJMenuProperties(plot_panel);
        Plotting.add(plot_panel);
        file_menubar.add(Plotting);

        /* Statistics menu with clear analysis categories. */
        JMenu Statistics = new JMenu("Statistics");
        Statistics.setMnemonic(KeyEvent.VK_S);

        JMenu descriptiveMenu = new JMenu("Descriptive Statistics");
        JMenu assumptionMenu = new JMenu("Normality and Assumptions");
        JMenu parametricMenu = new JMenu("Parametric Tests");
        JMenu nonParametricMenu = new JMenu("Non-parametric Tests");
        JMenu correlationMenu = new JMenu("Correlation Tests");
        JMenu regressionMenu = new JMenu("Regression");

        JMenuItem basic_stats = new JMenuItem("Data Statistics");
        JMenuItem shapiroTest = new JMenuItem("Shapiro-Wilk Test");
        JMenuItem ksTest = new JMenuItem("Kolmogorov-Smirnov Test");

        JMenuItem pairedTTest = new JMenuItem("Paired t-test");
        JMenuItem independentTTest = new JMenuItem("Independent Welch t-test");
        JMenuItem pooledTTest = new JMenuItem("Independent Pooled-variance t-test");
        JMenuItem oneSampleTTest = new JMenuItem("One-sample t-test");
        JMenuItem anova = new JMenuItem("One-way ANOVA");
        JMenuItem welchAnova = new JMenuItem("Welch One-way ANOVA");

        JMenuItem mannWhitney = new JMenuItem("Mann-Whitney U Test");
        JMenuItem wilcoxonPaired = new JMenuItem("Wilcoxon Signed-Rank Test");
        JMenuItem kruskalWallis = new JMenuItem("Kruskal-Wallis Test");

        JMenuItem Correlation = new JMenuItem("Pearson Correlation");
        JMenuItem spearmanCorrelation = new JMenuItem("Spearman Correlation");
        JMenuItem kendallCorrelation = new JMenuItem("Kendall Correlation");

        JMenuItem chiSquareTest = new JMenuItem("Chi-square Test of Independence");
        JMenuItem fisherExactTest = new JMenuItem("Fisher's Exact Test");

        JMenuItem simpleRegression = new JMenuItem("Simple Linear Regression");
        JMenuItem multipleRegression = new JMenuItem("Multiple Linear Regression");

        JMenuItem[] statisticsItems = {
                basic_stats, shapiroTest, ksTest,
                pairedTTest, independentTTest, pooledTTest, oneSampleTTest,
                anova, welchAnova,
                mannWhitney, wilcoxonPaired, kruskalWallis,
                Correlation, spearmanCorrelation, kendallCorrelation,
                chiSquareTest, fisherExactTest,
                simpleRegression, multipleRegression
        };

        for (JMenuItem statisticsItem : statisticsItems) {
            setJMenuProperties(statisticsItem);
        }

        descriptiveMenu.add(basic_stats);
        assumptionMenu.add(shapiroTest);

        parametricMenu.add(pairedTTest);
        parametricMenu.add(independentTTest);
        parametricMenu.add(pooledTTest);
        parametricMenu.add(oneSampleTTest);
        parametricMenu.add(anova);
        parametricMenu.add(welchAnova);

        nonParametricMenu.add(mannWhitney);
        nonParametricMenu.add(wilcoxonPaired);
        nonParametricMenu.add(ksTest);
        nonParametricMenu.add(kruskalWallis);
        nonParametricMenu.addSeparator();
        nonParametricMenu.add(chiSquareTest);
        nonParametricMenu.add(fisherExactTest);

        correlationMenu.add(Correlation);
        correlationMenu.add(spearmanCorrelation);
        correlationMenu.add(kendallCorrelation);

        regressionMenu.add(simpleRegression);
        regressionMenu.add(multipleRegression);

        Statistics.add(descriptiveMenu);
        Statistics.add(assumptionMenu);
        Statistics.add(parametricMenu);
        Statistics.add(nonParametricMenu);
        Statistics.add(correlationMenu);
        Statistics.add(regressionMenu);

        file_menubar.add(Statistics);

        /* Delete-tab menu. */
        JMenu del = new JMenu("DEL");
        del.setMnemonic(KeyEvent.VK_D);
        JMenuItem deltab = new JMenuItem("Delete Selected Tab");
        setJMenuProperties(deltab);
        del.add(deltab);
        file_menubar.add(del);

        /* Optional output area retained from the original interface. */
        output_page = new JTextArea();
        output_page.setEditable(false);
        JScrollPane scroll = new JScrollPane(output_page);
        scroll.setVisible(false);

        /* Row/column selection control. */
        file_menubar.add(Box.createHorizontalGlue());

        String[] rcs = {"Normal", "Column Select", "Row Select"};
        final JComboBox<String> rowcolselect = new JComboBox<String>(rcs);
        rowcolselect.setMaximumSize(new Dimension(150, 24));
        rowcolselect.setSelectedItem("Normal");
        rowcolselect.setToolTipText(
                "Normal browses cells. Choose Column Select or Row Select only for table operations."
        );
        file_menubar.add(rowcolselect);

        mainframe.setJMenuBar(file_menubar);

        rowcolselect.addItemListener(new ItemListener() {
            @Override
            public void itemStateChanged(ItemEvent itemEvent) {

                if (itemEvent.getStateChange() != ItemEvent.SELECTED) {
                    return;
                }

                String selection = String.valueOf(itemEvent.getItem());

                if ("Column Select".equals(selection)) {
                    ALLOW_COLUMN_SELECTION = true;
                    ALLOW_ROW_SELECTION = false;
                    ALLOW_CELL_SELECTION = false;
                } else if ("Row Select".equals(selection)) {
                    ALLOW_COLUMN_SELECTION = false;
                    ALLOW_ROW_SELECTION = true;
                    ALLOW_CELL_SELECTION = false;
                } else {
                    /* Returning to Normal immediately exits row/column mode. */
                    ALLOW_COLUMN_SELECTION = false;
                    ALLOW_ROW_SELECTION = false;
                    ALLOW_CELL_SELECTION = true;
                }

                clearStoredSelection();

                for (int i = 0; i < table.size(); i++) {
                    JTable currentTable = table.get(i);
                    currentTable.clearSelection();
                    applySelectionMode(currentTable);
                }
            }
        });

        tabbed_pane.addChangeListener(event -> clearStoredSelection());

        split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                tabbed_pane,
                scroll
        );
        split.setMinimumSize(new Dimension(400, 300));
        split.setContinuousLayout(true);
        split.setOneTouchExpandable(false);
        split.setDividerSize(8);
        split.setResizeWeight(1.0);

        mainframe.getContentPane().add(split, BorderLayout.CENTER);


        /* Load a text or CSV data file. */
        load_file.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent ev) {

                JFileChooser fc = new JFileChooser();
                fc.setMultiSelectionEnabled(false);

                int option = fc.showOpenDialog(mainframe);

                if (option != JFileChooser.APPROVE_OPTION) {
                    return;
                }

                File selectedFile = fc.getSelectedFile();

                if (selectedFile == null) {
                    return;
                }

                showLoadOptionsDialog(selectedFile, rowcolselect);
            }
        });


        /* Delete the currently selected tab. */
        deltab.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();

                if (selIndex < 0) {
                    showWarning("No data-table tab is selected.");
                    return;
                }

                int answer = JOptionPane.showConfirmDialog(
                        mainframe,
                        "Delete the selected table tab?",
                        "Delete table",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE
                );

                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }

                dset.remove(selIndex);
                table.remove(selIndex);
                table_pane.remove(selIndex);

                if (selIndex < tabbed_pane_names.size()) {
                    tabbed_pane_names.remove(selIndex);
                }

                tabbed_pane.removeTabAt(selIndex);
                clearStoredSelection();
            }
        });


        /* Save the currently selected data set. */
        save_current_set.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();

                if (selIndex < 0) {
                    showWarning("Load and select a table before saving.");
                    return;
                }

                JFileChooser fc = new JFileChooser();
                fc.setMultiSelectionEnabled(false);
                fc.setDialogTitle("Save current data set");

                int option = fc.showSaveDialog(mainframe);

                if (option != JFileChooser.APPROVE_OPTION) {
                    return;
                }

                File outputFile = fc.getSelectedFile();

                if (outputFile == null) {
                    return;
                }

                try {
                    new writeCurrentTable(
                            dset,
                            selIndex,
                            outputFile.getAbsolutePath()
                    );

                    showInformation(
                            "The current data set was saved to:\n"
                                    + outputFile.getAbsolutePath()
                    );
                } catch (RuntimeException exception) {
                    exception.printStackTrace();
                    showError(
                            "The current data set could not be saved.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });


        /* Save selected columns. */
        save_selected_cols.addActionListener(event ->
                saveOrRemoveSelection("save", true, rowcolselect)
        );

        /* Remove selected columns. */
        remove_selected_cols.addActionListener(event ->
                saveOrRemoveSelection("remove", true, rowcolselect)
        );

        /* Save selected rows. */
        save_selected_rows.addActionListener(event ->
                saveOrRemoveSelection("save", false, rowcolselect)
        );

        /* Remove selected rows. */
        remove_selected_rows.addActionListener(event ->
                saveOrRemoveSelection("remove", false, rowcolselect)
        );


        /* Subset the current table using an R expression. */
        subset_table.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showSubsetDialog(rowcolselect);
            }
        });


        /* Round selected numeric columns. */
        roundup.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showRoundupDialog(rowcolselect);
            }
        });


        /* Sort the current table using one to three columns. */
        sort_table.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showSortDialog(rowcolselect);
            }
        });


        /* Group and summarize the current table using dplyr. */
        group_table.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showGroupingDialog(rowcolselect);
            }
        });


        /* Inspect missing values in the active table without changing data. */
        inspectMissingValues.addActionListener(event -> {
            int selectedIndex = getSelectedDataSetIndex();
            if (selectedIndex < 0) {
                showWarning("Load and select a table before inspecting missing values.");
                return;
            }
            MissingValuesGUI.showSummary(mainframe, dset.get(selectedIndex));
        });


        /* Handle missing values on a copy and load the result as a new tab. */
        handleMissingValues.addActionListener(event -> {
            int selectedIndex = getSelectedDataSetIndex();
            if (selectedIndex < 0) {
                showWarning("Load and select a table before handling missing values.");
                return;
            }

            String parentName = selectedIndex < tabbed_pane_names.size()
                    ? tabbed_pane_names.get(selectedIndex)
                    : "Data";

            new MissingValuesGUI(
                    mainframe,
                    dset.get(selectedIndex),
                    dset,
                    table,
                    table_pane,
                    tabbed_pane,
                    selectedRows,
                    selectedColumns,
                    rowcolselect,
                    tabbed_pane_names,
                    parentName
            );
        });


        /* The original compute item now opens the existing basic-statistics flow. */
        ActionListener basicStatisticsListener = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {
                showBasicStatistics();
            }
        };

        compute_on_cols.addActionListener(basicStatisticsListener);
        basic_stats.addActionListener(basicStatisticsListener);


        Correlation.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.PEARSON
                )
        );


        pairedTTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.PAIRED_T_TEST
                )
        );

        independentTTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.INDEPENDENT_T_TEST
                )
        );

        pooledTTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.POOLED_T_TEST
                )
        );


        shapiroTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.SHAPIRO_WILK
                )
        );

        ksTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.KOLMOGOROV_SMIRNOV
                )
        );

        oneSampleTTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.ONE_SAMPLE_T
                )
        );

        anova.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.ONE_WAY_ANOVA
                )
        );

        welchAnova.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.WELCH_ANOVA
                )
        );

        mannWhitney.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.MANN_WHITNEY
                )
        );

        wilcoxonPaired.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.WILCOXON_PAIRED
                )
        );

        kruskalWallis.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.KRUSKAL_WALLIS
                )
        );

        spearmanCorrelation.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.SPEARMAN
                )
        );

        kendallCorrelation.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.KENDALL
                )
        );

        chiSquareTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.CHI_SQUARE
                )
        );

        fisherExactTest.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.FISHER_EXACT
                )
        );

        simpleRegression.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.SIMPLE_REGRESSION
                )
        );

        multipleRegression.addActionListener(event ->
                showAdditionalStatisticalTest(
                        StatisticalTestsGUI.MULTIPLE_REGRESSION
                )
        );


        /* Open the existing R plot panel. */
        plot_panel.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();

                if (selIndex < 0) {
                    showWarning("Load and select a table before plotting.");
                    return;
                }

                try {
                    ensureRDirectory();
                    writeCurrentTableToTemporaryFile(selIndex);

                    String[] colnames =
                            dset.get(selIndex).getTitleStrings();

                    new Rplots(colnames);
                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The plot panel could not be opened.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });


        mainframe.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                System.exit(0);
            }
        });

        mainframe.setSize(900, 600);
        mainframe.setLocationRelativeTo(null);
        mainframe.setVisible(true);
    }


    /*
     * Displays options required before loading a text or CSV file.
     */
    private void showLoadOptionsDialog(
            final File inputFile,
            final JComboBox<String> rowcolselect
    ) {

        final JDialog dialog = new JDialog(
                mainframe,
                "Give information on the data file",
                true
        );

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new LineBorder(Color.RED));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(6, 8, 6, 8);

        JLabel filelabel = new JLabel("Data File Type:");
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.gridwidth = 2;
        panel.add(filelabel, constraints);

        JRadioButton btextspace =
                new JRadioButton("Space/Tab separated text file");
        btextspace.setActionCommand("spacetab");
        btextspace.setSelected(true);

        JRadioButton btextcsv =
                new JRadioButton("Comma Separated text file (csv)");
        btextcsv.setActionCommand("csv");

        ButtonGroup bgfiletype = new ButtonGroup();
        bgfiletype.add(btextspace);
        bgfiletype.add(btextcsv);

        constraints.gridy = 1;
        panel.add(btextspace, constraints);
        constraints.gridy = 2;
        panel.add(btextcsv, constraints);

        JLabel numlabel =
                new JLabel("Lines to be skipped before data:");
        final JFormattedTextField tf =
                new JFormattedTextField(NumberFormat.getIntegerInstance());
        tf.setColumns(6);
        tf.setValue(0);

        constraints.gridy = 3;
        constraints.gridwidth = 1;
        panel.add(numlabel, constraints);
        constraints.gridx = 1;
        panel.add(tf, constraints);

        JRadioButton headeryes =
                new JRadioButton("First data line has column headers");
        headeryes.setActionCommand("header_yes");
        headeryes.setSelected(true);

        JRadioButton headerno =
                new JRadioButton("First data line has no column header");
        headerno.setActionCommand("header_no");

        ButtonGroup bgheader = new ButtonGroup();
        bgheader.add(headeryes);
        bgheader.add(headerno);

        constraints.gridx = 0;
        constraints.gridy = 4;
        constraints.gridwidth = 2;
        panel.add(headeryes, constraints);
        constraints.gridy = 5;
        panel.add(headerno, constraints);

        JButton loadButton = new JButton("Load Data File");
        constraints.gridy = 6;
        constraints.anchor = GridBagConstraints.CENTER;
        constraints.fill = GridBagConstraints.NONE;
        panel.add(loadButton, constraints);

        loadButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int skipLine;

                try {
                    tf.commitEdit();
                    Object value = tf.getValue();
                    skipLine = value instanceof Number
                            ? ((Number) value).intValue()
                            : Integer.parseInt(tf.getText().trim());
                } catch (Exception exception) {
                    showWarning(
                            "Lines to skip must be a non-negative integer."
                    );
                    return;
                }

                if (skipLine < 0) {
                    showWarning(
                            "Lines to skip cannot be negative."
                    );
                    return;
                }

                String titleStatus =
                        bgheader.getSelection().getActionCommand();
                String inputType =
                        bgfiletype.getSelection().getActionCommand();

                try {
                    DataSet temporaryDataSet = new DataSet(
                            inputFile.getAbsolutePath(),
                            inputType,
                            skipLine,
                            titleStatus
                    );

                    if (temporaryDataSet.getMismatchAtLine() != -1) {
                        showError(
                                "Data columns mismatch at line "
                                        + temporaryDataSet.getMismatchAtLine()
                                        + ".\nNot all rows contain the same number "
                                        + "of elements."
                        );
                        return;
                    }

                    JTable loadedTable = new JTable();
                    JScrollPane loadedPane = new JScrollPane(loadedTable);

                    new setTableProperties(
                            loadedTable,
                            loadedPane,
                            selectedRows,
                            selectedColumns,
                            rowcolselect
                    );

                    int nrows = temporaryDataSet.getNumberOfRows();
                    int ncols = temporaryDataSet.getNumberOfColumns();
                    Object[][] data = temporaryDataSet.getDataMatrix();
                    String[] columnNames =
                            temporaryDataSet.getTitleStrings();

                    if (data == null || columnNames == null) {
                        showError(
                                "The selected file could not be read as a table."
                        );
                        return;
                    }

                    loadedTable.setModel(
                            new MyTableModel(
                                    data,
                                    columnNames,
                                    nrows,
                                    ncols
                            )
                    );
                    loadedTable.setFillsViewportHeight(true);
                    applySelectionMode(loadedTable);

                    dset.add(temporaryDataSet);
                    table.add(loadedTable);
                    table_pane.add(loadedPane);
                    tabbed_pane_names.add(inputFile.getName());

                    tabbed_pane.addTab(
                            inputFile.getName(),
                            null,
                            loadedPane,
                            inputFile.getAbsolutePath()
                    );
                    tabbed_pane.setSelectedIndex(
                            tabbed_pane.getTabCount() - 1
                    );

                    clearStoredSelection();
                    dialog.dispose();

                } catch (RuntimeException exception) {
                    exception.printStackTrace();
                    showError(
                            "The selected file could not be loaded.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });

        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setMinimumSize(new Dimension(460, 320));
        dialog.setLocationRelativeTo(mainframe);
        dialog.setVisible(true);
    }


    /*
     * Saves or removes rows/columns using the existing action class.
     */
    private void saveOrRemoveSelection(
            String action,
            boolean columnOperation,
            JComboBox<String> rowcolselect
    ) {

        int selIndex = getSelectedDataSetIndex();

        if (selIndex < 0) {
            showWarning("Load and select a table first.");
            return;
        }

        syncSelectionFromActiveTable();

        if (columnOperation) {

            if (!ALLOW_COLUMN_SELECTION) {
                showWarning(
                        "Choose Column Select before selecting columns."
                );
                return;
            }

            if (selectedColumns.isEmpty()) {
                showWarning("No column has been selected.");
                return;
            }

            if (
                    "remove".equals(action)
                    && selectedColumns.size()
                    >= dset.get(selIndex).getNumberOfColumns()
            ) {
                showWarning(
                        "At least one column must remain in the table."
                );
                return;
            }

        } else {

            if (!ALLOW_ROW_SELECTION) {
                showWarning("Choose Row Select before selecting rows.");
                return;
            }

            if (selectedRows.isEmpty()) {
                showWarning("No row has been selected.");
                return;
            }
        }

        int previousTabCount = tabbed_pane.getTabCount();

        try {
            new saveRemoveRowColumn(
                    dset,
                    table,
                    tabbed_pane,
                    selectedColumns,
                    selectedRows,
                    rowcolselect,
                    table_pane,
                    tabbed_pane_names,
                    ALLOW_COLUMN_SELECTION,
                    ALLOW_ROW_SELECTION,
                    action
            );

            if (tabbed_pane.getTabCount() > previousTabCount) {
                tabbed_pane.setSelectedIndex(
                        tabbed_pane.getTabCount() - 1
                );
                applySelectionMode(table.get(table.size() - 1));
            }

            String item = columnOperation ? "column(s)" : "row(s)";
            String verb = "save".equals(action)
                    ? "Selected " + item + " were added under a new tab."
                    : "Remaining " + item + " were added under a new tab.";

            showInformation(verb);
            clearStoredSelection();

        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError(
                    "The selected table operation failed.\n"
                            + safeMessage(exception)
            );
        }
    }


    /*
     * Opens the subset dialog and executes the generated R script.
     */
    private void showSubsetDialog(final JComboBox<String> rowcolselect) {

        final JFrame frame = new JFrame("Input the filter command");
        JInternalFrame iframe = new JInternalFrame("Subset");
        JPanel panel = new JPanel(new GridBagLayout());

        JLabel instructlabel = new JLabel(
                "Type an R filtering condition and click Subset"
        );
        final JTextField commandField = new JTextField(40);
        JButton subsetButton = new JButton("Subset");
        JButton helpButton = new JButton("Need help?");

        new subsetCurrentTableGUI(
                frame,
                iframe,
                panel,
                instructlabel,
                commandField,
                subsetButton,
                helpButton
        );

        subsetButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();
                String condition = commandField.getText().trim();

                if (selIndex < 0 || condition.isEmpty()) {
                    showWarning(
                            "Load a table and type a filtering condition first."
                    );
                    return;
                }

                try {
                    ensureRDirectory();
                    writeCurrentTableToTemporaryFile(selIndex);
                    Files.deleteIfExists(FILTERED_OUTPUT_FILE);

                    String script =
                            "df <- read.csv(file=\""
                                    + rQuote(TEMP_TABLE_FILE.toAbsolutePath().toString())
                                    + "\", header=TRUE, check.names=FALSE, "
                                    + "stringsAsFactors=FALSE)\n"
                                    + "dsub <- subset(df, "
                                    + condition
                                    + ")\n"
                                    + "write.csv(dsub, file=\""
                                    + rQuote(FILTERED_OUTPUT_FILE
                                            .toAbsolutePath().toString())
                                    + "\", row.names=FALSE, na=\"\")\n";

                    writeRScript(FILTER_SCRIPT, script);
                    String parentName = tabbed_pane.getTitleAt(selIndex);

                    runRScriptAsync(
                            FILTER_SCRIPT,
                            "Subsetting data",
                            new Runnable() {
                                @Override
                                public void run() {
                                    if (loadGeneratedTable(
                                            parentName,
                                            rowcolselect
                                    )) {
                                        frame.dispose();
                                        showInformation(
                                                "The subset table was loaded "
                                                        + "under a new tab."
                                        );
                                    }
                                }
                            }
                    );

                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The subset operation could not be started.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });

        helpButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                JTextPane textPane = new JTextPane();
                new setTextForSubsetTableHelp(textPane);

                JFrame helpFrame = new JFrame("Subset help");
                helpFrame.setDefaultCloseOperation(
                        WindowConstants.DISPOSE_ON_CLOSE
                );
                helpFrame.getContentPane().add(
                        new JScrollPane(textPane),
                        BorderLayout.CENTER
                );
                helpFrame.setSize(620, 420);
                helpFrame.setLocationRelativeTo(mainframe);
                helpFrame.setVisible(true);
            }
        });

        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.add(panel);
        frame.pack();
        frame.setMinimumSize(new Dimension(600, 230));
        frame.setLocationRelativeTo(mainframe);
        frame.setVisible(true);
    }


    /*
     * Opens the rounding dialog. The original dataset is copied before any
     * value is changed so that rounding creates a new table without silently
     * modifying the source tab.
     */
    private void showRoundupDialog(final JComboBox<String> rowcolselect) {

        final JFrame frame =
                new JFrame("Set the number of digits for roundup");
        JPanel panel = new JPanel(new GridBagLayout());

        JLabel instructlabel = new JLabel(
                "<html>Set the rounding format.<br>"
                        + "For example, 0.00 rounds to two decimal places."
                        + "</html>"
        );
        final JTextField formatField = new JTextField("0.000", 12);
        JButton roundButton = new JButton("RoundUp");

        new roundupGUI(
                panel,
                instructlabel,
                formatField,
                roundButton
        );

        roundButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();
                syncSelectionFromActiveTable();
                String format = formatField.getText().trim();

                if (selIndex < 0) {
                    showWarning("Load and select a table first.");
                    return;
                }

                if (!ALLOW_COLUMN_SELECTION || selectedColumns.isEmpty()) {
                    showWarning(
                            "Choose Column Select and select at least one column."
                    );
                    return;
                }

                if (!ROUNDING_PATTERN.matcher(format).matches()) {
                    showWarning(
                            "Use a format containing only zeroes and at most "
                                    + "one decimal point, for example 0.000."
                    );
                    return;
                }

                DataSet source = dset.get(selIndex);
                int nrows = source.getNumberOfRows();
                int ncols = source.getNumberOfColumns();
                Object[][] sourceData = source.getDataMatrix();
                String[] columnNames = source.getTitleStrings();
                Object[][] roundedData = copyMatrix(
                        sourceData,
                        nrows,
                        ncols
                );

                DecimalFormatSymbols symbols =
                        DecimalFormatSymbols.getInstance(Locale.US);
                DecimalFormat decimalFormat =
                        new DecimalFormat(format, symbols);
                decimalFormat.setGroupingUsed(false);

                try {
                    for (int row = 0; row < nrows; row++) {
                        for (int index = 0;
                             index < selectedColumns.size();
                             index++) {

                            int column = selectedColumns.get(index);
                            Object value = roundedData[row][column];

                            if (isMissingValue(value)) {
                                continue;
                            }

                            double numericValue = Double.parseDouble(
                                    value.toString().trim()
                            );

                            if (!Double.isFinite(numericValue)) {
                                throw new NumberFormatException(
                                        "non-finite number"
                                );
                            }

                            roundedData[row][column] =
                                    decimalFormat.format(numericValue);
                        }
                    }

                    ensureRDirectory();
                    Files.deleteIfExists(FILTERED_OUTPUT_FILE);
                    Files.deleteIfExists(TEMP_TABLE_FILE);

                    new writeObjectData(
                            roundedData,
                            nrows,
                            ncols,
                            columnNames,
                            TEMP_TABLE_FILE.toString()
                    );

                    if (!Files.exists(TEMP_TABLE_FILE)) {
                        throw new IOException(
                                "The rounded temporary table was not created."
                        );
                    }

                    String parentName = tabbed_pane.getTitleAt(selIndex);

                    if (loadGeneratedTable(parentName, rowcolselect)) {
                        frame.dispose();
                        showInformation(
                                "A new table with rounded columns was "
                                        + "loaded under a new tab."
                        );
                    }

                } catch (NumberFormatException exception) {
                    showError(
                            "At least one selected cell is not numeric.\n"
                                    + "No changes were made to the original table."
                    );
                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The rounding operation failed.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });

        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.add(panel);
        frame.pack();
        frame.setMinimumSize(new Dimension(540, 230));
        frame.setLocationRelativeTo(mainframe);
        frame.setVisible(true);
    }


    /*
     * Opens the sorting dialog and executes the generated R script.
     */
    private void showSortDialog(final JComboBox<String> rowcolselect) {

        final JFrame frame = new JFrame(
                "Options for sorting table by one or more columns"
        );
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new LineBorder(Color.RED));

        JLabel col1 = new JLabel("First sorting column (required)");
        final JTextField jc1 = new JTextField(24);
        JLabel col2 = new JLabel("Second sorting column (optional)");
        final JTextField jc2 = new JTextField(24);
        JLabel col3 = new JLabel("Third sorting column (optional)");
        final JTextField jc3 = new JTextField(24);
        JLabel orderLabel = new JLabel("Sorting order:");

        JRadioButton ascendingButton = new JRadioButton("Ascending");
        ascendingButton.setActionCommand("Ascending");
        ascendingButton.setSelected(true);
        JRadioButton descendingButton = new JRadioButton("Descending");
        descendingButton.setActionCommand("Descending");
        ButtonGroup orderGroup = new ButtonGroup();
        orderGroup.add(ascendingButton);
        orderGroup.add(descendingButton);

        JLabel naLabel = new JLabel("Position of missing values:");
        JRadioButton naBeginning = new JRadioButton("beginning");
        naBeginning.setActionCommand("beginning");
        JRadioButton naEnd = new JRadioButton("end");
        naEnd.setActionCommand("end");
        naEnd.setSelected(true);
        ButtonGroup naGroup = new ButtonGroup();
        naGroup.add(naBeginning);
        naGroup.add(naEnd);

        JButton sortButton = new JButton("Sort");

        new sortingGUI(
                panel,
                col1,
                jc1,
                col2,
                jc2,
                col3,
                jc3,
                orderLabel,
                ascendingButton,
                descendingButton,
                orderGroup,
                naLabel,
                naBeginning,
                naEnd,
                naGroup,
                sortButton
        );

        sortButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();

                if (selIndex < 0) {
                    showWarning("Load and select a table first.");
                    return;
                }

                List<String> sortColumns = new ArrayList<String>();
                addIfNotBlank(sortColumns, jc1.getText());
                addIfNotBlank(sortColumns, jc2.getText());
                addIfNotBlank(sortColumns, jc3.getText());

                if (sortColumns.isEmpty()) {
                    showWarning("The first sorting column is required.");
                    return;
                }

                DataSet selectedDataSet = dset.get(selIndex);

                for (String columnName : sortColumns) {
                    if (!containsColumn(selectedDataSet, columnName)) {
                        showWarning(
                                "Column not found: " + columnName
                        );
                        return;
                    }
                }

                boolean decreasing =
                        "Descending".equals(
                                orderGroup.getSelection().getActionCommand()
                        );
                boolean naLast =
                        "end".equals(
                                naGroup.getSelection().getActionCommand()
                        );

                try {
                    ensureRDirectory();
                    writeCurrentTableToTemporaryFile(selIndex);
                    Files.deleteIfExists(FILTERED_OUTPUT_FILE);

                    StringBuilder orderArguments = new StringBuilder();

                    for (int i = 0; i < sortColumns.size(); i++) {
                        if (i > 0) {
                            orderArguments.append(", ");
                        }

                        orderArguments.append("df[[\"")
                                .append(rQuote(sortColumns.get(i)))
                                .append("\"]]");
                    }

                    String script =
                            "df <- read.csv(file=\""
                                    + rQuote(TEMP_TABLE_FILE.toAbsolutePath().toString())
                                    + "\", header=TRUE, check.names=FALSE, "
                                    + "stringsAsFactors=FALSE)\n"
                                    + "ord <- order("
                                    + orderArguments
                                    + ", decreasing="
                                    + (decreasing ? "TRUE" : "FALSE")
                                    + ", na.last="
                                    + (naLast ? "TRUE" : "FALSE")
                                    + ")\n"
                                    + "dsub <- df[ord, , drop=FALSE]\n"
                                    + "write.csv(dsub, file=\""
                                    + rQuote(FILTERED_OUTPUT_FILE
                                            .toAbsolutePath().toString())
                                    + "\", row.names=FALSE, na=\"\")\n";

                    writeRScript(SORT_SCRIPT, script);
                    String parentName = tabbed_pane.getTitleAt(selIndex);

                    runRScriptAsync(
                            SORT_SCRIPT,
                            "Sorting data",
                            new Runnable() {
                                @Override
                                public void run() {
                                    if (loadGeneratedTable(
                                            parentName,
                                            rowcolselect
                                    )) {
                                        frame.dispose();
                                        showInformation(
                                                "The sorted table was loaded "
                                                        + "under a new tab."
                                        );
                                    }
                                }
                            }
                    );

                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The sorting operation could not be started.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });

        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.add(panel, BorderLayout.CENTER);
        frame.pack();
        frame.setMinimumSize(new Dimension(500, 560));
        frame.setLocationRelativeTo(mainframe);
        frame.setVisible(true);
    }


    /*
     * Opens the grouping dialog and executes the generated dplyr script.
     */
    private void showGroupingDialog(final JComboBox<String> rowcolselect) {

        final JFrame frame = new JFrame(
                "Options for grouping and summarizing data"
        );
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new LineBorder(Color.RED));

        JLabel col1 = new JLabel("First grouping column (required)");
        final JTextField jc1 = new JTextField();
        JLabel col2 = new JLabel("Second grouping column (optional)");
        final JTextField jc2 = new JTextField();
        JLabel col3 = new JLabel("Third grouping column (optional)");
        final JTextField jc3 = new JTextField();
        JLabel col4 = new JLabel("Column to summarize (required)");
        final JTextField jc4 = new JTextField();
        JLabel col5 = new JLabel("Summary by");

        String[] functionNames = {
                "arithmetic mean",
                "median",
                "geometric mean",
                "harmonic mean",
                "minimum value",
                "maximum value"
        };
        final JComboBox<String> functionBox =
                new JComboBox<String>(functionNames);
        JButton groupButton = new JButton("Group and Summarize");

        new groupingGUI(
                panel,
                col1,
                jc1,
                col2,
                jc2,
                col3,
                jc3,
                col4,
                jc4,
                col5,
                functionBox,
                groupButton
        );

        groupButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) {

                int selIndex = getSelectedDataSetIndex();

                if (selIndex < 0) {
                    showWarning("Load and select a table first.");
                    return;
                }

                List<String> groupingColumns = new ArrayList<String>();
                addIfNotBlank(groupingColumns, jc1.getText());
                addIfNotBlank(groupingColumns, jc2.getText());
                addIfNotBlank(groupingColumns, jc3.getText());
                String summaryColumn = jc4.getText().trim();

                if (groupingColumns.isEmpty()) {
                    showWarning("The first grouping column is required.");
                    return;
                }

                if (summaryColumn.isEmpty()) {
                    showWarning("A column to summarize is required.");
                    return;
                }

                DataSet selectedDataSet = dset.get(selIndex);

                for (String columnName : groupingColumns) {
                    if (!containsColumn(selectedDataSet, columnName)) {
                        showWarning(
                                "Grouping column not found: " + columnName
                        );
                        return;
                    }
                }

                if (!containsColumn(selectedDataSet, summaryColumn)) {
                    showWarning(
                            "Summary column not found: " + summaryColumn
                    );
                    return;
                }

                String rFunction = mapSummaryFunction(
                        String.valueOf(functionBox.getSelectedItem())
                );

                try {
                    ensureRDirectory();
                    writeCurrentTableToTemporaryFile(selIndex);
                    Files.deleteIfExists(FILTERED_OUTPUT_FILE);

                    StringBuilder groupVector = new StringBuilder("c(");

                    for (int i = 0; i < groupingColumns.size(); i++) {
                        if (i > 0) {
                            groupVector.append(", ");
                        }

                        groupVector.append("\"")
                                .append(rQuote(groupingColumns.get(i)))
                                .append("\"");
                    }
                    groupVector.append(")");

                    String utilitiesPath = R_DIRECTORY
                            .resolve("my_R_utilities.r")
                            .toAbsolutePath()
                            .toString();

                    String script =
                            "if (!requireNamespace(\"dplyr\", quietly=TRUE)) "
                                    + "stop(\"The dplyr package is required.\")\n"
                                    + "library(dplyr)\n"
                                    + "source(\""
                                    + rQuote(utilitiesPath)
                                    + "\")\n"
                                    + "df <- read.csv(file=\""
                                    + rQuote(TEMP_TABLE_FILE.toAbsolutePath().toString())
                                    + "\", header=TRUE, check.names=FALSE, "
                                    + "stringsAsFactors=FALSE)\n"
                                    + "grouped_dat <- df %>% "
                                    + "group_by(across(all_of("
                                    + groupVector
                                    + "))) %>% "
                                    + "summarise(summary="
                                    + rFunction
                                    + "(.data[[\""
                                    + rQuote(summaryColumn)
                                    + "\"]]), .groups=\"drop\")\n"
                                    + "write.csv(grouped_dat, file=\""
                                    + rQuote(FILTERED_OUTPUT_FILE
                                            .toAbsolutePath().toString())
                                    + "\", row.names=FALSE, na=\"\")\n";

                    writeRScript(GROUP_SCRIPT, script);
                    String parentName = tabbed_pane.getTitleAt(selIndex);

                    runRScriptAsync(
                            GROUP_SCRIPT,
                            "Grouping data",
                            new Runnable() {
                                @Override
                                public void run() {
                                    if (loadGeneratedTable(
                                            parentName,
                                            rowcolselect
                                    )) {
                                        frame.dispose();
                                        showInformation(
                                                "The grouped and summarized table "
                                                        + "was loaded under a new tab."
                                        );
                                    }
                                }
                            }
                    );

                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The grouping operation could not be started.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        });

        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.add(panel, BorderLayout.CENTER);
        frame.pack();
        frame.setMinimumSize(new Dimension(500, 520));
        frame.setLocationRelativeTo(mainframe);
        frame.setVisible(true);
    }


    /*
     * Calculates basic statistics for all selected numeric columns.
     */
    private void showBasicStatistics() {

        int selIndex = getSelectedDataSetIndex();

        if (selIndex < 0) {
            showWarning("Load and select a table first.");
            return;
        }

        syncSelectionFromActiveTable();

        if (!ALLOW_COLUMN_SELECTION || selectedColumns.isEmpty()) {
            showWarning(
                    "Choose Column Select and select one or more numeric columns."
            );
            return;
        }

        String[] statisticNames = {
                "Sum",
                "Mean",
                "Sample variance",
                "Sample standard deviation",
                "Skewness",
                "Kurtosis",
                "Minimum",
                "First quartile",
                "Median",
                "Third quartile",
                "Maximum"
        };

        DataSet selectedDataSet = dset.get(selIndex);
        String[] columnNames = selectedDataSet.getTitleStrings();
        Object[][] resultData = new Object[
                statisticNames.length
        ][selectedColumns.size() + 1];
        String[] resultHeaders = new String[selectedColumns.size() + 1];
        resultHeaders[0] = "Statistic";

        try {
            for (int row = 0; row < statisticNames.length; row++) {
                resultData[row][0] = statisticNames[row];
            }

            for (int index = 0;
                 index < selectedColumns.size();
                 index++) {

                int column = selectedColumns.get(index);
                resultHeaders[index + 1] = columnNames[column];

                ArrayList<Double> numericValues =
                        extractNumericColumn(selectedDataSet, column);

                if (numericValues.size() < 2) {
                    throw new IllegalArgumentException(
                            "Column "
                                    + columnNames[column]
                                    + " must contain at least two numeric values."
                    );
                }

                ArrayList<Double> statistics =
                        new ArrayList<Double>();
                BasicStat.vitalStatistics(numericValues, statistics);

                for (int row = 0; row < statistics.size(); row++) {
                    resultData[row][index + 1] = statistics.get(row);
                }
            }

            JTable resultTable = new JTable(resultData, resultHeaders);
            resultTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
            resultTable.setEnabled(false);

            StatisticalResultDialog.showTable(
                    mainframe,
                    "Basic statistics",
                    resultTable,
                    "The table shows descriptive statistics for the selected "
                            + "numeric columns. Missing values are excluded from "
                            + "each column before calculation."
            );

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError(
                    "Basic statistics could not be calculated.\n"
                            + safeMessage(exception)
            );
        }
    }


    /*
     * Calculates Pearson correlation for exactly two selected columns.
     */
    private void showPearsonCorrelation() {

        int selIndex = getSelectedDataSetIndex();

        if (selIndex < 0) {
            showWarning("Load and select a table first.");
            return;
        }

        syncSelectionFromActiveTable();

        if (!ALLOW_COLUMN_SELECTION || selectedColumns.size() != 2) {
            showWarning(
                    "Choose Column Select and select exactly two numeric columns."
            );
            return;
        }

        DataSet selectedDataSet = dset.get(selIndex);
        int firstColumn = selectedColumns.get(0);
        int secondColumn = selectedColumns.get(1);

        try {
            PairedFloatData pairedData = extractPairedFloatColumns(
                    selectedDataSet,
                    firstColumn,
                    secondColumn
            );

            if (pairedData.first.size() < 2) {
                showWarning(
                        "At least two complete numeric pairs are required."
                );
                return;
            }

            PearsonCorrelation correlation = new PearsonCorrelation(
                    pairedData.first,
                    pairedData.second
            );

            float value = correlation.getPearsonCorrelation();

            if (Float.isNaN(value)) {
                showError(
                        "Pearson correlation is undefined for the selected "
                                + "data, or R could not complete the calculation."
                );
                return;
            }

            String[] names = selectedDataSet.getTitleStrings();

            Map<String, String> resultValues =
                    new LinkedHashMap<String, String>();
            resultValues.put("TEST", "Pearson correlation");
            resultValues.put("N", Integer.toString(pairedData.first.size()));
            resultValues.put("EFFECT_NAME", "Pearson r");
            resultValues.put("EFFECT", Float.toString(value));

            String direction = value > 0
                    ? "positive"
                    : value < 0 ? "negative" : "no";
            String strength = correlationStrength(Math.abs(value));

            StatisticalResultDialog.showSimple(
                    mainframe,
                    "Pearson correlation",
                    resultValues,
                    "The selected variables have a "
                            + strength
                            + " "
                            + direction
                            + " linear relationship. Correlation describes "
                            + "association and does not by itself establish "
                            + "causation.",
                    "Variables: "
                            + names[firstColumn]
                            + " and "
                            + names[secondColumn]
                            + System.lineSeparator()
                            + "Complete numeric pairs used: "
                            + pairedData.first.size()
            );

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError(
                    "Pearson correlation could not be calculated.\n"
                            + safeMessage(exception)
            );
        }
    }


    /*
     * Runs a paired or independent two-sample t-test for two selected columns.
     */
    private void showTTest() {

        int selIndex = getSelectedDataSetIndex();

        if (selIndex < 0) {
            showWarning("Load and select a table first.");
            return;
        }

        syncSelectionFromActiveTable();

        if (!ALLOW_COLUMN_SELECTION || selectedColumns.size() != 2) {
            showWarning(
                    "Choose Column Select and select exactly two numeric columns."
            );
            return;
        }

        Object[] options = {"Paired", "Independent", "Cancel"};
        int choice = JOptionPane.showOptionDialog(
                mainframe,
                "Choose the type of t-test.",
                "t-test",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.QUESTION_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice != 0 && choice != 1) {
            return;
        }

        final boolean paired = choice == 0;
        final DataSet selectedDataSet = dset.get(selIndex);
        final int firstColumn = selectedColumns.get(0);
        final int secondColumn = selectedColumns.get(1);
        final ArrayList<Float> firstData;
        final ArrayList<Float> secondData;

        try {
            if (paired) {
                PairedFloatData pairedData = extractPairedFloatColumns(
                        selectedDataSet,
                        firstColumn,
                        secondColumn
                );
                firstData = pairedData.first;
                secondData = pairedData.second;
            } else {
                firstData = extractFloatColumn(
                        selectedDataSet,
                        firstColumn
                );
                secondData = extractFloatColumn(
                        selectedDataSet,
                        secondColumn
                );
            }

            if (firstData.size() < 2 || secondData.size() < 2) {
                showWarning(
                        "Each t-test dataset must contain at least two "
                                + "numeric values."
                );
                return;
            }

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        }

        final JDialog progressDialog = createProgressDialog(
                "Running t-test"
        );

        SwingWorker<TTest, Void> worker = new SwingWorker<TTest, Void>() {
            @Override
            protected TTest doInBackground() {
                return new TTest(paired, firstData, secondData);
            }

            @Override
            protected void done() {
                progressDialog.dispose();

                try {
                    TTest test = get();
                    String error = getTTestError(test);

                    if (error != null && !error.trim().isEmpty()) {
                        showError(
                                "The t-test could not be completed.\n" + error
                        );
                        return;
                    }

                    String report = test.getResultString();

                    if (report == null || report.trim().isEmpty()) {
                        StringBuilder summary = new StringBuilder();
                        appendNonBlank(summary, test.getStatistics());
                        appendNonBlank(summary, test.df());
                        appendNonBlank(summary, test.getPValue());
                        report = summary.toString();
                    }

                    StringBuilder markedReport = new StringBuilder();
                    markedReport.append("STATTOOL_TEST=")
                            .append(paired
                                    ? "Paired t-test"
                                    : "Independent Welch t-test")
                            .append(System.lineSeparator())
                            .append("STATTOOL_H0=The population mean difference equals 0.")
                            .append(System.lineSeparator())
                            .append("STATTOOL_HA=The population mean difference is not 0.")
                            .append(System.lineSeparator())
                            .append("STATTOOL_ALPHA=0.05")
                            .append(System.lineSeparator())
                            .append("STATTOOL_NULL_VALUE=0")
                            .append(System.lineSeparator());
                    appendResultMarker(
                            markedReport,
                            "STATISTIC",
                            valueAfterEquals(test.getStatistics())
                    );
                    appendResultMarker(
                            markedReport,
                            "DF",
                            valueAfterEquals(test.df())
                    );
                    appendResultMarker(
                            markedReport,
                            "PVALUE",
                            valueAfterEquals(test.getPValue())
                    );
                    markedReport.append(report);

                    String[] columnNames = selectedDataSet.getTitleStrings();
                    String parameters =
                            "Design: "
                            + (paired
                                    ? "Paired observations"
                                    : "Independent samples; Welch variance correction")
                            + System.lineSeparator()
                            + "First column: "
                            + columnNames[firstColumn]
                            + System.lineSeparator()
                            + "Second column: "
                            + columnNames[secondColumn]
                            + System.lineSeparator()
                            + "First sample size: "
                            + firstData.size()
                            + System.lineSeparator()
                            + "Second sample size: "
                            + secondData.size();

                    StatisticalResultDialog.show(
                            mainframe,
                            paired ? "Paired t-test" : "Independent t-test",
                            markedReport.toString(),
                            parameters
                    );

                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The t-test could not be completed.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        };

        worker.execute();
        progressDialog.setVisible(true);
    }


    /*
     * Loads the current generated CSV file through the existing helper class.
     */
    private boolean loadGeneratedTable(
            String parentName,
            JComboBox<String> rowcolselect
    ) {

        if (!Files.exists(FILTERED_OUTPUT_FILE)
                && !Files.exists(TEMP_TABLE_FILE)) {
            showError("The generated output file was not created.");
            return false;
        }

        Path fileToLoad = Files.exists(FILTERED_OUTPUT_FILE)
                ? FILTERED_OUTPUT_FILE
                : TEMP_TABLE_FILE;

        int previousTableCount = table.size();

        try {
            new loadFileAsTable(
                    fileToLoad.toString(),
                    dset,
                    table,
                    table_pane,
                    tabbed_pane,
                    selectedRows,
                    selectedColumns,
                    rowcolselect,
                    tabbed_pane_names,
                    parentName
            );

            if (table.size() <= previousTableCount) {
                showError("The generated table could not be loaded.");
                return false;
            }

            JTable newestTable = table.get(table.size() - 1);
            applySelectionMode(newestTable);
            tabbed_pane.setSelectedIndex(tabbed_pane.getTabCount() - 1);
            clearStoredSelection();
            return true;

        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError(
                    "The generated table could not be loaded.\n"
                            + safeMessage(exception)
            );
            return false;
        }
    }


    private void applySelectionMode(JTable currentTable) {

        if (currentTable == null) {
            return;
        }

        if (ALLOW_CELL_SELECTION) {
            currentTable.setCellSelectionEnabled(true);
        } else {
            currentTable.setCellSelectionEnabled(false);
            currentTable.setColumnSelectionAllowed(ALLOW_COLUMN_SELECTION);
            currentTable.setRowSelectionAllowed(ALLOW_ROW_SELECTION);
        }
    }


    private void clearStoredSelection() {
        selectedRows.clear();
        selectedColumns.clear();
    }


    /*
     * Reads the active JTable selection and converts view indices to model
     * indices before data operations are performed.
     */
    private void syncSelectionFromActiveTable() {

        clearStoredSelection();
        int selIndex = getSelectedDataSetIndex();

        if (selIndex < 0 || selIndex >= table.size()) {
            return;
        }

        JTable activeTable = table.get(selIndex);

        for (int viewColumn : activeTable.getSelectedColumns()) {
            selectedColumns.add(
                    activeTable.convertColumnIndexToModel(viewColumn)
            );
        }

        for (int viewRow : activeTable.getSelectedRows()) {
            selectedRows.add(
                    activeTable.convertRowIndexToModel(viewRow)
            );
        }

        Collections.sort(selectedColumns);
        Collections.sort(selectedRows);
    }


    private int getSelectedDataSetIndex() {

        if (tabbed_pane == null) {
            return -1;
        }

        int selectedIndex = tabbed_pane.getSelectedIndex();

        if (selectedIndex < 0
                || selectedIndex >= dset.size()
                || selectedIndex >= table.size()
                || selectedIndex >= table_pane.size()) {
            return -1;
        }

        return selectedIndex;
    }


    private void writeCurrentTableToTemporaryFile(int selectedIndex)
            throws IOException {

        ensureRDirectory();
        Files.deleteIfExists(TEMP_TABLE_FILE);

        new writeCurrentTable(
                dset,
                selectedIndex,
                TEMP_TABLE_FILE.toString()
        );

        if (!Files.exists(TEMP_TABLE_FILE)) {
            throw new IOException(
                    "The temporary data file was not created."
            );
        }
    }


    private void ensureRDirectory() throws IOException {
        Files.createDirectories(R_DIRECTORY);
    }


    private void writeRScript(Path scriptPath, String script)
            throws IOException {

        ensureRDirectory();
        Files.writeString(
                scriptPath,
                script,
                StandardCharsets.UTF_8
        );
    }


    /*
     * Runs R away from the Swing Event Dispatch Thread. Standard output and
     * standard error are merged and consumed concurrently to avoid deadlock.
     */
    private void runRScriptAsync(
            final Path scriptPath,
            String progressTitle,
            final Runnable successAction
    ) {

        final JDialog progressDialog = createProgressDialog(progressTitle);

        SwingWorker<ProcessResult, Void> worker =
                new SwingWorker<ProcessResult, Void>() {

            @Override
            protected ProcessResult doInBackground() throws Exception {
                return executeProcess(
                        new String[]{
                                "Rscript",
                                scriptPath.toAbsolutePath().toString()
                        },
                        60
                );
            }

            @Override
            protected void done() {
                progressDialog.dispose();

                try {
                    ProcessResult result = get();

                    if (result.timedOut) {
                        showError(
                                "The R operation timed out after 60 seconds."
                        );
                        return;
                    }

                    if (result.exitCode != 0) {
                        String details = result.output.trim();
                        showError(
                                "R could not complete the operation."
                                        + (details.isEmpty()
                                        ? ""
                                        : "\n\n" + details)
                        );
                        return;
                    }

                    if (!Files.exists(FILTERED_OUTPUT_FILE)) {
                        showError(
                                "R finished without creating the expected "
                                        + "output file."
                        );
                        return;
                    }

                    successAction.run();

                } catch (Exception exception) {
                    exception.printStackTrace();
                    showError(
                            "The R operation failed.\n"
                                    + safeMessage(exception)
                    );
                }
            }
        };

        worker.execute();
        progressDialog.setVisible(true);
    }


    private ProcessResult executeProcess(
            String[] command,
            int timeoutSeconds
    ) throws IOException, InterruptedException {

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);

        Process process = builder.start();
        StreamCollector collector = new StreamCollector(process);
        Thread collectorThread = new Thread(
                collector,
                "stattool-process-output"
        );
        collectorThread.setDaemon(true);
        collectorThread.start();

        boolean finished = process.waitFor(
                timeoutSeconds,
                TimeUnit.SECONDS
        );

        if (!finished) {
            process.destroyForcibly();
            process.waitFor(5, TimeUnit.SECONDS);
        }

        collectorThread.join(5000);

        if (collector.getFailure() != null) {
            throw collector.getFailure();
        }

        int exitCode = finished ? process.exitValue() : -1;

        return new ProcessResult(
                exitCode,
                collector.getOutput(),
                !finished
        );
    }


    private JDialog createProgressDialog(String title) {

        JDialog dialog = new JDialog(mainframe, title, true);
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        panel.add(
                new JLabel(title + ", please wait..."),
                BorderLayout.CENTER
        );

        JProgressBar progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        panel.add(progressBar, BorderLayout.SOUTH);

        dialog.setContentPane(panel);
        dialog.pack();
        dialog.setLocationRelativeTo(mainframe);
        return dialog;
    }


    private ImageIcon loadIcon(String resourcePath) {

        URL resource = maingui.class
                .getClassLoader()
                .getResource(resourcePath);

        if (resource != null) {
            return new ImageIcon(resource);
        }

        File file = new File(resourcePath);

        if (file.isFile()) {
            return new ImageIcon(file.getPath());
        }

        return new ImageIcon();
    }


    private boolean containsColumn(
            DataSet dataSet,
            String requestedName
    ) {

        if (dataSet == null || requestedName == null) {
            return false;
        }

        String[] names = dataSet.getTitleStrings();

        if (names == null) {
            return false;
        }

        for (String name : names) {
            if (requestedName.equals(name)) {
                return true;
            }
        }

        return false;
    }


    private String mapSummaryFunction(String displayName) {

        if ("median".equals(displayName)) {
            return "med";
        }

        if ("geometric mean".equals(displayName)) {
            return "geometric_mean";
        }

        if ("harmonic mean".equals(displayName)) {
            return "harmonic_mean";
        }

        if ("minimum value".equals(displayName)) {
            return "minimum";
        }

        if ("maximum value".equals(displayName)) {
            return "maximum";
        }

        return "arithmetic_mean";
    }


    private void addIfNotBlank(List<String> values, String text) {

        if (text == null) {
            return;
        }

        String trimmed = text.trim();

        if (!trimmed.isEmpty()) {
            values.add(trimmed);
        }
    }


    private Object[][] copyMatrix(
            Object[][] source,
            int rows,
            int columns
    ) {

        Object[][] copy = new Object[rows][columns];

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                copy[row][column] = source[row][column];
            }
        }

        return copy;
    }


    private ArrayList<Double> extractNumericColumn(
            DataSet dataSet,
            int column
    ) {

        ArrayList<Double> values = new ArrayList<Double>();
        Object[][] matrix = dataSet.getDataMatrix();
        String columnName = dataSet.getTitleStrings()[column];

        for (int row = 0; row < dataSet.getNumberOfRows(); row++) {
            Object value = matrix[row][column];

            if (isMissingValue(value)) {
                continue;
            }

            try {
                double parsed = Double.parseDouble(
                        value.toString().trim()
                );

                if (!Double.isFinite(parsed)) {
                    throw new NumberFormatException();
                }

                values.add(parsed);

            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "Column "
                                + columnName
                                + " contains a nonnumeric value at data row "
                                + (row + 1)
                                + "."
                );
            }
        }

        return values;
    }


    private ArrayList<Float> extractFloatColumn(
            DataSet dataSet,
            int column
    ) {

        ArrayList<Float> values = new ArrayList<Float>();
        Object[][] matrix = dataSet.getDataMatrix();
        String columnName = dataSet.getTitleStrings()[column];

        for (int row = 0; row < dataSet.getNumberOfRows(); row++) {
            Object value = matrix[row][column];

            if (isMissingValue(value)) {
                continue;
            }

            try {
                float parsed = Float.parseFloat(
                        value.toString().trim()
                );

                if (!Float.isFinite(parsed)) {
                    throw new NumberFormatException();
                }

                values.add(parsed);

            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "Column "
                                + columnName
                                + " contains a nonnumeric value at data row "
                                + (row + 1)
                                + "."
                );
            }
        }

        return values;
    }


    private PairedFloatData extractPairedFloatColumns(
            DataSet dataSet,
            int firstColumn,
            int secondColumn
    ) {

        ArrayList<Float> first = new ArrayList<Float>();
        ArrayList<Float> second = new ArrayList<Float>();
        Object[][] matrix = dataSet.getDataMatrix();
        String[] names = dataSet.getTitleStrings();

        for (int row = 0; row < dataSet.getNumberOfRows(); row++) {
            Object firstValue = matrix[row][firstColumn];
            Object secondValue = matrix[row][secondColumn];

            if (isMissingValue(firstValue)
                    || isMissingValue(secondValue)) {
                continue;
            }

            try {
                float firstParsed = Float.parseFloat(
                        firstValue.toString().trim()
                );
                float secondParsed = Float.parseFloat(
                        secondValue.toString().trim()
                );

                if (!Float.isFinite(firstParsed)
                        || !Float.isFinite(secondParsed)) {
                    throw new NumberFormatException();
                }

                first.add(firstParsed);
                second.add(secondParsed);

            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "Columns "
                                + names[firstColumn]
                                + " and "
                                + names[secondColumn]
                                + " contain a nonnumeric value at data row "
                                + (row + 1)
                                + "."
                );
            }
        }

        return new PairedFloatData(first, second);
    }


    private boolean isMissingValue(Object value) {

        if (value == null) {
            return true;
        }

        String text = value.toString().trim();

        return text.isEmpty()
                || "NA".equalsIgnoreCase(text)
                || "NaN".equalsIgnoreCase(text)
                || "null".equalsIgnoreCase(text);
    }


    private String rQuote(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }


    /*
     * Returns the value after the first equals sign in the compact output
     * used by the original t-test helper, for example "t = 2.4".
     */
    private String valueAfterEquals(String value) {

        if (value == null) {
            return "";
        }

        int equals = value.indexOf('=');

        if (equals < 0 || equals == value.length() - 1) {
            return value.trim();
        }

        return value.substring(equals + 1).trim();
    }


    /*
     * Adds one machine-readable result line without changing the original
     * statistical calculation or R report.
     */
    private void appendResultMarker(
            StringBuilder builder,
            String key,
            String value
    ) {

        if (value == null || value.trim().isEmpty()) {
            return;
        }

        builder.append("STATTOOL_")
                .append(key)
                .append('=')
                .append(value.trim())
                .append(System.lineSeparator());
    }


    /*
     * Provides a simple descriptive label for the magnitude of a
     * correlation coefficient. The coefficient calculation is unchanged.
     */
    private String correlationStrength(double absoluteValue) {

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


    private String getTTestError(TTest test) {

        if (test == null) {
            return "The t-test result is unavailable.";
        }

        try {
            Object value = test.getClass()
                    .getMethod("getError")
                    .invoke(test);

            return value == null ? "" : value.toString();

        } catch (ReflectiveOperationException exception) {
            /*
             * Older copies of TTest.java did not expose the process error.
             * The normal result text is still checked below.
             */
            return "";
        }
    }


    private void appendNonBlank(StringBuilder builder, String value) {

        if (value == null || value.trim().isEmpty()) {
            return;
        }

        if (builder.length() > 0) {
            builder.append(System.lineSeparator());
        }

        builder.append(value.trim());
    }


    /*
     * Opens one of the additional statistical-test dialogs for the
     * currently selected data-table tab.
     */
    private void showAdditionalStatisticalTest(String testName) {

        int selectedIndex = getSelectedDataSetIndex();

        if (selectedIndex < 0) {
            showWarning("Load and select a table before running a statistical test.");
            return;
        }

        try {
            new StatisticalTestsGUI(
                    mainframe,
                    dset.get(selectedIndex),
                    testName
            );
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            showError(
                    "The statistical-test dialog could not be opened.\n"
                            + safeMessage(exception)
            );
        }
    }


    private String safeMessage(Throwable throwable) {

        if (throwable == null) {
            return "Unknown error.";
        }

        Throwable cause = throwable;

        while (cause.getCause() != null) {
            cause = cause.getCause();
        }

        String message = cause.getMessage();

        if (message == null || message.trim().isEmpty()) {
            return cause.getClass().getSimpleName();
        }

        return message;
    }


    private void showInformation(String message) {
        JOptionPane.showMessageDialog(
                mainframe,
                message,
                "Stattool",
                JOptionPane.INFORMATION_MESSAGE
        );
    }


    private void showWarning(String message) {
        JOptionPane.showMessageDialog(
                mainframe,
                message,
                "Stattool warning",
                JOptionPane.WARNING_MESSAGE
        );
    }


    private void showError(String message) {
        JOptionPane.showMessageDialog(
                mainframe,
                message,
                "Stattool error",
                JOptionPane.ERROR_MESSAGE
        );
    }


    private static final class PairedFloatData {

        private final ArrayList<Float> first;
        private final ArrayList<Float> second;

        private PairedFloatData(
                ArrayList<Float> first,
                ArrayList<Float> second
        ) {
            this.first = first;
            this.second = second;
        }
    }


    private static final class ProcessResult {

        private final int exitCode;
        private final String output;
        private final boolean timedOut;

        private ProcessResult(
                int exitCode,
                String output,
                boolean timedOut
        ) {
            this.exitCode = exitCode;
            this.output = output == null ? "" : output;
            this.timedOut = timedOut;
        }
    }


    private static final class StreamCollector implements Runnable {

        private final Process process;
        private final StringBuilder output = new StringBuilder();
        private IOException failure;

        private StreamCollector(Process process) {
            this.process = process;
        }

        @Override
        public void run() {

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
                failure = exception;
            }
        }

        private String getOutput() {
            return output.toString();
        }

        private IOException getFailure() {
            return failure;
        }
    }
}
