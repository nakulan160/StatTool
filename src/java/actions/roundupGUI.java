package actions;

/*
 * Sets the layout and appearance of the
 * numeric-column rounding dialog.
 */

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Insets;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class roundupGUI {

    public roundupGUI(
            JPanel panel,
            JLabel instructlabel,
            JTextField jt1,
            JButton jb2
    ) {

        GridBagConstraints c = new GridBagConstraints();

        // Instruction label
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 1;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(15, 15, 10, 15);

        panel.add(instructlabel, c);

        // Decimal-format field
        c.gridx = 0;
        c.gridy = 1;
        c.weightx = 1.0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 15, 12, 15);

        jt1.setPreferredSize(
                new Dimension(180, 28)
        );

        jt1.setToolTipText(
                "Example: 0.00 for two decimal places"
        );

        panel.add(jt1, c);

        // Round button
        c.gridx = 0;
        c.gridy = 2;
        c.weightx = 1.0;
        c.anchor = GridBagConstraints.CENTER;
        c.fill = GridBagConstraints.NONE;
        c.insets = new Insets(0, 15, 15, 15);

        jb2.setPreferredSize(
                new Dimension(130, 30)
        );

        panel.add(jb2, c);
    }
}