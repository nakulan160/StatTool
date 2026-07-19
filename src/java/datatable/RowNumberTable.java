package datatable;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.UIManager;

import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;

/*
 * Use a JTable as a renderer for row numbers of a given main table.
 * This table must be added to the row header of the JScrollPane
 * containing the main table.
 *
 * Based on Rob Camick's RowNumberTable example.
 */
public class RowNumberTable extends JTable
    implements ChangeListener, PropertyChangeListener {

  private static final long serialVersionUID = 1L;

  private JTable main;

  /*
   * Stores the viewport so that the ChangeListener can be removed
   * when this component is no longer displayed.
   */
  private JViewport viewport;

  public RowNumberTable(JTable table) {

    if (table == null) {
      throw new IllegalArgumentException(
          "The main table cannot be null."
      );
    }

    main = table;
    main.addPropertyChangeListener(this);

    setFocusable(false);
    setAutoCreateColumnsFromModel(false);
    setModel(main.getModel());
    setSelectionModel(main.getSelectionModel());

    TableColumn column = new TableColumn();
    column.setHeaderValue(" ");
    column.setCellRenderer(new RowNumberRenderer());

    addColumn(column);

    getColumnModel().getColumn(0).setPreferredWidth(50);
    getColumnModel().getColumn(0).setMinWidth(40);
    getColumnModel().getColumn(0).setMaxWidth(80);

    setPreferredScrollableViewportSize(getPreferredSize());
  }

  @Override
  public void addNotify() {

    super.addNotify();

    Component component = getParent();

    /*
     * Keep scrolling of the row-number table synchronized with the
     * main table.
     */
    if (component instanceof JViewport) {

      viewport = (JViewport) component;

      /*
       * Remove before adding to avoid registering the same listener
       * more than once.
       */
      viewport.removeChangeListener(this);
      viewport.addChangeListener(this);
    }
  }

  @Override
  public void removeNotify() {

    if (viewport != null) {
      viewport.removeChangeListener(this);
      viewport = null;
    }

    super.removeNotify();
  }

  /*
   * Delegate the row count to the main table.
   */
  @Override
  public int getRowCount() {

    if (main == null) {
      return 0;
    }

    return main.getRowCount();
  }

  /*
   * Delegate row height to the main table.
   */
  @Override
  public int getRowHeight(int row) {

    if (main == null) {
      return super.getRowHeight(row);
    }

    return main.getRowHeight(row);
  }

  /*
   * The row-number table does not use the main data values.
   * It displays the row position beginning from 1.
   */
  @Override
  public Object getValueAt(int row, int column) {
    return Integer.toString(row + 1);
  }

  /*
   * Prevent accidental editing of row numbers.
   */
  @Override
  public boolean isCellEditable(int row, int column) {
    return false;
  }

  /*
   * Keep scrolling synchronized with the main table.
   */
  @Override
  public void stateChanged(ChangeEvent event) {

    Object source = event.getSource();

    if (!(source instanceof JViewport)) {
      return;
    }

    JViewport changedViewport = (JViewport) source;
    Component parent = changedViewport.getParent();

    if (parent instanceof JScrollPane) {

      JScrollPane scrollPane = (JScrollPane) parent;

      scrollPane
          .getVerticalScrollBar()
          .setValue(changedViewport.getViewPosition().y);
    }
  }

  /*
   * Keep the row-number table synchronized when the main table's
   * selection model or data model changes.
   */
  @Override
  public void propertyChange(PropertyChangeEvent event) {

    if ("selectionModel".equals(event.getPropertyName())) {

      setSelectionModel(main.getSelectionModel());

    } else if ("model".equals(event.getPropertyName())) {

      setModel(main.getModel());
      revalidate();
      repaint();

    } else if ("rowHeight".equals(event.getPropertyName())) {

      revalidate();
      repaint();
    }
  }

  /*
   * Renderer for the yellow row-number cells.
   */
  private static class RowNumberRenderer
      extends DefaultTableCellRenderer {

    private static final long serialVersionUID = 1L;

    public RowNumberRenderer() {
      setHorizontalAlignment(JLabel.CENTER);
    }

    @Override
    public Component getTableCellRendererComponent(
        JTable table,
        Object value,
        boolean isSelected,
        boolean hasFocus,
        int row,
        int column
    ) {

      /*
       * Allow the parent renderer to reset its normal state before
       * applying the row-number appearance.
       */
      super.getTableCellRendererComponent(
          table,
          value,
          isSelected,
          hasFocus,
          row,
          column
      );

      JTableHeader header =
          table == null ? null : table.getTableHeader();

      if (header != null) {

        setForeground(header.getForeground());
        setBackground(Color.YELLOW);
        setFont(header.getFont());
        setBorder(
            UIManager.getBorder("TableHeader.cellBorder")
        );
      }

      if (isSelected && getFont() != null) {
        setFont(getFont().deriveFont(Font.BOLD));
      }

      setText(value == null ? "" : value.toString());

      return this;
    }
  }
}