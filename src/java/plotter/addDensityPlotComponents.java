package plotter;

/* Opens the density-plot parameter panel. */
public class addDensityPlotComponents {
    public addDensityPlotComponents(String[] colnames) {
        new AdvancedPlotDialog("Density plot", colnames);
    }
}
