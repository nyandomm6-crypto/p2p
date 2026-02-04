package ui;

import peer.Peer;
import peer.PeerStatus;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class PeerRenderer extends DefaultListCellRenderer {

    private static final Color BG_CARD = new Color(55, 55, 65);
    private static final Color BG_HOVER = new Color(65, 65, 75);
    private static final Color ACCENT = new Color(100, 140, 255);
    private static final Color TEXT_PRIMARY = new Color(240, 240, 245);
    private static final Color GREEN = new Color(80, 200, 120);
    private static final Color RED = new Color(255, 100, 100);

    @Override
    public Component getListCellRendererComponent(
            JList<?> list,
            Object value,
            int index,
            boolean isSelected,
            boolean cellHasFocus) {

        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setBorder(new EmptyBorder(12, 15, 12, 15));

        Peer peer = (Peer) value;
        boolean connected = peer.getStatus() == PeerStatus.CONNECTED;

        // Status dot
        JLabel statusDot = new JLabel("●");
        statusDot.setForeground(connected ? GREEN : RED);
        statusDot.setFont(new Font("Segoe UI", Font.PLAIN, 10));

        // Info label
        JLabel infoLabel = new JLabel(peer.getIp() + ":" + peer.getPort());
        infoLabel.setFont(new Font("JetBrains Mono", Font.PLAIN, 13));
        infoLabel.setForeground(TEXT_PRIMARY);

        // Status label
        JLabel statusLabel = new JLabel(connected ? "connecté" : "déconnecté");
        statusLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        statusLabel.setForeground(connected ? GREEN : RED);

        if (isSelected) {
            panel.setBackground(ACCENT);
            infoLabel.setForeground(Color.WHITE);
            statusLabel.setForeground(Color.WHITE);
            statusDot.setForeground(Color.WHITE);
        } else {
            panel.setBackground(index % 2 == 0 ? BG_CARD : BG_HOVER);
        }

        JPanel leftPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        leftPanel.setOpaque(false);
        leftPanel.add(statusDot);
        leftPanel.add(infoLabel);

        panel.add(leftPanel, BorderLayout.WEST);
        panel.add(statusLabel, BorderLayout.EAST);

        return panel;
    }
}