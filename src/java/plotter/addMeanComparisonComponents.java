package plotter;

/* Opens the two-mean comparison plot with error bars. */
public class addMeanComparisonComponents {
    public addMeanComparisonComponents(String[] colnames) {
        new AdvancedPlotDialog("Mean comparison with error bars", colnames);
    }
}
