package network;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

import files.Chunk;

public class FileServer {

    private int port;

    public FileServer(int port) {
        this.port = port;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serveur en écoute sur le port " + port);
            while (true) {
                try {
                    Socket socket = serverSocket.accept();
                    System.out.println("Client connecté");
                    handleClient(socket);
                    socket.close();
                } catch (IOException e) {
                    System.err.println("Erreur lors de la réception d'un client : " + e.getMessage());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // private void receiveFile(Socket socket) {
    // try (
    // DataInputStream dis = new DataInputStream(socket.getInputStream());
    // FileOutputStream fos = new FileOutputStream("fichier_recu.da");) {
    // long fileSize = dis.readLong();
    // byte[] buffer = new byte[4096];
    // int read;
    // long remaining = fileSize;

    // while ((read = dis.read(buffer, 0, (int) Math.min(buffer.length, remaining)))
    // > 0) {
    // fos.write(buffer, 0, read);
    // remaining -= read;
    // }

    // System.out.println("Fichier reçu avec succès");

    // } catch (IOException e) {
    // e.printStackTrace();
    // }
    // }

    private void handleClient(Socket socket) {
        try (
                DataInputStream dis = new DataInputStream(socket.getInputStream());
                DataOutputStream dos = new DataOutputStream(socket.getOutputStream())) {
            
            // Lire le type de requête (nombre de chunks demandés)
            int nbChunksDemandes = dis.readInt();
            
            // Si nbChunksDemandes == -1, c'est une réception de chunk
            if (nbChunksDemandes == -1) {
                // === RÉCEPTION D'UN CHUNK ===
                String fileName = dis.readUTF();
                int index = dis.readInt();
                int dataLength = dis.readInt();
                byte[] data = new byte[dataLength];
                dis.readFully(data);

                Chunk chunk = new Chunk(fileName, index, data);
                chunk.saveToFile("chunks");
                System.out.println("Chunk reçu : " + chunk.getFileName() + " index=" + chunk.getIndex());
                
            } else {
                // === ENVOI DE CHUNKS ===
                System.out.println("Nombre de chunks demandés : " + nbChunksDemandes);

                // Lire les hashes des chunks demandés
                String[] chunkHashes = new String[nbChunksDemandes];
                for (int i = 0; i < nbChunksDemandes; i++) {
                    chunkHashes[i] = dis.readUTF();
                }

                // Compter les chunks disponibles
                File dir = new File("chunks");
                int chunksDisponibles = 0;
                for (String hash : chunkHashes) {
                    File f = new File(dir, hash);
                    if (f.exists()) {
                        chunksDisponibles++;
                    }
                }

                // Envoyer le nombre de chunks disponibles
                dos.writeInt(chunksDisponibles);

                // Envoyer les chunks
                for (String hash : chunkHashes) {
                    File f = new File(dir, hash);
                    if (f.exists()) {
                        Chunk chunk = Chunk.loadRawFromFile(f);
                        dos.writeUTF(hash);
                        dos.writeInt(chunk.getData().length);
                        dos.write(chunk.getData());
                        System.out.println("Chunk envoyé : " + hash);
                    }
                }

                dos.flush();
                System.out.println("Transfert terminé");
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {

        FileServer fileServer = new FileServer(9176);
        fileServer.start();
    }
}
