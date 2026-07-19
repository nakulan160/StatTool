package plotter;

import java.util.ArrayList;
import java.util.List;

/*
 * Stores one shared split-canvas session for every plot window.
 *
 * The original XY/histogram window and the additional plot dialogs create
 * their R commands in separate classes. Keeping the commands here allows a
 * user to place different plot types on the same 2 x 2 (or other) canvas.
 * Only generated plot commands are stored; no table data is modified.
 */
final class PlotCanvasSession {

    private static final ArrayList<String> COMMANDS =
            new ArrayList<String>();

    private static final int DEFAULT_PANEL_WIDTH = 650;
    private static final int DEFAULT_PANEL_HEIGHT = 500;

    private static int rows = 1;
    private static int columns = 1;
    private static int panelWidth = DEFAULT_PANEL_WIDTH;
    private static int panelHeight = DEFAULT_PANEL_HEIGHT;
    private static String lastPlotType = "";

    private PlotCanvasSession() {
        /* Utility class; no object is required. */
    }

    static synchronized int getRows() {
        return rows;
    }

    static synchronized int getColumns() {
        return columns;
    }

    static synchronized int getPlotCount() {
        return COMMANDS.size();
    }

    static synchronized int getCapacity() {
        return rows * columns;
    }

    /*
     * Returns a canvas size large enough for the most demanding panel already
     * added to the shared canvas. This prevents a long-label bar plot or a
     * heatmap from becoming smaller when a different plot type is added next.
     */
    static synchronized int getOutputWidth() {
        return Math.max(900, Math.min(7000, panelWidth * columns));
    }

    static synchronized int getOutputHeight() {
        return Math.max(650, Math.min(7000, panelHeight * rows));
    }

    static synchronized boolean isFull() {
        return COMMANDS.size() >= getCapacity();
    }

    static synchronized boolean isEmpty() {
        return COMMANDS.isEmpty();
    }

    static synchronized boolean lastPlotIs(String plotType) {
        return plotType != null && plotType.equals(lastPlotType);
    }

    /*
     * Changes the canvas dimensions. A dimension change starts a new canvas,
     * matching the behaviour of the original plotting window.
     */
    static synchronized boolean configure(int requestedRows, int requestedColumns) {

        if (requestedRows < 1 || requestedColumns < 1) {
            throw new IllegalArgumentException(
                    "Split-canvas rows and columns must be positive."
            );
        }

        boolean changed = requestedRows != rows || requestedColumns != columns;

        if (changed) {
            rows = requestedRows;
            columns = requestedColumns;
            COMMANDS.clear();
            resetPanelSize();
            lastPlotType = "";
        }

        return changed;
    }

    static synchronized void clear() {
        COMMANDS.clear();
        resetPanelSize();
        lastPlotType = "";
    }

    /*
     * Adds one new panel command. A 1 x 1 canvas always shows only the newest
     * plot, while a split canvas retains commands until all panels are filled.
     */
    static synchronized void add(String command, String plotType) {
        add(command, plotType, DEFAULT_PANEL_WIDTH, DEFAULT_PANEL_HEIGHT);
    }

    static synchronized void add(
            String command,
            String plotType,
            int preferredPanelWidth,
            int preferredPanelHeight
    ) {

        if (command == null || command.trim().isEmpty()) {
            throw new IllegalArgumentException("Plot command cannot be empty.");
        }

        if (getCapacity() == 1) {
            COMMANDS.clear();
            resetPanelSize();
        }

        if (COMMANDS.size() >= getCapacity()) {
            throw new IllegalStateException("The split canvas is full.");
        }

        panelWidth = Math.max(
                panelWidth,
                Math.max(DEFAULT_PANEL_WIDTH, preferredPanelWidth)
        );
        panelHeight = Math.max(
                panelHeight,
                Math.max(DEFAULT_PANEL_HEIGHT, preferredPanelHeight)
        );

        COMMANDS.add(command);
        lastPlotType = plotType == null ? "" : plotType;
    }

    static synchronized void appendToLast(String overlayCommand) {

        if (COMMANDS.isEmpty()) {
            throw new IllegalStateException(
                    "Create a plot before adding an overlay."
            );
        }

        int lastIndex = COMMANDS.size() - 1;
        COMMANDS.set(
                lastIndex,
                COMMANDS.get(lastIndex)
                        + System.lineSeparator()
                        + overlayCommand
        );
    }

    static synchronized List<String> snapshot() {
        return new ArrayList<String>(COMMANDS);
    }

    private static void resetPanelSize() {
        panelWidth = DEFAULT_PANEL_WIDTH;
        panelHeight = DEFAULT_PANEL_HEIGHT;
    }
}
