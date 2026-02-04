package files;

import java.util.List;

public class FileMetadata {
    private final String fileName;
    private final long fileSize;
    private final String fileHash;
    private List<String> hashes;

    public FileMetadata(String fileName, long fileSize, String fileHash) {
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.fileHash = fileHash;
    }

    public String getFileName() {
        return fileName;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getFileHash() {
        return fileHash;
    }

    public List<String> getHashes() {
        return hashes;
    }

    public void setHashes(List<String> hashes) {
        this.hashes = hashes;
    }

    public int getTotalChunks() {
        return hashes != null ? hashes.size() : 0;
    }
}
