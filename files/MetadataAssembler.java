package files;

import network.FileClient;
import peer.Peer;
import peer.PeerStatus;

import java.io.*;
import java.util.*;

public class MetadataAssembler {

    public static void assemblerDepuisMetadata(
            String metaFilePath,
            String outputDirectory,
            String outputFileName) throws Exception {

        Map<Integer, ChunkInfo> orderedChunks = new TreeMap<>();
        Map<Peer, ChunkInfo> peerChunkMap = new LinkedHashMap<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(metaFilePath))) {
            String line;
            boolean inDistribution = false;

            while ((line = reader.readLine()) != null) {

                if (line.startsWith("Chunk ")) {
                    // Chunk X: hash
                    String[] parts = line.split(":");
                    int index = Integer.parseInt(
                            parts[0].replace("Chunk", "").trim()
                    );
                    String hash = parts[1].trim();
                    orderedChunks.put(index, new ChunkInfo(index, hash));
                }

                if (line.contains("=== Distribution aux peers ===")) {
                    inDistribution = true;
                    continue;
                }

                if (inDistribution && line.startsWith("Peer:")) {
                    // Peer: ip:port | Chunk #index | Hash: hash
                    String[] parts = line.split("\\|");

                    String[] ipPort = parts[0]
                            .replace("Peer:", "")
                            .trim()
                            .split(":");

                    String ip = ipPort[0];
                    int port = Integer.parseInt(ipPort[1]);

                    int index = Integer.parseInt(
                            parts[1].replace("Chunk #", "").trim()
                    );

                    String hash = parts[2].replace("Hash:", "").trim();

                    Peer peer = new Peer(ip, port, PeerStatus.CONNECTED);
                    peerChunkMap.put(peer, new ChunkInfo(index, hash));
                }
            }
        }

        if (peerChunkMap.isEmpty()) {
            throw new IllegalStateException("Aucun chunk trouvé dans les métadonnées");
        }

        FileAssembler assembler = FileClient.demanderChunks(
                peerChunkMap,
                orderedChunks.size()
        );

        File outDir = new File(outputDirectory);
        if (!outDir.exists()) {
            outDir.mkdirs();
        }

        File outputFile = new File(outDir, outputFileName);
        assembler.assemble(outputFile);

        System.out.println("✅ Fichier assemblé : " + outputFile.getAbsolutePath());
    }

    public static void main(String[] args) {
    try {
        MetadataAssembler.assemblerDepuisMetadata(
                "metaData/JUST ONE KISS (lyrics) ｜ Loving Caliber feat. Mia Niles [mDZV7qgLfxg].mp4.meta.txt",
                "downloaded",
                "tss.mp4"
        );
    } catch (Exception e) {
        e.printStackTrace();
    }
}

}
