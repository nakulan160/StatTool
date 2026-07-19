package actions;

/*
 * Sets the layout and appearance of the table-sorting dialog.
 */

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

public class sortingGUI {

    public sortingGUI(
            JPanel panel,
            JLabel col1,
            JTextField jc1,
            JLabel col2,
            JTextField jc2,
            JLabel col3,
            JTextField jc3,
            JLabel filelabel,
            JRadioButton btext_ascend,
            JRadioButton btext_descend,
            ButtonGroup bgorder,
            JLabel numlabel,
            JRadioButton na_begin,
            JRadioButton na_end,
            ButtonGroup na_location,
            JButton sortButton
    ) {

        GridBagConstraints c = new GridBagConstraints();

        /*
         * Restrict the fields to a practical size.
         * They were originally constructed with 100 columns.
         */
        jc1.setColumns(18);
        jc2.setColumns(18);
        jc3.setColumns(18);

        jc1.setToolTipText(
                "Required: enter the first sorting column"
        );

        jc2.setToolTipText(
                "Optional: enter the second sorting column"
        );

        jc3.setToolTipText(
                "Optional: enter the third sorting column"
        );

        // First sorting column
        addLabelAndField(
                panel,
                c,
                col1,
                jc1,
                0
        );

        // Second sorting column
        addLabelAndField(
                panel,
                c,
                col2,
                jc2,
                1
        );

        // Third sorting column
        addLabelAndField(
                panel,
                c,
                col3,
                jc3,
                2
        );

        // Sorting-order label
        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 1;
        c.weightx = 0.0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(12, 12, 5, 10);

        panel.add(filelabel, c);

        /*
         * Keep the original radio buttons and ButtonGroup.
         */
        bgorder.add(btext_ascend);
        bgorder.add(btext_descend);

        JPanel orderPanel = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        10,
                        0
                )
        );

        orderPanel.add(btext_ascend);
        orderPanel.add(btext_descend);

        c.gridx = 1;
        c.gridy = 3;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(12, 0, 5, 12);

        panel.add(orderPanel, c);

        // NA-position label
        c.gridx = 0;
        c.gridy = 4;
        c.weightx = 0.0;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(5, 12, 5, 10);

        panel.add(numlabel, c);

        na_location.add(na_begin);
        na_location.add(na_end);

        JPanel naPanel = new JPanel(
                new FlowLayout(
                        FlowLayout.LEFT,
                        10,
                        0
                )
        );

        naPanel.add(na_begin);
        naPanel.add(na_end);

        c.gridx = 1;
        c.gridy = 4;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(5, 0, 5, 12);

        panel.add(naPanel, c);

        // Sort button
        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(15, 12, 15, 12);

        sortButton.setPreferredSize(
                new Dimension(130, 30)
        );

        panel.add(sortButton, c);
    }

    /*
     * Adds one label and corresponding text field to the dialog.
     */
    private void addLabelAndField(
            JPanel panel,
            GridBagConstraints c,
            JLabel label,
            JTextField field,
            int row
    ) {

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 1;
        c.weightx = 0.0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(
                row == 0 ? 15 : 7,
                12,
                5,
                10
        );

        panel.add(label, c);

        c.gridx = 1;
        c.gridy = row;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(
                row == 0 ? 15 : 7,
                0,
                5,
                12
        );

        panel.add(field, c);
    }
}