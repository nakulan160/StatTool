package plotter;

import gui.ParameterHelp;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.ArrayList;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/*
 * Adds the XY-plot controls to the existing Rplots window.
 *
 * Only layout and help text are handled here. Plot calculation and R command
 * generation remain in Rplots.java, following the original project design.
 */
public class addXYplotComponents {

    private static final Font LABEL_FONT =
            new Font("Serif", Font.PLAIN, 13);
    private static final Font CONTROL_FONT =
            new Font("Serif", Font.BOLD, 13);
    private static final Font HEADING_FONT =
            new Font("Serif", Font.BOLD, 16);

    public addXYplotComponents(
            JPanel plotPanel,
            GridBagConstraints gbc,
            JLabel plotSectionLabel,
            JLabel XdataColnamesLabel,
            JComboBox<String> XdataColnamesBox,
            JLabel YdataColnamesLabel,
            JComboBox<String> YdataColnamesBox,
            JRadioButton pointsButton,
            JRadioButton lineButton,
            JRadioButton pointAndLineButton,
            JRadioButton overlayButton,
            ButtonGroup pointsLineGroup,
            JLabel pointSymbolLabel,
            JComboBox<String> pointSymbolBox,
            JLabel pointSizeLabel,
            JTextField pointSizeText,
            JLabel lineTypeLabel,
            JComboBox<String> lineTypeBox,
            JLabel lineThicknessLabel,
            JTextField lineThicknessText,
            JLabel colorPointsLinesLabel,
            JComboBox<String> colorNamesBox,
            JLabel XtitleLabel,
            JTextField XtitleText,
            JLabel YtitleLabel,
            JTextField YtitleText,
            JLabel XrangeLabel,
            JTextField XrangeText,
            JLabel YrangeLabel,
            JTextField YrangeText,
            JLabel titleFontLabel,
            JComboBox<String> titleFontBox,
            JLabel titleFontSizeLabel,
            JComboBox<String> titleFontsizeBox,
            JLabel titleFontColorLabel,
            JComboBox<String> titleFontColorBox,
            JLabel titleFontTypeLabel,
            JComboBox<String> titleFontTypeBox,
            JLabel axesScaleTypeLabel,
            JComboBox<String> axesScaleBox,
            JLabel mainTitleLabel,
            JTextField mainTitleText,
            JButton plotButton,
            JButton curveButton,
            JComboBox<String> parameterModeBox,
            JTextArea parameterHelpArea
    ) {
        if (plotPanel == null || gbc == null) {
            throw new IllegalArgumentException(
                    "Plot panel and layout constraints cannot be null."
            );
        }

        ArrayList<Component> advancedComponents =
                new ArrayList<Component>();

        styleHeading(plotSectionLabel, "Parameters of XY plot");
        addWide(plotPanel, gbc, plotSectionLabel, 4);

        styleLabel(XdataColnamesLabel, "Numeric column used on the horizontal axis.", parameterHelpArea);
        styleLabel(YdataColnamesLabel, "Numeric column used on the vertical axis.", parameterHelpArea);
        styleCombo(XdataColnamesBox);
        styleCombo(YdataColnamesBox);
        addPair(plotPanel, gbc,
                XdataColnamesLabel, XdataColnamesBox,
                YdataColnamesLabel, YdataColnamesBox, 5);

        pointsLineGroup.add(pointsButton);
        pointsLineGroup.add(lineButton);
        pointsLineGroup.add(pointAndLineButton);
        pointsLineGroup.add(overlayButton);
        if (!pointsButton.isSelected() && !lineButton.isSelected()
                && !pointAndLineButton.isSelected()
                && !overlayButton.isSelected()) {
            pointsButton.setSelected(true);
        }
        pointSymbolBox.setSelectedItem("filled circle");
        colorNamesBox.setSelectedItem("steelblue4");
        titleFontColorBox.setSelectedItem("black");

        JPanel stylePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 2));
        stylePanel.setOpaque(false);
        for (JRadioButton button : new JRadioButton[]{
                pointsButton, lineButton, pointAndLineButton, overlayButton
        }) {
            button.setFont(CONTROL_FONT);
            stylePanel.add(button);
        }
        stylePanel.setBorder(BorderFactory.createTitledBorder("Plot style"));
        addWide(plotPanel, gbc, stylePanel, 6);

        styleLabel(pointSymbolLabel, "Symbol used for points (R parameter pch).", parameterHelpArea);
        styleLabel(pointSizeLabel, "Point-size multiplier. The recommended value is 1.", parameterHelpArea);
        styleCombo(pointSymbolBox);
        styleText(pointSizeText, "1.0");
        addPair(plotPanel, gbc,
                pointSymbolLabel, pointSymbolBox,
                pointSizeLabel, pointSizeText, 7);

        styleLabel(lineTypeLabel, "Pattern used for plot lines (R parameter lty).", parameterHelpArea);
        styleLabel(lineThicknessLabel, "Line-width multiplier. The recommended value is 1.", parameterHelpArea);
        styleCombo(lineTypeBox);
        styleText(lineThicknessText, "1.0");
        addPair(plotPanel, gbc,
                lineTypeLabel, lineTypeBox,
                lineThicknessLabel, lineThicknessText, 8);

        styleLabel(colorPointsLinesLabel, "Color used for points and lines.", parameterHelpArea);
        styleLabel(axesScaleTypeLabel, ParameterHelp.text("Numeric-axis scale"), parameterHelpArea);
        styleCombo(colorNamesBox);
        styleCombo(axesScaleBox);
        addPair(plotPanel, gbc,
                colorPointsLinesLabel, colorNamesBox,
                axesScaleTypeLabel, axesScaleBox, 9);

        JLabel appearanceHeading = new JLabel("Titles and appearance");
        appearanceHeading.setFont(HEADING_FONT);
        addWide(plotPanel, gbc, appearanceHeading, 10);

        styleLabel(mainTitleLabel, "Main title printed above the plot.", parameterHelpArea);
        styleLabel(XtitleLabel, "Text printed under the X axis. Use default for the column name.", parameterHelpArea);
        styleText(mainTitleText, "XY plot");
        styleText(XtitleText, "default");
        addPair(plotPanel, gbc,
                mainTitleLabel, mainTitleText,
                XtitleLabel, XtitleText, 11);

        styleLabel(YtitleLabel, "Text printed beside the Y axis. Use default for the column name.", parameterHelpArea);
        styleLabel(XrangeLabel, ParameterHelp.text("X-axis range"), parameterHelpArea);
        styleText(YtitleText, "default");
        styleText(XrangeText, "Auto");
        addPair(plotPanel, gbc,
                YtitleLabel, YtitleText,
                XrangeLabel, XrangeText, 12);
        advancedComponents.add(XrangeLabel);
        advancedComponents.add(XrangeText);

        styleLabel(YrangeLabel, ParameterHelp.text("Y-axis range"), parameterHelpArea);
        styleLabel(titleFontLabel, "Font family used for titles and axis labels.", parameterHelpArea);
        styleText(YrangeText, "Auto");
        styleCombo(titleFontBox);
        addPair(plotPanel, gbc,
                YrangeLabel, YrangeText,
                titleFontLabel, titleFontBox, 13);
        advancedComponents.add(YrangeLabel);
        advancedComponents.add(YrangeText);
        advancedComponents.add(titleFontLabel);
        advancedComponents.add(titleFontBox);

        styleLabel(titleFontSizeLabel, "Text size in points. 12 is the standard size.", parameterHelpArea);
        styleLabel(titleFontTypeLabel, "Normal, italic or bold title text.", parameterHelpArea);
        styleCombo(titleFontsizeBox);
        styleCombo(titleFontTypeBox);
        addPair(plotPanel, gbc,
                titleFontSizeLabel, titleFontsizeBox,
                titleFontTypeLabel, titleFontTypeBox, 14);
        advancedComponents.add(titleFontSizeLabel);
        advancedComponents.add(titleFontsizeBox);
        advancedComponents.add(titleFontTypeLabel);
        advancedComponents.add(titleFontTypeBox);

        styleLabel(titleFontColorLabel, "Color used for title and axis-label text.", parameterHelpArea);
        styleCombo(titleFontColorBox);
        addPair(plotPanel, gbc,
                titleFontColorLabel, titleFontColorBox,
                new JLabel(""), new JLabel(""), 15);
        advancedComponents.add(titleFontColorLabel);
        advancedComponents.add(titleFontColorBox);

        styleButton(plotButton);
        styleButton(curveButton);
        JButton recommendedButton = new JButton("Recommended Settings");
        styleButton(recommendedButton);
        recommendedButton.setPreferredSize(new Dimension(190, 31));
        /* A two-row grid keeps every button fully visible. */
        JPanel buttons = new JPanel(new java.awt.GridLayout(2, 2, 12, 8));
        buttons.setOpaque(false);
        buttons.add(plotButton);
        buttons.add(curveButton);
        buttons.add(recommendedButton);
        buttons.add(new JLabel(""));
        addWide(plotPanel, gbc, buttons, 16);

        recommendedButton.addActionListener(event -> {
            parameterModeBox.setSelectedItem("Advanced");
            pointsButton.setSelected(true);
            pointSymbolBox.setSelectedItem("filled circle");
            pointSizeText.setText("1.0");
            lineTypeBox.setSelectedItem("solid");
            lineThicknessText.setText("1.0");
            colorNamesBox.setSelectedItem("steelblue4");
            XtitleText.setText("default");
            YtitleText.setText("default");
            XrangeText.setText("Auto");
            YrangeText.setText("Auto");
            titleFontBox.setSelectedItem("Helvetika");
            titleFontsizeBox.setSelectedItem("12");
            titleFontColorBox.setSelectedItem("black");
            titleFontTypeBox.setSelectedItem("Normal");
            axesScaleBox.setSelectedItem("linear X, linear Y");
            mainTitleText.setText("XY plot");
            parameterHelpArea.setText(
                    "Recommended XY settings were restored. Select two numeric "
                            + "columns before creating the plot."
            );
        });

        Runnable modeUpdate = () -> {
            for (Component component : advancedComponents) {
                component.setVisible(true);
            }
            plotPanel.revalidate();
            plotPanel.repaint();
        };
        parameterModeBox.addActionListener(event -> modeUpdate.run());
        modeUpdate.run();
    }

    private static void styleHeading(JLabel label, String text) {
        label.setText(text);
        label.setFont(HEADING_FONT);
        label.setVisible(true);
    }

    private static void styleLabel(
            JLabel label,
            String help,
            JTextArea helpArea
    ) {
        label.setFont(LABEL_FONT);
        label.setPreferredSize(new Dimension(165, 24));
        label.setToolTipText(help);
        label.setVisible(true);
        label.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                if (helpArea != null) {
                    helpArea.setText(label.getText() + ": " + help);
                }
            }
        });
    }

    private static void styleCombo(JComboBox<String> box) {
        box.setFont(CONTROL_FONT);
        box.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXXXXXX");
        box.setPreferredSize(new Dimension(250, 27));
        box.setVisible(true);
    }

    private static void styleText(JTextField field, String defaultText) {
        field.setFont(LABEL_FONT);
        field.setBorder(BorderFactory.createLineBorder(java.awt.Color.BLACK));
        field.setPreferredSize(new Dimension(250, 26));
        if (field.getText() == null || field.getText().trim().isEmpty()) {
            field.setText(defaultText);
        }
        field.setVisible(true);
    }

    private static void styleButton(JButton button) {
        button.setFont(CONTROL_FONT);
        button.setPreferredSize(new Dimension(180, 31));
        button.setVisible(true);
    }

    private static void addWide(
            JPanel panel,
            GridBagConstraints gbc,
            Component component,
            int row
    ) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(7, 12, 7, 12);
        panel.add(component, gbc);
    }

    private static void addPair(
            JPanel panel,
            GridBagConstraints gbc,
            Component firstLabel,
            Component firstControl,
            Component secondLabel,
            Component secondControl,
            int row
    ) {
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(6, 12, 6, 8);

        gbc.gridx = 0;
        gbc.weightx = 0.0;
        panel.add(firstLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.5;
        panel.add(firstControl, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.0;
        panel.add(secondLabel, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.5;
        panel.add(secondControl, gbc);

        copyHelpToControl(firstLabel, firstControl);
        copyHelpToControl(secondLabel, secondControl);
    }

    private static void copyHelpToControl(
            Component labelComponent,
            Component control
    ) {
        if (!(labelComponent instanceof JLabel)
                || !(control instanceof javax.swing.JComponent)) {
            return;
        }

        String help = ((JLabel) labelComponent).getToolTipText();
        if (help != null && !help.trim().isEmpty()) {
            ((javax.swing.JComponent) control).setToolTipText(help);
        }
    }
}
