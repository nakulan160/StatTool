package plotter;

/* Opens the box-plot parameter panel. */
public class addBoxPlotComponents {
    public addBoxPlotComponents(String[] colnames) {
        new AdvancedPlotDialog("Box plot", colnames);
    }
}
