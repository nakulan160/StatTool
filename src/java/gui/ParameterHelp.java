package gui;

import java.util.LinkedHashMap;
import java.util.Map;

/*
 * Central help text for plot and statistical-test parameters.
 *
 * Keeping these explanations in one place makes every dialog use the same
 * wording and avoids changing the statistical or plotting calculations.
 */
public final class ParameterHelp {

    private static final Map<String, String> HELP =
            new LinkedHashMap<String, String>();

    static {
        add("Split canvas rows", "Number of plot rows on one output page. Keep 1 for a single plot.");
        add("Split canvas columns", "Number of plot columns on one output page. Keep 1 for a single plot.");
        add("Data mode", "Choose whether categories are counted or a numeric value is summarized for each category.");
        add("Category column", "Text or coded values that define the bars or pie slices.");
        add("Numeric value column", "Numeric measurements summarized inside each category. It is not needed when counting categories.");
        add("Optional grouping column", "Creates stacked or side-by-side bars for a second category variable.");
        add("Summary function", "Function applied to numeric values within each category, such as mean, sum or median.");
        add("Category order", "Controls the order in which categories are drawn.");
        add("Bar width", "Relative bar width. The recommended value is 1.");
        add("Space between bars", "Gap between bars. The recommended value is 0.2.");
        add("Legend position", "Location of the legend inside the plot.");
        add("Shading density", "Number of hatch lines. Larger values create denser shading.");
        add("Shading angle", "Angle of the hatch lines in degrees.");
        add("Histogram scale", "Frequency shows the number of observations in each bin. Density plot rescales the histogram bars so their total area is approximately 1. This is still a histogram; use the separate Density plot option for a smooth density curve.");
        add("Interval closure", "Right closed uses intervals like (a,b], so the right endpoint is included. Left closed uses intervals like [a,b), so the left endpoint is included.");
        add("Number of bins", "Number of intervals used to group the numeric data. More bins show finer detail; fewer bins give a smoother summary. Start with 10 to 30.");
        add("Numeric-axis scale", "Use logarithmic scale only when all plotted numeric values are positive.");
        add("Label fitting", "Automatic fitting prevents long category names from being hidden or clipped.");
        add("Characters per line", "Maximum characters before a long category label is wrapped to another line.");
        add("Category-label size", "Text-size multiplier for category names. Automatic is recommended.");
        add("Slice order", "Controls the order in which pie slices are drawn.");
        add("Slice labels", "Chooses whether category, value and percentage are printed on each slice.");
        add("Percentage decimal places", "Number of digits shown after the decimal point in percentages.");
        add("Starting angle", "Rotation of the first pie slice in degrees.");
        add("Radius", "Relative pie size. Values must be greater than 0 and at most 1.");
        add("Polygon edges", "Number of line segments used to draw the pie circle. The default 200 is smooth.");
        add("Data mode", "Select the form in which the input data should be interpreted.");
        add("Whisker range", "Box-plot whiskers extend 1.5 interquartile ranges by default. The lower and upper box edges are Q1 and Q3, while the thick internal line is the median (Q2). Use 0 for minimum-to-maximum whiskers.");
        add("Box width", "Relative width of the boxes.");
        add("Outlier size", "Size multiplier for outlier symbols.");
        add("Kernel", "Shape used to smooth a density curve. Gaussian is recommended for most data.");
        add("Bandwidth method", "Controls density smoothness. nrd0 is the recommended automatic method.");
        add("Custom bandwidth", "Positive bandwidth used only when the bandwidth method is Custom.");
        add("Bandwidth adjustment", "Multiplies the bandwidth. Values below 1 show more detail; values above 1 produce a smoother curve.");
        add("Evaluation points", "Number of positions used to draw the density curve. 512 is normally sufficient.");
        add("From", "Optional lower limit for density calculation. Use auto for the recommended range.");
        add("To", "Optional upper limit for density calculation. Use auto for the recommended range.");
        add("Tail cut", "Extends the density curve beyond the data range by this many bandwidths. The default is 3.");
        add("Fill alpha", "Transparency of the density fill: 0 is invisible and 1 is fully opaque.");
        add("Q-Q plot mode", "Normal Q-Q checks normality; two-sample Q-Q compares the distributions of two samples.");
        add("Reference quantiles", "Two probabilities used to fit the normal Q-Q reference line. 0.25,0.75 is recommended.");
        add("Normal Q-Q data axis", "Choose whether sample values appear on the X or Y axis.");
        add("Missing values", "Heatmap columns must be complete. Handle missing values before plotting; the heatmap does not remove or replace data automatically.");
        add("Numeric columns", "Numeric values can be left unchanged, removed row-wise, or explicitly replaced in Filter > Missing Values.");
        add("Categorical columns", "Categorical missing values can be left unchanged, removed, replaced by the mode, or assigned a separate Missing category.");
        add("Scale", "None keeps original units. Row or Column scaling standardizes values before drawing the heatmap.");
        add("Distance method", "Rule used to measure similarity during hierarchical clustering. Euclidean is the common default.");
        add("Linkage method", "Rule used to join clusters. Complete or Ward.D2 are common choices.");
        add("Number of colors", "Number of shades in the heatmap palette. 100 is normally sufficient.");
        add("Margins: columns,rows", "Extra plot margin for long heatmap labels. Increase the relevant value if labels are clipped.");
        add("X-axis range", "Enter Auto for limits calculated from the data, or enter two numbers separated by a comma, for example 0,100. On a logarithmic axis both limits must be positive.");
        add("Y-axis range", "Enter Auto for limits calculated from the data, or enter two numbers separated by a comma, for example 0,100. On a logarithmic axis both limits must be positive.");
        add("Alternative hypothesis", "Two-sided tests any difference. Less and Greater test a specified direction.");
        add("Confidence level", "Width of the confidence interval. 0.95 means a 95% confidence interval.");
        add("Exact p-value", "Automatic lets R choose. TRUE requests an exact calculation and FALSE uses an approximation.");
        add("Kolmogorov-Smirnov test", "Compares the complete numeric values in two columns. H0 states that both samples come from the same continuous distribution.");
        add("Pooled-variance t-test", "Independent two-sample t-test that assumes equal population variances. Use Welch's test when equal variance is doubtful.");
        add("Continuity correction", "Small correction used by approximate rank and chi-square tests.");
        add("Null location difference", "Difference assumed under the null hypothesis. Usually keep 0.");
        add("Null mean difference", "Mean difference assumed under the t-test null hypothesis. Keep 0 when testing whether the two means are equal.");
        add("Simulation replicates", "Number of Monte Carlo repetitions. Use at least 10000 for a stable final chi-square result.");
        add("R workspace", "Memory available to Fisher's exact algorithm. Increase only if R reports insufficient workspace.");
        add("Include intercept", "Includes the regression constant. Keep selected unless the model must scientifically pass through zero.");
        add("Hypothesized mean", "Mean value assumed by the one-sample t-test under the null hypothesis.");
        add("Required field", "Fields marked with an asterisk must be selected before the plot or test can run.");
        add("Numeric column", "Choose a column containing measurements that can be converted to numbers.");
        add("Numeric columns", "Select one or more numeric measurement columns. Use Ctrl or Shift for multiple selection.");
        add("Selected numeric columns", "Select at least two numeric columns for the heatmap.");
        add("First numeric column", "First numeric variable or sample used by the selected analysis.");
        add("Second numeric column", "Second numeric variable or sample used by the selected analysis.");
        add("Error bars", "Choose standard deviation, standard error, or a 95% confidence interval around each sample mean.");
        add("First bar color", "Fill color used for the first sample mean.");
        add("Second bar color", "Fill color used for the second sample mean.");
        add("Error-bar color", "Color used for the vertical or horizontal error bars.");
        add("Error-bar width", "Line width used for the error bars. The recommended value is 1.5.");
        add("First paired column", "First measurement in each matched pair, such as before treatment.");
        add("Second paired column", "Second measurement in each matched pair, such as after treatment.");
        add("First sample column", "Numeric values for the first independent sample.");
        add("Second sample column", "Numeric values for the second independent sample.");
        add("Numeric response column", "Numeric outcome being compared between groups or predicted by regression.");
        add("Numeric predictor column", "Numeric explanatory variable used to predict the response.");
        add("Predictor columns", "Select one or more numeric explanatory variables. Do not select the response column.");
        add("Grouping column", "Categorical variable that divides the numeric response into groups.");
        add("First categorical column", "First categorical variable used to form the contingency table.");
        add("Second categorical column", "Second categorical variable used to form the contingency table.");
        add("Optional row-label column", "Identifier column used as heatmap row names, such as gene or sample ID.");
        add("Point symbol", "Shape used to draw each observation.");
        add("Point size", "Size multiplier for plotted points. The recommended value is 1.");
        add("Point color", "Color used for plotted points.");
        add("Line type", "Pattern used for a line, such as solid, dashed or dotted.");
        add("Line width", "Thickness of a line. The recommended value is 1.");
        add("Line color", "Color used for the plotted line.");
        add("Reference-line color", "Color used for the Q-Q reference line.");
        add("Reference-line type", "Pattern used for the Q-Q reference line.");
        add("Reference-line width", "Thickness of the Q-Q reference line.");
        add("Color palette", "Set of colors assigned automatically to categories or heatmap values.");
        add("Fill palette", "Set of colors used inside boxes.");
        add("Fill color", "Color used to fill the plotted area.");
        add("Border color", "Color used for outlines. Choose None where available to remove outlines.");
        add("Border line type", "Pattern used for the border line.");
        add("Outlier symbol", "Shape used for observations beyond the box-plot whiskers.");
        add("Outlier color", "Color used for box-plot outlier points.");
        add("Rug color", "Color used for small rug marks showing original data positions.");
        add("Font family", "Typeface used for titles and axis labels.");
        add("Font size", "Text-size setting. Keep 12 for a standard plot unless labels require adjustment.");
        add("Font type", "Normal, italic or bold title and axis-label text.");
        add("Font color", "Color used for title and axis-label text.");
        add("Main title", "Text printed above the plot.");
        add("X-axis title", "Text printed below the horizontal axis. Use default to use the selected variable name.");
        add("Y-axis title", "Text printed beside the vertical axis. Use default to use the selected variable name.");
        add("Row-label size", "Text-size multiplier for heatmap row labels.");
        add("Column-label size", "Text-size multiplier for heatmap column labels.");
        add("Show category names", "Displays category names along the bar axis.");
        add("Show values on bars", "Prints the plotted numeric value beside or above each bar.");
        add("Show mean values", "Prints each calculated mean beside or above its bar.");
        add("Show legend", "Displays the category or group color key.");
        add("Shading", "Uses hatch lines instead of only solid color.");
        add("Notched boxes", "Adds approximate confidence notches around box-plot medians.");
        add("Variable widths", "Makes box widths proportional to the square root of group size.");
        add("Show outliers", "Displays observations beyond the whiskers; clearing this does not remove them from calculations.");
        add("Fill under curve", "Fills the area below the density curve.");
        add("Show rug marks", "Draws small marks showing the positions of original observations.");
        add("Show reference line", "Displays the expected straight-line reference on a Q-Q plot.");
        add("Transpose matrix", "Swaps heatmap rows and columns before scaling and clustering.");
        add("Cluster rows", "Reorders heatmap rows using hierarchical clustering.");
        add("Cluster columns", "Reorders heatmap columns using hierarchical clustering.");
        add("Show row labels", "Displays heatmap row names. Hide them for very large matrices.");
        add("Show column labels", "Displays heatmap column names.");
        add("Return confidence interval", "Requests a confidence interval when the selected R test supports it.");
        add("Simulate p-value", "Uses Monte Carlo simulation. Recommended for sparse chi-square tables with small expected counts.");
        add("Yates continuity correction", "Applies the continuity correction, mainly for a 2 by 2 chi-square table.");
    }

    private ParameterHelp() {
    }

    public static String text(String parameterName) {
        if (parameterName == null) {
            return "Select a parameter to see its explanation.";
        }

        String help = HELP.get(parameterName);
        return help == null
                ? "Choose the value that matches the design of your data. Recommended defaults are already selected."
                : help;
    }

    private static void add(String name, String text) {
        HELP.put(name, text);
    }
}
