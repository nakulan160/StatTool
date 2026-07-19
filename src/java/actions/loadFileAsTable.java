package actions;

/*
 * Loads a generated CSV file as a new table under a new tab.
 */

import datatable.DataSet;
import datatable.MyTableModel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;

public class loadFileAsTable {

    public loadFileAsTable(
            String filtered_outfile_name,
            ArrayList<DataSet> dset,
            ArrayList<JTable> table,
            ArrayList<JScrollPane> table_pane,
            JTabbedPane tabbed_pane,
            ArrayList<Integer> selectedRows,
            ArrayList<Integer> selectedColumns,
            JComboBox<String> rowcolselect,
            ArrayList<String> tabbed_pane_names,
            String pname
    ) {

        /*
         * Validate the file name before attempting to load it.
         */
        if (
                filtered_outfile_name == null
                || filtered_outfile_name.trim().isEmpty()
        ) {
            showWarning(
                    tabbed_pane,
                    "The generated data-file name is empty."
            );
            return;
        }

        /*
         * Validate the objects used to manage datasets and tabs.
         */
        if (
                dset == null
                || table == null
                || table_pane == null
                || tabbed_pane == null
                || tabbed_pane_names == null
        ) {
            showWarning(
                    tabbed_pane,
                    "The table-management information is unavailable."
            );
            return;
        }

        Path outputFile =
                Paths.get(filtered_outfile_name);

        if (!Files.isRegularFile(outputFile)) {
            showWarning(
                    tabbed_pane,
                    "The generated data file was not found:\n"
                            + filtered_outfile_name
            );
            return;
        }

        /*
         * Read the generated CSV file.
         */
        DataSet dtemp = new DataSet(
                filtered_outfile_name,
                "csv",
                0,
                "header_yes"
        );

        /*
         * Do not add malformed data to the application's lists.
         */
        if (dtemp.getMismatchAtLine() != -1) {
            showWarning(
                    tabbed_pane,
                    "The generated data file has unequal column counts "
                            + "at line "
                            + dtemp.getMismatchAtLine()
                            + "."
            );
            return;
        }

        int nrows = dtemp.getNumberOfRows();
        int ncols = dtemp.getNumberOfColumns();

        if (ncols <= 0) {
            showWarning(
                    tabbed_pane,
                    "The generated data file contains no columns."
            );
            return;
        }

        String[] colnames =
                dtemp.getTitleStrings();

        Object[][] dta =
                dtemp.getDataMatrix();

        /*
         * Create and configure the JTable only after the dataset has
         * been validated.
         */
        JTable temp_table = new JTable();

        temp_table.setModel(
                new MyTableModel(
                        dta,
                        colnames,
                        nrows,
                        ncols
                )
        );

        JScrollPane temp_table_pane =
                new JScrollPane(temp_table);

        new setTableProperties(
                temp_table,
                temp_table_pane,
                selectedRows,
                selectedColumns,
                rowcolselect
        );

        temp_table.setVisible(true);

        /*
         * Add the related objects together only after successful
         * table creation. This keeps all three lists synchronized.
         */
        dset.add(dtemp);
        table.add(temp_table);
        table_pane.add(temp_table_pane);

        int dataset_number =
                tabbed_pane.getTabCount();

        String parentName = pname;

        if (
                parentName == null
                || parentName.trim().isEmpty()
        ) {
            parentName = "Data";
        }

        String sn =
                parentName
                + "-"
                + dataset_number;

        tabbed_pane_names.add(sn);

        tabbed_pane.addTab(
                sn,
                null,
                temp_table_pane,
                "Generated data table"
        );

        /*
         * Immediately display the newly generated table.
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