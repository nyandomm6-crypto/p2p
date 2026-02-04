package files;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class FileAssembler {

    private final String fileName;
    private final int totalChunks;
    private final Map<Integer, Chunk> chunks = new ConcurrentHashMap<>();

    public FileAssembler(String fileName, int totalChunks) {
        this.fileName = fileName;
        this.totalChunks = totalChunks;
    }

   
    public void addChunk(Chunk chunk) {
        if (chunk == null) return;
        chunks.put(chunk.getIndex(), chunk);
    }

    /**
     * Vérifie si tous les chunks sont présents
     */
    public boolean isComplete() {
        return chunks.size() == totalChunks;
    }

    /**
     * Assemble le fichier final
     */
    public void assemble(File outputFile) throws Exception {
        if (!isComplete()) {
            throw new IllegalStateException("File is not complete");
        }

        try (FileOutputStream fos = new FileOutputStream(outputFile)) {
            for (int i = 0; i < totalChunks; i++) {
                Chunk chunk = chunks.get(i);
                if (chunk == null) {
                    throw new IllegalStateException("Missing chunk " + i);
                }
                fos.write(chunk.getData());
            }
        }
    }
}
