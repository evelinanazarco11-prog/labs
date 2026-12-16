
import java.util.*;

public class MemoryManager {

    private static final int TOTAL_MEMORY = 20;

    private static class Block {
        int start;
        int size;

        Block(int start, int size) {
            this.start = start;
            this.size = size;
        }
    }

    private final List<Block> freeBlocks = new ArrayList<>();
    private final Map<Document, Block> allocated = new HashMap<>();

    public MemoryManager() {
        freeBlocks.add(new Block(0, TOTAL_MEMORY));
    }

    public synchronized boolean allocate(
            Document document, String algorithm) {

        if (allocated.containsKey(document)) {
            return true;
        }

        int selected = -1;
        int required = document.getMemoryMB();

        for (int i = 0; i < freeBlocks.size(); i++) {
            if (freeBlocks.get(i).size >= required) {
                if (selected == -1) {
                    selected = i;
                } else if ("Best Fit".equals(algorithm)
                        && freeBlocks.get(i).size < freeBlocks.get(selected).size) {
                    selected = i;
                } else if ("Worst Fit".equals(algorithm)
                        && freeBlocks.get(i).size > freeBlocks.get(selected).size) {
                    selected = i;
                }
            }
        }

        if (selected == -1) {
            return false;
        }

        Block block = freeBlocks.get(selected);
        Block used = new Block(block.start, required);

        block.start += required;
        block.size -= required;

        if (block.size == 0) {
            freeBlocks.remove(selected);
        }

        allocated.put(document, used);
        return true;
    }

    public synchronized void release(Document document) {
        Block block = allocated.remove(document);

        if (block == null) {
            return;
        }

        freeBlocks.add(new Block(block.start, block.size));
        mergeFreeBlocks();
    }

    private void mergeFreeBlocks() {
        freeBlocks.sort(Comparator.comparingInt(b -> b.start));

        for (int i = 0; i < freeBlocks.size() - 1; ) {
            Block current = freeBlocks.get(i);
            Block next = freeBlocks.get(i + 1);

            if (current.start + current.size == next.start) {
                current.size += next.size;
                freeBlocks.remove(i + 1);
            } else {
                i++;
            }
        }
    }

    public synchronized int getUsedMemory() {
        int used = 0;

        for (Block block : allocated.values()) {
            used += block.size;
        }

        return used;
    }

    public synchronized int getFreeMemory() {
        return TOTAL_MEMORY - getUsedMemory();
    }

    public int getTotalMemory() {
        return TOTAL_MEMORY;
    }

    public synchronized int getAllocatedCount() {
        return allocated.size();
    }

    public synchronized String getBlocksInfo() {
        if (freeBlocks.isEmpty()) {
            return "Nu există blocuri libere.";
        }

        StringBuilder result = new StringBuilder();

        for (Block block : freeBlocks) {
            result.append("Bloc ")
                    .append(block.start)
                    .append(" - ")
                    .append(block.start + block.size - 1)
                    .append(": ")
                    .append(block.size)
                    .append(" MB\n");
        }

        return result.toString();
    }
}
