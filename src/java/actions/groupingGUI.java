package actions;

/*
 * Sets the layout and appearance of the
 * grouping-and-summarization dialog.
 */

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class groupingGUI {

    public groupingGUI(
            JPanel panel,
            JLabel col1,
            JTextField jc1,
            JLabel col2,
            JTextField jc2,
            JLabel col3,
            JTextField jc3,
            JLabel col4,
            JTextField jc4,
            JLabel col5,
            JComboBox<String> cb,
            JButton sortButton
    ) {

        GridBagConstraints c = new GridBagConstraints();

        jc1.setColumns(18);
        jc2.setColumns(18);
        jc3.setColumns(18);
        jc4.setColumns(18);

        jc1.setToolTipText(
                "Required: first grouping column"
        );

        jc2.setToolTipText(
                "Optional: second grouping column"
        );

        jc3.setToolTipText(
                "Optional: third grouping column"
        );

        jc4.setToolTipText(
                "Required: numeric column to summarize"
        );

        addLabelAndField(
                panel,
                c,
                col1,
                jc1,
                0
        );

        addLabelAndField(
                panel,
                c,
                col2,
                jc2,
                1
        );

        addLabelAndField(
                panel,
                c,
                col3,
                jc3,
                2
        );

        addLabelAndField(
                panel,
                c,
                col4,
                jc4,
                3
        );

        // Summary-function label
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 1;
        c.weightx = 0.0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(8, 12, 5, 10);

        panel.add(col5, c);

        // Summary-function combo box
        c.gridx = 1;
        c.gridy = 4;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 0, 5, 12);

        cb.setPreferredSize(
                new Dimension(220, 28)
        );

        cb.setToolTipText(
                "Select the summary calculation"
        );

        panel.add(cb, c);

        // Group and summarize button
        c.gridx = 0;
        c.gridy = 5;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(15, 12, 15, 12);

        sortButton.setPreferredSize(
                new Dimension(210, 32)
        );

        panel.add(sortButton, c);
    }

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