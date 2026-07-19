package actions;

/*
 * Writes the rows selected in the GUI table into a CSV file.
 */

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import datatable.DataSet;

public class writeSelectedRows {

    // Class constructor
    public writeSelectedRows(
            ArrayList<DataSet> datset,
            int selectedTab,
            ArrayList<Integer> rowSelected,
            String outfileName
    ) {

        if (datset == null || datset.isEmpty()) {

            System.err.println(
                    "No data set is available."
            );

            return;
        }

        if (
                selectedTab < 0
                || selectedTab >= datset.size()
        ) {

            System.err.println(
                    "Invalid selected tab index: "
                    + selectedTab
            );

            return;
        }

        if (
                rowSelected == null
                || rowSelected.isEmpty()
        ) {

            System.err.println(
                    "No rows have been selected."
            );

            return;
        }

        DataSet currentDataSet = datset.get(selectedTab);

        int nrows =
                currentDataSet.getNumberOfRows();

        int ncols =
                currentDataSet.getNumberOfColumns();

        Object[][] dta =
                currentDataSet.getDataMatrix();

        String[] colnames =
                currentDataSet.getTitleStrings();

        /*
         * Remove duplicated row indices while preserving the
         * original selection order.
         */
        Set<Integer> uniqueRows =
                new LinkedHashSet<Integer>();

        for (Integer rowIndex : rowSelected) {

            if (
                    rowIndex != null
                    && rowIndex >= 0
                    && rowIndex < nrows
            ) {
                uniqueRows.add(rowIndex);
            } else {
                System.err.println(
                        "Ignoring invalid row index: "
                        + rowIndex
                );
            }
        }

        if (uniqueRows.isEmpty()) {

            System.err.println(
                    "No valid rows were selected."
            );

            return;
        }

        int selectedRowCount =
                uniqueRows.size();

        Object[][] selectedData =
                new Object[selectedRowCount][ncols];

        int newRow = 0;

        for (Integer originalRow : uniqueRows) {

            for (int column = 0; column < ncols; column++) {

                if (
                        dta != null
                        && originalRow < dta.length
                        && dta[originalRow] != null
                        && column < dta[originalRow].length
                ) {
                    selectedData[newRow][column] =
                            dta[originalRow][column];
                } else {
                    selectedData[newRow][column] = "";
                }
            }

            newRow++;
        }

        new writeObjectData(
                selectedData,
                selectedRowCount,
                ncols,
                colnames,
                outfileName
        );
    }
}