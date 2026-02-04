package network;

import peer.Peer;
import peer.PeerStatus;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BroadcastUDP {
    
    private int port;
    private List<Peer> peers = new ArrayList<>();
    private boolean running = true;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Object lock = new Object();
    private List<String> localIPs = new ArrayList<>(); // Toutes les IPs locales
    
    // Port fixe pour toutes les communications
    public static final int FIXED_PORT = 9176;
    
    public BroadcastUDP() {
        this.port = FIXED_PORT;
        this.localIPs = getAllLocalIPAddresses();
        System.out.println("📍 IPs locales détectées : " + localIPs);
    }
    
    public BroadcastUDP(int port) {
        this.port = port;
        this.localIPs = getAllLocalIPAddresses();
        System.out.println("📍 IPs locales détectées : " + localIPs);
    }
    
    public static List<String> getAllLocalIPAddresses() {
        List<String> ips = new ArrayList<>();
        ips.add("127.0.0.1");
        ips.add("localhost");
        
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    String ip = addr.getHostAddress();
                    if (!ips.contains(ip)) {
                        ips.add(ip);
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("Erreur lors de la récupération des IPs : " + e.getMessage());
        }
        return ips;
    }
    
    public static String getLocalIPAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                
                if (!iface.isUp() || iface.isLoopback()) {
                    continue;
                }
                
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    
                    if (addr instanceof java.net.Inet4Address && !addr.isLoopbackAddress()) {
                        String ip = addr.getHostAddress();
                        if (!ip.startsWith("169.254")) {
                            return ip;
                        }
                    }
                }
            }
        } catch (SocketException e) {
            System.err.println("Erreur lors de la récupération de l'IP : " + e.getMessage());
        }
        return "127.0.0.1";
    }
    private boolean isLocalAddress(String ip) {
        if (ip == null) return true;
        
        // Recharger les IPs locales à chaque vérification pour gérer les changements réseau
        List<String> currentLocalIPs = getAllLocalIPAddresses();
        
        for (String localIP : currentLocalIPs) {
            if (ip.equals(localIP)) {
                return true;
            }
        }
        
        // Vérifier aussi les adresses loopback
        if (ip.startsWith("127.") || ip.equals("localhost")) {
            return true;
        }
        
        // Vérifier les adresses Docker/virtuelles courantes
        if (ip.startsWith("172.17.") || ip.startsWith("172.18.") || ip.startsWith("172.19.")) {
            return true;
        }
        
        return false;
    }
    
    public String getLocalIP() {
        return getLocalIPAddress();
    }
    
    public void sendBroadcast(String message) {
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setBroadcast(true);
            socket.setSoTimeout(5000);
            
            byte[] data = message.getBytes();
            InetAddress broadcastIP = InetAddress.getByName("255.255.255.255");
            DatagramPacket packet = new DatagramPacket(data, data.length, broadcastIP, port);
            
            System.out.println("Envoi du broadcast sur le port " + port + " : " + message);
            for (int i = 0; i < 13; i++) {
                socket.send(packet);
            }
            
            // Écoute des réponses
            listenForResponses(socket, 2000);
            
        } catch (Exception e) {
            System.err.println("Erreur lors de l'envoi du broadcast : " + e.getMessage());
        }
    }
    
    private void listenForResponses(DatagramSocket socket, int timeoutMillis) {
        try {
            socket.setSoTimeout(timeoutMillis);
            byte[] buffer = new byte[1024];
            long endTime = System.currentTimeMillis() + timeoutMillis;
            
            while (System.currentTimeMillis() < endTime) {
                DatagramPacket response = new DatagramPacket(buffer, buffer.length);
                
                try {
                    socket.receive(response);
                    String responseMessage = new String(response.getData(), 0, response.getLength());
                    String ip = response.getAddress().getHostAddress();
                    // Toujours utiliser le port FIXE pour les réponses
                    int senderPort = FIXED_PORT;
                    
                    System.out.println("Réponse reçue de " + ip + ":" + senderPort + " : " + responseMessage);
                    
                    // Ignorer les adresses locales (127.0.0.1, localhost, notre propre IP)
                    if (isLocalAddress(ip)) {
                        System.out.println("⚠️ Ignoré (adresse locale) : " + ip);
                        continue;
                    }
                    
                    synchronized (lock) {
                        if (!peerExists(ip, senderPort)) {
                            Peer peer = new Peer(ip, senderPort, PeerStatus.CONNECTED);
                            peers.add(peer);
                            System.out.println("Nouveau peer connecté : " + ip + ":" + senderPort);
                            afficherPeers();
                        } else {
                            updatePeerStatus(ip, senderPort, PeerStatus.CONNECTED);
                        }
                    }
                    
                } catch (java.net.SocketTimeoutException e) {
                    break;
                }
            }
            
        } catch (Exception e) {
            System.err.println("Erreur lors de l'écoute des réponses : " + e.getMessage());
        }
    }
    
    public void startBroadcastListener() {
        executor.submit(() -> {
            try (DatagramSocket socket = new DatagramSocket(port)) {
                socket.setBroadcast(true);
                System.out.println("Serveur d'écoute démarré sur le port FIXE " + port);
                
                byte[] buffer = new byte[1024];
                
                while (running) {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    
                    try {
                        socket.receive(packet);
                        String message = new String(packet.getData(), 0, packet.getLength());
                        String ip = packet.getAddress().getHostAddress();
                        // Toujours utiliser le port FIXE
                        int senderPort = FIXED_PORT;
                        
                        System.out.println("Broadcast reçu de " + ip + ":" + senderPort + " : " + message);
                        
                        // Ignorer les adresses locales (127.0.0.1, localhost, notre propre IP)
                        if (isLocalAddress(ip)) {
                            System.out.println("⚠️ Ignoré (adresse locale) : " + ip);
                            continue;
                        }
                        
                        // Ne pas répondre aux ACK (ce sont des réponses, pas des requêtes)
                        // Sinon on crée une boucle infinie ACK -> ACK -> ACK...
                        if (!message.equals("ACK")) {
                            // Répondre uniquement aux requêtes de découverte
                            sendResponse(socket, packet.getAddress(), FIXED_PORT, "ACK");
                        }
                        
                        synchronized (lock) {
                            if (!peerExists(ip, senderPort)) {
                                Peer peer = new Peer(ip, senderPort, PeerStatus.CONNECTED);
                                peers.add(peer);
                                System.out.println("Peer ajouté depuis broadcast : " + ip + ":" + senderPort);
                                afficherPeers();
                            }
                        }
                        
                    } catch (Exception e) {
                        if (running) {
                            System.err.println("Erreur lors de la réception : " + e.getMessage());
                        }
                    }
                }
                
            } catch (Exception e) {
                System.err.println("Erreur du serveur d'écoute : " + e.getMessage());
            }
        });
    }
    
    private void sendResponse(DatagramSocket socket, InetAddress address, int port, String message) {
        try {
            byte[] data = message.getBytes();
            // Toujours utiliser le port FIXE
            DatagramPacket response = new DatagramPacket(data, data.length, address, FIXED_PORT);
            socket.send(response);
            System.out.println("Réponse envoyée à " + address.getHostAddress() + ":" + FIXED_PORT);
        } catch (Exception e) {
            System.err.println("Erreur lors de l'envoi de la réponse : " + e.getMessage());
        }
    }
    
    private boolean peerExists(String ip, int port) {
        for (Peer p : peers) {
            if (p.getIp().equals(ip) && p.getPort() == port) {
                return true;
            }
        }
        return false;
    }
    
    private void updatePeerStatus(String ip, int port, PeerStatus status) {
        for (Peer p : peers) {
            if (p.getIp().equals(ip) && p.getPort() == port) {
                p.setStatus(status);
                break;
            }
        }
    }
    
    public void afficherPeers() {
        System.out.println("=== Liste des peers connectés ===");
        synchronized (lock) {
            if (peers.isEmpty()) {
                System.out.println("Aucun peer connecté");
            } else {
                for (Peer p : peers) {
                    System.out.println(
                        " - IP: " + p.getIp()
                        + " | Port: " + p.getPort()
                        + " | Status: " + p.getStatus());
                }
            }
        }
        System.out.println("=================================");
    }
    
    public List<Peer> getPeers() {
        synchronized (lock) {
            return new ArrayList<>(peers);
        }
    }
    
    public void clearPeers() {
        synchronized (lock) {
            peers.clear();
            System.out.println("Liste des peers vidée");
        }
    }
    
    public void stop() {
        running = false;
        executor.shutdownNow();
    }
    
    public static void main(String[] args) {
        BroadcastUDP broadcastUDP = new BroadcastUDP();
        
        // Démarrer l'écoute des broadcasts
        broadcastUDP.startBroadcastListener();
        
        // Attendre un peu avant d'envoyer le premier broadcast
        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        // Envoyer un broadcast
        broadcastUDP.sendBroadcast("DISCOVERY_REQUEST");
        
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
        
        // Afficher l'état final
        broadcastUDP.afficherPeers();
        
        broadcastUDP.stop();
    }
}