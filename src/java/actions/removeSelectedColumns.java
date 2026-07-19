package actions;

/*
 * Removes the columns selected in the GUI table and writes the
 * remaining table into a CSV file.
 */

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import datatable.DataSet;

public class removeSelectedColumns {

    // Class constructor
    public removeSelectedColumns(
            ArrayList<DataSet> datset,
            int selectedTab,
            ArrayList<Integer> colSelected,
            String outfileName
    ) {

        if (datset == null || datset.isEmpty()) {
            System.err.println("No data set is available.");
            return;
        }

        if (selectedTab < 0 || selectedTab >= datset.size()) {
            System.err.println(
                    "Invalid selected tab index: " + selectedTab
            );
            return;
        }

        if (colSelected == null || colSelected.isEmpty()) {
            System.err.println("No columns have been selected.");
            return;
        }

        DataSet currentDataSet = datset.get(selectedTab);

        int nrows = currentDataSet.getNumberOfRows();
        int ncols = currentDataSet.getNumberOfColumns();

        Object[][] dta = currentDataSet.getDataMatrix();
        String[] colnames = currentDataSet.getTitleStrings();

        /*
         * Remove duplicate selected-column indices while keeping
         * their original order.
         */
        Set<Integer> columnsToRemove =
                new LinkedHashSet<Integer>();

        for (Integer columnIndex : colSelected) {

            if (
                    columnIndex != null
                    && columnIndex >= 0
                    && columnIndex < ncols
            ) {
                columnsToRemove.add(columnIndex);
            } else {
                System.err.println(
                        "Ignoring invalid column index: "
                        + columnIndex
                );
            }
        }

        if (columnsToRemove.isEmpty()) {
            System.err.println(
                    "No valid columns have been selected."
            );
            return;
        }

        int remainingColumnCount =
                ncols - columnsToRemove.size();

        /*
         * A table with no columns cannot be loaded correctly.
         */
        if (remainingColumnCount <= 0) {
            System.err.println(
                    "All columns cannot be removed."
            );
            return;
        }

        Object[][] remainingData =
                new Object[nrows][remainingColumnCount];

        String[] remainingColumnNames =
                new String[remainingColumnCount];

        int newColumn = 0;

        for (int originalColumn = 0;
             originalColumn < ncols;
             originalColumn++) {

            if (columnsToRemove.contains(originalColumn)) {
                continue;
            }

            if (
                    colnames != null
                    && originalColumn < colnames.length
                    && colnames[originalColumn] != null
            ) {
                remainingColumnNames[newColumn] =
                        colnames[originalColumn];
            } else {
                remainingColumnNames[newColumn] =
                        "Column " + (originalColumn + 1);
            }

            for (int row = 0; row < nrows; row++) {

                if (
                        dta != null
                        && row < dta.length
                        && dta[row] != null
                        && originalColumn < dta[row].length
                ) {
                    remainingData[row][newColumn] =
                            dta[row][originalColumn];
                } else {
                    remainingData[row][newColumn] = "";
                }
            }

            newColumn++;
        }

        new writeObjectData(
                remainingData,
                nrows,
                remainingColumnCount,
                remainingColumnNames,
                outfileName
        );
    }
}