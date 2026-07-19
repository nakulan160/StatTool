package gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

/*
 * Common output viewer for every Stattool plot.
 *
 * The viewer does not alter any R calculation. It only displays the generated
 * image at a readable size and provides zoom, scrolling, copy and save tools.
 */
public final class PlotResultDialog {

    private PlotResultDialog() {
    }

    public static void show(
            Component owner,
            String title,
            BufferedImage image,
            Path pngFile,
            Path pdfFile,
            Path scriptFile,
            String details
    ) {
        new Viewer(owner, title, image, pngFile, pdfFile, scriptFile, details)
                .showWindow();
    }

    private static final class Viewer {

        private final Component owner;
        private final String title;
        private final BufferedImage originalImage;
        private final Path pngFile;
        private final Path pdfFile;
        private final Path scriptFile;
        private final String details;

        private final JFrame frame = new JFrame();
        private final JLabel imageLabel = new JLabel();
        private final JScrollPane imageScrollPane = new JScrollPane(imageLabel);
        private double zoom = 1.0;

        Viewer(
                Component owner,
                String title,
                BufferedImage image,
                Path pngFile,
                Path pdfFile,
                Path scriptFile,
                String details
        ) {
            this.owner = owner;
            this.title = title == null ? "Stattool plot" : title;
            this.originalImage = image;
            this.pngFile = pngFile;
            this.pdfFile = pdfFile;
            this.scriptFile = scriptFile;
            this.details = details == null ? "" : details;
        }

        void showWindow() {
            frame.setTitle(title);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setLayout(new BorderLayout(8, 8));

            imageLabel.setHorizontalAlignment(SwingConstants.CENTER);
            imageLabel.setVerticalAlignment(SwingConstants.TOP);
            imageLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

            /*
             * Two rows keep every caption fully visible even on smaller
             * screens. The image itself remains in the scrollable centre.
             */
            JPanel toolbar = new JPanel(new java.awt.GridLayout(2, 5, 6, 5));
            toolbar.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
            JButton fitButton = new JButton("Fit Window");
            JButton actualButton = new JButton("100%");
            JButton zoomInButton = new JButton("Zoom +");
            JButton zoomOutButton = new JButton("Zoom -");
            JButton copyButton = new JButton("Copy Image");
            JButton savePngButton = new JButton("Save PNG");
            JButton savePdfButton = new JButton("Save PDF");
            JButton codeButton = new JButton("Show R Code");
            JButton closeButton = new JButton("Close");

            Dimension toolbarButtonSize = new Dimension(145, 30);
            JButton[] toolbarButtons = {
                    fitButton, actualButton, zoomInButton, zoomOutButton,
                    copyButton, savePngButton, savePdfButton, codeButton,
                    closeButton
            };
            for (JButton button : toolbarButtons) {
                button.setPreferredSize(toolbarButtonSize);
            }

            toolbar.add(fitButton);
            toolbar.add(actualButton);
            toolbar.add(zoomInButton);
            toolbar.add(zoomOutButton);
            toolbar.add(copyButton);
            toolbar.add(savePngButton);
            toolbar.add(savePdfButton);
            toolbar.add(codeButton);
            toolbar.add(closeButton);
            toolbar.add(new JLabel(""));

            JTextArea detailsArea = new JTextArea(details, 5, 80);
            detailsArea.setEditable(false);
            detailsArea.setLineWrap(true);
            detailsArea.setWrapStyleWord(true);
            detailsArea.setBorder(BorderFactory.createTitledBorder("Plot information"));
            JScrollPane detailsPane = new JScrollPane(detailsArea);
            detailsPane.setMinimumSize(new Dimension(300, 100));

            JSplitPane splitPane = new JSplitPane(
                    JSplitPane.VERTICAL_SPLIT,
                    imageScrollPane,
                    detailsPane
            );
            splitPane.setResizeWeight(0.88);
            splitPane.setDividerLocation(650);

            frame.add(toolbar, BorderLayout.NORTH);
            frame.add(splitPane, BorderLayout.CENTER);
            frame.setSize(1080, 820);
            frame.setMinimumSize(new Dimension(760, 580));
            frame.setLocationRelativeTo(owner);

            fitButton.addActionListener(event -> fitToWindow());
            actualButton.addActionListener(event -> setZoom(1.0));
            zoomInButton.addActionListener(event -> setZoom(zoom * 1.20));
            zoomOutButton.addActionListener(event -> setZoom(zoom / 1.20));
            copyButton.addActionListener(event -> copyImage());
            savePngButton.addActionListener(event -> saveFile(pngFile, "png"));
            savePdfButton.addActionListener(event -> saveFile(pdfFile, "pdf"));
            codeButton.addActionListener(event -> showScript());
            closeButton.addActionListener(event -> frame.dispose());

            setZoom(1.0);
            frame.setVisible(true);
            frame.toFront();
        }

        private void fitToWindow() {
            int availableWidth = Math.max(
                    100,
                    imageScrollPane.getViewport().getWidth() - 20
            );
            int availableHeight = Math.max(
                    100,
                    imageScrollPane.getViewport().getHeight() - 20
            );

            double widthScale = availableWidth / (double) originalImage.getWidth();
            double heightScale = availableHeight / (double) originalImage.getHeight();
            setZoom(Math.min(widthScale, heightScale));
        }

        private void setZoom(double requestedZoom) {
            zoom = Math.max(0.10, Math.min(5.0, requestedZoom));
            int width = Math.max(1, (int) Math.round(originalImage.getWidth() * zoom));
            int height = Math.max(1, (int) Math.round(originalImage.getHeight() * zoom));

            Image scaled = originalImage.getScaledInstance(
                    width,
                    height,
                    zoom < 1.0 ? Image.SCALE_SMOOTH : Image.SCALE_FAST
            );
            imageLabel.setIcon(new ImageIcon(scaled));
            imageLabel.setText(null);
            imageLabel.revalidate();
        }

        private void copyImage() {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
                    new ImageSelection(originalImage),
                    null
            );
            JOptionPane.showMessageDialog(
                    frame,
                    "The plot image was copied to the clipboard.",
                    "Copy image",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }

        private void saveFile(Path source, String extension) {
            if (source == null || !Files.isRegularFile(source)) {
                JOptionPane.showMessageDialog(
                        frame,
                        "The " + extension.toUpperCase() + " output is not available.",
                        "Save plot",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Save plot as " + extension.toUpperCase());
            chooser.setFileFilter(new FileNameExtensionFilter(
                    extension.toUpperCase() + " files",
                    extension
            ));
            chooser.setSelectedFile(new File(safeFileName(title) + "." + extension));

            if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File selected = chooser.getSelectedFile();
            if (!selected.getName().toLowerCase().endsWith("." + extension)) {
                selected = new File(selected.getParentFile(), selected.getName() + "." + extension);
            }

            try {
                Files.copy(
                        source,
                        selected.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                );
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(
                        frame,
                        "The plot could not be saved.\n" + exception.getMessage(),
                        "Save plot",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }

        private void showScript() {
            if (scriptFile == null || !Files.isRegularFile(scriptFile)) {
                JOptionPane.showMessageDialog(
                        frame,
                        "The generated R script is not available.",
                        "R code",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            try {
                String script = Files.readString(scriptFile, StandardCharsets.UTF_8);
                JTextArea area = new JTextArea(script, 32, 100);
                area.setEditable(false);
                area.setCaretPosition(0);
                area.setFont(new java.awt.Font(
                        java.awt.Font.MONOSPACED,
                        java.awt.Font.PLAIN,
                        12
                ));
                JOptionPane.showMessageDialog(
                        frame,
                        new JScrollPane(area),
                        "Generated R code",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } catch (IOException exception) {
                JOptionPane.showMessageDialog(
                        frame,
                        "The R script could not be read.\n" + exception.getMessage(),
                        "R code",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        }

        private static String safeFileName(String value) {
            String safe = value == null ? "stattool_plot" : value.trim();
            safe = safe.replaceAll("[^A-Za-z0-9._-]+", "_");
            return safe.isEmpty() ? "stattool_plot" : safe;
        }
    }

    private static final class ImageSelection implements Transferable {

        private final Image image;

        ImageSelection(Image image) {
            this.image = image;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.imageFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor)
                throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
                throw new UnsupportedFlavorException(flavor);
            }
            return image;
        }
    }
}
