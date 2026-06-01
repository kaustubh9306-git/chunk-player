package com.videochunk;

import com.videochunk.ChunkManager.VideoChunk;
import com.videochunk.NetworkSimulator.Speed;
import com.videochunk.DownloadManager.State;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * GUI — The main Swing user interface for the Video Chunk Streaming System.
 *
 * Features a premium dark theme with gradient panels, glassmorphism-style cards,
 * animated buffer visualization, color-coded chunk grid, and real-time statistics.
 */
public class GUI {

    // ── Color Palette ────────────────────────────────────────────────
    private static final Color BG_DARK       = new Color(15, 15, 35);
    private static final Color BG_PANEL      = new Color(26, 26, 46);
    private static final Color BG_CARD       = new Color(42, 42, 74);
    private static final Color ACCENT_PURPLE = new Color(83, 52, 131);
    private static final Color ACCENT_BLUE   = new Color(15, 52, 96);
    private static final Color TEXT_PRIMARY   = new Color(224, 224, 224);
    private static final Color TEXT_SECONDARY = new Color(179, 157, 219);
    private static final Color TEXT_MUTED     = new Color(255, 255, 255, 150);
    private static final Color GREEN          = new Color(46, 204, 113);
    private static final Color ORANGE         = new Color(243, 156, 18);
    private static final Color RED            = new Color(231, 76, 60);
    private static final Color BLUE           = new Color(52, 152, 219);
    private static final Color TEAL           = new Color(26, 188, 156);
    private static final Color SLOT_EMPTY     = new Color(42, 42, 74, 150);

    // ── Fonts ────────────────────────────────────────────────────────
    private static final Font FONT_TITLE     = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_SUBTITLE  = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_SECTION   = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font FONT_STAT_VAL  = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font FONT_STAT_LBL  = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_BODY      = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_SMALL     = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_MONO      = new Font("Consolas", Font.PLAIN, 11);
    private static final Font FONT_BUFFERING = new Font("Segoe UI", Font.BOLD, 28);
    private static final Font FONT_BUTTON    = new Font("Segoe UI", Font.BOLD, 13);

    // ── System Components ────────────────────────────────────────────
    private final ChunkManager chunkManager;
    private final BufferManager bufferManager;
    private final NetworkSimulator networkSimulator;
    private final Scheduler scheduler;
    private final DownloadManager downloadManager;
    private final VideoPlayer videoPlayer;

    // ── UI References ────────────────────────────────────────────────
    private JFrame frame;
    private JLabel videoStatusLabel;
    private JLabel fileInfoLabel;
    private JLabel bufferingLabel;
    private JButton playButton, pauseButton, stopButton, selectButton;
    private JProgressBar streamingProgressBar;
    private JLabel progressText;
    private JPanel bufferSlotsPanel;
    private JPanel chunkGridPanel;
    private JLabel statBufferSize, statDownloaded, statPlayed;
    private JLabel statProgress, statNetSpeed, statBufferEvents;

    // ── Chunk grid cells ─────────────────────────────────────────────
    private final List<JPanel> chunkCells = new ArrayList<>();

    // ── Timers ───────────────────────────────────────────────────────
    private Timer uiRefreshTimer;
    private Timer bufferingAnimTimer;
    private float bufferingOpacity = 1.0f;
    private boolean bufferingFading = true;

    public GUI() {
        chunkManager = new ChunkManager();
        bufferManager = new BufferManager();
        networkSimulator = new NetworkSimulator();
        scheduler = new Scheduler();
        downloadManager = new DownloadManager(chunkManager, bufferManager, scheduler, networkSimulator);
        videoPlayer = new VideoPlayer(chunkManager, bufferManager, downloadManager);
    }

    /**
     * Creates and shows the main application window.
     */
    public void createAndShowGUI() {
        frame = new JFrame("🎬 Video Chunk Streaming System");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(820, 700));
        frame.setPreferredSize(new Dimension(920, 870));

        // Main content panel with dark background
        JPanel mainPanel = new GradientPanel();
        mainPanel.setLayout(new BorderLayout());

        // Header
        mainPanel.add(createHeader(), BorderLayout.NORTH);

        // Scrollable content
        JPanel contentArea = new JPanel();
        contentArea.setLayout(new BoxLayout(contentArea, BoxLayout.Y_AXIS));
        contentArea.setOpaque(false);
        contentArea.setBorder(BorderFactory.createEmptyBorder(20, 24, 24, 24));

        contentArea.add(createVideoArea());
        contentArea.add(Box.createVerticalStrut(12));
        contentArea.add(createControlBar());
        contentArea.add(Box.createVerticalStrut(12));
        contentArea.add(createProgressSection());
        contentArea.add(Box.createVerticalStrut(16));
        contentArea.add(createBufferVisualization());
        contentArea.add(Box.createVerticalStrut(16));
        contentArea.add(createChunkGrid());
        contentArea.add(Box.createVerticalStrut(16));
        contentArea.add(createNetworkSpeedSelector());
        contentArea.add(Box.createVerticalStrut(16));
        contentArea.add(createStatisticsDashboard());
        contentArea.add(Box.createVerticalStrut(16));
        contentArea.add(createAlgorithmInfoPanel());
        contentArea.add(Box.createVerticalStrut(12));

        JScrollPane scrollPane = new JScrollPane(contentArea);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        styleScrollBar(scrollPane);

        mainPanel.add(scrollPane, BorderLayout.CENTER);

        frame.setContentPane(mainPanel);

        // Setup listeners and UI refresh
        setupListeners();
        startUIRefreshTimer();

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                shutdown();
            }
        });
    }

    // ════════════════════════════════════════════════════════════════
    //  GRADIENT PANEL (Dark theme background)
    // ════════════════════════════════════════════════════════════════

    private static class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            GradientPaint gp = new GradientPaint(0, 0, BG_DARK,
                    getWidth(), getHeight(), new Color(22, 33, 62));
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  ROUNDED PANEL (Glassmorphism-style cards)
    // ════════════════════════════════════════════════════════════════

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Background
            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));

            // Border
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1));
                g2.draw(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, radius, radius));
            }
            g2.dispose();
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  GRADIENT BUTTON
    // ════════════════════════════════════════════════════════════════

    private static class GradientButton extends JButton {
        private final Color color1, color2, hoverColor1, hoverColor2;
        private boolean hovered = false;

        GradientButton(String text, Color c1, Color c2) {
            super(text);
            this.color1 = c1;
            this.color2 = c2;
            this.hoverColor1 = c1.brighter();
            this.hoverColor2 = c2.brighter();

            setFont(FONT_BUTTON);
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(140, 38));

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                @Override
                public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color c1 = hovered ? hoverColor1 : color1;
            Color c2 = hovered ? hoverColor2 : color2;

            if (!isEnabled()) {
                c1 = new Color(c1.getRed(), c1.getGreen(), c1.getBlue(), 80);
                c2 = new Color(c2.getRed(), c2.getGreen(), c2.getBlue(), 80);
            }

            GradientPaint gp = new GradientPaint(0, 0, c1, 0, getHeight(), c2);
            g2.setPaint(gp);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 16, 16));

            // Text
            g2.setFont(getFont());
            g2.setColor(isEnabled() ? Color.WHITE : new Color(255, 255, 255, 100));
            FontMetrics fm = g2.getFontMetrics();
            int textX = (getWidth() - fm.stringWidth(getText())) / 2;
            int textY = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
            g2.drawString(getText(), textX, textY);

            g2.dispose();
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  CUSTOM PROGRESS BAR
    // ════════════════════════════════════════════════════════════════

    private static class GradientProgressBar extends JPanel {
        private double progress = 0.0;

        GradientProgressBar() {
            setPreferredSize(new Dimension(0, 14));
            setMinimumSize(new Dimension(100, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
            setOpaque(false);
        }

        public void setProgress(double progress) {
            this.progress = Math.max(0, Math.min(1, progress));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            // Track
            g2.setColor(BG_CARD);
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));

            // Bar
            int barWidth = (int) (w * progress);
            if (barWidth > 0) {
                GradientPaint gp = new GradientPaint(0, 0, ACCENT_PURPLE,
                        barWidth, 0, GREEN);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Double(0, 0, barWidth, h, h, h));
            }

            g2.dispose();
        }
    }

    // ════════════════════════════════════════════════════════════════
    //  HEADER
    // ════════════════════════════════════════════════════════════════

    private JPanel createHeader() {
        JPanel header = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                GradientPaint gp = new GradientPaint(0, 0, ACCENT_BLUE,
                        getWidth(), 0, ACCENT_PURPLE);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(16, 24, 16, 24));

        JLabel title = new JLabel("\uD83C\uDFAC  Video Chunk Streaming System");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Demonstrating Queue, Priority Queue, Greedy Algorithm & Chunk-Based Streaming");
        subtitle.setFont(FONT_SUBTITLE);
        subtitle.setForeground(new Color(255, 255, 255, 180));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(subtitle);

        return header;
    }

    // ════════════════════════════════════════════════════════════════
    //  VIDEO AREA
    // ════════════════════════════════════════════════════════════════

    private JPanel createVideoArea() {
        RoundedPanel videoPanel = new RoundedPanel(24, Color.BLACK, new Color(42, 42, 74));
        videoPanel.setLayout(new GridBagLayout());
        videoPanel.setPreferredSize(new Dimension(0, 280));
        videoPanel.setMinimumSize(new Dimension(100, 200));
        videoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));
        videoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel centerContent = new JPanel();
        centerContent.setLayout(new BoxLayout(centerContent, BoxLayout.Y_AXIS));
        centerContent.setOpaque(false);

        JLabel icon = new JLabel("▶", SwingConstants.CENTER);
        icon.setFont(new Font("Segoe UI", Font.PLAIN, 48));
        icon.setForeground(new Color(255, 255, 255, 80));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        videoStatusLabel = new JLabel("Select a video file to begin", SwingConstants.CENTER);
        videoStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        videoStatusLabel.setForeground(new Color(255, 255, 255, 200));
        videoStatusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        fileInfoLabel = new JLabel("", SwingConstants.CENTER);
        fileInfoLabel.setFont(FONT_SMALL);
        fileInfoLabel.setForeground(TEXT_MUTED);
        fileInfoLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        bufferingLabel = new JLabel("⟳ Buffering...", SwingConstants.CENTER);
        bufferingLabel.setFont(FONT_BUFFERING);
        bufferingLabel.setForeground(Color.WHITE);
        bufferingLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        bufferingLabel.setVisible(false);

        centerContent.add(icon);
        centerContent.add(Box.createVerticalStrut(10));
        centerContent.add(videoStatusLabel);
        centerContent.add(Box.createVerticalStrut(4));
        centerContent.add(fileInfoLabel);
        centerContent.add(Box.createVerticalStrut(10));
        centerContent.add(bufferingLabel);

        videoPanel.add(centerContent);
        return videoPanel;
    }

    // ════════════════════════════════════════════════════════════════
    //  CONTROL BAR
    // ════════════════════════════════════════════════════════════════

    private JPanel createControlBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        bar.setOpaque(false);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        selectButton = new GradientButton("📂 Select Video", BLUE, new Color(41, 128, 185));
        playButton = new GradientButton("▶ Play", GREEN, new Color(39, 174, 96));
        pauseButton = new GradientButton("⏸ Pause", ORANGE, new Color(230, 126, 34));
        stopButton = new GradientButton("⏹ Stop", RED, new Color(192, 57, 43));

        playButton.setEnabled(false);
        pauseButton.setEnabled(false);
        stopButton.setEnabled(false);

        selectButton.addActionListener(e -> selectVideo());
        playButton.addActionListener(e -> handlePlay());
        pauseButton.addActionListener(e -> handlePause());
        stopButton.addActionListener(e -> handleStop());

        bar.add(selectButton);
        bar.add(playButton);
        bar.add(pauseButton);
        bar.add(stopButton);

        return bar;
    }

    // ════════════════════════════════════════════════════════════════
    //  PROGRESS SECTION
    // ════════════════════════════════════════════════════════════════

    private GradientProgressBar gradientProgressBar;

    private JPanel createProgressSection() {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));

        JLabel title = new JLabel("Streaming Progress");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        gradientProgressBar = new GradientProgressBar();
        gradientProgressBar.setAlignmentX(Component.LEFT_ALIGNMENT);

        progressText = new JLabel("0% — Waiting to start");
        progressText.setFont(FONT_SMALL);
        progressText.setForeground(TEXT_MUTED);
        progressText.setAlignmentX(Component.LEFT_ALIGNMENT);

        section.add(title);
        section.add(Box.createVerticalStrut(6));
        section.add(gradientProgressBar);
        section.add(Box.createVerticalStrut(4));
        section.add(progressText);

        return section;
    }

    // ════════════════════════════════════════════════════════════════
    //  BUFFER VISUALIZATION
    // ════════════════════════════════════════════════════════════════

    private JPanel createBufferVisualization() {
        RoundedPanel section = new RoundedPanel(24, new Color(26, 26, 46, 200),
                new Color(83, 52, 131, 80));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));

        JLabel title = new JLabel("Buffer Queue (FIFO)");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        bufferSlotsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        bufferSlotsPanel.setOpaque(false);
        bufferSlotsPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        for (int i = 0; i < bufferManager.getMaxCapacity(); i++) {
            bufferSlotsPanel.add(createBufferSlot(true, ""));
        }

        JPanel labels = new JPanel(new BorderLayout());
        labels.setOpaque(false);
        labels.setAlignmentX(Component.LEFT_ALIGNMENT);
        labels.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));

        JLabel dequeueLabel = new JLabel("← Dequeue (Play)");
        dequeueLabel.setFont(FONT_SMALL);
        dequeueLabel.setForeground(TEXT_MUTED);
        JLabel enqueueLabel = new JLabel("Enqueue (Download) →");
        enqueueLabel.setFont(FONT_SMALL);
        enqueueLabel.setForeground(TEXT_MUTED);
        labels.add(dequeueLabel, BorderLayout.WEST);
        labels.add(enqueueLabel, BorderLayout.EAST);

        section.add(title);
        section.add(Box.createVerticalStrut(10));
        section.add(bufferSlotsPanel);
        section.add(Box.createVerticalStrut(6));
        section.add(labels);

        return section;
    }

    private JPanel createBufferSlot(boolean empty, String text) {
        JPanel slot = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 10, 10));
                g2.dispose();
            }
        };
        slot.setOpaque(false);
        slot.setPreferredSize(new Dimension(38, 38));
        slot.setBackground(empty ? SLOT_EMPTY : BLUE);

        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("Segoe UI", Font.BOLD, 10));
        label.setForeground(Color.WHITE);
        slot.add(label);

        return slot;
    }

    // ════════════════════════════════════════════════════════════════
    //  CHUNK GRID
    // ════════════════════════════════════════════════════════════════

    private JPanel createChunkGrid() {
        RoundedPanel section = new RoundedPanel(24, new Color(26, 26, 46, 200),
                new Color(83, 52, 131, 80));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        JLabel title = new JLabel("Chunk Download Visualization");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        chunkGridPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 4));
        chunkGridPanel.setOpaque(false);
        chunkGridPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Legend
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        legend.setOpaque(false);
        legend.setAlignmentX(Component.LEFT_ALIGNMENT);
        legend.add(createLegendItem(BG_CARD, "Pending"));
        legend.add(createLegendItem(ORANGE, "Downloading"));
        legend.add(createLegendItem(BLUE, "Buffered"));
        legend.add(createLegendItem(GREEN, "Playing"));
        legend.add(createLegendItem(TEAL, "Played"));

        section.add(title);
        section.add(Box.createVerticalStrut(10));
        section.add(chunkGridPanel);
        section.add(Box.createVerticalStrut(8));
        section.add(legend);

        return section;
    }

    private JPanel createLegendItem(Color color, String text) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        item.setOpaque(false);

        JPanel dot = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(0, 0, 10, 10);
                g2.dispose();
            }
        };
        dot.setOpaque(false);
        dot.setPreferredSize(new Dimension(10, 10));

        JLabel label = new JLabel(text);
        label.setFont(FONT_SMALL);
        label.setForeground(TEXT_MUTED);

        item.add(dot);
        item.add(label);
        return item;
    }

    // ════════════════════════════════════════════════════════════════
    //  NETWORK SPEED SELECTOR
    // ════════════════════════════════════════════════════════════════

    private JPanel createNetworkSpeedSelector() {
        RoundedPanel section = new RoundedPanel(24, new Color(26, 26, 46, 200),
                new Color(83, 52, 131, 80));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        JLabel title = new JLabel("Network Speed Simulator");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel speedOptions = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        speedOptions.setOpaque(false);
        speedOptions.setAlignmentX(Component.LEFT_ALIGNMENT);

        ButtonGroup speedGroup = new ButtonGroup();

        for (Speed speed : Speed.values()) {
            JRadioButton radio = new JRadioButton(speed.getDisplayName());
            radio.setFont(FONT_BODY);
            radio.setForeground(TEXT_PRIMARY);
            radio.setOpaque(false);
            radio.setFocusPainted(false);
            radio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            speedGroup.add(radio);

            if (speed == Speed.MEDIUM) {
                radio.setSelected(true);
            }

            final Speed spd = speed;
            radio.addActionListener(e -> networkSimulator.setSpeed(spd));

            speedOptions.add(radio);
        }

        JLabel hint = new JLabel("Change speed during playback to see buffering behavior");
        hint.setFont(FONT_SMALL);
        hint.setForeground(TEXT_MUTED);
        hint.setAlignmentX(Component.LEFT_ALIGNMENT);

        section.add(title);
        section.add(Box.createVerticalStrut(10));
        section.add(speedOptions);
        section.add(Box.createVerticalStrut(4));
        section.add(hint);

        return section;
    }

    // ════════════════════════════════════════════════════════════════
    //  STATISTICS DASHBOARD
    // ════════════════════════════════════════════════════════════════

    private JPanel createStatisticsDashboard() {
        RoundedPanel section = new RoundedPanel(24, new Color(26, 26, 46, 200),
                new Color(83, 52, 131, 80));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        JLabel title = new JLabel("Statistics Dashboard");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Row 1
        JPanel row1 = new JPanel(new GridLayout(1, 3, 12, 0));
        row1.setOpaque(false);
        row1.setAlignmentX(Component.LEFT_ALIGNMENT);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        statBufferSize = new JLabel("0", SwingConstants.CENTER);
        statDownloaded = new JLabel("0", SwingConstants.CENTER);
        statPlayed = new JLabel("0", SwingConstants.CENTER);

        row1.add(createStatCard(statBufferSize, "Buffer Size"));
        row1.add(createStatCard(statDownloaded, "Chunks Downloaded"));
        row1.add(createStatCard(statPlayed, "Chunks Played"));

        // Row 2
        JPanel row2 = new JPanel(new GridLayout(1, 3, 12, 0));
        row2.setOpaque(false);
        row2.setAlignmentX(Component.LEFT_ALIGNMENT);
        row2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));

        statProgress = new JLabel("0.0%", SwingConstants.CENTER);
        statNetSpeed = new JLabel("Medium", SwingConstants.CENTER);
        statBufferEvents = new JLabel("0", SwingConstants.CENTER);

        row2.add(createStatCard(statProgress, "Playback Progress"));
        row2.add(createStatCard(statNetSpeed, "Network Speed"));
        row2.add(createStatCard(statBufferEvents, "Buffering Events"));

        section.add(title);
        section.add(Box.createVerticalStrut(12));
        section.add(row1);
        section.add(Box.createVerticalStrut(12));
        section.add(row2);

        return section;
    }

    private JPanel createStatCard(JLabel valueLabel, String labelText) {
        RoundedPanel card = new RoundedPanel(20, new Color(42, 42, 74, 150),
                new Color(83, 52, 131, 60));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));

        valueLabel.setFont(FONT_STAT_VAL);
        valueLabel.setForeground(Color.WHITE);
        valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel label = new JLabel(labelText, SwingConstants.CENTER);
        label.setFont(FONT_STAT_LBL);
        label.setForeground(TEXT_MUTED);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(Box.createVerticalGlue());
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(label);
        card.add(Box.createVerticalGlue());

        return card;
    }

    // ════════════════════════════════════════════════════════════════
    //  ALGORITHM INFO PANEL
    // ════════════════════════════════════════════════════════════════

    private JPanel createAlgorithmInfoPanel() {
        RoundedPanel section = new RoundedPanel(24, new Color(26, 26, 46, 200),
                new Color(83, 52, 131, 80));
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        section.setAlignmentX(Component.LEFT_ALIGNMENT);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));

        JLabel title = new JLabel("DAA Concepts & Complexity Analysis");
        title.setFont(FONT_SECTION);
        title.setForeground(TEXT_SECONDARY);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel algoCards = new JPanel(new GridLayout(1, 4, 12, 0));
        algoCards.setOpaque(false);
        algoCards.setAlignmentX(Component.LEFT_ALIGNMENT);
        algoCards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        algoCards.add(createAlgoCard("Queue (Buffer)",
                "FIFO data structure\nEnqueue: O(1)\nDequeue: O(1)\nSpace: O(k)"));
        algoCards.add(createAlgoCard("Priority Queue",
                "Min-Heap by seq#\nInsert: O(log n)\nExtract: O(log n)\nSpace: O(n)"));
        algoCards.add(createAlgoCard("Greedy Algorithm",
                "Next-chunk-first\nLocally optimal\nMin buffering events\nTime: O(n log n)"));
        algoCards.add(createAlgoCard("Binary Search",
                "Chunk lookup\nSorted by seq#\nTime: O(log n)\nSpace: O(1)"));

        section.add(title);
        section.add(Box.createVerticalStrut(12));
        section.add(algoCards);

        return section;
    }

    private JPanel createAlgoCard(String algoTitle, String description) {
        RoundedPanel card = new RoundedPanel(16, new Color(15, 52, 96, 80),
                new Color(52, 152, 219, 80));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        JLabel titleLabel = new JLabel(algoTitle);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLabel.setForeground(new Color(93, 173, 226));
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JTextArea descArea = new JTextArea(description);
        descArea.setFont(FONT_MONO);
        descArea.setForeground(new Color(255, 255, 255, 180));
        descArea.setOpaque(false);
        descArea.setEditable(false);
        descArea.setFocusable(false);
        descArea.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(descArea);

        return card;
    }

    // ════════════════════════════════════════════════════════════════
    //  EVENT HANDLERS
    // ════════════════════════════════════════════════════════════════

    private void selectVideo() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Video File");
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
                "Video Files (*.mp4, *.mkv, *.avi, *.flv, *.mov, *.wmv)",
                "mp4", "mkv", "avi", "flv", "mov", "wmv"));

        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();

        try {
            videoPlayer.reset();
            chunkCells.clear();
            chunkGridPanel.removeAll();

            int totalChunks = chunkManager.splitVideo(file.getAbsolutePath());

            videoStatusLabel.setText("Ready to play: " + file.getName());
            fileInfoLabel.setText(String.format("%d chunks × %d KB = %.2f MB total",
                    totalChunks,
                    chunkManager.getChunkSize() / 1024,
                    chunkManager.getTotalFileSize() / (1024.0 * 1024.0)));

            // Build chunk grid
            for (int i = 0; i < totalChunks; i++) {
                JPanel cell = new JPanel() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(getBackground());
                        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 6, 6));
                        g2.dispose();
                    }
                };
                cell.setOpaque(false);
                cell.setPreferredSize(new Dimension(20, 20));
                cell.setBackground(BG_CARD);
                cell.setToolTipText("Chunk " + i + " — Pending");
                chunkCells.add(cell);
                chunkGridPanel.add(cell);
            }

            chunkGridPanel.revalidate();
            chunkGridPanel.repaint();

            playButton.setEnabled(true);
            progressText.setText("0% — Ready (" + totalChunks + " chunks)");

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame, "Failed to load video: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void handlePlay() {
        if (chunkManager.getTotalChunks() == 0) return;

        videoPlayer.play();

        playButton.setEnabled(false);
        pauseButton.setEnabled(true);
        stopButton.setEnabled(true);
        selectButton.setEnabled(false);
        videoStatusLabel.setText("▶ Playing...");
    }

    private void handlePause() {
        if (videoPlayer.getState() == VideoPlayer.State.PAUSED) {
            videoPlayer.play();
            pauseButton.setText("⏸ Pause");
            videoStatusLabel.setText("▶ Playing...");
        } else {
            videoPlayer.pause();
            pauseButton.setText("▶ Resume");
            videoStatusLabel.setText("⏸ Paused");
        }
    }

    private void handleStop() {
        videoPlayer.stop();

        playButton.setEnabled(false);
        pauseButton.setEnabled(false);
        stopButton.setEnabled(false);
        selectButton.setEnabled(true);
        pauseButton.setText("⏸ Pause");
        videoStatusLabel.setText("⏹ Stopped — Select a video to start again");
    }

    // ════════════════════════════════════════════════════════════════
    //  LISTENERS & UI REFRESH
    // ════════════════════════════════════════════════════════════════

    private void setupListeners() {
        // Player state listener
        videoPlayer.setPlayerListener((playerState, played, progress, currentChunk) -> {
            SwingUtilities.invokeLater(() -> {
                switch (playerState) {
                    case BUFFERING:
                        bufferingLabel.setVisible(true);
                        startBufferingAnimation();
                        videoStatusLabel.setText("⟳ Buffering...");
                        break;
                    case PLAYING:
                        bufferingLabel.setVisible(false);
                        stopBufferingAnimation();
                        videoStatusLabel.setText("▶ Playing...");
                        break;
                    case FINISHED:
                        bufferingLabel.setVisible(false);
                        stopBufferingAnimation();
                        videoStatusLabel.setText("✓ Playback Complete!");
                        playButton.setEnabled(true);
                        pauseButton.setEnabled(false);
                        stopButton.setEnabled(false);
                        selectButton.setEnabled(true);
                        break;
                    case PAUSED:
                        bufferingLabel.setVisible(false);
                        stopBufferingAnimation();
                        break;
                    case STOPPED:
                        bufferingLabel.setVisible(false);
                        stopBufferingAnimation();
                        break;
                }
            });
        });
    }

    /**
     * Periodic UI refresh timer (every 150ms) — updates stats, chunk grid, buffer slots.
     */
    private void startUIRefreshTimer() {
        uiRefreshTimer = new Timer(150, e -> {
            updateStats();
            updateChunkGrid();
            updateBufferSlots();
        });
        uiRefreshTimer.start();
    }

    private void updateStats() {
        int totalChunks = chunkManager.getTotalChunks();
        int bufSize = bufferManager.size();
        int downloaded = downloadManager.getChunksDownloaded();
        int played = videoPlayer.getChunksPlayed();
        double progress = videoPlayer.getPlaybackProgress() * 100;

        statBufferSize.setText(bufSize + "/" + bufferManager.getMaxCapacity());
        statDownloaded.setText(downloaded + "/" + totalChunks);
        statPlayed.setText(played + "/" + totalChunks);
        statProgress.setText(String.format("%.1f%%", progress));
        statNetSpeed.setText(networkSimulator.getSpeed().name());
        statBufferEvents.setText(String.valueOf(bufferManager.getBufferingEvents()));

        gradientProgressBar.setProgress(videoPlayer.getPlaybackProgress());
        progressText.setText(String.format("%.1f%% — Chunks played: %d/%d",
                progress, played, totalChunks));
    }

    private void updateChunkGrid() {
        List<VideoChunk> allChunks = chunkManager.getAllChunks();
        for (int i = 0; i < allChunks.size() && i < chunkCells.size(); i++) {
            VideoChunk chunk = allChunks.get(i);
            JPanel cell = chunkCells.get(i);

            Color newColor;
            String statusText;
            switch (chunk.getStatus()) {
                case DOWNLOADING -> { newColor = ORANGE; statusText = "Downloading"; }
                case DOWNLOADED  -> { newColor = BLUE; statusText = "Buffered"; }
                case PLAYING     -> { newColor = GREEN; statusText = "Playing"; }
                case PLAYED      -> { newColor = TEAL; statusText = "Played"; }
                default          -> { newColor = BG_CARD; statusText = "Pending"; }
            }

            if (!cell.getBackground().equals(newColor)) {
                cell.setBackground(newColor);
                cell.setToolTipText("Chunk " + i + " — " + statusText);
                cell.repaint();
            }
        }
    }

    private void updateBufferSlots() {
        int bufSize = bufferManager.size();
        int maxCap = bufferManager.getMaxCapacity();

        for (int i = 0; i < maxCap && i < bufferSlotsPanel.getComponentCount(); i++) {
            JPanel slot = (JPanel) bufferSlotsPanel.getComponent(i);
            JLabel label = (JLabel) slot.getComponent(0);

            if (i == 0 && bufSize > 0) {
                slot.setBackground(GREEN);
                label.setText("▶");
            } else if (i < bufSize) {
                slot.setBackground(BLUE);
                label.setText("●");
            } else {
                slot.setBackground(SLOT_EMPTY);
                label.setText("");
            }
            slot.repaint();
        }
    }

    private void startBufferingAnimation() {
        if (bufferingAnimTimer != null) bufferingAnimTimer.stop();

        bufferingAnimTimer = new Timer(50, e -> {
            if (bufferingFading) {
                bufferingOpacity -= 0.03f;
                if (bufferingOpacity <= 0.3f) bufferingFading = false;
            } else {
                bufferingOpacity += 0.03f;
                if (bufferingOpacity >= 1.0f) bufferingFading = true;
            }
            bufferingLabel.setForeground(new Color(1f, 1f, 1f,
                    Math.max(0, Math.min(1, bufferingOpacity))));
        });
        bufferingAnimTimer.start();
    }

    private void stopBufferingAnimation() {
        if (bufferingAnimTimer != null) {
            bufferingAnimTimer.stop();
        }
        bufferingOpacity = 1.0f;
        bufferingLabel.setForeground(Color.WHITE);
    }

    private void styleScrollBar(JScrollPane scrollPane) {
        scrollPane.getVerticalScrollBar().setPreferredSize(new Dimension(8, 0));
        scrollPane.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI() {
            @Override
            protected void configureScrollBarColors() {
                this.thumbColor = new Color(83, 52, 131, 130);
                this.trackColor = new Color(0, 0, 0, 0);
            }

            @Override
            protected JButton createDecreaseButton(int orientation) {
                return createZeroButton();
            }

            @Override
            protected JButton createIncreaseButton(int orientation) {
                return createZeroButton();
            }

            private JButton createZeroButton() {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(0, 0));
                button.setMinimumSize(new Dimension(0, 0));
                button.setMaximumSize(new Dimension(0, 0));
                return button;
            }

            @Override
            protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(thumbColor);
                g2.fill(new RoundRectangle2D.Double(thumbBounds.x + 1, thumbBounds.y,
                        thumbBounds.width - 2, thumbBounds.height, 8, 8));
                g2.dispose();
            }

            @Override
            protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
                // Transparent track
            }
        });
    }

    public void shutdown() {
        if (uiRefreshTimer != null) uiRefreshTimer.stop();
        if (bufferingAnimTimer != null) bufferingAnimTimer.stop();
        videoPlayer.stop();
    }
}
