package ui;

import peer.Peer;
import peer.PeerStatus;

import javax.swing.*;

import network.BroadcastUDP;

import java.util.ArrayList;
import java.util.List;

public class MainUI {
    public static void main(String[] args) {
        try {
            // Initialisation du logger
            System.out.println("🚀 Starting P2P File Distributor...");
            
            // Créer l'instance BroadcastUDP avec un port spécifique
            BroadcastUDP broadcastUDP = new BroadcastUDP();
            
            System.out.println("📡 Starting broadcast listener...");
            broadcastUDP.startBroadcastListener();
            
            // Attendre que le listener soit démarré
            Thread.sleep(500);
            
            // Pas de broadcast initial - l'utilisateur cliquera sur Refresh pour découvrir les peers
            System.out.println("ℹ️ Broadcast listener ready. Click 'Refresh' to discover peers.");
            
            // Démarrer l'UI
            System.out.println("\n🖥️ Launching UI...");
            SwingUtilities.invokeLater(() -> {
                try {
                    FileChunkerUI ui = new FileChunkerUI(broadcastUDP);
                    ui.setVisible(true);
                    System.out.println("✅ UI launched successfully");
                } catch (Exception e) {
                    System.err.println("❌ Error launching UI: " + e.getMessage());
                    e.printStackTrace();
                    System.exit(1);
                }
            });
            
            // Hook d'arrêt propre
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\n👋 Shutting down...");
                broadcastUDP.stop();
                System.out.println("✅ Clean shutdown completed");
            }));
            
        } catch (Exception e) {
            System.err.println("❌ Fatal error during startup: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}