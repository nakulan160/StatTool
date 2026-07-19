package actions;

/*
 * Removes the rows selected in the GUI table and writes the
 * remaining table into a CSV file.
 */

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import datatable.DataSet;

public class removeSelectedRows {

    // Class constructor
    public removeSelectedRows(
            ArrayList<DataSet> datset,
            int selectedTab,
            ArrayList<Integer> rowSelected,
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

        if (rowSelected == null || rowSelected.isEmpty()) {
            System.err.println("No rows have been selected.");
            return;
        }

        DataSet currentDataSet = datset.get(selectedTab);

        int nrows = currentDataSet.getNumberOfRows();
        int ncols = currentDataSet.getNumberOfColumns();

        Object[][] dta = currentDataSet.getDataMatrix();
        String[] colnames = currentDataSet.getTitleStrings();

        /*
         * Remove duplicate selected-row indices while preserving
         * their original order.
         */
        Set<Integer> rowsToRemove =
                new LinkedHashSet<Integer>();

        for (Integer rowIndex : rowSelected) {

            if (
                    rowIndex != null
                    && rowIndex >= 0
                    && rowIndex < nrows
            ) {
                rowsToRemove.add(rowIndex);
            } else {
                System.err.println(
                        "Ignoring invalid row index: " + rowIndex
                );
            }
        }

        if (rowsToRemove.isEmpty()) {
            System.err.println(
                    "No valid rows have been selected."
            );
            return;
        }

        int remainingRowCount =
                nrows - rowsToRemove.size();

        Object[][] remainingData =
                new Object[remainingRowCount][ncols];

        int newRow = 0;

        for (int originalRow = 0;
             originalRow < nrows;
             originalRow++) {

            if (rowsToRemove.contains(originalRow)) {
                continue;
            }

            for (int column = 0;
                 column < ncols;
                 column++) {

                if (
                        dta != null
                        && originalRow < dta.length
                        && dta[originalRow] != null
                        && column < dta[originalRow].length
                ) {
                    remainingData[newRow][column] =
                            dta[originalRow][column];
                } else {
                    remainingData[newRow][column] = "";
                }
            }

            newRow++;
        }

        /*
         * Removing every row is allowed. The resulting file will
         * contain the column headers and zero data rows.
         */
        new writeObjectData(
                remainingData,
                remainingRowCount,
                ncols,
                colnames,
                outfileName
        );
    }
}