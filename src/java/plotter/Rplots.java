package plotter;

import gui.ColumnTypeInspector;
import gui.ParameterHelp;
import gui.PlotResultDialog;

import java.awt.Color;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingWorker;
import javax.swing.border.LineBorder;

/*
 * Creates the Stattool plot-configuration window and uses Rscript to
 * generate XY plots and histograms from the current temporary table.
 */
public class Rplots {

    /* Numbers selected in the canvas-splitting menus. */
    private int splitNum1;
    private int splitNum2;

    /* Total plots per canvas: splitNum1 * splitNum2. */
    private int totalPlots;

    /* Number of plots currently present on the canvas. */
    private int runningPlotNumber = 0;

    /*
     * Plot commands are retained so a split canvas can be redrawn whenever
     * another plot or overlay is added.
     */
    private final ArrayList<String> plotCommands =
            new ArrayList<String>();

    private int activeSplitNum1 = 1;
    private int activeSplitNum2 = 1;

    /* Records whether the most recently added panel is an XY plot. */
    private boolean lastPlotIsXY = false;

    private final Path rDirectory =
            Paths.get("Rscripts_tempFiles");

    private final Path dataFile =
            rDirectory.resolve("temp_table.csv");

    private final Path scriptFile =
            rDirectory.resolve("plot.r");

    private final Path imageFile =
            rDirectory.resolve("plot_output.png");

    private final Path pdfFile =
            rDirectory.resolve("plot_output.pdf");

    private String lastPlotDetails = "";

    public Rplots(String[] colnames) {

        if (colnames == null || colnames.length == 0) {
            throw new IllegalArgumentException(
                    "At least one table column is required for plotting."
            );
        }

        /* A newly opened plot panel starts with an empty canvas. */
        PlotCanvasSession.clear();

        final JFrame frame = new JFrame("R plots");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        final JPanel plotPanel = new JPanel();
        plotPanel.setBorder(new LineBorder(Color.RED));

        ColumnTypeInspector columnInspector =
                new ColumnTypeInspector(dataFile, colnames);
        String[] numericColumnNames = columnInspector.getNumericColumns();

        GridBagLayout gblayout = new GridBagLayout();
        plotPanel.setLayout(gblayout);

        final GridBagConstraints gbc = new GridBagConstraints();

        String[] colorNames = {
                "steelblue4", "steelblue3", "skyblue2", "firebrick3",
                "grey20", "grey40", "grey70", "white", "black",
                "blue", "red", "green", "orange", "purple", "brown"
        };

        /* Common plot controls. */
        JLabel splitCanvasLabel = new JLabel("Split Canvas");
        String[] splitCanvasNumbers = {"1", "2", "3", "4"};

        final JComboBox<String> splitCanvasBox1 =
                new JComboBox<String>(splitCanvasNumbers);

        final JComboBox<String> splitCanvasBox2 =
                new JComboBox<String>(splitCanvasNumbers);

        splitCanvasBox1.setSelectedItem(
                Integer.toString(PlotCanvasSession.getRows())
        );
        splitCanvasBox2.setSelectedItem(
                Integer.toString(PlotCanvasSession.getColumns())
        );

        /*
         * Plot categories keep the growing list of plots clear for users.
         * Histogram is grouped with the other distribution plots.
         */
        String[] plotCategoryStr = {
                "General plots",
                "Distribution plots",
                "Multivariable plots"
        };

        final JComboBox<String> plotCategoryBox =
                new JComboBox<String>(plotCategoryStr);

        String[] plotTypeStr = {
                "Choose Plot Type",
                "XY plot",
                "Bar plot",
                "Pie Chart"
        };

        final JComboBox<String> plotTypeBox =
                new JComboBox<String>(plotTypeStr);

        /*
         * All available R parameters are shown at all times.  The combo box
         * is retained only because the original helper constructors receive
         * it; it is not displayed in the interface.
         */
        final JComboBox<String> parameterModeBox =
                new JComboBox<String>(new String[]{"Advanced"});

        final JTextArea parameterHelpArea = new JTextArea(3, 70);
        parameterHelpArea.setEditable(false);
        parameterHelpArea.setLineWrap(true);
        parameterHelpArea.setWrapStyleWord(true);
        parameterHelpArea.setFont(new Font("Serif", Font.PLAIN, 13));
        parameterHelpArea.setBackground(new Color(248, 248, 248));
        parameterHelpArea.setBorder(
                BorderFactory.createTitledBorder("Parameter help")
        );
        parameterHelpArea.setText(
                columnInspector.hasNumericColumns()
                        ? "All available plot parameters are shown. Fields marked "
                        + "with * are required. For X/Y ranges, enter Auto or two "
                        + "numbers such as 0,100. Move the pointer over a parameter "
                        + "label or control for help."
                        : "No fully numeric column was detected in the current "
                        + "table. All columns are shown as a fallback, but XY "
                        + "plots and histograms require values that can be "
                        + "converted to numbers."
        );

        JLabel separatorLabel = new JLabel(
                "_____________________________________________________________________"
        );

        JLabel plotSectionLabel =
                new JLabel("Parameters of plot");

        JLabel XdataColnamesLabel = new JLabel("X data *");

        final JComboBox<String> XdataColnamesBox =
                new JComboBox<String>(numericColumnNames);

        JLabel YdataColnamesLabel = new JLabel("Y data *");

        final JComboBox<String> YdataColnamesBox =
                new JComboBox<String>(numericColumnNames);

        JRadioButton pointsButton =
                new JRadioButton("Points");

        JRadioButton lineButton =
                new JRadioButton("Line");

        JRadioButton pointAndLineButton =
                new JRadioButton("Point and Line");

        JRadioButton overlayButton =
                new JRadioButton("Overlay");

        ButtonGroup pointsLineGroup = new ButtonGroup();

        JLabel pointSymbolLabel =
                new JLabel("Point Symbol");

        String[] pointSymbolNames = {
                "circle", "square", "triangle point up", "plus",
                "cross", "diamond", "triangle point down",
                "square cross", "star", "diamond plus", "circle plus",
                "triangles up and down", "square plus", "circle cross",
                "square and triangle down", "filled square",
                "filled circle", "filled triangle point-up",
                "filled diamond", "solid circle", "bullet"
        };

        final JComboBox<String> pointSymbolBox =
                new JComboBox<String>(pointSymbolNames);

        JLabel pointSizeLabel = new JLabel("Point Size");
        final JTextField pointSizeText = new JTextField(4);

        JLabel lineTypeLabel = new JLabel("Line Type");

        String[] lineTypeStr = {
                "solid", "dashed", "dotted", "dotdash",
                "longdash", "twodash"
        };

        final JComboBox<String> lineTypeBox =
                new JComboBox<String>(lineTypeStr);

        JLabel lineThicknessLabel = new JLabel("Thickness");
        final JTextField lineThicknessText = new JTextField(4);

        JLabel colorPointsLinesLabel =
                new JLabel("Color of Points and Lines");

        final JComboBox<String> colorNamesBox =
                new JComboBox<String>(colorNames);

        JLabel XtitleLabel = new JLabel("X title");
        final JTextField XtitleText = new JTextField("default");

        JLabel YtitleLabel = new JLabel("Y title");
        final JTextField YtitleText = new JTextField("default");

        JLabel XrangeLabel = new JLabel("X range");
        final JTextField XrangeText = new JTextField("Auto");

        JLabel YrangeLabel = new JLabel("Y range");
        final JTextField YrangeText = new JTextField("Auto");

        JLabel titleFontLabel = new JLabel("Title Font");

        String[] titleFontNames = {
                "Helvetika", "Times Roman"
        };

        final JComboBox<String> titleFontBox =
                new JComboBox<String>(titleFontNames);

        JLabel titleFontSizeLabel = new JLabel("Font Size");

        String[] titleFontSizes = {
                "12", "7", "8", "9", "10", "11", "13", "14",
                "15", "16", "17", "18", "19", "20", "21", "22"
        };

        final JComboBox<String> titleFontsizeBox =
                new JComboBox<String>(titleFontSizes);

        JLabel titleFontColorLabel = new JLabel("Font Color");

        final JComboBox<String> titleFontColorBox =
                new JComboBox<String>(colorNames);

        JLabel titleFontTypeLabel = new JLabel("Font Type");

        String[] titleFontTypes = {
                "Normal", "Italic", "Bold"
        };

        final JComboBox<String> titleFontTypeBox =
                new JComboBox<String>(titleFontTypes);

        JLabel axesScaleTypeLabel = new JLabel("Axes Scale");

        String[] axesScaleTypes = {
                "linear X, linear Y",
                "linear X, log(Y)",
                "log(X), linear Y",
                "log(X), log(Y)"
        };

        final JComboBox<String> axesScaleBox =
                new JComboBox<String>(axesScaleTypes);

        JLabel mainTitleLabel = new JLabel("Main title");
        final JTextField mainTitleText = new JTextField(20);

        final JButton plotButton = new JButton("Plot");
        final JButton curveButton = new JButton("Add to Plot");

        /* Histogram-specific controls. */
        JLabel nbins_label = new JLabel("Number of bins");
        final JTextField nbins = new JTextField("10");

        JRadioButton frequencyButton =
                new JRadioButton("Frequency histogram");

        JRadioButton densityButton =
                new JRadioButton("Density plot");

        ButtonGroup histTypeGroup = new ButtonGroup();

        JRadioButton histRightCloseButton =
                new JRadioButton("Right Closed");

        JRadioButton histLeftCloseButton =
                new JRadioButton("Left Closed");

        ButtonGroup histCloseGroup = new ButtonGroup();

        JRadioButton histogramShadingButton =
                new JRadioButton("Shading");

        JRadioButton histogramNoShadingButton =
                new JRadioButton("No Shading");

        ButtonGroup shadingGroup = new ButtonGroup();

        JLabel histogramShadingAngleLabel =
                new JLabel("Shading Angle");

        final JTextField histogramShadingAngleText =
                new JTextField("45");

        JLabel histogramFillColorLabel =
                new JLabel("Fill color");

        final JComboBox<String> histogramFillColorBox =
                new JComboBox<String>(colorNames);

        JLabel histogramBorderColorLabel =
                new JLabel("Border color");

        final JComboBox<String> histogramBorderColorBox =
                new JComboBox<String>(colorNames);

        /* Formal readable defaults; users can still choose any listed color. */
        colorNamesBox.setSelectedItem("steelblue4");
        titleFontColorBox.setSelectedItem("black");
        histogramFillColorBox.setSelectedItem("steelblue3");
        histogramBorderColorBox.setSelectedItem("white");

        /*
         * Uniform top section shared by every plot panel.
         * The plot-specific helper classes begin at row 4.
         */
        Font labelFont = new Font("Serif", Font.PLAIN, 13);
        Font controlFont = new Font("Serif", Font.BOLD, 13);

        splitCanvasLabel.setFont(labelFont);
        splitCanvasLabel.setPreferredSize(new Dimension(165, 24));
        splitCanvasLabel.setToolTipText(
                "Choose the number of rows and columns on the output canvas."
        );

        splitCanvasBox1.setPrototypeDisplayValue("XX");
        splitCanvasBox1.setFont(controlFont);
        splitCanvasBox2.setPrototypeDisplayValue("XX");
        splitCanvasBox2.setFont(controlFont);

        JPanel splitPanel = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.LEFT,
                8,
                0
        ));
        splitPanel.setOpaque(false);
        splitPanel.add(splitCanvasBox1);
        splitPanel.add(new JLabel("×"));
        splitPanel.add(splitCanvasBox2);

        JLabel categoryLabel = new JLabel("Plot category");
        categoryLabel.setFont(labelFont);
        categoryLabel.setPreferredSize(new Dimension(165, 24));
        categoryLabel.setToolTipText("Choose a general group of plots.");

        plotCategoryBox.setFont(controlFont);
        plotCategoryBox.setPrototypeDisplayValue("Multivariable plots");
        plotCategoryBox.setPreferredSize(new Dimension(250, 27));
        plotCategoryBox.setToolTipText("Choose a plot category");

        gbc.gridy = 0;
        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(8, 12, 8, 8);

        gbc.gridx = 0;
        gbc.weightx = 0.0;
        plotPanel.add(splitCanvasLabel, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.5;
        plotPanel.add(splitPanel, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.0;
        plotPanel.add(categoryLabel, gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.5;
        plotPanel.add(plotCategoryBox, gbc);

        JLabel plotTypeLabel = new JLabel("Plot type");
        plotTypeLabel.setFont(labelFont);
        plotTypeLabel.setPreferredSize(new Dimension(165, 24));
        plotTypeLabel.setToolTipText("Choose the required plot.");

        plotTypeBox.setFont(controlFont);
        plotTypeBox.setPrototypeDisplayValue("Choose Plot Type");
        plotTypeBox.setPreferredSize(new Dimension(250, 27));
        plotTypeBox.setToolTipText("Choose a plot from the selected category");

        parameterModeBox.setSelectedItem("Advanced");

        JLabel requiredNote = new JLabel("* Required field");
        requiredNote.setFont(new Font("Serif", Font.ITALIC, 12));
        requiredNote.setForeground(new Color(150, 0, 0));

        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.weightx = 0.0;
        plotPanel.add(plotTypeLabel, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.5;
        plotPanel.add(plotTypeBox, gbc);
        gbc.gridx = 2;
        gbc.gridwidth = 2;
        gbc.weightx = 1.0;
        plotPanel.add(requiredNote, gbc);
        gbc.gridwidth = 1;

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(4, 12, 6, 12);
        plotPanel.add(parameterHelpArea, gbc);

        /* Change the plot list when the selected category changes. */
        plotCategoryBox.addItemListener(event -> {

            if (event.getStateChange() != java.awt.event.ItemEvent.SELECTED) {
                return;
            }

            String category = String.valueOf(event.getItem());

            plotTypeBox.removeAllItems();
            plotTypeBox.addItem("Choose Plot Type");

            if ("General plots".equals(category)) {
                plotTypeBox.addItem("XY plot");
                plotTypeBox.addItem("Bar plot");
                plotTypeBox.addItem("Pie Chart");
            } else if ("Distribution plots".equals(category)) {
                plotTypeBox.addItem("Histogram");
                plotTypeBox.addItem("Box plot");
                plotTypeBox.addItem("Density plot");
                plotTypeBox.addItem("Q-Q plot");
            } else {
                plotTypeBox.addItem("Heatmap");
            }
        });

        separatorLabel.setFont(
                new Font("Serif", Font.BOLD, 16)
        );

        gbc.gridx = 0;
        gbc.gridy = 3;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(-10, 10, 10, 10);
        plotPanel.add(separatorLabel, gbc);

        /*
         * Switch the parameter controls when the plot type changes.
         * Existing controls are always cleared first to prevent overlap.
         */
        plotTypeBox.addItemListener(event -> {

            if (event.getStateChange() != java.awt.event.ItemEvent.SELECTED) {
                return;
            }

            /*
             * Some plot helpers create local panels that are not known to
             * clearPlotGUIcomponents. Remove every plot-specific component
             * below the permanent heading rows before constructing the next
             * dialog. This prevents stale XY controls from overlapping the
             * histogram controls after switching plot types.
             */
            clearPlotSpecificComponents(plotPanel);

            new clearPlotGUIcomponents(
                    plotPanel,
                    plotSectionLabel,
                    XdataColnamesLabel,
                    XdataColnamesBox,
                    YdataColnamesLabel,
                    YdataColnamesBox,
                    pointsButton,
                    lineButton,
                    pointAndLineButton,
                    overlayButton,
                    pointSymbolLabel,
                    pointSymbolBox,
                    pointSizeLabel,
                    pointSizeText,
                    lineTypeLabel,
                    lineTypeBox,
                    lineThicknessLabel,
                    lineThicknessText,
                    colorPointsLinesLabel,
                    colorNamesBox,
                    XtitleLabel,
                    XtitleText,
                    YtitleLabel,
                    YtitleText,
                    XrangeLabel,
                    XrangeText,
                    YrangeLabel,
                    YrangeText,
                    titleFontLabel,
                    titleFontBox,
                    titleFontSizeLabel,
                    titleFontsizeBox,
                    titleFontColorLabel,
                    titleFontColorBox,
                    titleFontTypeLabel,
                    titleFontTypeBox,
                    axesScaleTypeLabel,
                    axesScaleBox,
                    mainTitleLabel,
                    mainTitleText,
                    plotButton,
                    curveButton,
                    nbins_label,
                    nbins,
                    frequencyButton,
                    densityButton,
                    histTypeGroup,
                    histRightCloseButton,
                    histLeftCloseButton,
                    histCloseGroup,
                    histogramShadingButton,
                    histogramNoShadingButton,
                    shadingGroup,
                    histogramShadingAngleLabel,
                    histogramShadingAngleText,
                    histogramFillColorLabel,
                    histogramFillColorBox,
                    histogramBorderColorLabel,
                    histogramBorderColorBox
            );

            String selectedPlotType =
                    String.valueOf(event.getItem());

            /*
             * Each plot helper installs one mode listener for its own
             * components. Remove the previous helper listener before adding
             * the next panel so hidden controls cannot reappear or overlap.
             */
            for (java.awt.event.ActionListener listener
                    : parameterModeBox.getActionListeners()) {
                parameterModeBox.removeActionListener(listener);
            }

            if ("XY plot".equals(selectedPlotType)) {

                plotSectionLabel.setText("Parameters of XY plot");

                resetButtonGroup(
                        pointsLineGroup,
                        pointsButton,
                        lineButton,
                        pointAndLineButton,
                        overlayButton
                );

                new addXYplotComponents(
                        plotPanel,
                        gbc,
                        plotSectionLabel,
                        XdataColnamesLabel,
                        XdataColnamesBox,
                        YdataColnamesLabel,
                        YdataColnamesBox,
                        pointsButton,
                        lineButton,
                        pointAndLineButton,
                        overlayButton,
                        pointsLineGroup,
                        pointSymbolLabel,
                        pointSymbolBox,
                        pointSizeLabel,
                        pointSizeText,
                        lineTypeLabel,
                        lineTypeBox,
                        lineThicknessLabel,
                        lineThicknessText,
                        colorPointsLinesLabel,
                        colorNamesBox,
                        XtitleLabel,
                        XtitleText,
                        YtitleLabel,
                        YtitleText,
                        XrangeLabel,
                        XrangeText,
                        YrangeLabel,
                        YrangeText,
                        titleFontLabel,
                        titleFontBox,
                        titleFontSizeLabel,
                        titleFontsizeBox,
                        titleFontColorLabel,
                        titleFontColorBox,
                        titleFontTypeLabel,
                        titleFontTypeBox,
                        axesScaleTypeLabel,
                        axesScaleBox,
                        mainTitleLabel,
                        mainTitleText,
                        plotButton,
                        curveButton,
                        parameterModeBox,
                        parameterHelpArea
                );

                curveButton.setEnabled(true);

            } else if ("Histogram".equals(selectedPlotType)) {

                plotSectionLabel.setText("Parameters of histogram");

                resetButtonGroup(
                        histTypeGroup,
                        frequencyButton,
                        densityButton
                );

                resetButtonGroup(
                        histCloseGroup,
                        histRightCloseButton,
                        histLeftCloseButton
                );

                resetButtonGroup(
                        shadingGroup,
                        histogramShadingButton,
                        histogramNoShadingButton
                );

                new addHistogramComponents(
                        plotPanel,
                        gbc,
                        plotSectionLabel,
                        XdataColnamesLabel,
                        XdataColnamesBox,
                        nbins_label,
                        nbins,
                        frequencyButton,
                        densityButton,
                        histTypeGroup,
                        histRightCloseButton,
                        histLeftCloseButton,
                        histCloseGroup,
                        histogramShadingButton,
                        histogramNoShadingButton,
                        shadingGroup,
                        histogramShadingAngleLabel,
                        histogramShadingAngleText,
                        histogramFillColorLabel,
                        histogramFillColorBox,
                        histogramBorderColorLabel,
                        histogramBorderColorBox,
                        XtitleLabel,
                        XtitleText,
                        YtitleLabel,
                        YtitleText,
                        XrangeLabel,
                        XrangeText,
                        YrangeLabel,
                        YrangeText,
                        titleFontLabel,
                        titleFontBox,
                        titleFontSizeLabel,
                        titleFontsizeBox,
                        titleFontColorLabel,
                        titleFontColorBox,
                        titleFontTypeLabel,
                        titleFontTypeBox,
                        axesScaleTypeLabel,
                        axesScaleBox,
                        mainTitleLabel,
                        mainTitleText,
                        plotButton,
                        curveButton,
                        parameterModeBox,
                        parameterHelpArea
                );

                curveButton.setEnabled(false);

            } else if ("Bar plot".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addBarPlotComponents(colnames);
                plotTypeBox.setSelectedIndex(0);

            } else if ("Pie Chart".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addPieChartComponents(colnames);
                plotTypeBox.setSelectedIndex(0);

            } else if ("Box plot".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addBoxPlotComponents(colnames);
                plotTypeBox.setSelectedIndex(0);

            } else if ("Density plot".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addDensityPlotComponents(colnames);
                plotTypeBox.setSelectedIndex(0);

            } else if ("Q-Q plot".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addQQPlotComponents(colnames);
                plotTypeBox.setSelectedIndex(0);

            } else if ("Heatmap".equals(selectedPlotType)) {

                configureSharedCanvas(splitCanvasBox1, splitCanvasBox2);
                new addHeatmapComponents(colnames);
                plotTypeBox.setSelectedIndex(0);
            }

            plotPanel.revalidate();
            plotPanel.repaint();
        });

        /* Generate a new plot or add a new panel to a split canvas. */
        plotButton.addActionListener(event -> {

            try {

                String selectedPlotType =
                        selectedItem(plotTypeBox);

                if (!"XY plot".equals(selectedPlotType)
                        && !"Histogram".equals(selectedPlotType)) {

                    throw new IllegalArgumentException(
                            "Choose XY plot or Histogram before plotting."
                    );
                }

                splitNum1 = Integer.parseInt(
                        selectedItem(splitCanvasBox1)
                );

                splitNum2 = Integer.parseInt(
                        selectedItem(splitCanvasBox2)
                );

                PlotCanvasSession.configure(splitNum1, splitNum2);
                totalPlots = PlotCanvasSession.getCapacity();

                if (PlotCanvasSession.isFull()) {

                    int answer = JOptionPane.showConfirmDialog(
                            frame,
                            "The split canvas is full. Start a new canvas?",
                            "Split canvas",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.QUESTION_MESSAGE
                    );

                    if (answer != JOptionPane.YES_OPTION) {
                        return;
                    }

                    PlotCanvasSession.clear();
                }

                String plotCommand;

                if ("XY plot".equals(selectedPlotType)) {

                    plotCommand = buildXYPlotCommand(
                            XdataColnamesBox,
                            YdataColnamesBox,
                            pointsButton,
                            lineButton,
                            pointAndLineButton,
                            overlayButton,
                            pointSymbolBox,
                            pointSizeText,
                            lineTypeBox,
                            lineThicknessText,
                            colorNamesBox,
                            XtitleText,
                            YtitleText,
                            XrangeText,
                            YrangeText,
                            titleFontBox,
                            titleFontsizeBox,
                            titleFontColorBox,
                            titleFontTypeBox,
                            axesScaleBox,
                            mainTitleText
                    );

                } else {

                    plotCommand = buildHistogramCommand(
                            XdataColnamesBox,
                            nbins,
                            frequencyButton,
                            histRightCloseButton,
                            histogramShadingButton,
                            histogramShadingAngleText,
                            histogramFillColorBox,
                            histogramBorderColorBox,
                            XtitleText,
                            YtitleText,
                            XrangeText,
                            YrangeText,
                            titleFontBox,
                            titleFontsizeBox,
                            titleFontColorBox,
                            titleFontTypeBox,
                            axesScaleBox,
                            mainTitleText
                    );
                }

                String xColumn = selectedItem(XdataColnamesBox);
                String yColumn = selectedItem(YdataColnamesBox);
                int usableRows = "XY plot".equals(selectedPlotType)
                        ? columnInspector.pairedNumericValueCount(xColumn, yColumn)
                        : columnInspector.numericValueCount(xColumn);

                lastPlotDetails = "Plot type: " + selectedPlotType
                        + System.lineSeparator()
                        + "X column: " + xColumn
                        + System.lineSeparator()
                        + ("XY plot".equals(selectedPlotType)
                                ? "Y column: " + yColumn
                                : "Histogram bins: " + nbins.getText().trim())
                        + System.lineSeparator()
                        + "Rows in active table: " + columnInspector.getRowCount()
                        + System.lineSeparator()
                        + "Usable numeric rows: " + usableRows
                        + System.lineSeparator()
                        + "Rows excluded from this plot: "
                        + Math.max(0, columnInspector.getRowCount() - usableRows)
                        + System.lineSeparator()
                        + "Canvas: " + splitNum1 + " row(s) × "
                        + splitNum2 + " column(s)"
                        + System.lineSeparator()
                        + "Temporary data: "
                        + dataFile.toAbsolutePath().normalize()
                        + System.lineSeparator()
                        + "R script: "
                        + scriptFile.toAbsolutePath().normalize();

                PlotCanvasSession.add(
                        plotCommand,
                        selectedPlotType
                );
                runningPlotNumber = PlotCanvasSession.getPlotCount();

                renderPlotAsync(
                        frame,
                        plotButton,
                        curveButton,
                        PlotCanvasSession.getRows(),
                        PlotCanvasSession.getColumns(),
                        PlotCanvasSession.snapshot()
                );

            } catch (IllegalArgumentException exception) {

                JOptionPane.showMessageDialog(
                        frame,
                        exception.getMessage(),
                        "Invalid plot settings",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        /* Add selected XY data to the most recently created XY plot. */
        curveButton.addActionListener(event -> {

            try {

                if (!"XY plot".equals(selectedItem(plotTypeBox))) {
                    throw new IllegalArgumentException(
                            "Add to Plot is available only for XY plots."
                    );
                }

                if (PlotCanvasSession.isEmpty()
                        || !PlotCanvasSession.lastPlotIs("XY plot")) {
                    throw new IllegalArgumentException(
                            "Create an XY plot as the most recent canvas panel "
                                    + "before adding another curve."
                    );
                }

                String overlayCommand = buildXYOverlayCommand(
                        XdataColnamesBox,
                        YdataColnamesBox,
                        pointsButton,
                        lineButton,
                        pointAndLineButton,
                        overlayButton,
                        pointSymbolBox,
                        pointSizeText,
                        lineTypeBox,
                        lineThicknessText,
                        colorNamesBox,
                        axesScaleBox
                );

                PlotCanvasSession.appendToLast(overlayCommand);

                renderPlotAsync(
                        frame,
                        plotButton,
                        curveButton,
                        PlotCanvasSession.getRows(),
                        PlotCanvasSession.getColumns(),
                        PlotCanvasSession.snapshot()
                );

            } catch (IllegalArgumentException exception) {

                JOptionPane.showMessageDialog(
                        frame,
                        exception.getMessage(),
                        "Invalid plot settings",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        });

        JScrollPane scrollPane = new JScrollPane(
                plotPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        scrollPane.setPreferredSize(
                new Dimension(980, 760)
        );

        frame.add(scrollPane);
        frame.setSize(1020, 820);
        frame.setMinimumSize(new Dimension(820, 620));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /*
     * Removes controls installed by the previously selected plot type while
     * retaining the split-canvas, category, plot-type and help rows.
     */
    private void clearPlotSpecificComponents(JPanel panel) {
        if (!(panel.getLayout() instanceof GridBagLayout)) {
            return;
        }

        GridBagLayout layout = (GridBagLayout) panel.getLayout();
        for (Component component : panel.getComponents()) {
            GridBagConstraints constraints = layout.getConstraints(component);
            if (constraints.gridy >= 4) {
                panel.remove(component);
            }
        }
    }

    /*
     * Shares the split-canvas dimensions with every additional plot dialog.
     * Changing the dimensions starts a fresh canvas, as in the original
     * plotting panel.
     */
    private void configureSharedCanvas(
            JComboBox<String> rowsBox,
            JComboBox<String> columnsBox
    ) {
        int rows = Integer.parseInt(selectedItem(rowsBox));
        int columns = Integer.parseInt(selectedItem(columnsBox));
        PlotCanvasSession.configure(rows, columns);
    }

    private String buildXYPlotCommand(
            JComboBox<String> xColumnBox,
            JComboBox<String> yColumnBox,
            JRadioButton pointsButton,
            JRadioButton lineButton,
            JRadioButton pointAndLineButton,
            JRadioButton overlayButton,
            JComboBox<String> pointSymbolBox,
            JTextField pointSizeText,
            JComboBox<String> lineTypeBox,
            JTextField lineThicknessText,
            JComboBox<String> colorBox,
            JTextField xTitleText,
            JTextField yTitleText,
            JTextField xRangeText,
            JTextField yRangeText,
            JComboBox<String> fontBox,
            JComboBox<String> fontSizeBox,
            JComboBox<String> fontColorBox,
            JComboBox<String> fontTypeBox,
            JComboBox<String> axesScaleBox,
            JTextField mainTitleText
    ) {

        String xColumn = selectedItem(xColumnBox);
        String yColumn = selectedItem(yColumnBox);

        double pointSize = parsePositiveDouble(
                pointSizeText.getText(),
                "Point size"
        );

        double lineThickness = parsePositiveDouble(
                lineThicknessText.getText(),
                "Line thickness"
        );

        String logValue = getLogValue(axesScaleBox);

        double[] xRange = parseRange(
                xRangeText.getText(),
                "X range",
                logValue.contains("x")
        );

        double[] yRange = parseRange(
                yRangeText.getText(),
                "Y range",
                logValue.contains("y")
        );

        String plotType = getXYType(
                pointsButton,
                lineButton,
                pointAndLineButton,
                overlayButton
        );

        int pointSymbol = pointSymbolCode(
                pointSymbolBox.getSelectedIndex()
        );

        int lineType = lineTypeBox.getSelectedIndex() + 1;
        String plotColor = selectedItem(colorBox);

        String xTitle = getAxisTitle(
                xTitleText.getText(),
                xColumn
        );

        String yTitle = getAxisTitle(
                yTitleText.getText(),
                yColumn
        );

        String mainTitle = normalizeTitle(
                mainTitleText.getText()
        );

        double cex = parseFontScale(fontSizeBox);
        int fontCode = fontCode(fontTypeBox);
        String fontFamily = fontFamily(fontBox);
        String fontColor = selectedItem(fontColorBox);

        StringBuilder command = new StringBuilder();

        command.append("local({\n");
        appendXYDataPreparation(
                command,
                xColumn,
                yColumn,
                logValue
        );

        command.append("par(family=")
                .append(rQuote(fontFamily))
                .append(")\n");

        command.append("plot(x, y")
                .append(", type=")
                .append(rQuote(plotType))
                .append(", pch=")
                .append(pointSymbol)
                .append(", cex=")
                .append(formatNumber(pointSize))
                .append(", lty=")
                .append(lineType)
                .append(", lwd=")
                .append(formatNumber(lineThickness))
                .append(", col=")
                .append(rQuote(plotColor))
                .append(", xlab=")
                .append(rQuote(xTitle))
                .append(", ylab=")
                .append(rQuote(yTitle))
                .append(", main=")
                .append(rQuote(mainTitle))
                .append(", log=")
                .append(rQuote(logValue))
                .append(", cex.lab=")
                .append(formatNumber(cex))
                .append(", cex.main=")
                .append(formatNumber(cex))
                .append(", font.lab=")
                .append(fontCode)
                .append(", font.main=")
                .append(fontCode)
                .append(", col.lab=")
                .append(rQuote(fontColor))
                .append(", col.main=")
                .append(rQuote(fontColor));

        appendRangeArgument(command, "xlim", xRange);
        appendRangeArgument(command, "ylim", yRange);

        command.append(")\n")
                .append("})");

        return command.toString();
    }

    private String buildXYOverlayCommand(
            JComboBox<String> xColumnBox,
            JComboBox<String> yColumnBox,
            JRadioButton pointsButton,
            JRadioButton lineButton,
            JRadioButton pointAndLineButton,
            JRadioButton overlayButton,
            JComboBox<String> pointSymbolBox,
            JTextField pointSizeText,
            JComboBox<String> lineTypeBox,
            JTextField lineThicknessText,
            JComboBox<String> colorBox,
            JComboBox<String> axesScaleBox
    ) {

        String xColumn = selectedItem(xColumnBox);
        String yColumn = selectedItem(yColumnBox);

        double pointSize = parsePositiveDouble(
                pointSizeText.getText(),
                "Point size"
        );

        double lineThickness = parsePositiveDouble(
                lineThicknessText.getText(),
                "Line thickness"
        );

        String logValue = getLogValue(axesScaleBox);
        String plotType = getXYType(
                pointsButton,
                lineButton,
                pointAndLineButton,
                overlayButton
        );

        int pointSymbol = pointSymbolCode(
                pointSymbolBox.getSelectedIndex()
        );

        int lineType = lineTypeBox.getSelectedIndex() + 1;
        String plotColor = selectedItem(colorBox);

        StringBuilder command = new StringBuilder();
        command.append("local({\n");

        appendXYDataPreparation(
                command,
                xColumn,
                yColumn,
                logValue
        );

        command.append("points(x, y")
                .append(", type=")
                .append(rQuote(plotType))
                .append(", pch=")
                .append(pointSymbol)
                .append(", cex=")
                .append(formatNumber(pointSize))
                .append(", lty=")
                .append(lineType)
                .append(", lwd=")
                .append(formatNumber(lineThickness))
                .append(", col=")
                .append(rQuote(plotColor))
                .append(")\n")
                .append("})");

        return command.toString();
    }

    private String buildHistogramCommand(
            JComboBox<String> xColumnBox,
            JTextField numberOfBinsText,
            JRadioButton frequencyButton,
            JRadioButton rightClosedButton,
            JRadioButton shadingButton,
            JTextField shadingAngleText,
            JComboBox<String> fillColorBox,
            JComboBox<String> borderColorBox,
            JTextField xTitleText,
            JTextField yTitleText,
            JTextField xRangeText,
            JTextField yRangeText,
            JComboBox<String> fontBox,
            JComboBox<String> fontSizeBox,
            JComboBox<String> fontColorBox,
            JComboBox<String> fontTypeBox,
            JComboBox<String> axesScaleBox,
            JTextField mainTitleText
    ) {

        String xColumn = selectedItem(xColumnBox);

        int numberOfBins = parsePositiveInteger(
                numberOfBinsText.getText(),
                "Number of bins"
        );

        if (numberOfBins > 10000) {
            throw new IllegalArgumentException(
                    "Number of bins must not exceed 10000."
            );
        }

        String logValue = getLogValue(axesScaleBox);

        double[] xRange = parseRange(
                xRangeText.getText(),
                "X range",
                logValue.contains("x")
        );

        double[] yRange = parseRange(
                yRangeText.getText(),
                "Y range",
                logValue.contains("y")
        );

        double shadingAngle = 45.0;

        if (shadingButton.isSelected()) {
            shadingAngle = parseFiniteDouble(
                    shadingAngleText.getText(),
                    "Shading angle"
            );
        }

        String xTitle = getAxisTitle(
                xTitleText.getText(),
                xColumn
        );

        String defaultYTitle = frequencyButton.isSelected()
                ? "Frequency"
                : "Density";

        String yTitle = getAxisTitle(
                yTitleText.getText(),
                defaultYTitle
        );

        String mainTitle = normalizeTitle(
                mainTitleText.getText()
        );

        double cex = parseFontScale(fontSizeBox);
        int fontCode = fontCode(fontTypeBox);
        String fontFamily = fontFamily(fontBox);
        String fontColor = selectedItem(fontColorBox);

        StringBuilder command = new StringBuilder();

        command.append("local({\n")
                .append("x <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(xColumn))
                .append("]]))\n")
                .append("x <- x[is.finite(x)]\n");

        if (logValue.contains("x")) {
            command.append("positive_x <- x[x > 0]\n")
                    .append("if (length(positive_x) == 0) stop(")
                    .append(rQuote(
                            "Logarithmic X scale requires at least one positive histogram value."
                    ))
                    .append(")\n")
                    .append("x <- positive_x\n");
        }

        command.append(
                "if (length(x) == 0) stop("
        ).append(
                rQuote(
                        "The selected histogram column contains no usable numeric values."
                )
        ).append(")\n");

        command.append("par(family=")
                .append(rQuote(fontFamily))
                .append(")\n");

        /*
         * A logarithmic X-axis needs positive break points.  Supplying an
         * ordinary number of bins can make hist() choose a zero break even
         * when all observations are positive, so log-spaced breaks are used.
         */
        if (logValue.contains("x")) {
            command.append("if (length(unique(x)) == 1) {\n")
                    .append("  centre <- x[1]\n")
                    .append("  hist_breaks <- seq(centre*0.8, centre*1.2, length.out=")
                    .append(numberOfBins + 1)
                    .append(")\n")
                    .append("} else {\n")
                    .append("  hist_breaks <- exp(seq(log(min(x)), log(max(x)), length.out=")
                    .append(numberOfBins + 1)
                    .append("))\n")
                    .append("}\n")
                    .append("histogram_object <- hist(x, breaks=hist_breaks, right=")
                    .append(rightClosedButton.isSelected() ? "TRUE" : "FALSE")
                    .append(", include.lowest=TRUE, plot=FALSE)\n");
        } else {
            command.append("histogram_object <- hist(x, breaks=")
                    .append(numberOfBins)
                    .append(", right=")
                    .append(rightClosedButton.isSelected() ? "TRUE" : "FALSE")
                    .append(", plot=FALSE)\n");
        }

        if (logValue.contains("y")) {
            /*
             * Bars cannot start at zero on a logarithmic Y-axis.  Draw the
             * histogram rectangles from a small positive baseline instead of
             * asking plot.histogram() to draw from zero.
             */
            command.append("histogram_y <- if (")
                    .append(frequencyButton.isSelected() ? "TRUE" : "FALSE")
                    .append(") histogram_object$counts else histogram_object$density\n")
                    .append("positive_histogram_y <- histogram_y[is.finite(histogram_y) & histogram_y > 0]\n")
                    .append("if (length(positive_histogram_y) == 0) stop(")
                    .append(rQuote(
                            "Logarithmic Y scale requires at least one positive histogram height."
                    ))
                    .append(")\n")
                    .append("histogram_baseline <- min(positive_histogram_y) * 0.8\n")
                    .append("if (!is.finite(histogram_baseline) || histogram_baseline <= 0) histogram_baseline <- min(positive_histogram_y)\n")
                    .append("histogram_top <- pmax(histogram_y, histogram_baseline)\n");

            if (xRange == null) {
                command.append("stattool_hist_x_limits <- range(histogram_object$breaks, finite=TRUE)\n");
            } else {
                command.append("stattool_hist_x_limits <- c(")
                        .append(formatNumber(xRange[0])).append(",")
                        .append(formatNumber(xRange[1])).append(")\n");
            }

            if (yRange == null) {
                command.append("stattool_hist_y_limits <- c(histogram_baseline, max(positive_histogram_y)*1.15)\n")
                        .append("if (stattool_hist_y_limits[1] == stattool_hist_y_limits[2]) stattool_hist_y_limits <- stattool_hist_y_limits * c(0.8,1.2)\n");
            } else {
                command.append("stattool_hist_y_limits <- c(")
                        .append(formatNumber(yRange[0])).append(",")
                        .append(formatNumber(yRange[1])).append(")\n");
            }

            command.append("plot(NA, xlim=stattool_hist_x_limits, ylim=stattool_hist_y_limits")
                    .append(", log=").append(rQuote(logValue))
                    .append(", xlab=").append(rQuote(xTitle))
                    .append(", ylab=").append(rQuote(yTitle))
                    .append(", main=").append(rQuote(mainTitle))
                    .append(", cex.lab=").append(formatNumber(cex))
                    .append(", cex.main=").append(formatNumber(cex))
                    .append(", font.lab=").append(fontCode)
                    .append(", font.main=").append(fontCode)
                    .append(", col.lab=").append(rQuote(fontColor))
                    .append(", col.main=").append(rQuote(fontColor))
                    .append(")\n")
                    .append("rect(histogram_object$breaks[-length(histogram_object$breaks)], histogram_baseline, histogram_object$breaks[-1], histogram_top")
                    .append(", col=").append(rQuote(selectedItem(fillColorBox)))
                    .append(", border=").append(rQuote(selectedItem(borderColorBox)));

            if (shadingButton.isSelected()) {
                command.append(", density=20, angle=")
                        .append(formatNumber(shadingAngle));
            }

            command.append(")\n");

        } else {
            command.append("plot(histogram_object")
                    .append(", freq=")
                    .append(frequencyButton.isSelected() ? "TRUE" : "FALSE")
                    .append(", col=")
                    .append(rQuote(selectedItem(fillColorBox)))
                    .append(", border=")
                    .append(rQuote(selectedItem(borderColorBox)))
                    .append(", xlab=")
                    .append(rQuote(xTitle))
                    .append(", ylab=")
                    .append(rQuote(yTitle))
                    .append(", main=")
                    .append(rQuote(mainTitle))
                    .append(", log=")
                    .append(rQuote(logValue))
                    .append(", cex.lab=")
                    .append(formatNumber(cex))
                    .append(", cex.main=")
                    .append(formatNumber(cex))
                    .append(", font.lab=")
                    .append(fontCode)
                    .append(", font.main=")
                    .append(fontCode)
                    .append(", col.lab=")
                    .append(rQuote(fontColor))
                    .append(", col.main=")
                    .append(rQuote(fontColor));

            if (shadingButton.isSelected()) {
                command.append(", density=20")
                        .append(", angle=")
                        .append(formatNumber(shadingAngle));
            }

            appendRangeArgument(command, "xlim", xRange);
            appendRangeArgument(command, "ylim", yRange);
            command.append(")\n");
        }

        command.append("})");

        return command.toString();
    }

    private void appendXYDataPreparation(
            StringBuilder command,
            String xColumn,
            String yColumn,
            String logValue
    ) {

        command.append("x <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(xColumn))
                .append("]]))\n")
                .append("y <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(yColumn))
                .append("]]))\n")
                .append("keep <- is.finite(x) & is.finite(y)\n");

        if (logValue.contains("x")) {
            command.append("if (!any(keep & x > 0)) stop(")
                    .append(rQuote(
                            "Logarithmic X scale requires at least one positive paired X value."
                    ))
                    .append(")\n")
                    .append("keep <- keep & x > 0\n");
        }

        if (logValue.contains("y")) {
            command.append("if (!any(keep & y > 0)) stop(")
                    .append(rQuote(
                            "Logarithmic Y scale requires at least one positive paired Y value."
                    ))
                    .append(")\n")
                    .append("keep <- keep & y > 0\n");
        }

        command.append("x <- x[keep]\n")
                .append("y <- y[keep]\n")
                .append("if (length(x) == 0) stop(")
                .append(rQuote(
                        "The selected XY columns contain no usable paired numeric values."
                ))
                .append(")\n");
    }

    private void renderPlotAsync(
            JFrame owner,
            JButton plotButton,
            JButton curveButton,
            int rows,
            int columns,
            List<String> commands
    ) {

        boolean curveWasEnabled = curveButton.isEnabled();

        plotButton.setEnabled(false);
        curveButton.setEnabled(false);

        SwingWorker<Path, Void> worker =
                new SwingWorker<Path, Void>() {

                    @Override
                    protected Path doInBackground() throws Exception {
                        return createPlotImage(
                                rows,
                                columns,
                                commands
                        );
                    }

                    @Override
                    protected void done() {

                        plotButton.setEnabled(true);
                        curveButton.setEnabled(curveWasEnabled);

                        try {

                            Path completedImage = get();
                            displayImage(completedImage);

                        } catch (InterruptedException exception) {

                            Thread.currentThread().interrupt();

                            JOptionPane.showMessageDialog(
                                    owner,
                                    "Plot generation was interrupted.",
                                    "Plot error",
                                    JOptionPane.ERROR_MESSAGE
                            );

                        } catch (ExecutionException exception) {

                            Throwable cause = exception.getCause();

                            String message = cause == null
                                    ? exception.getMessage()
                                    : cause.getMessage();

                            JOptionPane.showMessageDialog(
                                    owner,
                                    "The plot could not be generated.\n"
                                            + safeMessage(message),
                                    "Plot error",
                                    JOptionPane.ERROR_MESSAGE
                            );

                        } catch (IOException exception) {

                            JOptionPane.showMessageDialog(
                                    owner,
                                    "The generated plot image could not be displayed.\n"
                                            + safeMessage(exception.getMessage()),
                                    "Plot error",
                                    JOptionPane.ERROR_MESSAGE
                            );
                        }
                    }
                };

        worker.execute();
    }

    private Path createPlotImage(
            int rows,
            int columns,
            List<String> commands
    ) throws IOException, InterruptedException {

        Files.createDirectories(rDirectory);

        if (!Files.isRegularFile(dataFile)) {
            throw new IOException(
                    "Temporary table not found: "
                            + dataFile.toAbsolutePath()
            );
        }

        int width = PlotCanvasSession.getOutputWidth();
        int height = PlotCanvasSession.getOutputHeight();
        double pdfWidth = Math.max(6.0, width / 110.0);
        double pdfHeight = Math.max(5.0, height / 110.0);

        StringBuilder script = new StringBuilder();

        script.append("options(warn=1)\n")
                .append("data <- read.csv(")
                .append(rQuote(toRPath(dataFile)))
                .append(", check.names=FALSE, stringsAsFactors=FALSE, ")
                .append("na.strings=c(\"\", \"NA\", \"N/A\", \"NaN\", \"null\", \"NULL\"))\n")
                .append("draw_stattool_plot <- function() {\n")
                .append("par(mfrow=c(")
                .append(rows)
                .append(",")
                .append(columns)
                .append("), bg='white', fg='grey20', col.axis='grey20', col.lab='grey20')\n");

        for (String command : commands) {
            script.append(command).append("\n");
        }

        script.append("invisible(NULL)\n")
                .append("}\n")
                .append("plot_error <- tryCatch({\n")
                .append("png(filename=")
                .append(rQuote(toRPath(imageFile)))
                .append(", width=")
                .append(width)
                .append(", height=")
                .append(height)
                .append(", res=110, bg='white')\n")
                .append("draw_stattool_plot()\n")
                .append("dev.off()\n")
                .append("pdf(file=")
                .append(rQuote(toRPath(pdfFile)))
                .append(", width=")
                .append(pdfWidth)
                .append(", height=")
                .append(pdfHeight)
                .append(", onefile=TRUE, bg='white')\n")
                .append("draw_stattool_plot()\n")
                .append("dev.off()\n")
                .append("NULL\n")
                .append("}, error=function(e) {\n")
                .append("  while (dev.cur() > 1) dev.off()\n")
                .append("  conditionMessage(e)\n")
                .append("})\n")
                .append("if (!is.null(plot_error)) stop(plot_error, call.=FALSE)\n");

        Files.writeString(
                scriptFile,
                script.toString(),
                StandardCharsets.UTF_8
        );

        Files.deleteIfExists(imageFile);
        Files.deleteIfExists(pdfFile);

        ProcessBuilder processBuilder = new ProcessBuilder(
                "Rscript",
                scriptFile.toAbsolutePath().normalize().toString()
        );

        processBuilder.redirectErrorStream(true);

        Process process = processBuilder.start();
        StringBuilder processOutput = new StringBuilder();

        Thread outputReader = new Thread(() -> {

            try (
                    BufferedReader reader = new BufferedReader(
                            new InputStreamReader(
                                    process.getInputStream(),
                                    StandardCharsets.UTF_8
                            )
                    )
            ) {

                String line;

                while ((line = reader.readLine()) != null) {

                    synchronized (processOutput) {

                        if (processOutput.length() > 0) {
                            processOutput.append(
                                    System.lineSeparator()
                            );
                        }

                        processOutput.append(line);
                    }
                }

            } catch (IOException exception) {

                synchronized (processOutput) {
                    processOutput.append(
                            System.lineSeparator()
                    ).append(
                            "Could not read R output: "
                    ).append(
                            exception.getMessage()
                    );
                }
            }
        }, "stattool-r-plot-output");

        outputReader.setDaemon(true);
        outputReader.start();

        boolean finished = process.waitFor(
                60,
                TimeUnit.SECONDS
        );

        if (!finished) {

            process.destroyForcibly();
            outputReader.join(2000);

            throw new IOException(
                    "R plot generation timed out after 60 seconds."
            );
        }

        outputReader.join(2000);

        String output;

        synchronized (processOutput) {
            output = processOutput.toString().trim();
        }

        if (process.exitValue() != 0) {

            if (output.isEmpty()) {
                output = "Rscript exited with code "
                        + process.exitValue()
                        + ".";
            }

            throw new IOException(output);
        }

        if (!Files.isRegularFile(imageFile)) {
            throw new IOException(
                    output.isEmpty()
                            ? "R finished without creating a plot image."
                            : output
            );
        }

        return imageFile;
    }

    private void displayImage(Path completedImage) throws IOException {

        BufferedImage image = ImageIO.read(
                completedImage.toFile()
        );

        if (image == null) {
            throw new IOException(
                    "The generated plot image could not be read."
            );
        }

        PlotResultDialog.show(
                null,
                "Stattool R plot — "
                        + runningPlotNumber
                        + " of "
                        + Math.max(1, totalPlots),
                image,
                imageFile,
                pdfFile,
                scriptFile,
                lastPlotDetails
        );
    }

    private void resetButtonGroup(
            ButtonGroup group,
            JRadioButton... buttons
    ) {

        group.clearSelection();

        for (JRadioButton button : buttons) {
            group.remove(button);
        }
    }

    private String selectedItem(JComboBox<String> box) {

        Object selected = box.getSelectedItem();

        if (selected == null) {
            throw new IllegalArgumentException(
                    "A required plot option has not been selected."
            );
        }

        return selected.toString();
    }

    private String getXYType(
            JRadioButton pointsButton,
            JRadioButton lineButton,
            JRadioButton pointAndLineButton,
            JRadioButton overlayButton
    ) {

        if (lineButton.isSelected()) {
            return "l";
        }

        if (pointAndLineButton.isSelected()) {
            return "b";
        }

        if (overlayButton.isSelected()) {
            return "o";
        }

        return "p";
    }

    private int pointSymbolCode(int selectedIndex) {

        int[] symbolCodes = {
                1, 0, 2, 3, 4, 5, 6, 7, 8, 9, 10,
                11, 12, 13, 14, 15, 16, 17, 18, 19, 20
        };

        if (
                selectedIndex < 0
                || selectedIndex >= symbolCodes.length
        ) {
            return 1;
        }

        return symbolCodes[selectedIndex];
    }

    private String getLogValue(
            JComboBox<String> axesScaleBox
    ) {

        switch (axesScaleBox.getSelectedIndex()) {
            case 1:
                return "y";
            case 2:
                return "x";
            case 3:
                return "xy";
            default:
                return "";
        }
    }

    private String fontFamily(JComboBox<String> fontBox) {

        if (fontBox.getSelectedIndex() == 1) {
            return "serif";
        }

        return "sans";
    }

    private int fontCode(JComboBox<String> fontTypeBox) {

        String fontType = selectedItem(fontTypeBox);

        if ("Bold".equals(fontType)) {
            return 2;
        }

        if ("Italic".equals(fontType)) {
            return 3;
        }

        return 1;
    }

    private double parseFontScale(
            JComboBox<String> fontSizeBox
    ) {

        double fontSize = parsePositiveDouble(
                selectedItem(fontSizeBox),
                "Font size"
        );

        return fontSize / 12.0;
    }

    private String getAxisTitle(
            String text,
            String defaultValue
    ) {

        if (text == null) {
            return defaultValue;
        }

        String cleaned = text.trim();

        if (
                cleaned.isEmpty()
                || "default".equalsIgnoreCase(cleaned)
        ) {
            return defaultValue;
        }

        return cleaned;
    }

    private String normalizeTitle(String text) {

        if (text == null) {
            return "";
        }

        return text.trim();
    }

    private double[] parseRange(
            String text,
            String fieldName,
            boolean logarithmic
    ) {

        if (text == null) {
            return null;
        }

        String cleaned = text.trim();

        if (
                cleaned.isEmpty()
                || "auto".equalsIgnoreCase(cleaned)
                || "min,max".equalsIgnoreCase(cleaned)
        ) {
            return null;
        }

        String[] parts = cleaned.split(",", -1);

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    fieldName
                            + " must contain two numbers separated by a comma."
            );
        }

        double minimum = parseFiniteDouble(
                parts[0],
                fieldName + " minimum"
        );

        double maximum = parseFiniteDouble(
                parts[1],
                fieldName + " maximum"
        );

        if (minimum >= maximum) {
            throw new IllegalArgumentException(
                    fieldName
                            + " minimum must be less than its maximum."
            );
        }

        if (logarithmic && minimum <= 0.0) {
            throw new IllegalArgumentException(
                    fieldName
                            + " values must be positive for a logarithmic axis."
            );
        }

        return new double[]{minimum, maximum};
    }

    private void appendRangeArgument(
            StringBuilder command,
            String argumentName,
            double[] range
    ) {

        if (range == null) {
            return;
        }

        command.append(", ")
                .append(argumentName)
                .append("=c(")
                .append(formatNumber(range[0]))
                .append(",")
                .append(formatNumber(range[1]))
                .append(")");
    }

    private int parsePositiveInteger(
            String text,
            String fieldName
    ) {

        try {

            int value = Integer.parseInt(text.trim());

            if (value <= 0) {
                throw new NumberFormatException();
            }

            return value;

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    fieldName + " must be a positive whole number."
            );
        }
    }

    private double parsePositiveDouble(
            String text,
            String fieldName
    ) {

        double value = parseFiniteDouble(text, fieldName);

        if (value <= 0.0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero."
            );
        }

        return value;
    }

    private double parseFiniteDouble(
            String text,
            String fieldName
    ) {

        try {

            double value = Double.parseDouble(text.trim());

            if (
                    Double.isNaN(value)
                    || Double.isInfinite(value)
            ) {
                throw new NumberFormatException();
            }

            return value;

        } catch (Exception exception) {

            throw new IllegalArgumentException(
                    fieldName + " must be a valid finite number."
            );
        }
    }

    private String formatNumber(double value) {
        return Double.toString(value);
    }

    private String toRPath(Path path) {
        return path.toAbsolutePath()
                .normalize()
                .toString()
                .replace('\\', '/');
    }

    private String rQuote(String value) {

        if (value == null) {
            return "\"\"";
        }

        String escaped = value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");

        return "\"" + escaped + "\"";
    }

    private String safeMessage(String message) {

        if (message == null || message.trim().isEmpty()) {
            return "No additional error information was provided.";
        }

        return message.trim();
    }
}
