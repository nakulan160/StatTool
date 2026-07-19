package plotter;

/* Opens the Q-Q-plot parameter panel. */
public class addQQPlotComponents {
    public addQQPlotComponents(String[] colnames) {
        new AdvancedPlotDialog("Q-Q plot", colnames);
    }
}
