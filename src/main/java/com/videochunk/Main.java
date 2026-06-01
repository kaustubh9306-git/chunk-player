package com.videochunk;

import javax.swing.*;

/**
 * Main — Entry point for the Video Chunk Streaming System.
 *
 * Launches the Swing application on the Event Dispatch Thread.
 *
 * Usage:
 *   cd daaproject
 *   javac -d out src/main/java/com/videochunk/*.java
 *   java -cp out com.videochunk.Main
 */
public class Main {

    public static void main(String[] args) {
        // Set system look-and-feel for a native appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default L&F
        }

        // Launch the GUI on the Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            GUI gui = new GUI();
            gui.createAndShowGUI();
        });
    }
}
