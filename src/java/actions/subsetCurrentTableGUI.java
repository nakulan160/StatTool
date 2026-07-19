package actions;

/*
 * Sets the layout and appearance of the
 * "Subset current table" dialog.
 */

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JInternalFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class subsetCurrentTableGUI {

    public subsetCurrentTableGUI(
            JFrame frame,
            JInternalFrame iframe,
            JPanel panel,
            JLabel instructlabel,
            JTextField jt1,
            JButton jb2,
            JButton jh
    ) {

        GridBagConstraints c = new GridBagConstraints();

        /*
         * Close only this dialog instead of closing the complete
         * Stattool application.
         */
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        // Instruction label
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(15, 15, 8, 15);

        panel.add(instructlabel, c);

        // Filter-command text field
        c.gridx = 0;
        c.gridy = 1;
        c.gridwidth = 2;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 15, 12, 15);

        /*
         * The original text field was extremely wide because it was
         * created with 100 columns. This preferred size keeps the
         * dialog usable.
         */
        jt1.setPreferredSize(new Dimension(430, 28));
        jt1.setToolTipText(
                "Example: control1 > 100"
        );

        panel.add(jt1, c);

        // Subset button
        c.gridx = 0;
        c.gridy = 2;
        c.gridwidth = 1;
        c.weightx = 0.5;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(0, 15, 15, 5);

        jb2.setPreferredSize(new Dimension(120, 30));
        panel.add(jb2, c);

        // Help button
        c.gridx = 1;
        c.gridy = 2;
        c.gridwidth = 1;
        c.weightx = 0.5;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 5, 15, 15);

        jh.setPreferredSize(new Dimension(110, 30));
        panel.add(jh, c);
    }
}