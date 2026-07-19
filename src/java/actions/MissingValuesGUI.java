package actions;

import datatable.DataSet;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/*
 * User interface for inspecting and handling missing values.
 *
 * Missing-value operations are applied to a copy of the current table.  The
 * original DataSet is not modified; the result is written to CSV and loaded
 * through the existing loadFileAsTable workflow as a new tab.
 */
public class MissingValuesGUI {

    private static final Font LABEL_FONT =
            new Font("Serif", Font.PLAIN, 13);
    private static final Font CONTROL_FONT =
            new Font("Serif", Font.BOLD, 13);
    private static final Font HEADING_FONT =
            new Font("Serif", Font.BOLD, 17);

    private final JFrame owner;
    private final DataSet dataSet;
    private final ArrayList<DataSet> dataSets;
    private final ArrayList<JTable> tables;
    private final ArrayList<JScrollPane> tablePanes;
    private final JTabbedPane tabbedPane;
    private final ArrayList<Integer> selectedRows;
    private final ArrayList<Integer> selectedColumns;
    private final JComboBox<String> rowColumnSelector;
    private final ArrayList<String> tabNames;
    private final String parentName;

    private final Path outputFile =
            Path.of("Rscripts_tempFiles", "missing_values_output.csv");

    private JDialog dialog;
    private JList<String> columnList;
    private JComboBox<String> numericMethodBox;
    private JComboBox<String> categoricalMethodBox;
    private JComboBox<String> identifierMethodBox;
    private JTextField customNumericText;
    private JTextField customCategoryText;
    private JTextField customIdentifierText;
    private JTextArea previewArea;
    private MissingValuesProcessor.ProcessingResult lastPreview;

    public MissingValuesGUI(
            JFrame owner,
            DataSet dataSet,
            ArrayList<DataSet> dataSets,
            ArrayList<JTable> tables,
            ArrayList<JScrollPane> tablePanes,
            JTabbedPane tabbedPane,
            ArrayList<Integer> selectedRows,
            ArrayList<Integer> selectedColumns,
            JComboBox<String> rowColumnSelector,
            ArrayList<String> tabNames,
            String parentName
    ) {
        this.owner = owner;
        this.dataSet = dataSet;
        this.dataSets = dataSets;
        this.tables = tables;
        this.tablePanes = tablePanes;
        this.tabbedPane = tabbedPane;
        this.selectedRows = selectedRows;
        this.selectedColumns = selectedColumns;
        this.rowColumnSelector = rowColumnSelector;
        this.tabNames = tabNames;
        this.parentName = parentName;

        createDialog();
    }

    public static void showSummary(Component owner, DataSet dataSet) {
        MissingValuesProcessor.InspectionResult result =
                MissingValuesProcessor.inspect(dataSet);

        DefaultTableModel model = new DefaultTableModel(
                new String[]{
                        "Column",
                        "Detected type",
                        "Missing",
                        "Missing %",
                        "Valid",
                        "Unique"
                },
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (MissingValuesProcessor.ColumnSummary summary : result.columns) {
            double percentage = result.rowCount == 0
                    ? 0.0
                    : 100.0 * summary.missingCount / result.rowCount;
            model.addRow(new Object[]{
                    summary.columnName,
                    friendlyType(summary.type),
                    summary.missingCount,
                    String.format(Locale.ROOT, "%.2f%%", percentage),
                    summary.validCount,
                    summary.uniqueCount
            });
        }

        JTable table = new JTable(model);
        table.setRowHeight(24);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        int[] widths = {240, 130, 90, 100, 90, 90};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        JTextArea note = new JTextArea(
                "Rows: " + result.rowCount
                        + "\nColumns: " + result.columnCount
                        + "\nRows containing at least one missing value: "
                        + result.rowsWithAnyMissing
                        + "\nCompletely empty rows: "
                        + result.completelyEmptyRows
                        + "\nCompletely empty columns: "
                        + result.completelyEmptyColumns
        );
        note.setEditable(false);
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setFont(LABEL_FONT);
        note.setBorder(BorderFactory.createTitledBorder("Table summary"));

        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(note, BorderLayout.SOUTH);

        JDialog dialog = new JDialog(
                JOptionPane.getFrameForComponent(owner),
                "Missing Value Summary",
                true
        );
        dialog.setLayout(new BorderLayout());
        dialog.add(panel, BorderLayout.CENTER);
        dialog.setSize(860, 590);
        dialog.setMinimumSize(new Dimension(700, 480));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void createDialog() {
        dialog = new JDialog(owner, "Handle Missing Values", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(7, 10, 7, 10);

        JLabel heading = new JLabel("Handle Missing Values");
        heading.setFont(HEADING_FONT);
        addWide(panel, gbc, heading, 0);

        JLabel note = new JLabel(
                "The original table remains unchanged; Apply creates a new table tab."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        note.setForeground(new Color(70, 70, 70));
        addWide(panel, gbc, note, 1);

        String[] names = dataSet.getTitleStrings();
        columnList = new JList<String>(names == null ? new String[0] : names);
        columnList.setSelectionMode(
                ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
        );
        columnList.setVisibleRowCount(8);
        columnList.setFont(CONTROL_FONT);
        selectStartingColumns();

        JLabel columnsLabel = label("Columns to handle *");
        columnsLabel.setToolTipText(
                "Select the columns in which missing values should be removed "
                        + "or replaced. Ctrl-click selects separate columns."
        );
        addPair(
                panel,
                gbc,
                columnsLabel,
                new JScrollPane(columnList),
                label("Recognised missing values"),
                new JLabel("Empty, NA, N/A, NaN and null"),
                2
        );

        numericMethodBox = combo(new String[]{
                "Leave unchanged",
                "Remove rows containing missing values",
                "Replace with mean",
                "Replace with median",
                "Impute with R mice package (PMM)",
                "Impute with R VIM KNN (k = 5)",
                "Replace with minimum",
                "Replace with maximum",
                "Replace with zero",
                "Replace with custom numeric value"
        });
        customNumericText = text("0");
        addPair(
                panel,
                gbc,
                label("Numeric columns"),
                numericMethodBox,
                label("Custom numeric value"),
                customNumericText,
                3
        );

        categoricalMethodBox = combo(new String[]{
                "Leave unchanged",
                "Remove rows containing missing values",
                "Replace with most frequent category",
                "Create Missing category",
                "Replace with custom category"
        });
        customCategoryText = text("Missing");
        addPair(
                panel,
                gbc,
                label("Categorical columns"),
                categoricalMethodBox,
                label("Custom category"),
                customCategoryText,
                4
        );

        identifierMethodBox = combo(new String[]{
                "Leave unchanged",
                "Remove rows containing missing values",
                "Replace with custom text",
                "Generate sequential identifiers"
        });
        customIdentifierText = text("Missing_ID");
        addPair(
                panel,
                gbc,
                label("Text / identifier columns"),
                identifierMethodBox,
                label("Custom text or ID prefix"),
                customIdentifierText,
                5
        );

        previewArea = new JTextArea(9, 76);
        previewArea.setEditable(false);
        previewArea.setLineWrap(true);
        previewArea.setWrapStyleWord(true);
        previewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        previewArea.setText(
                "Choose columns and methods, then select Preview Changes."
        );
        JScrollPane previewPane = new JScrollPane(previewArea);
        previewPane.setBorder(BorderFactory.createTitledBorder("Preview"));
        addWide(panel, gbc, previewPane, 6);

        JButton resetButton = new JButton("Recommended Settings");
        JButton previewButton = new JButton("Preview Changes");
        JButton applyButton = new JButton("Apply to New Tab");
        JButton closeButton = new JButton("Close");
        JButton[] buttons = {
                resetButton, previewButton, applyButton, closeButton
        };
        for (JButton button : buttons) {
            button.setFont(CONTROL_FONT);
            button.setPreferredSize(new Dimension(190, 34));
        }

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 12, 8));
        buttonPanel.setOpaque(false);
        buttonPanel.add(resetButton);
        buttonPanel.add(previewButton);
        buttonPanel.add(applyButton);
        buttonPanel.add(closeButton);
        addWide(panel, gbc, buttonPanel, 7);

        resetButton.addActionListener(event -> resetDefaults());
        previewButton.addActionListener(event -> previewChanges());
        applyButton.addActionListener(event -> applyChanges());
        closeButton.addActionListener(event -> dialog.dispose());

        numericMethodBox.addActionListener(event -> updateCustomFields());
        categoricalMethodBox.addActionListener(event -> updateCustomFields());
        identifierMethodBox.addActionListener(event -> updateCustomFields());
        updateCustomFields();

        dialog.add(new JScrollPane(panel));
        dialog.setSize(1010, 760);
        dialog.setMinimumSize(new Dimension(820, 650));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void selectStartingColumns() {
        if (columnList.getModel().getSize() == 0) {
            return;
        }

        ArrayList<Integer> valid = new ArrayList<Integer>();
        if (selectedColumns != null) {
            for (Integer column : selectedColumns) {
                if (column != null
                        && column >= 0
                        && column < columnList.getModel().getSize()) {
                    valid.add(column);
                }
            }
        }

        if (valid.isEmpty()) {
            int[] all = new int[columnList.getModel().getSize()];
            for (int i = 0; i < all.length; i++) {
                all[i] = i;
            }
            columnList.setSelectedIndices(all);
        } else {
            int[] values = valid.stream().mapToInt(Integer::intValue).toArray();
            columnList.setSelectedIndices(values);
        }
    }

    private void resetDefaults() {
        numericMethodBox.setSelectedItem("Replace with median");
        categoricalMethodBox.setSelectedItem("Create Missing category");
        identifierMethodBox.setSelectedItem("Leave unchanged");
        customNumericText.setText("0");
        customCategoryText.setText("Missing");
        customIdentifierText.setText("Missing_ID");
        lastPreview = null;
        previewArea.setText(
                "Recommended settings restored. Median replacement is robust "
                        + "to numeric outliers, and a separate Missing category "
                        + "does not copy an existing category. Review scientific "
                        + "appropriateness before applying."
        );
        updateCustomFields();
    }

    private void updateCustomFields() {
        customNumericText.setEnabled(
                "Replace with custom numeric value".equals(
                        numericMethodBox.getSelectedItem()
                )
        );
        customCategoryText.setEnabled(
                "Replace with custom category".equals(
                        categoricalMethodBox.getSelectedItem()
                )
        );
        customIdentifierText.setEnabled(
                "Replace with custom text".equals(
                        identifierMethodBox.getSelectedItem()
                )
                        || "Generate sequential identifiers".equals(
                        identifierMethodBox.getSelectedItem()
                )
        );
        lastPreview = null;
    }

    private void previewChanges() {
        try {
            lastPreview = MissingValuesProcessor.process(
                    dataSet,
                    settingsFromPanel()
            );
            previewArea.setText(lastPreview.summary);
            previewArea.setCaretPosition(0);
        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    private void applyChanges() {
        try {
            MissingValuesProcessor.Settings currentSettings =
                    settingsFromPanel();
            MissingValuesProcessor.ProcessingResult result =
                    MissingValuesProcessor.process(dataSet, currentSettings);

            Files.createDirectories(outputFile.getParent());
            new writeObjectData(
                    result.data,
                    result.finalRows,
                    result.columnNames.length,
                    result.columnNames,
                    outputFile.toString()
            );

            if (!Files.isRegularFile(outputFile)) {
                throw new IllegalArgumentException(
                        "The missing-value output file could not be created."
                );
            }

            new loadFileAsTable(
                    outputFile.toString(),
                    dataSets,
                    tables,
                    tablePanes,
                    tabbedPane,
                    selectedRows,
                    selectedColumns,
                    rowColumnSelector,
                    tabNames,
                    parentName + "-missing-values"
            );

            JOptionPane.showMessageDialog(
                    dialog,
                    result.summary,
                    "Missing values handled",
                    JOptionPane.INFORMATION_MESSAGE
            );
            dialog.dispose();
        } catch (Exception exception) {
            showWarning(exception.getMessage());
        }
    }

    private MissingValuesProcessor.Settings settingsFromPanel() {
        int[] selected = columnList.getSelectedIndices();
        if (selected.length == 0) {
            throw new IllegalArgumentException(
                    "Select at least one column."
            );
        }

        MissingValuesProcessor.Settings settings =
                new MissingValuesProcessor.Settings();
        settings.selectedColumns = selected;
        settings.numericMethod = numericMethod();
        settings.categoricalMethod = categoricalMethod();
        settings.identifierMethod = identifierMethod();

        if (settings.numericMethod
                == MissingValuesProcessor.NumericMethod.CUSTOM) {
            try {
                settings.customNumericValue = Double.parseDouble(
                        customNumericText.getText().trim()
                );
                if (!Double.isFinite(settings.customNumericValue)) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException(
                        "Custom numeric value must be a finite number."
                );
            }
        }

        settings.customCategory = customCategoryText.getText();
        settings.customIdentifier = customIdentifierText.getText();
        return settings;
    }

    private MissingValuesProcessor.NumericMethod numericMethod() {
        String value = String.valueOf(numericMethodBox.getSelectedItem());
        if (value.startsWith("Remove")) {
            return MissingValuesProcessor.NumericMethod.REMOVE_ROWS;
        }
        if (value.endsWith("mean")) {
            return MissingValuesProcessor.NumericMethod.MEAN;
        }
        if (value.endsWith("median")) {
            return MissingValuesProcessor.NumericMethod.MEDIAN;
        }
        if (value.toUpperCase(Locale.ROOT).contains("MICE")) {
            return MissingValuesProcessor.NumericMethod.MICE;
        }
        if (value.toUpperCase(Locale.ROOT).contains("KNN")) {
            return MissingValuesProcessor.NumericMethod.KNN;
        }
        if (value.endsWith("minimum")) {
            return MissingValuesProcessor.NumericMethod.MINIMUM;
        }
        if (value.endsWith("maximum")) {
            return MissingValuesProcessor.NumericMethod.MAXIMUM;
        }
        if (value.endsWith("zero")) {
            return MissingValuesProcessor.NumericMethod.ZERO;
        }
        if (value.contains("custom")) {
            return MissingValuesProcessor.NumericMethod.CUSTOM;
        }
        return MissingValuesProcessor.NumericMethod.LEAVE_UNCHANGED;
    }

    private MissingValuesProcessor.CategoricalMethod categoricalMethod() {
        String value = String.valueOf(categoricalMethodBox.getSelectedItem());
        if (value.startsWith("Remove")) {
            return MissingValuesProcessor.CategoricalMethod.REMOVE_ROWS;
        }
        if (value.contains("most frequent")) {
            return MissingValuesProcessor.CategoricalMethod.MODE;
        }
        if (value.contains("Missing category")) {
            return MissingValuesProcessor.CategoricalMethod.MISSING_CATEGORY;
        }
        if (value.contains("custom")) {
            return MissingValuesProcessor.CategoricalMethod.CUSTOM;
        }
        return MissingValuesProcessor.CategoricalMethod.LEAVE_UNCHANGED;
    }

    private MissingValuesProcessor.IdentifierMethod identifierMethod() {
        String value = String.valueOf(identifierMethodBox.getSelectedItem());
        if (value.startsWith("Remove")) {
            return MissingValuesProcessor.IdentifierMethod.REMOVE_ROWS;
        }
        if (value.contains("custom")) {
            return MissingValuesProcessor.IdentifierMethod.CUSTOM;
        }
        if (value.contains("sequential")) {
            return MissingValuesProcessor.IdentifierMethod.GENERATED_ID;
        }
        return MissingValuesProcessor.IdentifierMethod.LEAVE_UNCHANGED;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        return label;
    }

    private static JComboBox<String> combo(String[] values) {
        JComboBox<String> box = new JComboBox<String>(values);
        box.setFont(CONTROL_FONT);
        box.setPreferredSize(new Dimension(330, 28));
        return box;
    }

    private static JTextField text(String value) {
        JTextField field = new JTextField(value, 16);
        field.setFont(LABEL_FONT);
        field.setPreferredSize(new Dimension(260, 28));
        return field;
    }

    private static void addWide(
            JPanel panel,
            GridBagConstraints gbc,
            Component component,
            int row
    ) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        panel.add(component, gbc);
    }

    private static void addPair(
            JPanel panel,
            GridBagConstraints gbc,
            Component firstLabel,
            Component firstControl,
            Component secondLabel,
            Component secondControl,
            int row
    ) {
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;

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
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(
                dialog,
                message == null ? "The operation could not be completed." : message,
                "Missing values",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private static String friendlyType(
            MissingValuesProcessor.ColumnType type
    ) {
        if (type == MissingValuesProcessor.ColumnType.NUMERIC) {
            return "Numeric";
        }
        if (type == MissingValuesProcessor.ColumnType.CATEGORICAL) {
            return "Categorical";
        }
        if (type == MissingValuesProcessor.ColumnType.IDENTIFIER) {
            return "Text / identifier";
        }
        return "Empty";
    }
}
