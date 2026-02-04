package peer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class PeerManager {

    private List<Peer> peers;

    public PeerManager() {
        // Thread-safe pour réseau
        this.peers = new CopyOnWriteArrayList<>();
    }

    // Ajouter un peer
    public void addPeer(Peer peer) {
        if (peer != null && !peers.contains(peer)) {
            peers.add(peer);
        }
    }

    // Retirer un peer
    public void removePeer(Peer peer) {
        peers.remove(peer);
    }

    // Tous les peers
    public List<Peer> getPeers() {
        return new ArrayList<>(peers);
    }

    // Peers actifs
    public List<Peer> getActivePeers() {
        List<Peer> activePeers = new ArrayList<>();
        for (Peer peer : peers) {
            if (peer.getStatus() == PeerStatus.CONNECTED) {
                activePeers.add(peer);
            }
        }
        return activePeers;
    }

    // Peer ne répond plus
    public void markPeerAsDead(Peer peer) {
        peer.setStatus(PeerStatus.DISCONNECTED);
        System.out.println("Peer marqué DISCONNECTED: " + peer.getIp() + ":" + peer.getPort());
    }
}