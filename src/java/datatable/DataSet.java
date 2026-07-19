package datatable;

import java.util.ArrayList;

public class DataSet {

  private String infile_name;
  private String infile_type;
  private int numline_skip;
  private String titlerow_status;
  private int mismatch_at_line;
  private int nrows;
  private int ncols;

  private String[] colnames;

  /*
   * Retained from the original program.
   * It is currently not directly used in this class.
   */
  private ArrayList<String> string_data = new ArrayList<String>();

  private Object[][] datmatrix;

  // Constructor
  public DataSet(
      String fname,
      String ftype,
      int nskip,
      String titlestat
  ) {

    infile_name = fname;
    infile_type = ftype;
    numline_skip = nskip;
    titlerow_status = titlestat;

    ReadDataFile fp = new ReadDataFile(
        infile_name,
        infile_type,
        numline_skip,
        titlerow_status
    );

    mismatch_at_line = fp.getMismatchedLine();

    nrows = fp.getNumberOfRows();
    ncols = fp.getNumberOfColumns();
    colnames = fp.getTitleStrings();
    datmatrix = fp.getDataMatrix();

    /*
     * These checks prevent later NullPointerExceptions if a file
     * could not be read correctly.
     */
    if (colnames == null) {
      colnames = new String[0];
    }

    if (datmatrix == null) {
      datmatrix = new Object[0][0];
      nrows = 0;
      ncols = 0;
    }
  }

  // Returns the number of rows in the data set.
  public int getNumberOfRows() {
    return nrows;
  }

  // Returns the number of columns in the data set.
  public int getNumberOfColumns() {
    return ncols;
  }

  // Returns the column-title strings.
  public String[] getTitleStrings() {
    return colnames;
  }

  // Returns the data object as a two-dimensional array.
  public Object[][] getDataMatrix() {
    return datmatrix;
  }

  /*
   * Returns the first file line where the number of columns
   * differs from the first valid line.
   */
  public int getMismatchAtLine() {
    return mismatch_at_line;
  }
}