package plotter;

/* Opens the heatmap parameter panel. */
public class addHeatmapComponents {
    public addHeatmapComponents(String[] colnames) {
        new AdvancedPlotDialog("Heatmap", colnames);
    }
}
