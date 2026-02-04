package ui;

import files.ChunkInfo;
import files.FileChunker;
import files.FileMetadata;
import network.BroadcastUDP;
import peer.Peer;
import peer.PeerStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.util.List;
import java.util.Map;

public class FileChunkerUI extends JFrame {

    // Modern color palette - Glassmorphism style
    private static final Color BG_DARK = new Color(15, 15, 25);
    private static final Color BG_GRADIENT_START = new Color(25, 25, 40);
    private static final Color BG_GRADIENT_END = new Color(15, 15, 25);
    private static final Color CARD_BG = new Color(30, 30, 45, 200);
    private static final Color CARD_HOVER = new Color(40, 40, 60, 220);
    private static final Color ACCENT_PRIMARY = new Color(99, 102, 241);
    private static final Color ACCENT_SECONDARY = new Color(139, 92, 246);
    private static final Color ACCENT_HOVER = new Color(129, 140, 248);
    private static final Color TEXT_PRIMARY = new Color(248, 250, 252);
    private static final Color TEXT_SECONDARY = new Color(148, 163, 184);
    private static final Color COLOR_SUCCESS = new Color(34, 197, 94);
    private static final Color COLOR_WARNING = new Color(251, 146, 60);
    private static final Color COLOR_ERROR = new Color(239, 68, 68);
    private static final Color BORDER_COLOR = new Color(71, 85, 105, 100);

    private BroadcastUDP broadcastUDP; // Ajout de la référence
    private JLabel fileLabel;
    private JLabel fileSizeLabel;
    private List<Peer> peers;
    private File selectedFile;
    private DefaultListModel<Peer> peerListModel;
    private JList<Peer> peerList;
    private JPanel mainPanel;
    private JPanel statsPanel;
    private JPanel spinnerOverlay;
    private Timer spinnerTimer;
    private int spinnerAngle = 0;
    private Timer refreshTimer; // Timer pour rafraîchissement automatique

    public FileChunkerUI(BroadcastUDP broadcastUDP) {
        this.broadcastUDP = broadcastUDP; // Stocker la référence
        this.peers = broadcastUDP.getPeers();
        initializeUI();
        startAutoRefresh(); // Démarrer le rafraîchissement automatique
    }

    private void initializeUI() {
        setTitle("P2P File Distributor");
        setMinimumSize(new Dimension(800, 600));
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Gradient background panel
        mainPanel = new JPanel(new BorderLayout(20, 20)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g;
                g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                
                GradientPaint gradient = new GradientPaint(
                    0, 0, BG_GRADIENT_START,
                    0, getHeight(), BG_GRADIENT_END
                );
                g2d.setPaint(gradient);
                g2d.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        setContentPane(mainPanel);

        mainPanel.add(createTopPanel(), BorderLayout.NORTH);
        mainPanel.add(createCenterPanel(), BorderLayout.CENTER);
        mainPanel.add(createBottomPanel(), BorderLayout.SOUTH);

        // Window resize listener for responsiveness
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                adjustLayoutForSize();
            }
        });
    }

    private void startAutoRefresh() {
        // Rafraîchir automatiquement l'affichage des peers toutes les 30 secondes (sans broadcast)
        refreshTimer = new Timer(30000, e -> updatePeerListFromCache());
        refreshTimer.start();
    }

    // Met à jour l'affichage des peers depuis le cache (sans envoyer de broadcast)
    private void updatePeerListFromCache() {
        List<Peer> updatedPeers = broadcastUDP.getPeers();
        peers.clear();
        peers.addAll(updatedPeers);
        updatePeerListDisplay();
        updateStatsCards();
    }

    private void adjustLayoutForSize() {
        int width = getWidth();
        int height = getHeight();
        
        if (width < 900) {
            peerList.setFixedCellHeight(50);
        } else {
            peerList.setFixedCellHeight(60);
        }
        
        if (width < 900 || height < 650) {
            mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));
        } else {
            mainPanel.setBorder(new EmptyBorder(30, 30, 30, 30));
        }
        
        mainPanel.revalidate();
        mainPanel.repaint();
    }

    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(20, 15));
        panel.setOpaque(false);

        // Header section
        JPanel headerSection = new JPanel(new BorderLayout(10, 8));
        headerSection.setOpaque(false);

        JLabel title = new JLabel("⚡ P2P File Distributor");
        title.setFont(new Font("Segoe UI", Font.BOLD, 32));
        title.setForeground(TEXT_PRIMARY);

        // Afficher l'IP locale
        String localIP = broadcastUDP.getLocalIP();
        JLabel subtitle = new JLabel("📍 Mon IP: " + localIP + " | Port: " + BroadcastUDP.FIXED_PORT);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(TEXT_SECONDARY);

        headerSection.add(title, BorderLayout.NORTH);
        headerSection.add(subtitle, BorderLayout.CENTER);

        // Stats cards panel
        statsPanel = new JPanel(new GridLayout(1, 2, 15, 0));
        statsPanel.setOpaque(false);
        statsPanel.setMaximumSize(new Dimension(400, 80));

        updateStatsCards();

        // Button panel
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        buttonPanel.setOpaque(false);

        JButton refreshBtn = createModernButton("🔄 Refresh", false, ACCENT_SECONDARY);
        refreshBtn.addActionListener(e -> refreshPeerList());

        JButton selectBtn = createModernButton("📁 Select File", false, ACCENT_PRIMARY);
        selectBtn.addActionListener(e -> selectFile());

        buttonPanel.add(refreshBtn);
        buttonPanel.add(selectBtn);

        // Top container
        JPanel topContainer = new JPanel(new BorderLayout(15, 15));
        topContainer.setOpaque(false);

        JPanel leftSection = new JPanel(new BorderLayout(0, 12));
        leftSection.setOpaque(false);
        leftSection.add(headerSection, BorderLayout.NORTH);
        leftSection.add(statsPanel, BorderLayout.SOUTH);

        topContainer.add(leftSection, BorderLayout.WEST);
        topContainer.add(buttonPanel, BorderLayout.EAST);

        panel.add(topContainer, BorderLayout.NORTH);

        return panel;
    }

    private void updateStatsCards() {
        statsPanel.removeAll();
        long connected = getConnectedCount();
        statsPanel.add(createStatCard("👥 Total Peers", String.valueOf(peers.size()), ACCENT_PRIMARY));
        statsPanel.add(createStatCard("✅ Connected", String.valueOf(connected), COLOR_SUCCESS));
        statsPanel.revalidate();
        statsPanel.repaint();
    }

    private JPanel createStatCard(String label, String value, Color accentColor) {
        JPanel card = new JPanel(new BorderLayout(10, 5)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 15, 15));
                
                g2.setColor(new Color(accentColor.getRed(), accentColor.getGreen(), accentColor.getBlue(), 100));
                g2.setStroke(new BasicStroke(2));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth()-2, getHeight()-2, 15, 15));
                
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(12, 15, 12, 15));

        JLabel labelText = new JLabel(label);
        labelText.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        labelText.setForeground(TEXT_SECONDARY);

        JLabel valueText = new JLabel(value);
        valueText.setFont(new Font("Segoe UI", Font.BOLD, 24));
        valueText.setForeground(accentColor);

        card.add(labelText, BorderLayout.NORTH);
        card.add(valueText, BorderLayout.CENTER);

        return card;
    }

    private JPanel createCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(15, 15));
        panel.setOpaque(false);

        // File info card
        JPanel fileCard = createGlassPanel();
        fileCard.setLayout(new BorderLayout(15, 10));
        fileCard.setBorder(new EmptyBorder(20, 25, 20, 25));

        JPanel fileInfoPanel = new JPanel(new GridLayout(2, 1, 0, 5));
        fileInfoPanel.setOpaque(false);

        fileLabel = new JLabel("📂 No file selected");
        fileLabel.setFont(new Font("Segoe UI", Font.BOLD, 16));
        fileLabel.setForeground(TEXT_PRIMARY);

        fileSizeLabel = new JLabel("Select a file to begin distribution");
        fileSizeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fileSizeLabel.setForeground(TEXT_SECONDARY);

        fileInfoPanel.add(fileLabel);
        fileInfoPanel.add(fileSizeLabel);

        fileCard.add(fileInfoPanel, BorderLayout.CENTER);

        // Peer list section
        JPanel peerSection = new JPanel(new BorderLayout(10, 12));
        peerSection.setOpaque(false);

        JLabel peerHeader = new JLabel("🌐 Network Peers");
        peerHeader.setFont(new Font("Segoe UI", Font.BOLD, 18));
        peerHeader.setForeground(TEXT_PRIMARY);

        // Create peer list
        peerListModel = new DefaultListModel<>();
        peers.forEach(peerListModel::addElement);

        peerList = new JList<>(peerListModel);
        peerList.setCellRenderer(new ModernPeerRenderer());
        peerList.setOpaque(false);
        peerList.setSelectionBackground(new Color(99, 102, 241, 50));
        peerList.setSelectionForeground(TEXT_PRIMARY);
        peerList.setFixedCellHeight(60);
        peerList.setBorder(null);

        // Custom scroll pane
        JScrollPane scrollPane = new JScrollPane(peerList) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 15, 15));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(5, 5, 5, 5)
        ));

        peerSection.add(peerHeader, BorderLayout.NORTH);
        peerSection.add(scrollPane, BorderLayout.CENTER);

        panel.add(fileCard, BorderLayout.NORTH);
        panel.add(peerSection, BorderLayout.CENTER);

        return panel;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new BorderLayout(20, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(15, 0, 0, 0));

        // Info section
        JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        infoPanel.setOpaque(false);

        JLabel infoLabel = new JLabel("💡 Ready to distribute");
        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        infoLabel.setForeground(TEXT_SECONDARY);
        infoPanel.add(infoLabel);

        // Action button
        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actionPanel.setOpaque(false);

        JButton distributeBtn = createModernButton("🚀 Split & Distribute", true, ACCENT_PRIMARY);
        distributeBtn.setPreferredSize(new Dimension(200, 50));
        distributeBtn.addActionListener(e -> splitAndDistribute());

        actionPanel.add(distributeBtn);

        panel.add(infoPanel, BorderLayout.WEST);
        panel.add(actionPanel, BorderLayout.EAST);

        return panel;
    }

    private JPanel createGlassPanel() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setColor(CARD_BG);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                
                g2.setColor(BORDER_COLOR);
                g2.setStroke(new BasicStroke(1));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 20, 20));
                
                g2.dispose();
            }
        };
    }

    private JButton createModernButton(String text, boolean isPrimary, Color baseColor) {
        JButton btn = new JButton(text) {
            private boolean hovered = false;
            
            {
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent e) {
                        hovered = true;
                        repaint();
                    }
                    
                    @Override
                    public void mouseExited(MouseEvent e) {
                        hovered = false;
                        repaint();
                    }
                });
            }
            
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                Color bgColor;
                if (getModel().isPressed()) {
                    bgColor = isPrimary ? baseColor.darker() : CARD_HOVER.darker();
                } else if (hovered) {
                    bgColor = isPrimary ? ACCENT_HOVER : CARD_HOVER;
                } else {
                    bgColor = isPrimary ? baseColor : CARD_BG;
                }
                
                g2.setColor(bgColor);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 30, 30));
                
                if (!isPrimary) {
                    g2.setColor(BORDER_COLOR);
                    g2.setStroke(new BasicStroke(1));
                    g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 30, 30));
                }
                
                g2.setColor(TEXT_PRIMARY);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(getText())) / 2;
                int y = (getHeight() + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(getText(), x, y);
                
                g2.dispose();
            }
        };
        
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setForeground(TEXT_PRIMARY);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setPreferredSize(new Dimension(140, 42));
        
        return btn;
    }

    private class ModernPeerRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(
                JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            
            Peer peer = (Peer) value;
            boolean connected = peer.getStatus() == PeerStatus.CONNECTED;

            JPanel panel = new JPanel(new BorderLayout(15, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (isSelected) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(new Color(99, 102, 241, 30));
                        g2.fill(new RoundRectangle2D.Float(5, 2, getWidth()-10, getHeight()-4, 12, 12));
                        g2.dispose();
                    }
                }
            };
            panel.setOpaque(false);
            panel.setBorder(new EmptyBorder(10, 20, 10, 20));

            // Left panel
            JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            leftPanel.setOpaque(false);

            // Status dot
            JPanel statusDot = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    Color glowColor = new Color(
                        connected ? COLOR_SUCCESS.getRed() : COLOR_ERROR.getRed(),
                        connected ? COLOR_SUCCESS.getGreen() : COLOR_ERROR.getGreen(),
                        connected ? COLOR_SUCCESS.getBlue() : COLOR_ERROR.getBlue(),
                        50
                    );
                    g2.setColor(glowColor);
                    g2.fillOval(2, 2, 16, 16);
                    
                    g2.setColor(connected ? COLOR_SUCCESS : COLOR_ERROR);
                    g2.fillOval(5, 5, 10, 10);
                    
                    g2.dispose();
                }
            };
            statusDot.setOpaque(false);
            statusDot.setPreferredSize(new Dimension(20, 20));

            // Peer info
            JPanel infoPanel = new JPanel(new GridLayout(2, 1, 0, 2));
            infoPanel.setOpaque(false);

            JLabel addressLabel = new JLabel(peer.getIp() + ":" + peer.getPort());
            addressLabel.setFont(new Font("JetBrains Mono", Font.BOLD, 13));
            addressLabel.setForeground(TEXT_PRIMARY);

            JLabel typeLabel = new JLabel("🖥️ Peer Node");
            typeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            typeLabel.setForeground(TEXT_SECONDARY);

            infoPanel.add(addressLabel);
            infoPanel.add(typeLabel);

            leftPanel.add(statusDot);
            leftPanel.add(infoPanel);

            // Status badge
            JLabel statusBadge = new JLabel(connected ? "ONLINE" : "OFFLINE") {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    
                    Color badgeColor = connected ? 
                        new Color(COLOR_SUCCESS.getRed(), COLOR_SUCCESS.getGreen(), COLOR_SUCCESS.getBlue(), 25) :
                        new Color(COLOR_ERROR.getRed(), COLOR_ERROR.getGreen(), COLOR_ERROR.getBlue(), 25);
                    
                    g2.setColor(badgeColor);
                    g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                    
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            statusBadge.setFont(new Font("Segoe UI", Font.BOLD, 10));
            statusBadge.setForeground(connected ? COLOR_SUCCESS : COLOR_ERROR);
            statusBadge.setHorizontalAlignment(SwingConstants.CENTER);
            statusBadge.setBorder(new EmptyBorder(5, 12, 5, 12));
            statusBadge.setOpaque(false);

            panel.add(leftPanel, BorderLayout.WEST);
            panel.add(statusBadge, BorderLayout.EAST);

            return panel;
        }
    }

    private long getConnectedCount() {
        return peers.stream().filter(p -> p.getStatus() == PeerStatus.CONNECTED).count();
    }

    // Méthode appelée uniquement par le bouton Refresh - envoie un broadcast
    private void refreshPeerList() {
        showSpinner();
        
        new Thread(() -> {
            try {
                // Envoyer un broadcast pour découvrir de nouveaux peers
                broadcastUDP.sendBroadcast("DISCOVERY_REQUEST");
             
                // Attendre les réponses
                Thread.sleep(3000);
                
                // Mettre à jour la liste des peers
                List<Peer> updatedPeers = broadcastUDP.getPeers();
                
                SwingUtilities.invokeLater(() -> {
                    peers.clear();
                    peers.addAll(updatedPeers);
                    
                    hideSpinner();
                    updatePeerListDisplay();
                    updateStatsCards();
                    
                    JOptionPane.showMessageDialog(
                        this,
                        String.format("✅ Peer list updated successfully\n\n📊 %d total peers\n✅ %d connected\n❌ %d offline",
                            peers.size(), getConnectedCount(), peers.size() - getConnectedCount()),
                        "Refresh Complete",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    hideSpinner();
                    JOptionPane.showMessageDialog(
                        this,
                        "❌ Error: " + e.getMessage(),
                        "Refresh Failed",
                        JOptionPane.ERROR_MESSAGE
                    );
                });
            }
        }).start();
    }

    private void showSpinner() {
        if (spinnerOverlay != null) {
            return; 
        }
        
        spinnerOverlay = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                int centerX = getWidth() / 2;
                int centerY = getHeight() / 2;
                int radius = 30;
                
                // Dessiner le cercle de fond
                g2.setColor(new Color(71, 85, 105, 80));
                g2.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(centerX - radius, centerY - radius, radius * 2, radius * 2);
                
                // Dessiner l'arc animé
                g2.rotate(Math.toRadians(spinnerAngle), centerX, centerY);
                
                for (int i = 0; i < 270; i += 10) {
                    float alpha = 1.0f - (i / 270.0f);
                    g2.setColor(new Color(
                        ACCENT_PRIMARY.getRed(),
                        ACCENT_PRIMARY.getGreen(),
                        ACCENT_PRIMARY.getBlue(),
                        (int)(255 * alpha)
                    ));
                    g2.drawArc(centerX - radius, centerY - radius, radius * 2, radius * 2, i, 10);
                }
                
                g2.dispose();
            }
        };
        
        spinnerOverlay.setOpaque(false);
        setGlassPane(spinnerOverlay);
        spinnerOverlay.setVisible(true);
        
        // Démarrer l'animation
        spinnerTimer = new Timer(20, e -> {
            spinnerAngle = (spinnerAngle + 8) % 360;
            if (spinnerOverlay != null) {
                spinnerOverlay.repaint();
            }
        });
        spinnerTimer.start();
    }
    
    private void hideSpinner() {
        if (spinnerTimer != null) {
            spinnerTimer.stop();
            spinnerTimer = null;
        }
        
        if (spinnerOverlay != null) {
            spinnerOverlay.setVisible(false);
            spinnerOverlay = null;
        }
    }

    private void updatePeerListDisplay() {
        peerListModel.clear();
        peers.forEach(peerListModel::addElement);
        peerList.repaint();
    }

    private void splitAndDistribute() {
        if (selectedFile == null) {
            JOptionPane.showMessageDialog(this, 
                "⚠️ Please select a file first", 
                "No File Selected", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (getConnectedCount() == 0) {
            JOptionPane.showMessageDialog(this, 
                "⚠️ No connected peers available", 
                "No Peers", 
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        new Thread(() -> {
            try {
                FileChunker chunker = new FileChunker();
                FileMetadata metadata = chunker.splitFile(selectedFile);

                int nbChunks = chunker.getChunks().size();
                SwingUtilities.invokeLater(() -> {
                    fileLabel.setText("📄 " + selectedFile.getName());
                    fileSizeLabel.setText("🔄 Creating " + nbChunks + " chunks...");
                });

                // Utiliser seulement les peers connectés
                List<Peer> connectedPeers = peers.stream()
                    .filter(p -> p.getStatus() == PeerStatus.CONNECTED)
                    .toList();
                    
                Map<Peer, ChunkInfo> result = chunker.mizara(connectedPeers, chunker, metadata);

                SwingUtilities.invokeLater(() -> {
                    fileLabel.setText("✅ " + selectedFile.getName());
                    fileSizeLabel.setText("📦 " + result.size() + " chunks distributed successfully");
                    
                    JOptionPane.showMessageDialog(this, 
                        String.format("✅ Distribution completed!\n\n📄 File: %s\n📦 Chunks: %d\n👥 Peers used: %d\n💾 Metadata: %s.meta.txt",
                            metadata.getFileName(), result.size(), result.keySet().size(), metadata.getFileName()),
                        "Success", 
                        JOptionPane.INFORMATION_MESSAGE);
                });

                chunker.afficherMap(result);

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> 
                    JOptionPane.showMessageDialog(this, 
                        "❌ Error: " + e.getMessage(), 
                        "Distribution Failed", 
                        JOptionPane.ERROR_MESSAGE));
            }
        }).start();
    }

    private void selectFile() {
        FileDialog fd = new FileDialog(this, "Select a file", FileDialog.LOAD);
        fd.setVisible(true);
        
        String directory = fd.getDirectory();
        String filename = fd.getFile();
        
        if (filename != null) {
            selectedFile = new File(directory, filename);
            String size = formatSize(selectedFile.length());
            fileLabel.setText("📄 " + selectedFile.getName());
            fileSizeLabel.setText("💾 " + size + " • Ready to distribute");
        }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    // Gestion de la fermeture propre
    @Override
    public void dispose() {
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
        if (broadcastUDP != null) {
            broadcastUDP.stop();
        }
        super.dispose();
    }
}