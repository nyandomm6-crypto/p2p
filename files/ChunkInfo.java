package files;

public class ChunkInfo {

    private final int index;
    private final String hash;

    public ChunkInfo(int index, String hash) {
        this.index = index;
        this.hash = hash;
    }

    public int getIndex() {
        return index;
    }

    public String getHash() {
        return hash;
    }
}
