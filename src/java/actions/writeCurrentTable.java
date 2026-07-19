package actions;

/*
 * Writes the currently selected data set into a CSV file.
 */

import java.util.ArrayList;

import datatable.DataSet;

public class writeCurrentTable {

    // Class constructor
    public writeCurrentTable(
            ArrayList<DataSet> datset,
            int selectedTab,
            String outfileName
    ) {

        if (datset == null || datset.isEmpty()) {

            System.err.println(
                    "No data set is available for writing."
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

        DataSet currentDataSet = datset.get(selectedTab);

        if (currentDataSet == null) {

            System.err.println(
                    "The selected data set is empty."
            );

            return;
        }

        int nrows =
                currentDataSet.getNumberOfRows();

        int ncols =
                currentDataSet.getNumberOfColumns();

        Object[][] dta =
                currentDataSet.getDataMatrix();

        String[] colnames =
                currentDataSet.getTitleStrings();

        new writeObjectData(
                dta,
                nrows,
                ncols,
                colnames,
                outfileName
        );
    }
}