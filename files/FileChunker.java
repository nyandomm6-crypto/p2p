package files;

import security.HashUtils;
import network.BroadcastUDP;
import network.FileClient;
import peer.Peer;
import peer.PeerStatus;

import java.io.*;
import java.nio.file.Files;
import java.util.*;

public class FileChunker {

    private static final int CHUNK_SIZE = 512 * 1024;

    private final List<Chunk> chunks = new ArrayList<>();
    private FileMetadata metadata;

    public FileMetadata splitFile(File file) throws Exception {
        chunks.clear();
        List<String> chunkHashes = new ArrayList<>();

        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[CHUNK_SIZE];
            int bytesRead;
            int index = 0;

            while ((bytesRead = fis.read(buffer)) != -1) {
                byte[] data = Arrays.copyOf(buffer, bytesRead);
                Chunk chunk = new Chunk(file.getName(), index++, data);
                chunks.add(chunk);
                chunkHashes.add(chunk.getHash());
            }
        }

        String fileHash = HashUtils.sha256(Files.readAllBytes(file.toPath()));
        metadata = new FileMetadata(file.getName(), file.length(), fileHash);
        metadata.setHashes(chunkHashes);

        return metadata;
    }

    public void saveChunksLocally(String directory) {
        for (Chunk chunk : chunks) {
            chunk.saveToFile(directory);
        }
        System.out.println(chunks.size() + " chunks sauvegardés dans " + directory);
    }

    public static List<Peer> genererListePeers(List<Peer> allPeers, int nbChunks) {
        List<Peer> connectedPeers = new ArrayList<>();
        List<String> localIPs = BroadcastUDP.getAllLocalIPAddresses();
        
        for (Peer peer : allPeers) {
            if (peer.getStatus() == PeerStatus.CONNECTED) {
                // Vérifier que ce n'est pas une IP locale
                String peerIP = peer.getIp();
                boolean isLocal = false;
                
                for (String localIP : localIPs) {
                    if (peerIP.equals(localIP)) {
                        isLocal = true;
                        break;
                    }
                }
                
                // Ignorer aussi les IPs Docker/virtuelles
                if (peerIP.startsWith("172.17.") || peerIP.startsWith("172.18.") || peerIP.startsWith("127.")) {
                    isLocal = true;
                }
                
                if (!isLocal) {
                    connectedPeers.add(peer);
                }
            }
        }

        if (connectedPeers.isEmpty()) {
            return new ArrayList<>();
        }

        int nbPeers = connectedPeers.size();
        List<Peer> peerList = new ArrayList<>();

        for (int i = 0; i < nbChunks; i++) {
            Peer p = connectedPeers.get(i % nbPeers);
            peerList.add(new Peer(p.getIp(), p.getPort(), PeerStatus.CONNECTED));
        }

        return peerList;
    }

    public Map<Peer, ChunkInfo> mizara(
            List<Peer> allPeers,
            FileChunker chunker,
            FileMetadata metadata) {

        int nbChunks = chunker.getChunks().size();
        List<Peer> peers = genererListePeers(allPeers, nbChunks);

        if (peers.isEmpty()) {
            return new HashMap<>();
        }

        Map<Peer, ChunkInfo> peerChunkMap = new LinkedHashMap<>();
        List<ChunkInfo> chunkOrder = new ArrayList<>();

        Iterator<Chunk> chunkIterator = chunker.getChunks().iterator();
        Iterator<Peer> peerIterator = peers.iterator();

        while (chunkIterator.hasNext() && peerIterator.hasNext()) {
            Chunk chunk = chunkIterator.next();
            Peer peer = peerIterator.next();

            ChunkInfo info = new ChunkInfo(chunk.getIndex(), chunk.getHash());
            peerChunkMap.put(peer, info);
            chunkOrder.add(info);

            // Envoyer le chunk au peer distant (sans sauvegarde locale)
            FileClient client = new FileClient(peer.getIp(), peer.getPort());
            client.sendChunk(peer.getIp(), peer.getPort(), chunk);

            chunkIterator.remove();
        }

        enregistrerMetadonnees(metadata, chunkOrder, peerChunkMap);
        return peerChunkMap;
    }

    public void enregistrerMetadonnees(
            FileMetadata metadata,
            List<ChunkInfo> chunkOrder,
            Map<Peer, ChunkInfo> peerChunkMap) {

        File metaDir = new File("metaData");
        if (!metaDir.exists()) {
            metaDir.mkdirs();
        }

        File metaFile = new File(metaDir, metadata.getFileName() + ".meta.txt");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(metaFile))) {

            writer.write("Fichier: " + metadata.getFileName());
            writer.newLine();
            writer.write("Taille: " + metadata.getFileSize() + " octets");
            writer.newLine();
            writer.write("Hash fichier: " + metadata.getFileHash());
            writer.newLine();
            writer.write("Nombre de chunks: " + chunkOrder.size());
            writer.newLine();
            writer.newLine();

            writer.write("=== Hashes des chunks (dans l'ordre) ===");
            writer.newLine();

            chunkOrder.sort(Comparator.comparingInt(ChunkInfo::getIndex));
            for (ChunkInfo info : chunkOrder) {
                writer.write("Chunk " + info.getIndex() + ": " + info.getHash());
                writer.newLine();
            }

            writer.newLine();
            writer.write("=== Distribution aux peers ===");
            writer.newLine();

            for (Map.Entry<Peer, ChunkInfo> entry : peerChunkMap.entrySet()) {
                ChunkInfo info = entry.getValue();
                Peer peer = entry.getKey();

                writer.write(
                        "Peer: " + peer.getIp() + ":" + peer.getPort() +
                        " | Chunk #" + info.getIndex() +
                        " | Hash: " + info.getHash()
                );
                writer.newLine();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void afficherMap(Map<Peer, ChunkInfo> peerChunkMap) {
        for (Map.Entry<Peer, ChunkInfo> entry : peerChunkMap.entrySet()) {
            ChunkInfo info = entry.getValue();
            Peer peer = entry.getKey();

            System.out.println(
                    "Peer: " + peer.getIp() +
                    " | Chunk #" + info.getIndex() +
                    " | Hash: " + info.getHash()
            );
        }
    }

    public static Map<Peer, ChunkInfo> lireMetadonnees(String metaFilePath) {
        Map<Peer, ChunkInfo> peerChunkMap = new LinkedHashMap<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(metaFilePath))) {
            String line;
            boolean inDistribution = false;

            while ((line = reader.readLine()) != null) {
                if (line.contains("=== Distribution aux peers ===")) {
                    inDistribution = true;
                    continue;
                }

                if (inDistribution && line.startsWith("Peer:")) {
                    String[] parts = line.split("\\|");

                    String[] ipPort = parts[0].replace("Peer:", "").trim().split(":");
                    String ip = ipPort[0];
                    int port = Integer.parseInt(ipPort[1]);

                    int index = Integer.parseInt(parts[1].replace("Chunk #", "").trim());
                    String hash = parts[2].replace("Hash:", "").trim();

                    peerChunkMap.put(
                            new Peer(ip, port, PeerStatus.CONNECTED),
                            new ChunkInfo(index, hash)
                    );
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return peerChunkMap;
    }

    public List<Chunk> getChunks() {
        return chunks;
    }

    public FileMetadata getMetadata() {
        return metadata;
    }
}
