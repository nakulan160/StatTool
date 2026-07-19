package actions;

/*
 * Writes the columns selected in the GUI table into a CSV file.
 */

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;

import datatable.DataSet;

public class writeSelectedColumns {

    // Class constructor
    public writeSelectedColumns(
            ArrayList<DataSet> datset,
            int selectedTab,
            ArrayList<Integer> colSelected,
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
                colSelected == null
                || colSelected.isEmpty()
        ) {

            System.err.println(
                    "No columns have been selected."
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
         * Remove duplicated column indices while preserving the
         * order in which columns were selected.
         */
        Set<Integer> uniqueColumns =
                new LinkedHashSet<Integer>();

        for (Integer columnIndex : colSelected) {

            if (
                    columnIndex != null
                    && columnIndex >= 0
                    && columnIndex < ncols
            ) {
                uniqueColumns.add(columnIndex);
            } else {
                System.err.println(
                        "Ignoring invalid column index: "
                        + columnIndex
                );
            }
        }

        if (uniqueColumns.isEmpty()) {

            System.err.println(
                    "No valid columns were selected."
            );

            return;
        }

        int selectedColumnCount =
                uniqueColumns.size();

        Object[][] selectedData =
                new Object[nrows][selectedColumnCount];

        String[] selectedColumnNames =
                new String[selectedColumnCount];

        int newColumn = 0;

        for (Integer originalColumn : uniqueColumns) {

            if (
                    colnames != null
                    && originalColumn < colnames.length
            ) {
                selectedColumnNames[newColumn] =
                        colnames[originalColumn];
            } else {
                selectedColumnNames[newColumn] =
                        "Column " + (originalColumn + 1);
            }

            for (int row = 0; row < nrows; row++) {

                if (
                        dta != null
                        && row < dta.length
                        && dta[row] != null
                        && originalColumn < dta[row].length
                ) {
                    selectedData[row][newColumn] =
                            dta[row][originalColumn];
                } else {
                    selectedData[row][newColumn] = "";
                }
            }

            newColumn++;
        }

        new writeObjectData(
                selectedData,
                nrows,
                selectedColumnCount,
                selectedColumnNames,
                outfileName
        );
    }
}