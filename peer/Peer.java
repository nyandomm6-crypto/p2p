package peer;

public class Peer {

    private String ip;
    private int port;
    private PeerStatus status;

    public Peer(String ip, int port, PeerStatus status) {
        this.ip = ip;
        this.port = port;
        this.status = status;
    }

    public String getIp() {
        return ip;
    }

    public int getPort() {
        return port;
    }

    public PeerStatus getStatus() {
        return status;
    }

    public void setStatus(PeerStatus status) {
        this.status = status;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public void setPort(int port) {
        this.port = port;
    }

}