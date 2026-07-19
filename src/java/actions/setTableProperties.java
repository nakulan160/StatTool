package actions;

/*
 * Configures the appearance, row numbers, and row/column selection
 * behaviour of a JTable.
 */

import datatable.RowNumberTable;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import javax.swing.table.JTableHeader;

public class setTableProperties {

    // Class constructor
    public setTableProperties(
            JTable temp_table,
            JScrollPane temp_table_pane,
            ArrayList<Integer> selectedRows,
            ArrayList<Integer> selectedColumns,
            JComboBox<String> rowcolselect
    ) {

        try {

            if (temp_table == null) {
                throw new IllegalArgumentException(
                        "The data table cannot be null."
                );
            }

            if (temp_table_pane == null) {
                throw new IllegalArgumentException(
                        "The table scroll pane cannot be null."
                );
            }

            /*
             * Preserve the original table appearance.
             */
            temp_table.setAutoResizeMode(
                    JTable.AUTO_RESIZE_OFF
            );

            temp_table.setSelectionForeground(
                    Color.RED
            );

            JTableHeader temp_header =
                    temp_table.getTableHeader();

            if (temp_header != null) {
                temp_header.setBackground(
                        Color.YELLOW
                );
            }

            /*
             * Add the custom row-number table to the row-header area.
             */
            JTable temp_row_table =
                    new RowNumberTable(temp_table);

            temp_table_pane.setRowHeaderView(
                    temp_row_table
            );

            temp_table_pane.setCorner(
                    JScrollPane.UPPER_LEFT_CORNER,
                    temp_row_table.getTableHeader()
            );

            temp_table_pane.setMinimumSize(
                    new Dimension(300, 350)
            );

            /*
             * Allow multiple separate rows or columns to be selected.
             */
            temp_table.setSelectionMode(
                    ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
            );

            /*
             * Set the initial selection mode according to the
             * row/column-selection combo box.
             */
            String selection = "Normal";

            if (
                    rowcolselect != null
                    && rowcolselect.getSelectedItem() != null
            ) {
                selection =
                        rowcolselect
                                .getSelectedItem()
                                .toString();
            }

            if ("Row Select".equals(selection)) {

                temp_table.setCellSelectionEnabled(false);
                temp_table.setRowSelectionAllowed(true);
                temp_table.setColumnSelectionAllowed(false);

            } else if ("Column Select".equals(selection)) {

                temp_table.setCellSelectionEnabled(false);
                temp_table.setRowSelectionAllowed(false);
                temp_table.setColumnSelectionAllowed(true);

            } else {

                /* Normal mode allows ordinary individual-cell browsing. */
                temp_table.setCellSelectionEnabled(true);
            }

            /*
             * Listener for row selections.
             */
            ListSelectionModel rowSM =
                    temp_table.getSelectionModel();

            rowSM.addListSelectionListener(
                    new ListSelectionListener() {

                        @Override
                        public void valueChanged(
                                ListSelectionEvent event
                        ) {

                            if (event.getValueIsAdjusting()) {
                                return;
                            }

                            if (selectedRows == null) {
                                return;
                            }

                            ListSelectionModel selectionModel =
                                    (ListSelectionModel)
                                            event.getSource();

                            selectedRows.clear();

                            int minIndex =
                                    selectionModel
                                            .getMinSelectionIndex();

                            int maxIndex =
                                    selectionModel
                                            .getMaxSelectionIndex();

                            /*
                             * No row is selected.
                             */
                            if (
                                    minIndex < 0
                                    || maxIndex < 0
                            ) {
                                return;
                            }

                            for (
                                    int index = minIndex;
                                    index <= maxIndex;
                                    index++
                            ) {

                                if (
                                        selectionModel
                                                .isSelectedIndex(index)
                                ) {
                                    selectedRows.add(index);
                                }
                            }
                        }
                    }
            );

            /*
             * Listener for column selections.
             */
            ListSelectionModel colSM =
                    temp_table
                            .getColumnModel()
                            .getSelectionModel();

            colSM.addListSelectionListener(
                    new ListSelectionListener() {

                        @Override
                        public void valueChanged(
                                ListSelectionEvent event
                        ) {

                            if (event.getValueIsAdjusting()) {
                                return;
                            }

                            if (selectedColumns == null) {
                                return;
                            }

                            ListSelectionModel selectionModel =
                                    (ListSelectionModel)
                                            event.getSource();

                            selectedColumns.clear();

                            int minIndex =
                                    selectionModel
                                            .getMinSelectionIndex();

                            int maxIndex =
                                    selectionModel
                                            .getMaxSelectionIndex();

                            /*
                             * No column is selected.
                             */
                            if (
                                    minIndex < 0
                                    || maxIndex < 0
                            ) {
                                return;
                            }

                            for (
                                    int index = minIndex;
                                    index <= maxIndex;
                                    index++
                            ) {

                                if (
                                        selectionModel
                                                .isSelectedIndex(index)
                                ) {
                                    selectedColumns.add(index);
                                }
                            }
                        }
                    }
            );

            /*
             * Clear row or column selection using the right mouse
             * button.
             *
             * Both mousePressed and mouseReleased are checked because
             * popup-trigger behaviour differs between operating
             * systems.
             */
            temp_table.addMouseListener(
                    new MouseAdapter() {

                        private void clearSelection(
                                MouseEvent event
                        ) {

                            if (
                                    event.isPopupTrigger()
                                    || SwingUtilities
                                            .isRightMouseButton(event)
                            ) {

                                temp_table.clearSelection();

                                if (selectedRows != null) {
                                    selectedRows.clear();
                                }

                                if (selectedColumns != null) {
                                    selectedColumns.clear();
                                }
                            }
                        }

                        @Override
                        public void mousePressed(
                                MouseEvent event
                        ) {
                            clearSelection(event);
                        }

                        @Override
                        public void mouseReleased(
                                MouseEvent event
                        ) {
                            clearSelection(event);
                        }
                    }
            );

        } catch (Exception exception) {

            /*
             * Display the exception instead of silently calling
             * getStackTrace().
             */
            exception.printStackTrace();

            JOptionPane.showMessageDialog(
                    temp_table_pane,
                    "The table could not be configured.\n"
                            + exception.getMessage(),
                    "Stattool",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}