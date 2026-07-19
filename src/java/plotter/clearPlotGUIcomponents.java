package plotter;

import java.awt.Component;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

/*
 * Removes plot-specific components from the plot configuration panel
 * before components for a different plot type are added.
 */
public class clearPlotGUIcomponents {

    public clearPlotGUIcomponents(
            JPanel plotPanel,
            JLabel plotSectionLabel,
            JLabel XdataColnamesLabel,
            JComboBox<String> XdataColnamesBox,
            JLabel YdataColnamesLabel,
            JComboBox<String> YdataColnamesBox,
            JRadioButton pointsButton,
            JRadioButton lineButton,
            JRadioButton pointAndLineButton,
            JRadioButton overlayButton,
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
            JLabel histogramFillCcolorLabel,
            JComboBox<String> histogramFillColorBox,
            JLabel histogramBorderColorLabel,
            JComboBox<String> histogramBorderColorBox
    ) {

        if (plotPanel == null) {
            return;
        }

        /*
         * XY-plot components.
         */
        removeComponent(plotPanel, plotSectionLabel);
        removeComponent(plotPanel, XdataColnamesLabel);
        removeComponent(plotPanel, XdataColnamesBox);
        removeComponent(plotPanel, YdataColnamesLabel);
        removeComponent(plotPanel, YdataColnamesBox);

        removeComponent(plotPanel, pointsButton);
        removeComponent(plotPanel, lineButton);
        removeComponent(plotPanel, pointAndLineButton);
        removeComponent(plotPanel, overlayButton);

        removeComponent(plotPanel, pointSymbolLabel);
        removeComponent(plotPanel, pointSymbolBox);
        removeComponent(plotPanel, pointSizeLabel);
        removeComponent(plotPanel, pointSizeText);

        removeComponent(plotPanel, lineTypeLabel);
        removeComponent(plotPanel, lineTypeBox);
        removeComponent(plotPanel, lineThicknessLabel);
        removeComponent(plotPanel, lineThicknessText);

        removeComponent(plotPanel, colorPointsLinesLabel);
        removeComponent(plotPanel, colorNamesBox);

        /*
         * Common title and axis components.
         */
        removeComponent(plotPanel, XtitleLabel);
        removeComponent(plotPanel, XtitleText);
        removeComponent(plotPanel, YtitleLabel);
        removeComponent(plotPanel, YtitleText);

        removeComponent(plotPanel, XrangeLabel);
        removeComponent(plotPanel, XrangeText);
        removeComponent(plotPanel, YrangeLabel);
        removeComponent(plotPanel, YrangeText);

        removeComponent(plotPanel, titleFontLabel);
        removeComponent(plotPanel, titleFontBox);
        removeComponent(plotPanel, titleFontSizeLabel);
        removeComponent(plotPanel, titleFontsizeBox);
        removeComponent(plotPanel, titleFontColorLabel);
        removeComponent(plotPanel, titleFontColorBox);
        removeComponent(plotPanel, titleFontTypeLabel);
        removeComponent(plotPanel, titleFontTypeBox);

        removeComponent(plotPanel, axesScaleTypeLabel);
        removeComponent(plotPanel, axesScaleBox);

        removeComponent(plotPanel, mainTitleLabel);
        removeComponent(plotPanel, mainTitleText);

        removeComponent(plotPanel, plotButton);
        removeComponent(plotPanel, curveButton);

        /*
         * Histogram-specific components.
         */
        removeComponent(plotPanel, nbins_label);
        removeComponent(plotPanel, nbins);

        removeComponent(plotPanel, frequencyButton);
        removeComponent(plotPanel, densityButton);

        removeComponent(plotPanel, histRightCloseButton);
        removeComponent(plotPanel, histLeftCloseButton);

        removeComponent(plotPanel, histogramShadingButton);
        removeComponent(plotPanel, histogramNoShadingButton);

        removeComponent(
                plotPanel,
                histogramShadingAngleLabel
        );

        removeComponent(
                plotPanel,
                histogramShadingAngleText
        );

        removeComponent(
                plotPanel,
                histogramFillCcolorLabel
        );

        removeComponent(
                plotPanel,
                histogramFillColorBox
        );

        removeComponent(
                plotPanel,
                histogramBorderColorLabel
        );

        removeComponent(
                plotPanel,
                histogramBorderColorBox
        );

        /*
         * ButtonGroup objects are logical groups rather than visible
         * components, so they are intentionally not removed from the
         * panel.
         */
        plotPanel.revalidate();
        plotPanel.repaint();
    }

    /*
     * Avoids NullPointerException and removes a component only when it
     * is currently attached directly to the specified panel.
     */
    private void removeComponent(
            JPanel plotPanel,
            Component component
    ) {

        if (
                component != null
                && component.getParent() == plotPanel
        ) {
            plotPanel.remove(component);
        }
    }
}