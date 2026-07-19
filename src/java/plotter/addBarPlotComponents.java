package plotter;

/* Opens the bar-plot parameter panel. */
public class addBarPlotComponents {
    public addBarPlotComponents(String[] colnames) {
        new AdvancedPlotDialog("Bar plot", colnames);
    }
}
