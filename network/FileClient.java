package network;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import files.Chunk;
import files.ChunkInfo;
import files.FileAssembler;
import peer.Peer;
import peer.PeerStatus;

public class FileClient {

    private String host;
    private int port;

    public FileClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    public void sendFile(String filePath) {
        File file = new File(filePath);

        try (
                Socket socket = new Socket(host, port);
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                FileInputStream fis = new FileInputStream(file)) {
            dos.writeLong(file.length());

            byte[] buffer = new byte[4096];
            int read;

            while ((read = fis.read(buffer)) > 0) {
                dos.write(buffer, 0, read);
            }

            System.out.println("Fichier envoyé avec succès");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // envoyer chunk
    public void sendChunk(String ip, int port, Chunk chunk) {
        try (
                Socket socket = new Socket(ip, port);
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {
            // Signal -1 pour indiquer une réception de chunk côté serveur
            dos.writeInt(-1);
            // Envoi du nom du fichier
            dos.writeUTF(chunk.getFileName());
            // Envoi de l'index du chunk
            dos.writeInt(chunk.getIndex());
            // Envoi des données du chunk
            dos.writeInt(chunk.getData().length);
            dos.write(chunk.getData());
            dos.flush();

            System.out.println("Chunk envoyé : " + chunk.getFileName() + " index=" + chunk.getIndex());

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // recevoir chunk

    public static FileAssembler demanderChunks(Map<Peer, ChunkInfo> peerChunkMap, int totalChunks) {

        FileAssembler assembler = new FileAssembler("fichier_assemble", totalChunks);

        for (Map.Entry<Peer, ChunkInfo> entry : peerChunkMap.entrySet()) {
            Peer peer = entry.getKey();
            ChunkInfo info = entry.getValue();
            String hash = info.getHash();
            int index = info.getIndex();

            try (
                    Socket socket = new Socket(peer.getIp(), peer.getPort());
                    DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
                    DataInputStream dis = new DataInputStream(socket.getInputStream())) {

                // Demander un seul chunk à ce peer
                dos.writeInt(1);
                dos.writeUTF(hash);
                dos.flush();

                // Recevoir le nombre de chunks disponibles
                int nbChunks = dis.readInt();

                if (nbChunks > 0) {
                    String receivedHash = dis.readUTF();
                    int length = dis.readInt();
                    byte[] data = new byte[length];
                    dis.readFully(data);

                    Chunk chunk = new Chunk("fichier_assemble", index, data);
                    assembler.addChunk(chunk);
                    System.out.println("Chunk reçu de " + peer.getIp() + ":" + peer.getPort() +
                            " | hash=" + receivedHash + " | index=" + index);
                } else {
                    System.out.println("Chunk non disponible sur " + peer.getIp() + ":" + peer.getPort());
                }

            } catch (IOException e) {
                System.err.println("Erreur avec peer " + peer.getIp() + ":" + peer.getPort() + " - " + e.getMessage());
            }
        }

        System.out.println("Téléchargement terminé : " + assembler.isComplete());
        return assembler;
    }
}
