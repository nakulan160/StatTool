package datatable;

import javax.swing.table.AbstractTableModel;

/*
 * Table model used to display a DataSet in JTable.
 */
public class MyTableModel extends AbstractTableModel {

  private static final long serialVersionUID = 1L;

  private Object[][] data;
  private String[] columnNames;
  private int numRows;
  private int numCols;
  private int[] indexCol;

  private boolean DEBUG = false;

  public MyTableModel(
      Object[][] dat,
      String[] colnames,
      int numrow,
      int numcol
  ) {

    /*
     * Negative dimensions should never occur, but this prevents
     * an invalid array-size exception if incorrect values arrive.
     */
    numRows = Math.max(0, numrow);
    numCols = Math.max(0, numcol);

    columnNames = new String[numCols];
    data = new Object[numRows][numCols];

    /*
     * The original code declared indexCol but did not initialize it.
     */
    indexCol = new int[numRows];

    /*
     * Copy the supplied column names.
     * Create a default name if any title is absent.
     */
    for (int i = 0; i < numCols; i++) {

      if (
          colnames != null
          && i < colnames.length
          && colnames[i] != null
      ) {
        columnNames[i] = colnames[i];
      } else {
        columnNames[i] = "Column " + (i + 1);
      }
    }

    /*
     * Copy the supplied data safely.
     * Empty values are used if the input matrix is incomplete.
     */
    for (int i = 0; i < numRows; i++) {
      for (int j = 0; j < numCols; j++) {

        if (
            dat != null
            && i < dat.length
            && dat[i] != null
            && j < dat[i].length
        ) {
          data[i][j] = dat[i][j];
        } else {
          data[i][j] = "";
        }
      }
    }
  }

  @Override
  public int getColumnCount() {
    return columnNames.length;
  }

  @Override
  public int getRowCount() {
    return data.length;
  }

  @Override
  public String getColumnName(int col) {
    return columnNames[col];
  }

  @Override
  public Object getValueAt(int row, int col) {
    return data[row][col];
  }

  /*
   * Returns row indices beginning from 1.
   */
  public int[] getIndexColumn() {

    for (int i = 0; i < numRows; i++) {
      indexCol[i] = i + 1;
    }

    return indexCol;
  }

  /*
   * JTable uses this method to choose the renderer for each column.
   *
   * The original version used only row 0 and crashed if:
   * - the dataset had no rows, or
   * - the first value was null.
   */
  @Override
  public Class<?> getColumnClass(int column) {

    for (int row = 0; row < getRowCount(); row++) {

      Object value = getValueAt(row, column);

      if (value != null) {
        return value.getClass();
      }
    }

    return Object.class;
  }

  /*
   * Keep the current table read-only.
   */
  @Override
  public boolean isCellEditable(int row, int col) {
    return false;
  }

  /*
   * This method is retained for possible future editable-table use.
   */
  @Override
  public void setValueAt(Object value, int row, int col) {

    if (DEBUG) {

      String valueClass;

      if (value == null) {
        valueClass = "null";
      } else {
        valueClass = value.getClass().getName();
      }

      System.out.println(
          "Setting value at "
              + row
              + ","
              + col
              + " to "
              + value
              + " (an instance of "
              + valueClass
              + ")"
      );
    }

    data[row][col] = value;
    fireTableCellUpdated(row, col);

    if (DEBUG) {
      System.out.println("New value of data:");
      printDebugData();
    }
  }

  private void printDebugData() {

    int rows = getRowCount();
    int cols = getColumnCount();

    for (int i = 0; i < rows; i++) {

      System.out.print("    row " + i + ":");

      for (int j = 0; j < cols; j++) {
        System.out.print("  " + data[i][j]);
      }

      System.out.println();
    }

    System.out.println("--------------------------");
  }
}