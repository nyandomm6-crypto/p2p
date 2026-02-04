package files;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

import security.HashUtils;

public class Chunk {
    private final String fileName;
    private final int chunkIndex;
    private final byte[] data;

    public Chunk(String fileName, int chunkIndex, byte[] data) {
        this.fileName = fileName;
        this.chunkIndex = chunkIndex;
        this.data = data;
    }

    public String getFileName() {
        return fileName;
    }

    public int getIndex() {
        return chunkIndex;
    }

    public byte[] getData() {
        return data;
    }

    public String getHash() {
        return HashUtils.sha256(data);
    }

    // Sauvegarde brute (données uniquement, nom = hash)
    public void saveToFile(String directory) {
        try {
            java.io.File dir = new java.io.File(directory);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            java.nio.file.Files.write(
                java.nio.file.Paths.get(directory, getHash()), data);
        } catch (java.io.IOException e) {
            System.err.println("Erreur lors de l'enregistrement du chunk : " + e.getMessage());
        }
    }

    // Sauvegarde avec métadonnées (pour transfert réseau)
    public void saveToFileWithMetadata(String directory) {
        try {
            java.io.File dir = new java.io.File(directory);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            try (java.io.DataOutputStream dos = new java.io.DataOutputStream(
                    new java.io.FileOutputStream(new java.io.File(directory, getHash())))) {
                dos.writeUTF(fileName);
                dos.writeInt(chunkIndex);
                dos.writeInt(data.length);
                dos.write(data);
            }
        } catch (java.io.IOException e) {
            System.err.println("Erreur lors de l'enregistrement du chunk : " + e.getMessage());
        }
    }

    public static Chunk loadFromFile(File file) throws IOException {
        try (DataInputStream dis =
                     new DataInputStream(
                         new BufferedInputStream(
                             new FileInputStream(file)))) {

            String fileName = dis.readUTF();
            int index = dis.readInt();
            int length = dis.readInt();
            byte[] data = new byte[length];
            dis.readFully(data);

            return new Chunk(fileName, index, data);
        }
    }

    // Charger un chunk brut (fichier = données brutes, nom = hash)
    public static Chunk loadRawFromFile(File file) throws IOException {
        byte[] data = java.nio.file.Files.readAllBytes(file.toPath());
        String hash = file.getName(); // le nom du fichier est le hash
        return new Chunk(hash, 0, data);
    }
}
