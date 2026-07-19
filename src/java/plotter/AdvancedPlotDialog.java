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
import javax.swing.DefaultListSelectionModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingWorker;
import javax.swing.border.LineBorder;

/*
 * Common window used by the additional Stattool plot types.
 *
 * The original XY-plot and histogram code remains inside Rplots.java.
 * This class adds bar, pie, box, density, Q-Q and heatmap plots without
 * changing the existing plot-generation logic.
 */
class AdvancedPlotDialog {

    private static final Font LABEL_FONT =
            new Font("Serif", Font.PLAIN, 13);

    private static final Font CONTROL_FONT =
            new Font("Serif", Font.BOLD, 13);

    private static final Font HEADING_FONT =
            new Font("Serif", Font.BOLD, 16);

    private final String plotType;
    private final String[] columnNames;
    private final String[] numericColumns;
    private final String[] categoricalColumns;
    private final ColumnTypeInspector columnInspector;

    private final Path rDirectory =
            Paths.get("Rscripts_tempFiles");

    private final Path dataFile =
            rDirectory.resolve("temp_table.csv");

    private final Path scriptFile =
            rDirectory.resolve("advanced_plot.r");

    private final Path imageFile =
            rDirectory.resolve("advanced_plot_output.png");

    private final Path pdfFile =
            rDirectory.resolve("advanced_plot_output.pdf");

    private final JFrame frame;
    private final JPanel panel;
    private final GridBagConstraints gbc;

    private final JComboBox<String> splitRowsBox =
            new JComboBox<String>(new String[]{"1", "2", "3", "4"});

    private final JComboBox<String> splitColumnsBox =
            new JComboBox<String>(new String[]{"1", "2", "3", "4"});

    private final JButton plotButton = new JButton("Plot");
    private final JButton addCurveButton = new JButton("Add to Plot");
    private final JButton newCanvasButton = new JButton("New Canvas");

    /*
     * All supported R parameters remain visible.  The retained combo box is
     * used only by the existing helper methods and is not shown to the user.
     */
    private final JComboBox<String> parameterModeBox =
            new JComboBox<String>(new String[]{"Advanced"});

    private final JTextArea parameterHelpArea = new JTextArea(3, 70);
    private final ArrayList<Component> advancedComponents =
            new ArrayList<Component>();

    private final JTextField mainTitleText = new JTextField(22);
    private final JTextField xTitleText = new JTextField("default", 14);
    private final JTextField yTitleText = new JTextField("default", 14);
    private final JTextField xRangeText = new JTextField("Auto", 12);
    private final JTextField yRangeText = new JTextField("Auto", 12);

    private final JComboBox<String> fontFamilyBox =
            new JComboBox<String>(new String[]{"Helvetica", "Times"});

    private final JComboBox<String> fontSizeBox =
            new JComboBox<String>(new String[]{
                    "12", "8", "9", "10", "11", "13", "14", "16", "18", "20"
            });

    private final JComboBox<String> fontTypeBox =
            new JComboBox<String>(new String[]{"Normal", "Italic", "Bold"});

    private final JComboBox<String> fontColorBox =
            new JComboBox<String>(colorNames());

    private final ArrayList<String> plotCommands =
            new ArrayList<String>();

    private int activeRows = 1;
    private int activeColumns = 1;
    private int runningPlotNumber = 0;

    private JFrame imageFrame;
    private JLabel imageLabel;

    /* Bar-plot controls. */
    private JComboBox<String> barModeBox;
    private JComboBox<String> barCategoryBox;
    private JComboBox<String> barValueBox;
    private JComboBox<String> barGroupBox;
    private JComboBox<String> barSummaryBox;
    private JComboBox<String> barOrderBox;
    private JRadioButton barVerticalButton;
    private JRadioButton barHorizontalButton;
    private JRadioButton barStackedButton;
    private JRadioButton barBesideButton;
    private JTextField barWidthText;
    private JTextField barSpaceText;
    private JCheckBox barNamesCheck;
    private JCheckBox barLegendCheck;
    private JComboBox<String> barLegendPositionBox;
    private JComboBox<String> barPaletteBox;
    private JComboBox<String> barBorderBox;
    private JCheckBox barShadingCheck;
    private JTextField barDensityText;
    private JTextField barAngleText;
    private JComboBox<String> barScaleBox;
    private JComboBox<String> barLabelFitBox;
    private JTextField barWrapWidthText;
    private JComboBox<String> barLabelSizeBox;
    private JCheckBox barValueLabelsCheck;

    /* Pie-chart controls. */
    private JComboBox<String> pieModeBox;
    private JComboBox<String> pieCategoryBox;
    private JComboBox<String> pieValueBox;
    private JComboBox<String> pieSummaryBox;
    private JComboBox<String> pieOrderBox;
    private JComboBox<String> pieLabelBox;
    private JTextField pieDigitsText;
    private JRadioButton pieClockwiseButton;
    private JRadioButton pieCounterClockwiseButton;
    private JTextField pieStartAngleText;
    private JTextField pieRadiusText;
    private JTextField pieEdgesText;
    private JComboBox<String> piePaletteBox;
    private JComboBox<String> pieBorderBox;
    private JComboBox<String> pieLineTypeBox;
    private JCheckBox pieShadingCheck;
    private JTextField pieDensityText;
    private JTextField pieAngleText;
    private JCheckBox pieLegendCheck;
    private JComboBox<String> pieLegendPositionBox;

    /* Box-plot controls. */
    private JComboBox<String> boxModeBox;
    private JList<String> boxColumnsList;
    private JComboBox<String> boxValueBox;
    private JComboBox<String> boxGroupBox;
    private JRadioButton boxVerticalButton;
    private JRadioButton boxHorizontalButton;
    private JCheckBox boxNotchCheck;
    private JCheckBox boxVariableWidthCheck;
    private JCheckBox boxOutliersCheck;
    private JTextField boxRangeText;
    private JTextField boxWidthText;
    private JComboBox<String> boxPaletteBox;
    private JComboBox<String> boxBorderBox;
    private JComboBox<String> boxOutlierSymbolBox;
    private JComboBox<String> boxOutlierColorBox;
    private JTextField boxOutlierSizeText;
    private JComboBox<String> boxScaleBox;

    /* Density-plot controls. */
    private JComboBox<String> densityColumnBox;
    private JComboBox<String> densityKernelBox;
    private JComboBox<String> densityBandwidthBox;
    private JTextField densityCustomBandwidthText;
    private JTextField densityAdjustText;
    private JTextField densityNText;
    private JTextField densityFromText;
    private JTextField densityToText;
    private JTextField densityCutText;
    private JComboBox<String> densityLineTypeBox;
    private JTextField densityLineWidthText;
    private JComboBox<String> densityLineColorBox;
    private JCheckBox densityFillCheck;
    private JComboBox<String> densityFillColorBox;
    private JTextField densityAlphaText;
    private JCheckBox densityRugCheck;
    private JComboBox<String> densityRugColorBox;

    /* Q-Q-plot controls. */
    private JComboBox<String> qqModeBox;
    private JComboBox<String> qqFirstColumnBox;
    private JComboBox<String> qqSecondColumnBox;
    private JComboBox<String> qqPointSymbolBox;
    private JTextField qqPointSizeText;
    private JComboBox<String> qqPointColorBox;
    private JCheckBox qqLineCheck;
    private JTextField qqProbabilitiesText;
    private JComboBox<String> qqLineColorBox;
    private JComboBox<String> qqLineTypeBox;
    private JTextField qqLineWidthText;
    private JComboBox<String> qqDataAxisBox;

    /* Heatmap controls. */
    private JList<String> heatmapColumnsList;
    private JComboBox<String> heatmapRowLabelBox;
    private JCheckBox heatmapTransposeCheck;
    private JComboBox<String> heatmapScaleBox;
    private JCheckBox heatmapClusterRowsCheck;
    private JCheckBox heatmapClusterColumnsCheck;
    private JComboBox<String> heatmapDistanceBox;
    private JComboBox<String> heatmapLinkageBox;
    private JComboBox<String> heatmapPaletteBox;
    private JTextField heatmapColorNumberText;
    private JCheckBox heatmapRowLabelsCheck;
    private JCheckBox heatmapColumnLabelsCheck;
    private JTextField heatmapRowLabelSizeText;
    private JTextField heatmapColumnLabelSizeText;
    private JTextField heatmapMarginsText;

    /* Two-mean comparison controls. */
    private JComboBox<String> meanFirstColumnBox;
    private JComboBox<String> meanSecondColumnBox;
    private JComboBox<String> meanErrorTypeBox;
    private JRadioButton meanVerticalButton;
    private JRadioButton meanHorizontalButton;
    private JComboBox<String> meanFirstColorBox;
    private JComboBox<String> meanSecondColorBox;
    private JComboBox<String> meanBorderColorBox;
    private JComboBox<String> meanErrorColorBox;
    private JTextField meanErrorWidthText;
    private JCheckBox meanValueLabelsCheck;

    AdvancedPlotDialog(String plotType, String[] columnNames) {
        this(plotType, columnNames, true);
    }

    /*
     * Package-level overload used by automated command-generation tests.
     * Normal application code continues to use the original constructor.
     */
    AdvancedPlotDialog(
            String plotType,
            String[] columnNames,
            boolean showDialog
    ) {

        if (plotType == null || plotType.trim().isEmpty()) {
            throw new IllegalArgumentException("Plot type cannot be empty.");
        }

        if (columnNames == null || columnNames.length == 0) {
            throw new IllegalArgumentException(
                    "At least one table column is required for plotting."
            );
        }

        this.plotType = plotType;
        this.columnNames = columnNames.clone();
        mainTitleText.setText(defaultPlotTitle(plotType));
        this.columnInspector = new ColumnTypeInspector(dataFile, this.columnNames);
        this.numericColumns = columnInspector.getNumericColumns();
        this.categoricalColumns = columnInspector.getCategoricalColumns();

        splitRowsBox.setSelectedItem(
                Integer.toString(PlotCanvasSession.getRows())
        );
        splitColumnsBox.setSelectedItem(
                Integer.toString(PlotCanvasSession.getColumns())
        );
        parameterModeBox.setSelectedItem("Advanced");

        frame = new JFrame(plotType + " options");
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        panel = new JPanel(new GridBagLayout());
        panel.setBorder(new LineBorder(Color.GRAY));

        gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.LINE_START;
        gbc.insets = new Insets(6, 10, 6, 10);

        addTopControls();

        if ("Bar plot".equals(plotType)) {
            addBarControls();
        } else if ("Pie Chart".equals(plotType)) {
            addPieControls();
        } else if ("Box plot".equals(plotType)) {
            addBoxControls();
        } else if ("Density plot".equals(plotType)) {
            addDensityControls();
        } else if ("Q-Q plot".equals(plotType)) {
            addQQControls();
        } else if ("Mean comparison with error bars".equals(plotType)) {
            addMeanComparisonControls();
        } else if ("Heatmap".equals(plotType)) {
            addHeatmapControls();
        } else {
            throw new IllegalArgumentException(
                    "Unsupported additional plot type: " + plotType
            );
        }

        addCommonControls();
        addActionButtons();
        addParameterHelp();

        /*
         * Start every additional plot with the same conservative, readable
         * defaults that are restored by the Recommended Settings button.
         * This keeps the first generated figure formal while still allowing
         * every colour and R parameter to be changed by the user.
         */
        applyRecommendedSettings();

        JScrollPane scrollPane = new JScrollPane(
                panel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        scrollPane.setPreferredSize(new Dimension(980, 760));
        frame.add(scrollPane);
        frame.setSize(1020, 820);
        frame.setMinimumSize(new Dimension(820, 620));
        frame.setLocationRelativeTo(null);
        if (showDialog) {
            frame.setVisible(true);
        }
    }

    private void addTopControls() {

        JPanel headingPanel = new JPanel(new BorderLayout(12, 0));
        headingPanel.setOpaque(false);

        JLabel heading = new JLabel("Parameters of " + plotType);
        heading.setFont(HEADING_FONT);
        headingPanel.add(heading, BorderLayout.WEST);

        JLabel requiredNote = new JLabel("* Required field");
        requiredNote.setFont(new Font("Serif", Font.ITALIC, 12));
        requiredNote.setForeground(new Color(150, 0, 0));
        headingPanel.add(requiredNote, BorderLayout.EAST);

        addWideComponent(headingPanel, 0);

        styleControl(splitRowsBox);
        styleControl(splitColumnsBox);

        addPair(
                label("Split canvas rows"),
                splitRowsBox,
                label("Split canvas columns"),
                splitColumnsBox,
                1
        );
    }

    private void addBarControls() {

        barModeBox = combo(new String[]{
                "Count categories",
                "Summarize values by category"
        });

        barCategoryBox = combo(columnNames);
        barValueBox = combo(numericColumns);
        barGroupBox = combo(withNone(columnNames));

        barSummaryBox = combo(new String[]{
                "Count", "Sum", "Mean", "Median", "Minimum", "Maximum"
        });

        barOrderBox = combo(new String[]{
                "Original", "Alphabetical", "Value ascending", "Value descending"
        });

        barVerticalButton = radio("Vertical", true);
        barHorizontalButton = radio("Horizontal", false);
        ButtonGroup orientationGroup = new ButtonGroup();
        orientationGroup.add(barVerticalButton);
        orientationGroup.add(barHorizontalButton);

        barStackedButton = radio("Stacked", true);
        barBesideButton = radio("Side by side", false);
        ButtonGroup arrangementGroup = new ButtonGroup();
        arrangementGroup.add(barStackedButton);
        arrangementGroup.add(barBesideButton);

        barWidthText = text("1", 8);
        barSpaceText = text("0.2", 8);
        barNamesCheck = check("Show category names", true);
        barLegendCheck = check("Show legend", true);
        barLegendPositionBox = combo(legendPositions());
        barPaletteBox = combo(paletteNames());
        barBorderBox = combo(withNone(colorNames()));
        barBorderBox.setSelectedItem("grey40");
        barShadingCheck = check("Shading", false);
        barDensityText = text("20", 8);
        barAngleText = text("45", 8);
        barScaleBox = combo(new String[]{"Linear", "Logarithmic numeric axis"});
        barLabelFitBox = combo(new String[]{
                "Automatic", "Keep horizontal", "Rotate 45 degrees",
                "Rotate 90 degrees", "Wrap long labels"
        });
        barWrapWidthText = text("14", 8);
        barLabelSizeBox = combo(new String[]{
                "Automatic", "0.5", "0.6", "0.7", "0.8", "0.9", "1.0"
        });
        barValueLabelsCheck = check("Show values on bars", false);

        addPair(label("Data mode"), barModeBox,
                requiredLabel("Category column"), barCategoryBox, 2);
        addPair(requiredLabel("Numeric value column"), barValueBox,
                label("Optional grouping column"), barGroupBox, 3);
        addPair(label("Summary function"), barSummaryBox,
                label("Category order"), barOrderBox, 4);
        addPair(barVerticalButton, barHorizontalButton,
                barStackedButton, barBesideButton, 5);
        addAdvancedPair(label("Bar width"), barWidthText,
                label("Space between bars"), barSpaceText, 6);
        addPair(barNamesCheck, barLegendCheck,
                label("Legend position"), barLegendPositionBox, 7);
        addAdvancedPair(label("Color palette"), barPaletteBox,
                label("Border color"), barBorderBox, 8);
        addAdvancedPair(barShadingCheck, new JLabel(""),
                label("Shading density"), barDensityText, 9);
        addAdvancedPair(label("Shading angle"), barAngleText,
                label("Numeric-axis scale"), barScaleBox, 10);
        addPair(label("Label fitting"), barLabelFitBox,
                label("Characters per line"), barWrapWidthText, 11);
        addPair(label("Category-label size"), barLabelSizeBox,
                barValueLabelsCheck, new JLabel(""), 12);

        registerAdvanced(
                barWidthText, barSpaceText, barPaletteBox, barBorderBox,
                barShadingCheck, barDensityText, barAngleText, barScaleBox
        );

        updateBarMode();
        barModeBox.addActionListener(event -> updateBarMode());
        barGroupBox.addActionListener(event -> updateBarMode());
        barLegendCheck.addActionListener(event -> updateBarMode());
        barShadingCheck.addActionListener(event -> updateBarMode());
    }

    /*
     * Enables only controls that apply to the selected bar-plot design.
     * The controls remain visible so that the user can understand all
     * available parameters without accidentally entering unused values.
     */
    private void updateBarMode() {

        boolean summarize =
                "Summarize values by category".equals(selected(barModeBox));
        boolean grouped = !"None".equals(selected(barGroupBox));
        boolean showLegend = grouped && barLegendCheck.isSelected();
        boolean shading = barShadingCheck.isSelected();

        barValueBox.setEnabled(summarize);
        barSummaryBox.setEnabled(summarize);
        barStackedButton.setEnabled(grouped);
        barBesideButton.setEnabled(grouped);
        barLegendCheck.setEnabled(grouped);
        barLegendPositionBox.setEnabled(showLegend);
        barDensityText.setEnabled(shading);
        barAngleText.setEnabled(shading);
    }

    private void addPieControls() {

        pieModeBox = combo(new String[]{
                "Count categories",
                "Summarize values by category"
        });

        pieCategoryBox = combo(columnNames);
        pieValueBox = combo(numericColumns);

        pieSummaryBox = combo(new String[]{
                "Count", "Sum", "Mean", "Median", "Minimum", "Maximum"
        });

        pieOrderBox = combo(new String[]{
                "Original", "Alphabetical", "Value ascending", "Value descending"
        });

        pieLabelBox = combo(new String[]{
                "Category",
                "Value",
                "Percentage",
                "Category and percentage",
                "Category, value and percentage",
                "No labels"
        });

        pieDigitsText = text("1", 8);
        pieClockwiseButton = radio("Clockwise", true);
        pieCounterClockwiseButton = radio("Counterclockwise", false);
        ButtonGroup directionGroup = new ButtonGroup();
        directionGroup.add(pieClockwiseButton);
        directionGroup.add(pieCounterClockwiseButton);

        pieStartAngleText = text("90", 8);
        pieRadiusText = text("0.8", 8);
        pieEdgesText = text("200", 8);
        piePaletteBox = combo(paletteNames());
        pieBorderBox = combo(withNone(colorNames()));
        pieBorderBox.setSelectedItem("white");
        pieLineTypeBox = combo(lineTypeNames());
        pieShadingCheck = check("Shading", false);
        pieDensityText = text("20", 8);
        pieAngleText = text("45", 8);
        pieLegendCheck = check("Show legend", true);
        pieLegendPositionBox = combo(legendPositions());

        addPair(label("Data mode"), pieModeBox,
                requiredLabel("Category column"), pieCategoryBox, 2);
        addPair(requiredLabel("Numeric value column"), pieValueBox,
                label("Summary function"), pieSummaryBox, 3);
        addPair(label("Slice order"), pieOrderBox,
                label("Slice labels"), pieLabelBox, 4);
        addPair(label("Percentage decimal places"), pieDigitsText,
                pieClockwiseButton, pieCounterClockwiseButton, 5);
        addAdvancedPair(label("Starting angle"), pieStartAngleText,
                label("Radius"), pieRadiusText, 6);
        addAdvancedPair(label("Polygon edges"), pieEdgesText,
                label("Color palette"), piePaletteBox, 7);
        addAdvancedPair(label("Border color"), pieBorderBox,
                label("Border line type"), pieLineTypeBox, 8);
        addAdvancedPair(pieShadingCheck, new JLabel(""),
                label("Shading density"), pieDensityText, 9);
        addAdvancedPair(label("Shading angle"), pieAngleText,
                pieLegendCheck, new JLabel(""), 10);
        addPair(label("Legend position"), pieLegendPositionBox,
                new JLabel(""), new JLabel(""), 11);

        JLabel note = new JLabel(
                "For precise comparison of categories, a bar plot is usually clearer than a pie chart."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWideComponent(note, 12);

        updatePieMode();
        pieModeBox.addActionListener(event -> updatePieMode());
        pieLabelBox.addActionListener(event -> updatePieMode());
        pieShadingCheck.addActionListener(event -> updatePieMode());
        pieLegendCheck.addActionListener(event -> updatePieMode());
    }

    /* Keeps irrelevant pie-chart options disabled but still visible. */
    private void updatePieMode() {

        boolean summarize =
                "Summarize values by category".equals(selected(pieModeBox));
        boolean percentageLabels =
                selected(pieLabelBox).toLowerCase().contains("percentage");
        boolean shading = pieShadingCheck.isSelected();
        boolean legend = pieLegendCheck.isSelected();

        pieValueBox.setEnabled(summarize);
        pieSummaryBox.setEnabled(summarize);
        pieDigitsText.setEnabled(percentageLabels);
        pieDensityText.setEnabled(shading);
        pieAngleText.setEnabled(shading);
        pieLegendPositionBox.setEnabled(legend);
    }

    private void addBoxControls() {

        boxModeBox = combo(new String[]{
                "Multiple numeric columns",
                "Numeric value grouped by category"
        });

        boxColumnsList = list(numericColumns);
        boxColumnsList.setVisibleRowCount(5);
        selectFirstValues(boxColumnsList, 2);

        boxValueBox = combo(numericColumns);
        boxGroupBox = combo(columnNames);

        boxVerticalButton = radio("Vertical", true);
        boxHorizontalButton = radio("Horizontal", false);
        ButtonGroup orientationGroup = new ButtonGroup();
        orientationGroup.add(boxVerticalButton);
        orientationGroup.add(boxHorizontalButton);

        boxNotchCheck = check("Notched boxes", false);
        boxVariableWidthCheck = check("Variable widths", false);
        boxOutliersCheck = check("Show outliers", true);
        boxRangeText = text("1.5", 8);
        boxWidthText = text("0.8", 8);
        boxPaletteBox = combo(paletteNames());
        boxBorderBox = combo(withNone(colorNames()));
        boxBorderBox.setSelectedItem("grey30");
        boxOutlierSymbolBox = combo(pointSymbolNames());
        boxOutlierSymbolBox.setSelectedItem("filled circle");
        boxOutlierColorBox = combo(colorNames());
        boxOutlierColorBox.setSelectedItem("grey40");
        boxOutlierSizeText = text("1", 8);
        boxScaleBox = combo(new String[]{"Linear", "Logarithmic numeric axis"});

        addPair(label("Data mode"), boxModeBox,
                requiredLabel("Numeric value column"), boxValueBox, 2);
        addPair(requiredLabel("Grouping column"), boxGroupBox,
                requiredLabel("Selected numeric columns"), new JScrollPane(boxColumnsList), 3);
        addPair(boxVerticalButton, boxHorizontalButton,
                boxNotchCheck, boxVariableWidthCheck, 4);
        addAdvancedPair(boxOutliersCheck, new JLabel(""),
                label("Whisker range"), boxRangeText, 5);
        addAdvancedPair(label("Box width"), boxWidthText,
                label("Fill palette"), boxPaletteBox, 6);
        addAdvancedPair(label("Border color"), boxBorderBox,
                label("Outlier symbol"), boxOutlierSymbolBox, 7);
        addAdvancedPair(label("Outlier color"), boxOutlierColorBox,
                label("Outlier size"), boxOutlierSizeText, 8);
        addAdvancedPair(label("Numeric-axis scale"), boxScaleBox,
                new JLabel(""), new JLabel(""), 9);

        updateBoxMode();
        boxModeBox.addActionListener(event -> updateBoxMode());
        boxOutliersCheck.addActionListener(event -> updateBoxMode());
    }

    /* Updates data-mode and outlier-only box-plot controls. */
    private void updateBoxMode() {

        boolean multiple =
                "Multiple numeric columns".equals(selected(boxModeBox));
        boolean showOutliers = boxOutliersCheck.isSelected();

        boxColumnsList.setEnabled(multiple);
        boxValueBox.setEnabled(!multiple);
        boxGroupBox.setEnabled(!multiple);
        boxOutlierSymbolBox.setEnabled(showOutliers);
        boxOutlierColorBox.setEnabled(showOutliers);
        boxOutlierSizeText.setEnabled(showOutliers);
    }

    private void addDensityControls() {

        densityColumnBox = combo(numericColumns);
        densityKernelBox = combo(new String[]{
                "gaussian", "epanechnikov", "rectangular", "triangular",
                "biweight", "cosine", "optcosine"
        });

        densityBandwidthBox = combo(new String[]{
                "nrd0", "nrd", "ucv", "bcv", "SJ-ste", "SJ-dpi", "Custom"
        });

        densityCustomBandwidthText = text("1", 8);
        densityAdjustText = text("1", 8);
        densityNText = text("512", 8);
        densityFromText = text("auto", 8);
        densityToText = text("auto", 8);
        densityCutText = text("3", 8);
        densityLineTypeBox = combo(lineTypeNames());
        densityLineWidthText = text("2", 8);
        densityLineColorBox = combo(colorNames());
        densityLineColorBox.setSelectedItem("steelblue4");
        densityFillCheck = check("Fill under curve", true);
        densityFillColorBox = combo(colorNames());
        densityFillColorBox.setSelectedItem("skyblue2");
        densityAlphaText = text("0.35", 8);
        densityRugCheck = check("Show rug marks", true);
        densityRugColorBox = combo(colorNames());
        densityRugColorBox.setSelectedItem("grey40");

        addPair(requiredLabel("Numeric column"), densityColumnBox,
                label("Kernel"), densityKernelBox, 2);
        registerAdvanced(densityKernelBox);
        addPair(label("Bandwidth method"), densityBandwidthBox,
                label("Custom bandwidth"), densityCustomBandwidthText, 3);
        addPair(label("Bandwidth adjustment"), densityAdjustText,
                label("Evaluation points"), densityNText, 4);
        addAdvancedPair(label("From"), densityFromText,
                label("To"), densityToText, 5);
        addAdvancedPair(label("Tail cut"), densityCutText,
                label("Line type"), densityLineTypeBox, 6);
        addAdvancedPair(label("Line width"), densityLineWidthText,
                label("Line color"), densityLineColorBox, 7);
        addPair(densityFillCheck, new JLabel(""),
                label("Fill color"), densityFillColorBox, 8);
        addAdvancedPair(label("Fill alpha"), densityAlphaText,
                densityRugCheck, new JLabel(""), 9);
        addAdvancedPair(label("Rug color"), densityRugColorBox,
                new JLabel(""), new JLabel(""), 10);

        addCurveButton.setVisible(true);
        updateDensityBandwidth();
        densityBandwidthBox.addActionListener(
                event -> updateDensityBandwidth()
        );
        densityFillCheck.addActionListener(
                event -> updateDensityBandwidth()
        );
        densityRugCheck.addActionListener(
                event -> updateDensityBandwidth()
        );
    }

    /* Updates controls that are conditional on density-plot selections. */
    private void updateDensityBandwidth() {
        densityCustomBandwidthText.setEnabled(
                "Custom".equals(selected(densityBandwidthBox))
        );
        densityFillColorBox.setEnabled(densityFillCheck.isSelected());
        densityAlphaText.setEnabled(densityFillCheck.isSelected());
        densityRugColorBox.setEnabled(densityRugCheck.isSelected());
    }

    private void addQQControls() {

        qqModeBox = combo(new String[]{
                "Normal Q-Q plot",
                "Two-sample Q-Q plot"
        });

        qqFirstColumnBox = combo(numericColumns);
        qqSecondColumnBox = combo(numericColumns);
        qqPointSymbolBox = combo(pointSymbolNames());
        qqPointSymbolBox.setSelectedItem("filled circle");
        qqPointSizeText = text("1", 8);
        qqPointColorBox = combo(colorNames());
        qqPointColorBox.setSelectedItem("steelblue4");
        qqLineCheck = check("Show reference line", true);
        qqProbabilitiesText = text("0.25,0.75", 12);
        qqLineColorBox = combo(colorNames());
        qqLineColorBox.setSelectedItem("firebrick3");
        qqLineTypeBox = combo(lineTypeNames());
        qqLineWidthText = text("2", 8);
        qqDataAxisBox = combo(new String[]{
                "Sample data on Y-axis",
                "Sample data on X-axis"
        });

        addPair(label("Q-Q plot mode"), qqModeBox,
                requiredLabel("First numeric column"), qqFirstColumnBox, 2);
        addPair(requiredLabel("Second numeric column"), qqSecondColumnBox,
                label("Point symbol"), qqPointSymbolBox, 3);
        addAdvancedPair(label("Point size"), qqPointSizeText,
                label("Point color"), qqPointColorBox, 4);
        addPair(qqLineCheck, new JLabel(""),
                label("Reference quantiles"), qqProbabilitiesText, 5);
        addAdvancedPair(label("Reference-line color"), qqLineColorBox,
                label("Reference-line type"), qqLineTypeBox, 6);
        addAdvancedPair(label("Reference-line width"), qqLineWidthText,
                label("Normal Q-Q data axis"), qqDataAxisBox, 7);

        updateQQMode();
        qqModeBox.addActionListener(event -> updateQQMode());
        qqLineCheck.addActionListener(event -> updateQQMode());
    }

    /* Enables the controls that apply to the selected Q-Q-plot mode. */
    private void updateQQMode() {
        boolean normal = "Normal Q-Q plot".equals(selected(qqModeBox));
        boolean showLine = qqLineCheck.isSelected();

        qqSecondColumnBox.setEnabled(!normal);
        qqDataAxisBox.setEnabled(normal);
        qqProbabilitiesText.setEnabled(normal && showLine);
        qqLineColorBox.setEnabled(showLine);
        qqLineTypeBox.setEnabled(showLine);
        qqLineWidthText.setEnabled(showLine);
    }

    /*
     * Adds a compact two-column panel for comparing two sample means. The
     * error bars can show standard deviation, standard error or a 95% CI.
     */
    private void addMeanComparisonControls() {

        meanFirstColumnBox = combo(numericColumns);
        meanSecondColumnBox = combo(numericColumns);
        if (numericColumns.length > 1) {
            meanSecondColumnBox.setSelectedIndex(1);
        }

        meanErrorTypeBox = combo(new String[]{
                "Standard error", "Standard deviation", "95% confidence interval"
        });

        meanVerticalButton = radio("Vertical", true);
        meanHorizontalButton = radio("Horizontal", false);
        ButtonGroup orientationGroup = new ButtonGroup();
        orientationGroup.add(meanVerticalButton);
        orientationGroup.add(meanHorizontalButton);

        meanFirstColorBox = combo(colorNames());
        meanFirstColorBox.setSelectedItem("steelblue3");
        meanSecondColorBox = combo(colorNames());
        meanSecondColorBox.setSelectedItem("firebrick3");
        meanBorderColorBox = combo(withNone(colorNames()));
        meanBorderColorBox.setSelectedItem("grey30");
        meanErrorColorBox = combo(colorNames());
        meanErrorColorBox.setSelectedItem("grey20");
        meanErrorWidthText = text("1.5", 8);
        meanValueLabelsCheck = check("Show mean values", true);

        addPair(requiredLabel("First numeric column"), meanFirstColumnBox,
                requiredLabel("Second numeric column"), meanSecondColumnBox, 2);
        addPair(label("Error bars"), meanErrorTypeBox,
                meanVerticalButton, meanHorizontalButton, 3);
        addPair(label("First bar color"), meanFirstColorBox,
                label("Second bar color"), meanSecondColorBox, 4);
        addPair(label("Border color"), meanBorderColorBox,
                label("Error-bar color"), meanErrorColorBox, 5);
        addPair(label("Error-bar width"), meanErrorWidthText,
                meanValueLabelsCheck, new JLabel(""), 6);

        JLabel note = new JLabel(
                "Each column is summarized independently; missing values are omitted, not imputed."
        );
        note.setFont(new Font("Serif", Font.ITALIC, 12));
        addWideComponent(note, 7);
    }

    private void addHeatmapControls() {

        heatmapColumnsList = list(numericColumns);
        heatmapColumnsList.setVisibleRowCount(7);
        selectFirstValues(heatmapColumnsList, 2);
        heatmapRowLabelBox = combo(withNone(columnNames));
        heatmapTransposeCheck = check("Transpose matrix", false);
        heatmapScaleBox = combo(new String[]{"None", "Row", "Column"});
        heatmapClusterRowsCheck = check("Cluster rows", true);
        heatmapClusterColumnsCheck = check("Cluster columns", true);
        heatmapDistanceBox = combo(new String[]{
                "euclidean", "maximum", "manhattan", "canberra", "binary", "minkowski"
        });
        heatmapLinkageBox = combo(new String[]{
                "complete", "single", "average", "ward.D2", "mcquitty", "median", "centroid"
        });
        heatmapPaletteBox = combo(paletteNames());
        heatmapColorNumberText = text("100", 8);
        heatmapRowLabelsCheck = check("Show row labels", true);
        heatmapColumnLabelsCheck = check("Show column labels", true);
        heatmapRowLabelSizeText = text("0.7", 8);
        heatmapColumnLabelSizeText = text("0.9", 8);
        heatmapMarginsText = text("8,8", 10);

        addPair(requiredLabel("Numeric columns"), new JScrollPane(heatmapColumnsList),
                label("Optional row-label column"), heatmapRowLabelBox, 2);
        addPair(heatmapTransposeCheck, new JLabel(""),
                new JLabel(""), new JLabel(""), 3);
        registerAdvanced(heatmapTransposeCheck);
        addPair(label("Scale"), heatmapScaleBox,
                heatmapClusterRowsCheck, new JLabel(""), 4);
        addPair(heatmapClusterColumnsCheck, new JLabel(""),
                label("Distance method"), heatmapDistanceBox, 5);
        registerAdvanced(heatmapDistanceBox);
        addAdvancedPair(label("Linkage method"), heatmapLinkageBox,
                label("Color palette"), heatmapPaletteBox, 6);
        addAdvancedPair(label("Number of colors"), heatmapColorNumberText,
                heatmapRowLabelsCheck, new JLabel(""), 7);
        addAdvancedPair(heatmapColumnLabelsCheck, new JLabel(""),
                label("Row-label size"), heatmapRowLabelSizeText, 8);
        addAdvancedPair(label("Column-label size"), heatmapColumnLabelSizeText,
                label("Margins: columns,rows"), heatmapMarginsText, 9);

        JLabel completeValuesNote = new JLabel(
                "Heatmap requires complete numeric values; plotting does not remove or replace missing data."
        );
        completeValuesNote.setFont(new Font("Serif", Font.ITALIC, 12));
        addWideComponent(completeValuesNote, 10);

        updateHeatmapControls();
        heatmapClusterRowsCheck.addActionListener(
                event -> updateHeatmapControls()
        );
        heatmapClusterColumnsCheck.addActionListener(
                event -> updateHeatmapControls()
        );
        heatmapRowLabelsCheck.addActionListener(
                event -> updateHeatmapControls()
        );
        heatmapColumnLabelsCheck.addActionListener(
                event -> updateHeatmapControls()
        );
    }

    /* Updates clustering and label controls used by the heatmap. */
    private void updateHeatmapControls() {
        boolean clustering = heatmapClusterRowsCheck.isSelected()
                || heatmapClusterColumnsCheck.isSelected();
        heatmapDistanceBox.setEnabled(clustering);
        heatmapLinkageBox.setEnabled(clustering);
        heatmapRowLabelSizeText.setEnabled(
                heatmapRowLabelsCheck.isSelected()
        );
        heatmapColumnLabelSizeText.setEnabled(
                heatmapColumnLabelsCheck.isSelected()
        );
    }

    private void addCommonControls() {

        int startRow;

        if ("Bar plot".equals(plotType)) {
            startRow = 14;
        } else if ("Pie Chart".equals(plotType)) {
            startRow = 14;
        } else if ("Box plot".equals(plotType)) {
            startRow = 11;
        } else if ("Density plot".equals(plotType)) {
            startRow = 12;
        } else if ("Q-Q plot".equals(plotType)) {
            startRow = 9;
        } else if ("Mean comparison with error bars".equals(plotType)) {
            startRow = 9;
        } else {
            startRow = 11;
        }

        JLabel commonHeading = new JLabel("Common plot parameters");
        commonHeading.setFont(HEADING_FONT);
        addWideComponent(commonHeading, startRow);

        addPair(label("Main title"), mainTitleText,
                label("X-axis title"), xTitleText, startRow + 1);
        addPair(label("Y-axis title"), yTitleText,
                new JLabel(""), new JLabel(""), startRow + 2);
        addAdvancedPair(label("X-axis range"), xRangeText,
                label("Y-axis range"), yRangeText, startRow + 3);
        addAdvancedPair(label("Font family"), fontFamilyBox,
                label("Font size"), fontSizeBox, startRow + 4);
        addAdvancedPair(label("Font type"), fontTypeBox,
                label("Font color"), fontColorBox, startRow + 5);
    }

    private void addActionButtons() {

        int row = actionRow();

        plotButton.setFont(CONTROL_FONT);
        addCurveButton.setFont(CONTROL_FONT);
        newCanvasButton.setFont(CONTROL_FONT);
        JButton recommendedButton = new JButton("Recommended Settings");
        recommendedButton.setFont(CONTROL_FONT);

        Dimension buttonSize = new Dimension(220, 34);
        plotButton.setPreferredSize(buttonSize);
        addCurveButton.setPreferredSize(buttonSize);
        newCanvasButton.setPreferredSize(buttonSize);
        recommendedButton.setPreferredSize(buttonSize);

        addCurveButton.setVisible("Density plot".equals(plotType));

        /*
         * A two-by-two grid prevents long captions from being clipped on
         * narrower screens and keeps every plot panel visually consistent.
         */
        JPanel buttonPanel = new JPanel(new java.awt.GridLayout(2, 2, 12, 8));
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(4, 80, 8, 80));
        buttonPanel.add(plotButton);
        buttonPanel.add(addCurveButton);
        buttonPanel.add(recommendedButton);
        buttonPanel.add(newCanvasButton);
        addWideComponent(buttonPanel, row);

        plotButton.addActionListener(event -> addPlot());
        addCurveButton.addActionListener(event -> addDensityCurve());
        recommendedButton.addActionListener(event -> applyRecommendedSettings());
        newCanvasButton.addActionListener(event -> {
            PlotCanvasSession.clear();
            runningPlotNumber = 0;
            JOptionPane.showMessageDialog(
                    frame,
                    "A new split canvas will be used for the next plot.",
                    "New canvas",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });
    }

    private int actionRow() {
        if ("Pie Chart".equals(plotType)) {
            return 21;
        }
        if ("Bar plot".equals(plotType)) {
            return 22;
        }
        if ("Density plot".equals(plotType)) {
            return 20;
        }
        if ("Mean comparison with error bars".equals(plotType)) {
            return 17;
        }
        return 19;
    }

    /*
     * Restores conservative commonly used settings. The selected data columns
     * are retained where possible; only display and optional R parameters are
     * reset. All R parameters remain visible after the reset.
     */
    private void applyRecommendedSettings() {
        parameterModeBox.setSelectedItem("Advanced");
        mainTitleText.setText(defaultPlotTitle(plotType));
        xTitleText.setText("default");
        yTitleText.setText("default");
        xRangeText.setText("Auto");
        yRangeText.setText("Auto");
        fontFamilyBox.setSelectedItem("Helvetica");
        fontSizeBox.setSelectedItem("12");
        fontTypeBox.setSelectedItem("Normal");
        fontColorBox.setSelectedItem("black");

        if (barModeBox != null) {
            barModeBox.setSelectedItem("Count categories");
            barSummaryBox.setSelectedItem("Count");
            barOrderBox.setSelectedItem("Original");
            barGroupBox.setSelectedItem("None");
            int categories = columnInspector.uniqueValueCount(
                    selected(barCategoryBox)
            );
            int longest = columnInspector.maximumValueLength(
                    selected(barCategoryBox)
            );
            boolean recommendHorizontal = categories > 8 || longest > 15;
            barHorizontalButton.setSelected(recommendHorizontal);
            barVerticalButton.setSelected(!recommendHorizontal);
            barStackedButton.setSelected(true);
            barWidthText.setText("1");
            barSpaceText.setText("0.2");
            barNamesCheck.setSelected(true);
            barLegendCheck.setSelected(true);
            barLegendPositionBox.setSelectedItem("topright");
            barPaletteBox.setSelectedItem("Set 2");
            barBorderBox.setSelectedItem("grey40");
            barShadingCheck.setSelected(false);
            barDensityText.setText("20");
            barAngleText.setText("45");
            barScaleBox.setSelectedItem("Linear");
            barLabelFitBox.setSelectedItem("Automatic");
            barWrapWidthText.setText("14");
            barLabelSizeBox.setSelectedItem("Automatic");
            barValueLabelsCheck.setSelected(false);
            updateBarMode();
        }

        if (pieModeBox != null) {
            pieModeBox.setSelectedItem("Count categories");
            pieSummaryBox.setSelectedItem("Count");
            pieOrderBox.setSelectedItem("Original");
            pieLabelBox.setSelectedItem("Category and percentage");
            pieDigitsText.setText("1");
            pieClockwiseButton.setSelected(true);
            pieStartAngleText.setText("90");
            pieRadiusText.setText("0.8");
            pieEdgesText.setText("200");
            piePaletteBox.setSelectedItem("Set 2");
            pieBorderBox.setSelectedItem("white");
            pieLineTypeBox.setSelectedItem("solid");
            pieShadingCheck.setSelected(false);
            pieDensityText.setText("20");
            pieAngleText.setText("45");
            pieLegendCheck.setSelected(true);
            pieLegendPositionBox.setSelectedItem("topright");
            updatePieMode();
        }

        if (boxModeBox != null) {
            boxModeBox.setSelectedItem("Multiple numeric columns");
            selectFirstValues(boxColumnsList, 2);
            boxVerticalButton.setSelected(true);
            boxNotchCheck.setSelected(false);
            boxVariableWidthCheck.setSelected(false);
            boxOutliersCheck.setSelected(true);
            boxRangeText.setText("1.5");
            boxWidthText.setText("0.8");
            boxPaletteBox.setSelectedItem("Set 2");
            boxBorderBox.setSelectedItem("grey30");
            boxOutlierSymbolBox.setSelectedItem("filled circle");
            boxOutlierColorBox.setSelectedItem("grey40");
            boxOutlierSizeText.setText("1");
            boxScaleBox.setSelectedItem("Linear");
            updateBoxMode();
        }

        if (densityColumnBox != null) {
            densityKernelBox.setSelectedItem("gaussian");
            densityBandwidthBox.setSelectedItem("nrd0");
            densityCustomBandwidthText.setText("1");
            densityAdjustText.setText("1");
            densityNText.setText("512");
            densityFromText.setText("auto");
            densityToText.setText("auto");
            densityCutText.setText("3");
            densityLineTypeBox.setSelectedItem("solid");
            densityLineWidthText.setText("2");
            densityLineColorBox.setSelectedItem("steelblue4");
            densityFillCheck.setSelected(true);
            densityFillColorBox.setSelectedItem("skyblue2");
            densityAlphaText.setText("0.30");
            densityRugCheck.setSelected(true);
            densityRugColorBox.setSelectedItem("grey40");
            updateDensityBandwidth();
        }

        if (qqModeBox != null) {
            qqModeBox.setSelectedItem("Normal Q-Q plot");
            qqPointSymbolBox.setSelectedItem("filled circle");
            qqPointSizeText.setText("1");
            qqPointColorBox.setSelectedItem("steelblue4");
            qqLineCheck.setSelected(true);
            qqProbabilitiesText.setText("0.25,0.75");
            qqLineColorBox.setSelectedItem("firebrick3");
            qqLineTypeBox.setSelectedItem("solid");
            qqLineWidthText.setText("2");
            qqDataAxisBox.setSelectedItem("Sample data on Y-axis");
            updateQQMode();
        }

        if (meanFirstColumnBox != null) {
            if (numericColumns.length > 1) {
                meanFirstColumnBox.setSelectedIndex(0);
                meanSecondColumnBox.setSelectedIndex(1);
            }
            meanErrorTypeBox.setSelectedItem("Standard error");
            meanVerticalButton.setSelected(true);
            meanFirstColorBox.setSelectedItem("steelblue3");
            meanSecondColorBox.setSelectedItem("firebrick3");
            meanBorderColorBox.setSelectedItem("grey30");
            meanErrorColorBox.setSelectedItem("grey20");
            meanErrorWidthText.setText("1.5");
            meanValueLabelsCheck.setSelected(true);
        }

        if (heatmapColumnsList != null) {
            selectFirstValues(heatmapColumnsList, 2);
            heatmapTransposeCheck.setSelected(false);
            heatmapScaleBox.setSelectedItem("None");
            heatmapClusterRowsCheck.setSelected(true);
            heatmapClusterColumnsCheck.setSelected(true);
            heatmapDistanceBox.setSelectedItem("euclidean");
            heatmapLinkageBox.setSelectedItem("complete");
            heatmapPaletteBox.setSelectedItem("Blue-white-red");
            heatmapColorNumberText.setText("100");
            heatmapRowLabelsCheck.setSelected(true);
            heatmapColumnLabelsCheck.setSelected(true);
            heatmapRowLabelSizeText.setText("0.7");
            heatmapColumnLabelSizeText.setText("0.9");
            heatmapMarginsText.setText("8,8");
            updateHeatmapControls();
        }

        updateParameterMode();
        parameterHelpArea.setText(
                "Recommended commonly used settings were restored. Review the "
                        + "selected data columns before creating the plot."
        );
    }

    private void selectFirstValues(JList<String> list, int count) {
        if (list == null || list.getModel().getSize() == 0) {
            return;
        }
        int last = Math.min(count, list.getModel().getSize()) - 1;
        list.setSelectionInterval(0, Math.max(0, last));
    }


    private void addParameterHelp() {
        parameterHelpArea.setEditable(false);
        parameterHelpArea.setLineWrap(true);
        parameterHelpArea.setWrapStyleWord(true);
        parameterHelpArea.setFont(LABEL_FONT);
        parameterHelpArea.setText(
                "All available R parameters are shown. Fields marked with * "
                        + "are required. For X/Y ranges, enter Auto or two numbers "
                        + "such as 0,100. Move the pointer over a label or control "
                        + "to see what it means and when it should be changed."
        );
        parameterHelpArea.setBackground(new Color(248, 248, 248));
        parameterHelpArea.setBorder(
                BorderFactory.createTitledBorder("Parameter help")
        );
        addWideComponent(parameterHelpArea, actionRow() + 1);
    }

    private void updateParameterMode() {
        /* All parameters are always visible in the revised interface. */
        for (Component component : advancedComponents) {
            component.setVisible(true);
        }
        panel.revalidate();
        panel.repaint();
    }

    private void addPlot() {

        try {

            int rows = Integer.parseInt(selected(splitRowsBox));
            int columns = Integer.parseInt(selected(splitColumnsBox));

            PlotCanvasSession.configure(rows, columns);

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

            String command;

            if ("Bar plot".equals(plotType)) {
                command = buildBarCommand();
            } else if ("Pie Chart".equals(plotType)) {
                command = buildPieCommand();
            } else if ("Box plot".equals(plotType)) {
                command = buildBoxCommand();
            } else if ("Density plot".equals(plotType)) {
                command = buildDensityCommand(false);
            } else if ("Q-Q plot".equals(plotType)) {
                command = buildQQCommand();
            } else if ("Mean comparison with error bars".equals(plotType)) {
                command = buildMeanComparisonCommand();
            } else {
                validateHeatmapCompleteValues();
                command = buildHeatmapCommand();
            }

            int[] panelSize = calculatePanelSize();
            PlotCanvasSession.add(
                    command,
                    plotType,
                    panelSize[0],
                    panelSize[1]
            );
            runningPlotNumber = PlotCanvasSession.getPlotCount();

            renderPlotAsync(
                    PlotCanvasSession.getRows(),
                    PlotCanvasSession.getColumns(),
                    PlotCanvasSession.snapshot()
            );

        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    private void addDensityCurve() {

        try {

            if (!"Density plot".equals(plotType)) {
                throw new IllegalArgumentException(
                        "Add to Plot is available only for density plots."
                );
            }

            if (PlotCanvasSession.isEmpty()
                    || !PlotCanvasSession.lastPlotIs("Density plot")) {
                throw new IllegalArgumentException(
                        "Create a density plot as the most recent canvas panel "
                                + "before adding another curve."
                );
            }

            PlotCanvasSession.appendToLast(buildDensityCommand(true));

            renderPlotAsync(
                    PlotCanvasSession.getRows(),
                    PlotCanvasSession.getColumns(),
                    PlotCanvasSession.snapshot()
            );

        } catch (IllegalArgumentException exception) {
            showWarning(exception.getMessage());
        }
    }

    private String buildBarCommand() {

        String category = selected(barCategoryBox);
        String group = selected(barGroupBox);
        boolean hasGroup = !"None".equals(group);
        boolean summarize =
                "Summarize values by category".equals(selected(barModeBox));

        double width = parsePositiveDouble(
                barWidthText.getText(), "Bar width"
        );

        double space = parseNonNegativeDouble(
                barSpaceText.getText(), "Space between bars"
        );

        double shadingDensity = parsePositiveDouble(
                barDensityText.getText(), "Shading density"
        );

        double shadingAngle = parseFiniteDouble(
                barAngleText.getText(), "Shading angle"
        );

        double[] xRange = parseRange(xRangeText.getText(), "X-axis range");
        double[] yRange = parseRange(yRangeText.getText(), "Y-axis range");

        boolean logarithmicBarAxis =
                "Logarithmic numeric axis".equals(selected(barScaleBox));
        if (logarithmicBarAxis) {
            validatePositiveRange(
                    barHorizontalButton.isSelected() ? xRange : yRange,
                    barHorizontalButton.isSelected()
                            ? "X-axis range"
                            : "Y-axis range"
            );
        }

        int wrapWidth = parsePositiveInteger(
                barWrapWidthText.getText(), "Characters per line"
        );
        String labelFit = selected(barLabelFitBox);
        String labelSize = selected(barLabelSizeBox);

        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("category <- as.character(data[[")
                .append(rQuote(category)).append("]])\n")
                .append("keep <- !is.na(category) & nzchar(category)\n");

        if (hasGroup) {
            command.append("group <- as.character(data[[")
                    .append(rQuote(group)).append("]])\n")
                    .append("keep <- keep & !is.na(group) & nzchar(group)\n");
        }

        if (summarize) {
            String valueColumn = selected(barValueBox);
            command.append("value <- suppressWarnings(as.numeric(data[[")
                    .append(rQuote(valueColumn)).append("]]))\n")
                    .append("keep <- keep & is.finite(value)\n");
        }

        command.append("category <- category[keep]\n");

        if (hasGroup) {
            command.append("group <- group[keep]\n");
        }

        if (summarize) {
            command.append("value <- value[keep]\n");
        }

        command.append("if (length(category) == 0) stop(")
                .append(rQuote("No usable category values were found."))
                .append(")\n");

        if (!summarize) {
            if (hasGroup) {
                command.append("values <- xtabs(~ group + category)\n");
            } else {
                command.append("values <- table(category)\n");
            }
        } else {
            String functionName = summaryFunction(selected(barSummaryBox));

            if (hasGroup) {
                command.append("summary_df <- aggregate(value, list(category=category, group=group), ")
                        .append(functionName).append(", na.rm=TRUE)\n")
                        .append("values <- xtabs(x ~ group + category, data=summary_df)\n");
            } else {
                command.append("summary_df <- aggregate(value, list(category=category), ")
                        .append(functionName).append(", na.rm=TRUE)\n")
                        .append("values <- setNames(summary_df$x, summary_df$category)\n");
            }
        }

        appendOrderCommand(command, selected(barOrderBox), hasGroup);

        if (logarithmicBarAxis) {
            command.append("if (any(!is.finite(values)) || any(values <= 0)) stop(")
                    .append(rQuote(
                            "A logarithmic bar axis requires every plotted value to be greater than zero."
                    ))
                    .append(")\n");
        }

        command.append("if (length(values) == 0) stop(")
                .append(rQuote("The bar plot contains no usable values."))
                .append(")\n")
                .append("bar_labels <- ")
                .append(hasGroup
                        ? "colnames(as.matrix(values))\n"
                        : "names(values)\n")
                .append("if (is.null(bar_labels)) bar_labels <- as.character(seq_along(values))\n")
                .append("full_bar_labels <- bar_labels\n")
                .append("label_fit <- ").append(rQuote(labelFit)).append("\n")
                .append("longest_label <- if (length(bar_labels) == 0) 0 else max(nchar(bar_labels), na.rm=TRUE)\n")
                .append("many_labels <- length(bar_labels) > 8\n")
                .append("if (label_fit == 'Automatic' && (longest_label > ")
                .append(wrapWidth)
                .append(" || many_labels)) label_fit <- 'Wrap long labels'\n")
                .append("display_labels <- bar_labels\n")
                .append("if (label_fit == 'Wrap long labels') display_labels <- vapply(bar_labels, function(x) paste(strwrap(x, width=")
                .append(wrapWidth)
                .append("), collapse='\\n'), character(1))\n")
                .append("label_las <- if (")
                .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(") 1 else if (label_fit == 'Rotate 90 degrees') 2 else 1\n")
                .append("label_cex <- ");

        if ("Automatic".equals(labelSize)) {
            command.append("max(0.50, min(")
                    .append(fontScale())
                    .append(", 12/max(12, longest_label)))\n");
        } else {
            command.append(labelSize).append("\n");
        }

        command.append("bottom_margin <- if (")
                .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(") 5 else max(5, min(18, ceiling(max(nchar(display_labels), na.rm=TRUE)*0.45)))\n")
                .append("left_margin <- if (")
                .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(") max(5, min(24, ceiling(max(nchar(display_labels), na.rm=TRUE)*0.45))) else 5\n")
                .append("par(family=")
                .append(rQuote(selected(fontFamilyBox)))
                .append(", mar=c(bottom_margin,left_margin,4,2)+0.1)\n")
                .append("draw_names <- ")
                .append(barNamesCheck.isSelected() ? "TRUE" : "FALSE")
                .append("\n")
                .append("bar_mid <- barplot(values")
                .append(", horiz=")
                .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(", beside=")
                .append(barBesideButton.isSelected() ? "TRUE" : "FALSE")
                .append(", width=").append(format(width))
                .append(", space=").append(format(space))
                .append(", names.arg=")
                .append(barNamesCheck.isSelected()
                        ? "if (label_fit == 'Rotate 45 degrees') FALSE else display_labels"
                        : "FALSE")
                .append(", las=label_las")
                .append(", col=")
                .append(paletteExpression(selected(barPaletteBox),
                        hasGroup ? "nrow(as.matrix(values))" : "length(values)"))
                .append(", border=")
                .append(colorOrNA(selected(barBorderBox)))
                .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", xlab=").append(rQuote(axisTitle(xTitleText, barHorizontalButton.isSelected() ? "Value" : category)))
                .append(", ylab=").append(rQuote(axisTitle(yTitleText, barHorizontalButton.isSelected() ? category : "Value")))
                .append(", cex.names=label_cex")
                .append(", cex.axis=").append(fontScale())
                .append(", cex.lab=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", font.lab=").append(fontCode())
                .append(", font.main=").append(fontCode())
                .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                .append(", col.main=").append(rQuote(selected(fontColorBox)));

        if (barLegendCheck.isSelected() && hasGroup) {
            command.append(", legend.text=rownames(as.matrix(values))")
                    .append(", args.legend=list(x=")
                    .append(rQuote(selected(barLegendPositionBox)))
                    .append(", cex=").append(fontScale()).append(")");
        }

        if (barShadingCheck.isSelected()) {
            command.append(", density=").append(format(shadingDensity))
                    .append(", angle=").append(format(shadingAngle));
        }

        if ("Logarithmic numeric axis".equals(selected(barScaleBox))) {
            command.append(", log=")
                    .append(rQuote(barHorizontalButton.isSelected() ? "x" : "y"));
        }

        appendRange(command, "xlim", xRange);
        appendRange(command, "ylim", yRange);

        command.append(")\n")
                .append("if (draw_names && label_fit == 'Rotate 45 degrees' && !")
                .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(") {\n")
                .append("  tick_at <- if (is.matrix(bar_mid)) colMeans(bar_mid) else as.numeric(bar_mid)\n")
                .append("  usr <- par('usr')\n")
                .append("  text(tick_at, usr[3] - 0.04*(usr[4]-usr[3]), labels=display_labels, srt=45, adj=1, xpd=TRUE, cex=label_cex)\n")
                .append("}\n");

        if (barValueLabelsCheck.isSelected()) {
            command.append("label_values <- if (is.matrix(values) && !")
                    .append(barBesideButton.isSelected() ? "TRUE" : "FALSE")
                    .append(") colSums(values) else as.numeric(values)\n")
                    .append("label_positions <- as.numeric(bar_mid)\n")
                    .append("if (")
                    .append(barHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                    .append(") text(label_values, label_positions, labels=format(label_values, digits=4, trim=TRUE), pos=4, cex=max(0.55,label_cex*0.85), xpd=TRUE) else text(label_positions, label_values, labels=format(label_values, digits=4, trim=TRUE), pos=3, cex=max(0.55,label_cex*0.85), xpd=TRUE)\n");
        }

        command.append("})");
        return command.toString();
    }

    private void appendOrderCommand(
            StringBuilder command,
            String order,
            boolean matrix
    ) {

        if ("Original".equals(order)) {
            return;
        }

        if (matrix) {
            if ("Alphabetical".equals(order)) {
                command.append("values <- values[, order(colnames(values)), drop=FALSE]\n");
            } else if ("Value ascending".equals(order)) {
                command.append("values <- values[, order(colSums(values)), drop=FALSE]\n");
            } else {
                command.append("values <- values[, order(colSums(values), decreasing=TRUE), drop=FALSE]\n");
            }
        } else {
            if ("Alphabetical".equals(order)) {
                command.append("values <- values[order(names(values))]\n");
            } else if ("Value ascending".equals(order)) {
                command.append("values <- values[order(values)]\n");
            } else {
                command.append("values <- values[order(values, decreasing=TRUE)]\n");
            }
        }
    }

    private String buildPieCommand() {

        String category = selected(pieCategoryBox);
        boolean summarize =
                "Summarize values by category".equals(selected(pieModeBox));

        int digits = parseNonNegativeInteger(
                pieDigitsText.getText(), "Percentage decimal places"
        );

        double startAngle = parseFiniteDouble(
                pieStartAngleText.getText(), "Starting angle"
        );

        double radius = parsePositiveDouble(
                pieRadiusText.getText(), "Pie radius"
        );

        if (radius > 1.0) {
            throw new IllegalArgumentException(
                    "Pie radius must not exceed 1."
            );
        }

        int edges = parsePositiveInteger(
                pieEdgesText.getText(), "Polygon edges"
        );

        double density = parsePositiveDouble(
                pieDensityText.getText(), "Shading density"
        );

        double angle = parseFiniteDouble(
                pieAngleText.getText(), "Shading angle"
        );

        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("category <- as.character(data[[")
                .append(rQuote(category)).append("]])\n")
                .append("keep <- !is.na(category) & nzchar(category)\n");

        if (summarize) {
            String valueColumn = selected(pieValueBox);
            command.append("value <- suppressWarnings(as.numeric(data[[")
                    .append(rQuote(valueColumn)).append("]]))\n")
                    .append("keep <- keep & is.finite(value)\n")
                    .append("value <- value[keep]\n");
        }

        command.append("category <- category[keep]\n")
                .append("if (length(category) == 0) stop(")
                .append(rQuote("No usable category values were found."))
                .append(")\n");

        if (summarize) {
            command.append("summary_df <- aggregate(value, list(category=category), ")
                    .append(summaryFunction(selected(pieSummaryBox)))
                    .append(", na.rm=TRUE)\n")
                    .append("values <- setNames(summary_df$x, summary_df$category)\n");
        } else {
            command.append("values <- table(category)\n");
        }

        appendOrderCommand(command, selected(pieOrderBox), false);

        command.append("slice_names <- names(values)\n")
                .append("values <- as.numeric(values)\n")
                .append("keep_value <- is.finite(values) & values > 0\n")
                .append("values <- values[keep_value]\n")
                .append("slice_names <- slice_names[keep_value]\n")
                .append("if (length(values) == 0 || sum(values) <= 0) stop(")
                .append(rQuote("Pie-chart values must contain at least one positive value."))
                .append(")\n")
                .append("percent <- 100 * values / sum(values)\n")
                .append("labels <- ");

        String labelMode = selected(pieLabelBox);

        if ("Category".equals(labelMode)) {
            command.append("slice_names\n");
        } else if ("Value".equals(labelMode)) {
            command.append("format(values, trim=TRUE)\n");
        } else if ("Percentage".equals(labelMode)) {
            command.append("paste0(round(percent, ").append(digits).append("), '%')\n");
        } else if ("Category and percentage".equals(labelMode)) {
            command.append("paste0(slice_names, ' (', round(percent, ")
                    .append(digits).append("), '%)')\n");
        } else if ("Category, value and percentage".equals(labelMode)) {
            command.append("paste0(slice_names, ': ', format(values, trim=TRUE), ' (', round(percent, ")
                    .append(digits).append("), '%)')\n");
        } else {
            command.append("rep('', length(values))\n");
        }

        appendParCommand(command);

        command.append("pie(values")
                .append(", labels=labels")
                .append(", clockwise=")
                .append(pieClockwiseButton.isSelected() ? "TRUE" : "FALSE")
                .append(", init.angle=").append(format(startAngle))
                .append(", radius=").append(format(radius))
                .append(", edges=").append(edges)
                .append(", col=")
                .append(paletteExpression(selected(piePaletteBox), "length(values)"))
                .append(", border=").append(colorOrNA(selected(pieBorderBox)))
                .append(", lty=").append(lineTypeCode(selected(pieLineTypeBox)))
                .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", cex=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", font.main=").append(fontCode())
                .append(", col.main=").append(rQuote(selected(fontColorBox)));

        if (pieShadingCheck.isSelected()) {
            command.append(", density=").append(format(density))
                    .append(", angle=").append(format(angle));
        }

        command.append(")\n");

        if (pieLegendCheck.isSelected()) {
            command.append("legend(")
                    .append(rQuote(selected(pieLegendPositionBox)))
                    .append(", legend=slice_names, fill=")
                    .append(paletteExpression(selected(piePaletteBox), "length(values)"))
                    .append(", border=").append(colorOrNA(selected(pieBorderBox)))
                    .append(", cex=").append(fontScale())
                    .append(")\n");
        }

        command.append("})");
        return command.toString();
    }

    private String buildBoxCommand() {

        boolean multiple =
                "Multiple numeric columns".equals(selected(boxModeBox));

        double whiskerRange = parseNonNegativeDouble(
                boxRangeText.getText(), "Whisker range"
        );

        double boxWidth = parsePositiveDouble(
                boxWidthText.getText(), "Box width"
        );

        double outlierSize = parsePositiveDouble(
                boxOutlierSizeText.getText(), "Outlier size"
        );

        double[] xRange = parseRange(xRangeText.getText(), "X-axis range");
        double[] yRange = parseRange(yRangeText.getText(), "Y-axis range");

        boolean logarithmicBoxAxis =
                "Logarithmic numeric axis".equals(selected(boxScaleBox));
        if (logarithmicBoxAxis) {
            validatePositiveRange(
                    boxHorizontalButton.isSelected() ? xRange : yRange,
                    boxHorizontalButton.isSelected()
                            ? "X-axis range"
                            : "Y-axis range"
            );
        }

        StringBuilder command = new StringBuilder();
        command.append("local({\n");

        String defaultCategoryTitle;
        String defaultNumericTitle;

        if (multiple) {
            List<String> selectedColumns = boxColumnsList.getSelectedValuesList();

            if (selectedColumns.isEmpty()) {
                throw new IllegalArgumentException(
                        "Select at least one numeric column for the box plot."
                );
            }

            command.append("box_data <- list()\n");

            for (String column : selectedColumns) {
                command.append("tmp <- suppressWarnings(as.numeric(data[[")
                        .append(rQuote(column)).append("]]))\n")
                        .append("tmp <- tmp[is.finite(tmp)]\n")
                        .append("if (length(tmp) > 0) box_data[[")
                        .append(rQuote(column)).append("]] <- tmp\n");
            }

            command.append("if (length(box_data) == 0) stop(")
                    .append(rQuote("The selected columns contain no usable numeric values."))
                    .append(")\n");

            defaultCategoryTitle = "Columns";
            defaultNumericTitle = "Value";

        } else {
            String valueColumn = selected(boxValueBox);
            String groupColumn = selected(boxGroupBox);

            command.append("value <- suppressWarnings(as.numeric(data[[")
                    .append(rQuote(valueColumn)).append("]]))\n")
                    .append("group <- as.character(data[[")
                    .append(rQuote(groupColumn)).append("]])\n")
                    .append("keep <- is.finite(value) & !is.na(group) & nzchar(group)\n")
                    .append("value <- value[keep]\n")
                    .append("group <- group[keep]\n")
                    .append("if (length(value) == 0) stop(")
                    .append(rQuote("The selected value and group columns contain no usable observations."))
                    .append(")\n")
                    .append("box_data <- split(value, group)\n");

            defaultCategoryTitle = groupColumn;
            defaultNumericTitle = valueColumn;
        }

        if (logarithmicBoxAxis) {
            command.append("all_box_values <- unlist(box_data, use.names=FALSE)\n")
                    .append("if (length(all_box_values) == 0 || any(!is.finite(all_box_values)) || any(all_box_values <= 0)) stop(")
                    .append(rQuote(
                            "A logarithmic box-plot axis requires every plotted value to be greater than zero."
                    ))
                    .append(")\n");
        }

        /*
         * Box plots now include the descriptive values users normally need
         * to read from the graphic. The mean and mean +/- one standard
         * deviation are overlaid while quartiles and extrema are printed in
         * a compact summary below the panel.
         */
        command.append("box_statistics <- t(vapply(box_data, function(values) {\n")
                .append("  quartiles <- as.numeric(quantile(values, probs=c(0.25,0.5,0.75), names=FALSE, type=7))\n")
                .append("  sample_sd <- if (length(values) > 1) sd(values) else 0\n")
                .append("  c(Min=min(values), Q1=quartiles[1], Median=quartiles[2], Mean=mean(values), Q3=quartiles[3], Max=max(values), SD=sample_sd)\n")
                .append("}, numeric(7)))\n")
                .append("box_positions <- seq_len(nrow(box_statistics))\n")
                .append("summary_columns <- if (nrow(box_statistics) > 4) 2 else 1\n")
                .append("summary_rows <- ceiling(nrow(box_statistics)/summary_columns)\n")
                .append("bottom_margin <- max(8, 5 + summary_rows*1.15)\n")
                .append("format_box_stat <- function(x) format(signif(x, 5), trim=TRUE)\n")
                .append("summary_lines <- vapply(seq_len(nrow(box_statistics)), function(i) {\n")
                .append("  values <- box_statistics[i,]\n")
                .append("  sprintf('%s: Min=%s | Q1=%s | Median=%s | Mean=%s | Q3=%s | Max=%s | SD=%s', rownames(box_statistics)[i], format_box_stat(values['Min']), format_box_stat(values['Q1']), format_box_stat(values['Median']), format_box_stat(values['Mean']), format_box_stat(values['Q3']), format_box_stat(values['Max']), format_box_stat(values['SD']))\n")
                .append("}, character(1))\n")
                .append("cat('Box-plot summary statistics\\n')\n")
                .append("print(box_statistics)\n")
                .append("par(family=")
                .append(rQuote(selected(fontFamilyBox)))
                .append(", bg='white', fg='grey20', col.axis='grey20', col.lab='grey20', mar=c(bottom_margin,5,4,2)+0.1)\n");

        command.append("boxplot(box_data")
                .append(", horizontal=")
                .append(boxHorizontalButton.isSelected() ? "TRUE" : "FALSE")
                .append(", range=").append(format(whiskerRange))
                .append(", notch=").append(boxNotchCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", varwidth=").append(boxVariableWidthCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", outline=").append(boxOutliersCheck.isSelected() ? "TRUE" : "FALSE")
                .append(", width=rep(").append(format(boxWidth))
                .append(", length(box_data))")
                .append(", col=")
                .append(paletteExpression(selected(boxPaletteBox), "length(box_data)"))
                .append(", border=").append(colorOrNA(selected(boxBorderBox)))
                .append(", boxlwd=1.5, whisklwd=1.3, staplelwd=1.3")
                .append(", medlwd=2.6, medcol='firebrick3'")
                .append(", pch=").append(pointSymbolCode(selected(boxOutlierSymbolBox)))
                .append(", outcol=").append(rQuote(selected(boxOutlierColorBox)))
                .append(", outcex=").append(format(outlierSize))
                .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", xlab=").append(rQuote(axisTitle(
                        xTitleText,
                        boxHorizontalButton.isSelected() ? defaultNumericTitle : defaultCategoryTitle
                )))
                .append(", ylab=").append(rQuote(axisTitle(
                        yTitleText,
                        boxHorizontalButton.isSelected() ? defaultCategoryTitle : defaultNumericTitle
                )))
                .append(", cex.axis=").append(fontScale())
                .append(", cex.lab=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", font.lab=").append(fontCode())
                .append(", font.main=").append(fontCode())
                .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                .append(", col.main=").append(rQuote(selected(fontColorBox)));

        if (logarithmicBoxAxis) {
            command.append(", log=")
                    .append(rQuote(boxHorizontalButton.isSelected() ? "x" : "y"));
        }

        appendRange(command, "xlim", xRange);
        appendRange(command, "ylim", yRange);

        command.append(")\n")
                .append("mean_lower <- box_statistics[,'Mean'] - box_statistics[,'SD']\n")
                .append("mean_upper <- box_statistics[,'Mean'] + box_statistics[,'SD']\n");

        if (logarithmicBoxAxis) {
            command.append("smallest_positive <- min(unlist(box_data, use.names=FALSE))\n")
                    .append("mean_lower <- pmax(mean_lower, smallest_positive*0.8)\n");
        }

        if (boxHorizontalButton.isSelected()) {
            command.append("arrows(mean_lower, box_positions, mean_upper, box_positions, angle=90, code=3, length=0.05, col='grey20', lwd=1.3)\n")
                    .append("points(box_statistics[,'Mean'], box_positions, pch=18, col='steelblue4', cex=1.2)\n");
        } else {
            command.append("arrows(box_positions, mean_lower, box_positions, mean_upper, angle=90, code=3, length=0.05, col='grey20', lwd=1.3)\n")
                    .append("points(box_positions, box_statistics[,'Mean'], pch=18, col='steelblue4', cex=1.2)\n");
        }

        command.append("legend('topright', legend=c('Mean','Mean +/- SD'), pch=c(18,NA), lty=c(NA,1), col=c('steelblue4','grey20'), bty='n', cex=0.75)\n")
                .append("summary_cex <- max(0.43, min(0.68, 2.8/sqrt(length(summary_lines))))\n")
                .append("legend('bottom', inset=c(0,-0.31), xpd=NA, legend=summary_lines, bty='n', cex=summary_cex, ncol=summary_columns, text.col='grey20')\n")
                .append("})");
        return command.toString();
    }


    /*
     * Builds a two-bar comparison of independent column means. Error bars are
     * calculated from complete numeric observations only; no imputation is
     * performed by this plot.
     */
    private String buildMeanComparisonCommand() {
        String first = selected(meanFirstColumnBox);
        String second = selected(meanSecondColumnBox);

        if (first.equals(second)) {
            throw new IllegalArgumentException(
                    "Choose two different numeric columns for mean comparison."
            );
        }

        double errorWidth = parsePositiveDouble(
                meanErrorWidthText.getText(), "Error-bar width"
        );
        double[] xRange = parseRange(xRangeText.getText(), "X-axis range");
        double[] yRange = parseRange(yRangeText.getText(), "Y-axis range");
        boolean horizontal = meanHorizontalButton.isSelected();

        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("x <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(first)).append("]])); x <- x[is.finite(x)]\n")
                .append("y <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(second)).append("]])); y <- y[is.finite(y)]\n")
                .append("if (length(x) < 2 || length(y) < 2) stop('Each column requires at least two complete numeric observations.')\n")
                .append("means <- c(mean(x), mean(y))\n")
                .append("sample_sd <- c(sd(x), sd(y))\n")
                .append("sample_n <- c(length(x), length(y))\n")
                .append("standard_error <- sample_sd/sqrt(sample_n)\n");

        String errorType = selected(meanErrorTypeBox);
        if ("Standard deviation".equals(errorType)) {
            command.append("errors <- sample_sd\n");
        } else if ("95% confidence interval".equals(errorType)) {
            command.append("errors <- qt(0.975, df=sample_n-1)*standard_error\n");
        } else {
            command.append("errors <- standard_error\n");
        }

        command.append("labels <- c(")
                .append(rQuote(first)).append(",").append(rQuote(second))
                .append(")\n")
                .append("upper <- means+errors\n")
                .append("lower <- means-errors\n")
                .append("plot_limit <- range(c(0, lower, upper), finite=TRUE)\n")
                .append("if (plot_limit[1] == plot_limit[2]) plot_limit <- plot_limit+c(-0.5,0.5)\n");

        appendParCommand(command);
        command.append("bar_positions <- barplot(means, names.arg=labels, horiz=")
                .append(horizontal ? "TRUE" : "FALSE")
                .append(", col=c(")
                .append(rQuote(selected(meanFirstColorBox))).append(",")
                .append(rQuote(selected(meanSecondColorBox))).append(")")
                .append(", border=").append(colorOrNA(selected(meanBorderColorBox)))
                .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", xlab=").append(rQuote(axisTitle(
                        xTitleText, horizontal ? "Mean" : "Column")))
                .append(", ylab=").append(rQuote(axisTitle(
                        yTitleText, horizontal ? "Column" : "Mean")))
                .append(", cex.names=0.9, cex.lab=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", font.lab=").append(fontCode())
                .append(", font.main=").append(fontCode())
                .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                .append(", col.main=").append(rQuote(selected(fontColorBox)));

        if (horizontal) {
            if (xRange == null) {
                command.append(", xlim=plot_limit");
            } else {
                appendRange(command, "xlim", xRange);
            }
            appendRange(command, "ylim", yRange);
        } else {
            appendRange(command, "xlim", xRange);
            if (yRange == null) {
                command.append(", ylim=plot_limit");
            } else {
                appendRange(command, "ylim", yRange);
            }
        }
        command.append(")\n");

        if (horizontal) {
            command.append("arrows(lower, bar_positions, upper, bar_positions, angle=90, code=3, length=0.07, col=")
                    .append(rQuote(selected(meanErrorColorBox)))
                    .append(", lwd=").append(format(errorWidth)).append(")\n");
            if (meanValueLabelsCheck.isSelected()) {
                command.append("text(means, bar_positions, labels=format(round(means,3), trim=TRUE), pos=4, cex=0.8, col='grey20')\n");
            }
        } else {
            command.append("arrows(bar_positions, lower, bar_positions, upper, angle=90, code=3, length=0.07, col=")
                    .append(rQuote(selected(meanErrorColorBox)))
                    .append(", lwd=").append(format(errorWidth)).append(")\n");
            if (meanValueLabelsCheck.isSelected()) {
                command.append("text(bar_positions, means, labels=format(round(means,3), trim=TRUE), pos=3, cex=0.8, col='grey20')\n");
            }
        }

        command.append("mtext(")
                .append(rQuote(errorType))
                .append(", side=3, line=0.2, cex=0.72, col='grey40')\n")
                .append("})");
        return command.toString();
    }

    private String buildDensityCommand(boolean overlay) {

        String column = selected(densityColumnBox);
        double adjust = parsePositiveDouble(
                densityAdjustText.getText(), "Bandwidth adjustment"
        );
        int n = parsePositiveInteger(
                densityNText.getText(), "Evaluation points"
        );
        if (n < 2) {
            throw new IllegalArgumentException(
                    "Evaluation points must be at least 2."
            );
        }

        double cut = parseNonNegativeDouble(
                densityCutText.getText(), "Tail cut"
        );
        double lineWidth = parsePositiveDouble(
                densityLineWidthText.getText(), "Line width"
        );
        double alpha = parseUnitInterval(
                densityAlphaText.getText(), "Fill alpha"
        );

        String from = optionalNumber(densityFromText.getText(), "From");
        String to = optionalNumber(densityToText.getText(), "To");
        String bandwidth = densityBandwidthExpression();
        double[] xRange = parseRange(xRangeText.getText(), "X-axis range");
        double[] yRange = parseRange(yRangeText.getText(), "Y-axis range");

        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("x <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(column)).append("]]))\n")
                .append("x <- x[is.finite(x)]\n")
                .append("if (length(x) < 2 || length(unique(x)) < 2) stop(")
                .append(rQuote("Density estimation requires at least two different numeric values."))
                .append(")\n")
                .append("d <- density(x, kernel=")
                .append(rQuote(selected(densityKernelBox)))
                .append(", bw=").append(bandwidth)
                .append(", adjust=").append(format(adjust))
                .append(", n=").append(n)
                .append(", cut=").append(format(cut));

        if (from != null) {
            command.append(", from=").append(from);
        }
        if (to != null) {
            command.append(", to=").append(to);
        }
        command.append(")\n");

        if (overlay) {
            command.append("lines(d$x, d$y, col=")
                    .append(rQuote(selected(densityLineColorBox)))
                    .append(", lty=").append(lineTypeCode(selected(densityLineTypeBox)))
                    .append(", lwd=").append(format(lineWidth)).append(")\n");

            if (densityRugCheck.isSelected()) {
                command.append("rug(x, col=")
                        .append(rQuote(selected(densityRugColorBox)))
                        .append(")\n");
            }

            command.append("})");
            return command.toString();
        }

        appendParCommand(command);

        command.append("plot(d$x, d$y, type='n'")
                .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", xlab=").append(rQuote(axisTitle(xTitleText, column)))
                .append(", ylab=").append(rQuote(axisTitle(yTitleText, "Density")))
                .append(", cex.axis=").append(fontScale())
                .append(", cex.lab=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", font.lab=").append(fontCode())
                .append(", font.main=").append(fontCode())
                .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                .append(", col.main=").append(rQuote(selected(fontColorBox)));

        appendRange(command, "xlim", xRange);
        appendRange(command, "ylim", yRange);
        command.append(")\n");

        if (densityFillCheck.isSelected()) {
            command.append("polygon(c(d$x, rev(d$x)), c(d$y, rep(0, length(d$y))), border=NA, col=adjustcolor(")
                    .append(rQuote(selected(densityFillColorBox)))
                    .append(", alpha.f=").append(format(alpha)).append("))\n");
        }

        command.append("lines(d$x, d$y, col=")
                .append(rQuote(selected(densityLineColorBox)))
                .append(", lty=").append(lineTypeCode(selected(densityLineTypeBox)))
                .append(", lwd=").append(format(lineWidth)).append(")\n");

        if (densityRugCheck.isSelected()) {
            command.append("rug(x, col=")
                    .append(rQuote(selected(densityRugColorBox)))
                    .append(")\n");
        }

        command.append("})");
        return command.toString();
    }

    private String densityBandwidthExpression() {

        String method = selected(densityBandwidthBox);

        if ("Custom".equals(method)) {
            return format(parsePositiveDouble(
                    densityCustomBandwidthText.getText(),
                    "Custom bandwidth"
            ));
        }

        if ("SJ-ste".equals(method)) {
            return rQuote("SJ-ste");
        }

        if ("SJ-dpi".equals(method)) {
            return rQuote("SJ-dpi");
        }

        return rQuote(method);
    }

    private String buildQQCommand() {

        double pointSize = parsePositiveDouble(
                qqPointSizeText.getText(), "Point size"
        );

        double lineWidth = parsePositiveDouble(
                qqLineWidthText.getText(), "Reference-line width"
        );

        double[] xRange = parseRange(xRangeText.getText(), "X-axis range");
        double[] yRange = parseRange(yRangeText.getText(), "Y-axis range");

        String firstColumn = selected(qqFirstColumnBox);
        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("x <- suppressWarnings(as.numeric(data[[")
                .append(rQuote(firstColumn)).append("]]))\n")
                .append("x <- x[is.finite(x)]\n")
                .append("if (length(x) < 2) stop(")
                .append(rQuote("The selected Q-Q column must contain at least two numeric values."))
                .append(")\n");

        appendParCommand(command);

        if ("Normal Q-Q plot".equals(selected(qqModeBox))) {
            boolean dataOnX =
                    "Sample data on X-axis".equals(selected(qqDataAxisBox));

            command.append("qqnorm(x")
                    .append(", datax=").append(dataOnX ? "TRUE" : "FALSE")
                    .append(", pch=").append(pointSymbolCode(selected(qqPointSymbolBox)))
                    .append(", cex=").append(format(pointSize))
                    .append(", col=").append(rQuote(selected(qqPointColorBox)))
                    .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                    .append(", xlab=").append(rQuote(axisTitle(
                            xTitleText,
                            dataOnX ? firstColumn : "Theoretical quantiles"
                    )))
                    .append(", ylab=").append(rQuote(axisTitle(
                            yTitleText,
                            dataOnX ? "Theoretical quantiles" : firstColumn
                    )))
                    .append(", cex.axis=").append(fontScale())
                    .append(", cex.lab=").append(fontScale())
                    .append(", cex.main=").append(fontScale())
                    .append(", font.lab=").append(fontCode())
                    .append(", font.main=").append(fontCode())
                    .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                    .append(", col.main=").append(rQuote(selected(fontColorBox)));

            appendRange(command, "xlim", xRange);
            appendRange(command, "ylim", yRange);
            command.append(")\n");

            if (qqLineCheck.isSelected()) {
                double[] probabilities = parseTwoProbabilities(
                        qqProbabilitiesText.getText()
                );

                command.append("qqline(x, datax=")
                        .append(dataOnX ? "TRUE" : "FALSE")
                        .append(", probs=c(")
                        .append(format(probabilities[0])).append(",")
                        .append(format(probabilities[1])).append(")")
                        .append(", col=").append(rQuote(selected(qqLineColorBox)))
                        .append(", lty=").append(lineTypeCode(selected(qqLineTypeBox)))
                        .append(", lwd=").append(format(lineWidth))
                        .append(")\n");
            }

        } else {
            String secondColumn = selected(qqSecondColumnBox);
            command.append("y <- suppressWarnings(as.numeric(data[[")
                    .append(rQuote(secondColumn)).append("]]))\n")
                    .append("y <- y[is.finite(y)]\n")
                    .append("if (length(y) < 2) stop(")
                    .append(rQuote("The second Q-Q column must contain at least two numeric values."))
                    .append(")\n")
                    .append("qqplot(x, y")
                    .append(", pch=").append(pointSymbolCode(selected(qqPointSymbolBox)))
                    .append(", cex=").append(format(pointSize))
                    .append(", col=").append(rQuote(selected(qqPointColorBox)))
                    .append(", main=").append(rQuote(normalizeTitle(mainTitleText.getText())))
                    .append(", xlab=").append(rQuote(axisTitle(xTitleText, firstColumn)))
                    .append(", ylab=").append(rQuote(axisTitle(yTitleText, secondColumn)))
                    .append(", cex.axis=").append(fontScale())
                    .append(", cex.lab=").append(fontScale())
                    .append(", cex.main=").append(fontScale())
                    .append(", font.lab=").append(fontCode())
                    .append(", font.main=").append(fontCode())
                    .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                    .append(", col.main=").append(rQuote(selected(fontColorBox)));

            appendRange(command, "xlim", xRange);
            appendRange(command, "ylim", yRange);
            command.append(")\n");

            if (qqLineCheck.isSelected()) {
                command.append("abline(0, 1, col=")
                        .append(rQuote(selected(qqLineColorBox)))
                        .append(", lty=").append(lineTypeCode(selected(qqLineTypeBox)))
                        .append(", lwd=").append(format(lineWidth)).append(")\n");
            }
        }

        command.append("})");
        return command.toString();
    }

    /*
     * Heatmaps require a complete numeric matrix. Missing values are handled
     * elsewhere in Stattool so plotting never changes or imputes the active
     * data silently.
     */
    private void validateHeatmapCompleteValues() {
        if (heatmapColumnsList == null) {
            return;
        }

        List<String> selectedColumns = heatmapColumnsList.getSelectedValuesList();
        StringBuilder missingColumns = new StringBuilder();

        for (String column : selectedColumns) {
            int count = columnInspector.missingValueCount(column);
            if (count > 0) {
                if (missingColumns.length() > 0) {
                    missingColumns.append(System.lineSeparator());
                }
                missingColumns.append("• ").append(column)
                        .append(": ").append(count).append(" missing value(s)");
            }
        }

        if (missingColumns.length() > 0) {
            throw new IllegalArgumentException(
                    "The heatmap cannot be created because the selected "
                            + "columns contain missing values:\n\n"
                            + missingColumns
                            + "\n\nHandle the missing values first, then create "
                            + "the heatmap again."
            );
        }
    }

    private String buildHeatmapCommand() {

        List<String> selectedColumns =
                heatmapColumnsList.getSelectedValuesList();

        if (selectedColumns.size() < 2) {
            throw new IllegalArgumentException(
                    "Select at least two numeric columns for the heatmap."
            );
        }

        int numberOfColors = parsePositiveInteger(
                heatmapColorNumberText.getText(), "Number of colors"
        );

        if (numberOfColors > 1000) {
            throw new IllegalArgumentException(
                    "Number of heatmap colors must not exceed 1000."
            );
        }

        double rowLabelSize = parsePositiveDouble(
                heatmapRowLabelSizeText.getText(), "Row-label size"
        );

        double columnLabelSize = parsePositiveDouble(
                heatmapColumnLabelSizeText.getText(), "Column-label size"
        );

        int[] margins = parseMargins(heatmapMarginsText.getText());

        StringBuilder columnVector = new StringBuilder("c(");
        for (int i = 0; i < selectedColumns.size(); i++) {
            if (i > 0) {
                columnVector.append(",");
            }
            columnVector.append(rQuote(selectedColumns.get(i)));
        }
        columnVector.append(")");

        String rowLabelColumn = selected(heatmapRowLabelBox);
        boolean hasRowLabels = !"None".equals(rowLabelColumn);

        StringBuilder command = new StringBuilder();
        command.append("local({\n")
                .append("selected_columns <- ").append(columnVector).append("\n")
                .append("mat <- as.matrix(data[, selected_columns, drop=FALSE])\n")
                .append("suppressWarnings(storage.mode(mat) <- 'numeric')\n")
                .append("mat[!is.finite(mat)] <- NA_real_\n");

        if (hasRowLabels) {
            command.append("row_labels <- as.character(data[[")
                    .append(rQuote(rowLabelColumn)).append("]])\n");
        } else {
            command.append("row_labels <- as.character(seq_len(nrow(mat)))\n");
        }

        command.append("if (anyNA(mat)) stop(")
                .append(rQuote(
                        "The selected heatmap columns contain missing or nonnumeric values. Handle them before creating the heatmap."
                ))
                .append(")\n")
                .append("if (nrow(mat) < 2 || ncol(mat) < 2) stop(")
                .append(rQuote("Heatmap requires at least two usable rows and two numeric columns."))
                .append(")\n")
                .append("rownames(mat) <- make.unique(ifelse(is.na(row_labels) | !nzchar(row_labels), as.character(seq_len(nrow(mat))), row_labels))\n");

        if (heatmapTransposeCheck.isSelected()) {
            command.append("mat <- t(mat)\n");
        }

        appendParCommand(command);

        String scale = selected(heatmapScaleBox).toLowerCase();
        String xTitle = axisTitle(xTitleText, "Columns");
        String yTitle = axisTitle(yTitleText, "Rows");

        /*
         * Base R heatmap() installs its own layout and therefore cannot share
         * a normal mfrow split canvas.  The following code keeps the same
         * scaling and hierarchical ordering choices, but draws the matrix
         * with image(), which works correctly inside every canvas panel.
         */
        if ("row".equals(scale)) {
            command.append("row_means <- rowMeans(mat, na.rm=TRUE)\n")
                    .append("row_sd <- apply(mat, 1, sd, na.rm=TRUE)\n")
                    .append("row_sd[!is.finite(row_sd) | row_sd == 0] <- 1\n")
                    .append("mat <- sweep(sweep(mat, 1, row_means, '-'), 1, row_sd, '/')\n");
        } else if ("column".equals(scale)) {
            command.append("column_means <- colMeans(mat, na.rm=TRUE)\n")
                    .append("column_sd <- apply(mat, 2, sd, na.rm=TRUE)\n")
                    .append("column_sd[!is.finite(column_sd) | column_sd == 0] <- 1\n")
                    .append("mat <- sweep(sweep(mat, 2, column_means, '-'), 2, column_sd, '/')\n");
        }

        command.append("row_order <- seq_len(nrow(mat))\n")
                .append("column_order <- seq_len(ncol(mat))\n");

        if (heatmapClusterRowsCheck.isSelected()) {
            command.append("if (nrow(mat) > 1) row_order <- hclust(dist(mat, method=")
                    .append(rQuote(selected(heatmapDistanceBox)))
                    .append("), method=")
                    .append(rQuote(selected(heatmapLinkageBox)))
                    .append(")$order\n");
        }

        if (heatmapClusterColumnsCheck.isSelected()) {
            command.append("if (ncol(mat) > 1) column_order <- hclust(dist(t(mat), method=")
                    .append(rQuote(selected(heatmapDistanceBox)))
                    .append("), method=")
                    .append(rQuote(selected(heatmapLinkageBox)))
                    .append(")$order\n");
        }

        command.append("plot_mat <- mat[row_order, column_order, drop=FALSE]\n")
                .append("palette_values <- ")
                .append(paletteExpression(
                        selected(heatmapPaletteBox),
                        Integer.toString(numberOfColors)
                ))
                .append("\n")
                .append("z_limits <- range(plot_mat, finite=TRUE)\n")
                .append("if (length(z_limits) != 2 || !all(is.finite(z_limits))) stop('Heatmap contains no finite values.')\n")
                .append("if (z_limits[1] == z_limits[2]) z_limits <- z_limits + c(-0.5, 0.5)\n")
                .append("par(mar=c(")
                .append(margins[0]).append(",")
                .append(margins[1]).append(",4,2)+0.1)\n")
                .append("image(x=seq_len(ncol(plot_mat)), y=seq_len(nrow(plot_mat)), ")
                .append("z=t(plot_mat[nrow(plot_mat):1, , drop=FALSE]), ")
                .append("col=palette_values, axes=FALSE, xlab=")
                .append(rQuote(xTitle))
                .append(", ylab=")
                .append(rQuote(yTitle))
                .append(", main=")
                .append(rQuote(normalizeTitle(mainTitleText.getText())))
                .append(", zlim=z_limits, cex.lab=").append(fontScale())
                .append(", cex.main=").append(fontScale())
                .append(", col.lab=").append(rQuote(selected(fontColorBox)))
                .append(", col.main=").append(rQuote(selected(fontColorBox)))
                .append(")\n");

        if (heatmapColumnLabelsCheck.isSelected()) {
            command.append("axis(1, at=seq_len(ncol(plot_mat)), labels=colnames(plot_mat), las=2, cex.axis=")
                    .append(format(columnLabelSize)).append(")\n");
        } else {
            command.append("axis(1, labels=FALSE, tick=FALSE)\n");
        }

        if (heatmapRowLabelsCheck.isSelected()) {
            command.append("axis(2, at=seq_len(nrow(plot_mat)), labels=rev(rownames(plot_mat)), las=2, cex.axis=")
                    .append(format(rowLabelSize)).append(")\n");
        } else {
            command.append("axis(2, labels=FALSE, tick=FALSE)\n");
        }

        command.append("box()\n");

        command.append("})");
        return command.toString();
    }

    private void renderPlotAsync(
            int rows,
            int columns,
            List<String> commands
    ) {

        boolean curveEnabled = addCurveButton.isEnabled();
        plotButton.setEnabled(false);
        addCurveButton.setEnabled(false);

        SwingWorker<Path, Void> worker = new SwingWorker<Path, Void>() {
            @Override
            protected Path doInBackground() throws Exception {
                return createPlotImage(rows, columns, commands);
            }

            @Override
            protected void done() {
                plotButton.setEnabled(true);
                addCurveButton.setEnabled(curveEnabled);

                try {
                    displayImage(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Plot generation was interrupted.");
                } catch (ExecutionException exception) {
                    Throwable cause = exception.getCause();
                    showError(
                            cause == null
                                    ? exception.getMessage()
                                    : cause.getMessage()
                    );
                } catch (IOException exception) {
                    showError(exception.getMessage());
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
                    "Temporary table not found: " + dataFile.toAbsolutePath()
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
                .append("na.strings=c('', 'NA', 'N/A', 'NaN', 'null', 'NULL'))\n")
                .append("draw_stattool_plot <- function() {\n")
                .append("par(mfrow=c(").append(rows).append(",")
                .append(columns).append("), bg='white', fg='grey20', col.axis='grey20', col.lab='grey20')\n");

        for (String command : commands) {
            script.append(command).append("\n");
        }

        script.append("invisible(NULL)\n")
                .append("}\n")
                .append("plot_error <- tryCatch({\n")
                .append("png(filename=")
                .append(rQuote(toRPath(imageFile)))
                .append(", width=").append(width)
                .append(", height=").append(height)
                .append(", res=110, bg='white')\n")
                .append("draw_stattool_plot()\n")
                .append("dev.off()\n")
                .append("pdf(file=")
                .append(rQuote(toRPath(pdfFile)))
                .append(", width=").append(format(pdfWidth))
                .append(", height=").append(format(pdfHeight))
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
        StringBuilder output = new StringBuilder();

        Thread readerThread = new Thread(() -> {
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
                    if (output.length() > 0) {
                        output.append(System.lineSeparator());
                    }
                    output.append(line);
                }
            } catch (IOException exception) {
                if (output.length() > 0) {
                    output.append(System.lineSeparator());
                }
                output.append("Could not read R output: ")
                        .append(exception.getMessage());
            }
        }, "stattool-advanced-plot-output");

        readerThread.setDaemon(true);
        readerThread.start();

        boolean finished = process.waitFor(90, TimeUnit.SECONDS);

        if (!finished) {
            process.destroyForcibly();
            readerThread.join(2000);
            throw new IOException(
                    "R plot generation timed out after 90 seconds."
            );
        }

        readerThread.join(2000);

        if (process.exitValue() != 0) {
            String message = output.toString().trim();
            if (message.isEmpty()) {
                message = "Rscript exited with code " + process.exitValue() + ".";
            }
            throw new IOException(message);
        }

        if (!Files.isRegularFile(imageFile)) {
            throw new IOException(
                    "R finished without creating a plot image."
            );
        }

        return imageFile;
    }

    private void displayImage(Path path) throws IOException {

        BufferedImage image = ImageIO.read(path.toFile());

        if (image == null) {
            throw new IOException("The generated plot image could not be read.");
        }

        PlotResultDialog.show(
                frame,
                "Stattool " + plotType + " — "
                        + runningPlotNumber + " of "
                        + Math.max(1, activeRows * activeColumns),
                image,
                imageFile,
                pdfFile,
                scriptFile,
                currentParameterSummary()
        );
    }

    /*
     * Calculates the preferred size of one panel. PlotCanvasSession keeps the
     * largest panel size already used, so adding another plot type cannot make
     * a long-label bar plot or heatmap smaller on the next redraw.
     */
    private int[] calculatePanelSize() {
        int width = 650;
        int height = 500;

        if ("Bar plot".equals(plotType) && barCategoryBox != null) {
            String category = selected(barCategoryBox);
            int categories = Math.max(
                    1,
                    columnInspector.uniqueValueCount(category)
            );
            int longest = Math.max(
                    1,
                    columnInspector.maximumValueLength(category)
            );

            if (barHorizontalButton.isSelected()) {
                height = Math.max(
                        height,
                        Math.min(3000, 260 + categories * 48)
                );
                width = Math.max(width, Math.min(3000, 900 + longest * 10));
            } else {
                width = Math.max(
                        width,
                        Math.min(3000, 500 + categories * 100)
                );
                height = Math.max(
                        height,
                        650 + Math.min(700, longest * 12)
                );
            }
        } else if ("Pie Chart".equals(plotType) && pieCategoryBox != null) {
            int categories = Math.max(
                    1,
                    columnInspector.uniqueValueCount(selected(pieCategoryBox))
            );
            width = Math.max(width, Math.min(2600, 800 + categories * 45));
            height = Math.max(height, 650);
        } else if ("Box plot".equals(plotType) && boxColumnsList != null) {
            int groups = "Multiple numeric columns".equals(selected(boxModeBox))
                    ? Math.max(1, boxColumnsList.getSelectedIndices().length)
                    : Math.max(
                            1,
                            columnInspector.uniqueValueCount(selected(boxGroupBox))
                    );
            width = Math.max(width, Math.min(3000, 700 + groups * 110));
            height = Math.max(height, 650);
        } else if ("Mean comparison with error bars".equals(plotType)) {
            width = Math.max(width, 850);
            height = Math.max(height, 650);
        } else if ("Heatmap".equals(plotType) && heatmapColumnsList != null) {
            int selectedColumnCount = Math.max(
                    2,
                    heatmapColumnsList.getSelectedIndices().length
            );
            width = Math.max(
                    width,
                    Math.min(3000, 700 + selectedColumnCount * 85)
            );
            height = Math.max(
                    height,
                    Math.min(3000, 500 + columnInspector.getRowCount() * 12)
            );
        }

        return new int[]{width, height};
    }

    private String currentParameterSummary() {
        StringBuilder summary = new StringBuilder();
        summary.append("Plot type: ").append(plotType).append(System.lineSeparator());
        summary.append("Canvas: ")
                .append(selected(splitRowsBox)).append(" row(s) × ")
                .append(selected(splitColumnsBox)).append(" column(s)")
                .append(System.lineSeparator());
        summary.append("Rows in active table: ")
                .append(columnInspector.getRowCount())
                .append(System.lineSeparator());

        if ("Bar plot".equals(plotType)) {
            summary.append("Category column: ").append(selected(barCategoryBox)).append(System.lineSeparator());
            summary.append("Value column: ").append(barValueBox.isEnabled() ? selected(barValueBox) : "Counts").append(System.lineSeparator());
            summary.append("Label fitting: ").append(selected(barLabelFitBox)).append(System.lineSeparator());
            summary.append("Number of categories: ")
                    .append(columnInspector.uniqueValueCount(selected(barCategoryBox)))
                    .append(System.lineSeparator());
        } else if ("Pie Chart".equals(plotType)) {
            summary.append("Category column: ").append(selected(pieCategoryBox)).append(System.lineSeparator());
            summary.append("Number of slices before filtering: ")
                    .append(columnInspector.uniqueValueCount(selected(pieCategoryBox)))
                    .append(System.lineSeparator());
        } else if ("Box plot".equals(plotType)) {
            summary.append("Data mode: ").append(selected(boxModeBox)).append(System.lineSeparator());
            summary.append("Displayed statistics: Min, Q1, Median, Mean, Q3, Max and SD; mean +/- SD is overlaid")
                    .append(System.lineSeparator());
        } else if ("Density plot".equals(plotType)) {
            summary.append("Numeric column: ").append(selected(densityColumnBox)).append(System.lineSeparator());
            summary.append("Usable numeric values: ")
                    .append(columnInspector.numericValueCount(selected(densityColumnBox)))
                    .append(System.lineSeparator());
            summary.append("Bandwidth method: ").append(selected(densityBandwidthBox)).append(System.lineSeparator());
        } else if ("Q-Q plot".equals(plotType)) {
            summary.append("Mode: ").append(selected(qqModeBox)).append(System.lineSeparator());
            summary.append("First column: ").append(selected(qqFirstColumnBox)).append(System.lineSeparator());
            summary.append("Usable numeric values: ")
                    .append(columnInspector.numericValueCount(selected(qqFirstColumnBox)))
                    .append(System.lineSeparator());
        } else if ("Mean comparison with error bars".equals(plotType)) {
            summary.append("First numeric column: ").append(selected(meanFirstColumnBox)).append(System.lineSeparator());
            summary.append("Second numeric column: ").append(selected(meanSecondColumnBox)).append(System.lineSeparator());
            summary.append("First-column n: ").append(columnInspector.numericValueCount(selected(meanFirstColumnBox))).append(System.lineSeparator());
            summary.append("Second-column n: ").append(columnInspector.numericValueCount(selected(meanSecondColumnBox))).append(System.lineSeparator());
            summary.append("Error bars: ").append(selected(meanErrorTypeBox)).append(System.lineSeparator());
            summary.append("Missing values: omitted independently; no imputation").append(System.lineSeparator());
        } else if ("Heatmap".equals(plotType)) {
            summary.append("Selected numeric columns: ")
                    .append(heatmapColumnsList.getSelectedIndices().length)
                    .append(System.lineSeparator());
            summary.append("Scale: ").append(selected(heatmapScaleBox)).append(System.lineSeparator());
            summary.append("Missing values: complete selected columns required")
                    .append(System.lineSeparator());
        }

        summary.append("Temporary data: ")
                .append(dataFile.toAbsolutePath().normalize())
                .append(System.lineSeparator());
        summary.append("R script: ")
                .append(scriptFile.toAbsolutePath().normalize());
        return summary.toString();
    }

    private void appendParCommand(StringBuilder command) {
        command.append("par(family=")
                .append(rQuote(selected(fontFamilyBox)))
                .append(", bg='white', fg='grey20', col.axis='grey20', col.lab='grey20')\n");
    }

    private String summaryFunction(String name) {
        if ("Sum".equals(name)) {
            return "sum";
        }
        if ("Mean".equals(name)) {
            return "mean";
        }
        if ("Median".equals(name)) {
            return "median";
        }
        if ("Minimum".equals(name)) {
            return "min";
        }
        if ("Maximum".equals(name)) {
            return "max";
        }
        return "function(x, ...) length(x)";
    }

    private String paletteExpression(String name, String sizeExpression) {
        if ("Heat".equals(name)) {
            return "heat.colors(" + sizeExpression + ")";
        }
        if ("Terrain".equals(name)) {
            return "terrain.colors(" + sizeExpression + ")";
        }
        if ("Topographic".equals(name)) {
            return "topo.colors(" + sizeExpression + ")";
        }
        if ("Rainbow".equals(name)) {
            return "rainbow(" + sizeExpression + ")";
        }
        if ("Blue-white-red".equals(name)) {
            return "colorRampPalette(c('blue','white','red'))(" + sizeExpression + ")";
        }
        if ("Green-black-red".equals(name)) {
            return "colorRampPalette(c('green','black','red'))(" + sizeExpression + ")";
        }
        if ("Cyan-magenta".equals(name)) {
            return "colorRampPalette(c('cyan','magenta'))(" + sizeExpression + ")";
        }
        return "grDevices::hcl.colors(" + sizeExpression + ", 'Set 2')";
    }

    private String colorOrNA(String color) {
        return "None".equals(color) ? "NA" : rQuote(color);
    }

    private String axisTitle(JTextField field, String defaultValue) {
        String value = field.getText();
        if (value == null || value.trim().isEmpty()
                || "default".equalsIgnoreCase(value.trim())) {
            return defaultValue;
        }
        return value.trim();
    }

    private String normalizeTitle(String value) {
        return value == null ? "" : value.trim();
    }

    private String fontScale() {
        double points = parsePositiveDouble(
                selected(fontSizeBox), "Font size"
        );
        return format(points / 12.0);
    }

    private int fontCode() {
        String value = selected(fontTypeBox);
        if ("Italic".equals(value)) {
            return 3;
        }
        if ("Bold".equals(value)) {
            return 2;
        }
        return 1;
    }

    private String optionalNumber(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()
                || "auto".equalsIgnoreCase(value.trim())) {
            return null;
        }
        return format(parseFiniteDouble(value, fieldName));
    }

    private double[] parseRange(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()
                || "auto".equalsIgnoreCase(value.trim())
                || "min,max".equalsIgnoreCase(value.trim())) {
            return null;
        }

        String[] parts = value.split(",");
        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    fieldName + " must contain two numbers separated by a comma."
            );
        }

        double minimum = parseFiniteDouble(parts[0], fieldName + " minimum");
        double maximum = parseFiniteDouble(parts[1], fieldName + " maximum");

        if (minimum >= maximum) {
            throw new IllegalArgumentException(
                    fieldName + " minimum must be less than its maximum."
            );
        }

        return new double[]{minimum, maximum};
    }

    private void validatePositiveRange(
            double[] range,
            String fieldName
    ) {
        if (range != null && (range[0] <= 0.0 || range[1] <= 0.0)) {
            throw new IllegalArgumentException(
                    fieldName
                            + " must contain positive values for a logarithmic axis."
            );
        }
    }

    private void appendRange(
            StringBuilder command,
            String argumentName,
            double[] range
    ) {
        if (range != null) {
            command.append(", ").append(argumentName)
                    .append("=c(").append(format(range[0]))
                    .append(",").append(format(range[1])).append(")");
        }
    }

    private double[] parseTwoProbabilities(String value) {
        String[] parts = value == null ? new String[0] : value.split(",");

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "Reference quantiles must contain two probabilities separated by a comma."
            );
        }

        double first = parseUnitInterval(parts[0], "First reference quantile");
        double second = parseUnitInterval(parts[1], "Second reference quantile");

        if (first <= 0 || second >= 1 || first >= second) {
            throw new IllegalArgumentException(
                    "Reference quantiles must satisfy 0 < first < second < 1."
            );
        }

        return new double[]{first, second};
    }

    private int[] parseMargins(String value) {
        String[] parts = value == null ? new String[0] : value.split(",");

        if (parts.length != 2) {
            throw new IllegalArgumentException(
                    "Heatmap margins must contain two positive whole numbers separated by a comma."
            );
        }

        return new int[]{
                parsePositiveInteger(parts[0], "Column-label margin"),
                parsePositiveInteger(parts[1], "Row-label margin")
        };
    }

    private double parseFiniteDouble(String value, String fieldName) {
        try {
            double result = Double.parseDouble(value.trim());
            if (!Double.isFinite(result)) {
                throw new NumberFormatException();
            }
            return result;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be a valid number."
            );
        }
    }

    private double parsePositiveDouble(String value, String fieldName) {
        double result = parseFiniteDouble(value, fieldName);
        if (result <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be greater than zero."
            );
        }
        return result;
    }

    private double parseNonNegativeDouble(String value, String fieldName) {
        double result = parseFiniteDouble(value, fieldName);
        if (result < 0) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be negative."
            );
        }
        return result;
    }

    private int parsePositiveInteger(String value, String fieldName) {
        try {
            int result = Integer.parseInt(value.trim());
            if (result <= 0) {
                throw new NumberFormatException();
            }
            return result;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive whole number."
            );
        }
    }

    private int parseNonNegativeInteger(String value, String fieldName) {
        try {
            int result = Integer.parseInt(value.trim());
            if (result < 0) {
                throw new NumberFormatException();
            }
            return result;
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    fieldName + " must be a non-negative whole number."
            );
        }
    }

    private double parseUnitInterval(String value, String fieldName) {
        double result = parseFiniteDouble(value, fieldName);
        if (result < 0 || result > 1) {
            throw new IllegalArgumentException(
                    fieldName + " must be between 0 and 1."
            );
        }
        return result;
    }

    private String selected(JComboBox<String> box) {
        Object value = box.getSelectedItem();
        return value == null ? "" : value.toString();
    }

    private String rQuote(String value) {
        String safe = value == null ? "" : value;
        safe = safe.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
        return "\"" + safe + "\"";
    }

    private String toRPath(Path path) {
        return path.toAbsolutePath().normalize().toString()
                .replace('\\', '/');
    }

    private String format(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }

    private int lineTypeCode(String lineType) {
        String[] names = lineTypeNames();
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(lineType)) {
                return i + 1;
            }
        }
        return 1;
    }

    private int pointSymbolCode(String symbol) {
        String[] names = pointSymbolNames();
        int[] codes = {
                1, 0, 2, 3, 4, 5, 6, 7, 8, 9, 10,
                11, 12, 13, 14, 15, 16, 17, 18, 19, 20
        };

        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(symbol)) {
                return codes[i];
            }
        }
        return 1;
    }

    private void showWarning(String message) {
        JOptionPane.showMessageDialog(
                frame,
                message,
                "Invalid plot settings",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                frame,
                message == null || message.trim().isEmpty()
                        ? "The plot could not be generated."
                        : message,
                "Plot error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setFont(LABEL_FONT);
        label.setPreferredSize(new Dimension(165, 24));
        String helpKey = text.endsWith(" *")
                ? text.substring(0, text.length() - 2)
                : text;
        String help = ParameterHelp.text(helpKey);
        label.setToolTipText(help);
        label.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                parameterHelpArea.setText(text + ": " + help);
            }
        });
        return label;
    }

    /* Creates a standard label for a compulsory user selection. */
    private JLabel requiredLabel(String text) {
        JLabel label = label(text + " *");
        label.setForeground(new Color(120, 0, 0));
        return label;
    }

    private JComboBox<String> combo(String[] values) {
        JComboBox<String> box = new JComboBox<String>(values);
        styleControl(box);
        return box;
    }

    private JTextField text(String value, int columns) {
        JTextField field = new JTextField(value, columns);
        field.setFont(LABEL_FONT);
        field.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        field.setPreferredSize(new Dimension(230, 26));
        return field;
    }

    private JRadioButton radio(String text, boolean selected) {
        JRadioButton button = new JRadioButton(text, selected);
        button.setFont(CONTROL_FONT);
        return button;
    }

    private JCheckBox check(String text, boolean selected) {
        JCheckBox box = new JCheckBox(text, selected);
        box.setFont(CONTROL_FONT);
        String helpKey = text.endsWith(" *")
                ? text.substring(0, text.length() - 2)
                : text;
        String help = ParameterHelp.text(helpKey);
        box.setToolTipText(help);
        box.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent event) {
                parameterHelpArea.setText(text + ": " + help);
            }
        });
        return box;
    }

    private JList<String> list(String[] values) {
        JList<String> list = new JList<String>(values);
        list.setSelectionMode(
                ListSelectionModel.MULTIPLE_INTERVAL_SELECTION
        );
        list.setFont(CONTROL_FONT);
        list.setSelectionModel(new DefaultListSelectionModel());
        return list;
    }

    private void styleControl(JComboBox<String> box) {
        box.setFont(CONTROL_FONT);
        box.setPrototypeDisplayValue("XXXXXXXXXXXXXXXXXXXXXXXX");
        box.setPreferredSize(new Dimension(250, 27));
    }

    private void addWideComponent(java.awt.Component component, int row) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        panel.add(component, gbc);
    }

    private void addPair(
            java.awt.Component firstLabel,
            java.awt.Component firstControl,
            java.awt.Component secondLabel,
            java.awt.Component secondControl,
            int row
    ) {
        gbc.gridy = row;
        gbc.gridwidth = 1;
        gbc.weightx = 0.0;

        gbc.gridx = 0;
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

    /*
     * The label and its control carry the same explanation so users can
     * discover parameter help by pointing at either component.
     */
    private void copyHelpToControl(Component labelComponent, Component control) {
        if (!(labelComponent instanceof JLabel)
                || !(control instanceof javax.swing.JComponent)) {
            return;
        }

        String help = ((JLabel) labelComponent).getToolTipText();
        if (help != null && !help.trim().isEmpty()) {
            ((javax.swing.JComponent) control).setToolTipText(help);
        }
    }

    private void addAdvancedPair(
            Component firstLabel,
            Component firstControl,
            Component secondLabel,
            Component secondControl,
            int row
    ) {
        addPair(firstLabel, firstControl, secondLabel, secondControl, row);
        registerAdvanced(
                firstLabel,
                firstControl,
                secondLabel,
                secondControl
        );
    }

    private void registerAdvanced(Component... components) {
        for (Component component : components) {
            if (component != null && !advancedComponents.contains(component)) {
                advancedComponents.add(component);
            }
        }
    }

    private static String defaultPlotTitle(String type) {
        if ("Pie Chart".equals(type)) {
            return "Pie chart";
        }
        return type == null || type.trim().isEmpty()
                ? "Stattool plot"
                : type;
    }

    private static String[] colorNames() {
        return new String[]{
                "steelblue4", "steelblue3", "skyblue2", "firebrick3",
                "darkgreen", "orange3", "purple3", "grey20", "grey30",
                "grey40", "grey70", "white", "black", "blue", "red",
                "green", "orange", "purple", "brown", "grey", "cyan",
                "magenta", "yellow"
        };
    }

    private static String[] paletteNames() {
        return new String[]{
                "Set 2", "Heat", "Terrain", "Topographic", "Rainbow",
                "Blue-white-red", "Green-black-red", "Cyan-magenta"
        };
    }

    private static String[] legendPositions() {
        return new String[]{
                "topright", "topleft", "bottomright", "bottomleft", "top", "bottom"
        };
    }

    private static String[] lineTypeNames() {
        return new String[]{
                "solid", "dashed", "dotted", "dotdash", "longdash", "twodash"
        };
    }

    private static String[] pointSymbolNames() {
        return new String[]{
                "circle", "square", "triangle point up", "plus", "cross",
                "diamond", "triangle point down", "square cross", "star",
                "diamond plus", "circle plus", "triangles up and down",
                "square plus", "circle cross", "square and triangle down",
                "filled square", "filled circle", "filled triangle point-up",
                "filled diamond", "solid circle", "bullet"
        };
    }

    private static String[] withNone(String[] values) {
        String[] result = new String[values.length + 1];
        result[0] = "None";
        System.arraycopy(values, 0, result, 1, values.length);
        return result;
    }
}
