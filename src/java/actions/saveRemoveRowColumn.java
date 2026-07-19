package actions;

/*
 * Saves or removes selected columns or rows from a table and
 * loads the resulting data under a new tab.
 */

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;

import datatable.DataSet;
import datatable.MyTableModel;

public class saveRemoveRowColumn {

    private static final String TEMP_FILE =
            "./Rscripts_tempFiles/temp_table.csv";

    public saveRemoveRowColumn(
            ArrayList<DataSet> dset,
            ArrayList<JTable> table,
            JTabbedPane tabbed_pane,
            ArrayList<Integer> selectedColumns,
            ArrayList<Integer> selectedRows,
            JComboBox<String> rowcolselect,
            ArrayList<JScrollPane> table_pane,
            ArrayList<String> tabbed_pane_names,
            boolean ALLOW_COLUMN_SELECTION,
            boolean ALLOW_ROW_SELECTION,
            String action
    ) {

        /*
         * Validate the main objects before accessing the selected tab.
         */
        if (
                dset == null
                || table == null
                || tabbed_pane == null
                || table_pane == null
                || tabbed_pane_names == null
        ) {
            showWarning(
                    tabbed_pane,
                    "The table information is not available."
            );
            return;
        }

        if (dset.isEmpty() || tabbed_pane.getTabCount() == 0) {
            showWarning(
                    tabbed_pane,
                    "No data table has been loaded."
            );
            return;
        }

        int selIndex = tabbed_pane.getSelectedIndex();

        if (selIndex < 0 || selIndex >= dset.size()) {
            showWarning(
                    tabbed_pane,
                    "Select a valid data tab first."
            );
            return;
        }

        if (
                rowcolselect == null
                || rowcolselect.getSelectedItem() == null
        ) {
            showWarning(
                    tabbed_pane,
                    "Select either row or column mode."
            );
            return;
        }

        String selection =
                rowcolselect.getSelectedItem().toString();

        if (
                !"Column Select".equals(selection)
                && !"Row Select".equals(selection)
        ) {
            showWarning(
                    tabbed_pane,
                    "Invalid row or column selection mode."
            );
            return;
        }

        if (
                !"save".equals(action)
                && !"remove".equals(action)
        ) {
            showWarning(
                    tabbed_pane,
                    "Invalid table operation."
            );
            return;
        }

        if (
                "Column Select".equals(selection)
                && (
                    selectedColumns == null
                    || selectedColumns.isEmpty()
                )
        ) {
            showWarning(
                    tabbed_pane,
                    "Select at least one column."
            );
            return;
        }

        if (
                "Row Select".equals(selection)
                && (
                    selectedRows == null
                    || selectedRows.isEmpty()
                )
        ) {
            showWarning(
                    tabbed_pane,
                    "Select at least one row."
            );
            return;
        }

        /*
         * Prevent removal of every column because a table with zero
         * columns cannot be displayed or loaded meaningfully.
         */
        if (
                "Column Select".equals(selection)
                && "remove".equals(action)
        ) {

            int totalColumns =
                    dset.get(selIndex).getNumberOfColumns();

            int validSelectedColumns = 0;

            for (Integer column : selectedColumns) {
                if (
                        column != null
                        && column >= 0
                        && column < totalColumns
                ) {
                    validSelectedColumns++;
                }
            }

            if (validSelectedColumns >= totalColumns) {
                showWarning(
                        tabbed_pane,
                        "At least one column must remain in the table."
                );
                return;
            }
        }

        Path tempFile = Paths.get(TEMP_FILE);

        try {

            Path parentDirectory = tempFile.getParent();

            if (parentDirectory != null) {
                Files.createDirectories(parentDirectory);
            }

            /*
             * Delete an old temporary file so that a failed operation
             * cannot accidentally reload an earlier result.
             */
            Files.deleteIfExists(tempFile);

        } catch (IOException exception) {

            showWarning(
                    tabbed_pane,
                    "Could not prepare the temporary data file."
            );

            exception.printStackTrace();
            return;
        }

        /*
         * Perform exactly one requested operation.
         */
        if (
                "Column Select".equals(selection)
                && "save".equals(action)
        ) {

            new writeSelectedColumns(
                    dset,
                    selIndex,
                    selectedColumns,
                    TEMP_FILE
            );

        } else if (
                "Row Select".equals(selection)
                && "save".equals(action)
        ) {

            new writeSelectedRows(
                    dset,
                    selIndex,
                    selectedRows,
                    TEMP_FILE
            );

        } else if (
                "Column Select".equals(selection)
                && "remove".equals(action)
        ) {

            new removeSelectedColumns(
                    dset,
                    selIndex,
                    selectedColumns,
                    TEMP_FILE
            );

        } else if (
                "Row Select".equals(selection)
                && "remove".equals(action)
        ) {

            new removeSelectedRows(
                    dset,
                    selIndex,
                    selectedRows,
                    TEMP_FILE
            );
        }

        /*
         * If writing failed, do not load a stale or incomplete table.
         */
        if (!Files.exists(tempFile)) {
            showWarning(
                    tabbed_pane,
                    "The new data table could not be created."
            );
            return;
        }

        String pname =
                tabbed_pane.getTitleAt(selIndex);

        DataSet dtemp = new DataSet(
                TEMP_FILE,
                "csv",
                0,
                "header_yes"
        );

        /*
         * Do not add invalid data to the program's internal lists.
         */
        if (dtemp.getMismatchAtLine() != -1) {
            showWarning(
                    tabbed_pane,
                    "The generated table has unequal column counts."
            );
            return;
        }

        int nrows = dtemp.getNumberOfRows();
        int ncols = dtemp.getNumberOfColumns();

        if (ncols <= 0) {
            showWarning(
                    tabbed_pane,
                    "The generated table contains no columns."
            );
            return;
        }

        Object[][] dta = dtemp.getDataMatrix();
        String[] colnames = dtemp.getTitleStrings();

        // Create the new table and scroll pane.
        JTable temp_table = new JTable();

        JScrollPane temp_table_pane =
                new JScrollPane(temp_table);

        new setTableProperties(
                temp_table,
                temp_table_pane,
                selectedRows,
                selectedColumns,
                rowcolselect
        );

        temp_table.setModel(
                new MyTableModel(
                        dta,
                        colnames,
                        nrows,
                        ncols
                )
        );

        temp_table.setColumnSelectionAllowed(
                ALLOW_COLUMN_SELECTION
        );

        temp_table.setRowSelectionAllowed(
                ALLOW_ROW_SELECTION
        );

        temp_table.setVisible(true);

        /*
         * Add all corresponding objects together only after the
         * generated dataset has been successfully validated.
         */
        dset.add(dtemp);
        table.add(temp_table);
        table_pane.add(temp_table_pane);

        int dataset_number =
                tabbed_pane.getTabCount();

        String sn =
                pname + "-" + dataset_number;

        tabbed_pane_names.add(sn);

        tabbed_pane.addTab(
                sn,
                null,
                temp_table_pane,
                "Generated data table"
        );

        /*
         * Display the newly created tab immediately.
         */
        tabbed_pane.setSelectedComponent(
                temp_table_pane
        );
    }

    private void showWarning(
            JTabbedPane parent,
            String message
    ) {

        JOptionPane.showMessageDialog(
                parent,
                message,
                "Stattool",
                JOptionPane.WARNING_MESSAGE
        );
    }
}