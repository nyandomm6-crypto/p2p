package security;

import java.util.List;

import files.Chunk;

public class IntegrityChecker {
    public boolean verifyChunk(byte[] data, String expectedHash) {
        return HashUtils.sha256(data).equals(expectedHash);
    }

    public static boolean verifyFile(List<Chunk> chunks) {

        if (chunks == null || chunks.isEmpty()) {
            return false;
        }

        for (Chunk chunk : chunks) {

            // 1. Recalculer le hash du chunk
            String computedHash = HashUtils.sha256(chunk.getData());

            // 2. Comparer avec le hash attendu
            if (!computedHash.equals(chunk.getHash())) {
                System.err.println(
                        "Chunk corrompu : index=" + chunk.getIndex());
                return false;
            }
        }

        // 3. Tous les chunks sont valides
        System.out.println("Fichier vérifié avec succès.");
        return true;
    }
}
