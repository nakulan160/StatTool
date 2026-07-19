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
 * Adds histogram controls to the existing Rplots window.
 *
 * The class changes presentation only. Histogram validation and R execution
 * continue to be handled by Rplots.java.
 */
public class addHistogramComponents {

    private static final Font LABEL_FONT =
            new Font("Serif", Font.PLAIN, 13);
    private static final Font CONTROL_FONT =
            new Font("Serif", Font.BOLD, 13);
    private static final Font HEADING_FONT =
            new Font("Serif", Font.BOLD, 16);

    public addHistogramComponents(
            JPanel plotPanel,
            GridBagConstraints gbc,
            JLabel plotSectionLabel,
            JLabel XdataColnamesLabel,
            JComboBox<String> XdataColnamesBox,
            JLabel nbins_label,
            JTextField nbins,
            JRadioButton frequencyButton,
            JRadioButton densityButton,
            ButtonGroup histTypeGroup,
            JRadioButton histRightCloseButton,
            JRadioButton histLeftCloseButton,
            ButtonGroup histCloseGroup,
            JRadioButton histogramShadingButton,
            JRadioButton histogramNoShadingButton,
            ButtonGroup shadingGroup,
            JLabel histogramShadingAngleLabel,
            JTextField histogramShadingAngleText,
            JLabel histogramFillColorLabel,
            JComboBox<String> histogramFillColorBox,
            JLabel histogramBorderColorLabel,
            JComboBox<String> histogramBorderColorBox,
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

        plotSectionLabel.setText("Parameters of histogram");
        plotSectionLabel.setFont(HEADING_FONT);
        plotSectionLabel.setVisible(true);
        addWide(plotPanel, gbc, plotSectionLabel, 4);

        styleLabel(XdataColnamesLabel, "Numeric column whose distribution will be displayed.", parameterHelpArea);
        styleLabel(nbins_label, "Number of histogram intervals. Use 10 to 30 for a first view.", parameterHelpArea);
        styleCombo(XdataColnamesBox);
        styleText(nbins, "10");
        addPair(plotPanel, gbc,
                XdataColnamesLabel, XdataColnamesBox,
                nbins_label, nbins, 5);

        histTypeGroup.add(frequencyButton);
        histTypeGroup.add(densityButton);
        if (!frequencyButton.isSelected() && !densityButton.isSelected()) {
            frequencyButton.setSelected(true);
        }
        histCloseGroup.add(histRightCloseButton);
        histCloseGroup.add(histLeftCloseButton);
        if (!histRightCloseButton.isSelected()
                && !histLeftCloseButton.isSelected()) {
            histRightCloseButton.setSelected(true);
        }

        JPanel typePanel = radioPanel("Histogram scale", frequencyButton, densityButton);
        JPanel closurePanel = radioPanel("Interval closure", histRightCloseButton, histLeftCloseButton);

        addPanelHelp(
                typePanel,
                frequencyButton,
                densityButton,
                "Histogram scale",
                ParameterHelp.text("Histogram scale"),
                parameterHelpArea
        );
        addPanelHelp(
                closurePanel,
                histRightCloseButton,
                histLeftCloseButton,
                "Interval closure",
                ParameterHelp.text("Interval closure"),
                parameterHelpArea
        );
        addPair(plotPanel, gbc,
                new JLabel(""), typePanel,
                new JLabel(""), closurePanel, 6);

        shadingGroup.add(histogramShadingButton);
        shadingGroup.add(histogramNoShadingButton);
        if (!histogramShadingButton.isSelected()
                && !histogramNoShadingButton.isSelected()) {
            histogramNoShadingButton.setSelected(true);
        }
        JPanel shadingPanel = radioPanel(
                "Bar shading",
                histogramShadingButton,
                histogramNoShadingButton
        );
        styleLabel(histogramShadingAngleLabel, ParameterHelp.text("Shading angle"), parameterHelpArea);
        styleText(histogramShadingAngleText, "45");
        addPair(plotPanel, gbc,
                new JLabel(""), shadingPanel,
                histogramShadingAngleLabel, histogramShadingAngleText, 7);
        advancedComponents.add(shadingPanel);
        advancedComponents.add(histogramShadingAngleLabel);
        advancedComponents.add(histogramShadingAngleText);

        styleLabel(histogramFillColorLabel, "Color used inside histogram bars.", parameterHelpArea);
        styleLabel(histogramBorderColorLabel, "Color used for histogram bar borders.", parameterHelpArea);
        styleCombo(histogramFillColorBox);
        styleCombo(histogramBorderColorBox);
        histogramFillColorBox.setSelectedItem("steelblue3");
        histogramBorderColorBox.setSelectedItem("white");
        addPair(plotPanel, gbc,
                histogramFillColorLabel, histogramFillColorBox,
                histogramBorderColorLabel, histogramBorderColorBox, 8);

        styleLabel(axesScaleTypeLabel, ParameterHelp.text("Numeric-axis scale"), parameterHelpArea);
        styleCombo(axesScaleBox);
        addPair(plotPanel, gbc,
                axesScaleTypeLabel, axesScaleBox,
                new JLabel(""), new JLabel(""), 9);

        JLabel appearanceHeading = new JLabel("Titles and appearance");
        appearanceHeading.setFont(HEADING_FONT);
        addWide(plotPanel, gbc, appearanceHeading, 10);

        styleLabel(mainTitleLabel, "Main title printed above the histogram.", parameterHelpArea);
        styleLabel(XtitleLabel, "Text printed under the X axis. Use default for the selected column.", parameterHelpArea);
        styleText(mainTitleText, "Histogram");
        styleText(XtitleText, "default");
        addPair(plotPanel, gbc,
                mainTitleLabel, mainTitleText,
                XtitleLabel, XtitleText, 11);

        styleLabel(YtitleLabel, "Text printed beside the Y axis. Use default for Frequency or Density.", parameterHelpArea);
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
        curveButton.setVisible(false);
        JButton recommendedButton = new JButton("Recommended Settings");
        styleButton(recommendedButton);
        recommendedButton.setPreferredSize(new Dimension(190, 31));
        JPanel buttons = new JPanel(new java.awt.GridLayout(1, 2, 12, 8));
        buttons.setOpaque(false);
        buttons.add(plotButton);
        buttons.add(recommendedButton);
        addWide(plotPanel, gbc, buttons, 16);

        recommendedButton.addActionListener(event -> {
            parameterModeBox.setSelectedItem("Advanced");
            nbins.setText("10");
            frequencyButton.setSelected(true);
            histRightCloseButton.setSelected(true);
            histogramNoShadingButton.setSelected(true);
            histogramShadingAngleText.setText("45");
            histogramFillColorBox.setSelectedItem("steelblue3");
            histogramBorderColorBox.setSelectedItem("white");
            axesScaleBox.setSelectedItem("linear X, linear Y");
            XtitleText.setText("default");
            YtitleText.setText("default");
            XrangeText.setText("Auto");
            YrangeText.setText("Auto");
            titleFontBox.setSelectedItem("Helvetika");
            titleFontsizeBox.setSelectedItem("12");
            titleFontColorBox.setSelectedItem("black");
            titleFontTypeBox.setSelectedItem("Normal");
            mainTitleText.setText("Histogram");
            parameterHelpArea.setText(
                    "Recommended histogram settings were restored. Select a "
                            + "numeric column before creating the plot."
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

    private static JPanel radioPanel(
            String title,
            JRadioButton first,
            JRadioButton second
    ) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 1));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createTitledBorder(title));
        first.setFont(CONTROL_FONT);
        second.setFont(CONTROL_FONT);
        first.setVisible(true);
        second.setVisible(true);
        panel.add(first);
        panel.add(second);
        return panel;
    }

    private static void addPanelHelp(
            JPanel panel,
            JRadioButton first,
            JRadioButton second,
            String title,
            String help,
            JTextArea helpArea
    ) {
        panel.setToolTipText(help);
        first.setToolTipText(help);
        second.setToolTipText(help);

        java.awt.event.MouseAdapter listener =
                new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                if (helpArea != null) {
                    helpArea.setText(title + ": " + help);
                }
            }
        };

        panel.addMouseListener(listener);
        first.addMouseListener(listener);
        second.addMouseListener(listener);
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
