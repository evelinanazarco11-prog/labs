
import java.util.ArrayList;
import java.util.List;

public class MemoryManager {

    private static class MemoryBlock {

        int start;
        int size;
        Document owner;

        MemoryBlock(int start, int size, Document owner) {
            this.start = start;
            this.size = size;
            this.owner = owner;
        }

        boolean isFree() {
            return owner == null;
        }
    }

    private final int totalMemory = 512;
    private final List<MemoryBlock> blocks = new ArrayList<>();

    private String algorithm = "First Fit";

    public MemoryManager() {
        blocks.add(new MemoryBlock(0, totalMemory, null));
    }

    public void setAlgorithm(String algorithm) {
        this.algorithm = algorithm;
    }

    public boolean allocate(Document document) {

        MemoryBlock selected = null;

        for (MemoryBlock block : blocks) {

            if (!block.isFree() ||
                    block.size < document.getMemoryMB()) {
                continue;
            }

            if (algorithm.equals("First Fit")) {
                selected = block;
                break;
            }

            if (algorithm.equals("Best Fit")) {
                if (selected == null || block.size < selected.size) {
                    selected = block;
                }
            }

            if (algorithm.equals("Worst Fit")) {
                if (selected == null || block.size > selected.size) {
                    selected = block;
                }
            }
        }

        if (selected == null) {
            return false;
        }

        int requested = document.getMemoryMB();

        if (selected.size > requested) {

            MemoryBlock remaining = new MemoryBlock(
                    selected.start + requested,
                    selected.size - requested,
                    null
            );

            blocks.add(blocks.indexOf(selected) + 1, remaining);
        }

        selected.size = requested;
        selected.owner = document;

        return true;
    }

    public void release(Document document) {

        for (MemoryBlock block : blocks) {

            if (block.owner == document) {
                block.owner = null;
                break;
            }
        }

        mergeFreeBlocks();
    }

    private void mergeFreeBlocks() {

        for (int i = 0; i < blocks.size() - 1; i++) {

            MemoryBlock current = blocks.get(i);
            MemoryBlock next = blocks.get(i + 1);

            if (current.isFree() && next.isFree()) {

                current.size += next.size;
                blocks.remove(i + 1);
                i--;
            }
        }
    }

    public int getUsedMemory() {

        int used = 0;

        for (MemoryBlock block : blocks) {
            if (!block.isFree()) {
                used += block.size;
            }
        }

        return used;
    }

    public int getFreeMemory() {
        return totalMemory - getUsedMemory();
    }

    public String getInformation() {

        StringBuilder result = new StringBuilder();

        result.append("MEMORIE TOTALĂ: ")
                .append(totalMemory).append(" MB\n");

        result.append("MEMORIE UTILIZATĂ: ")
                .append(getUsedMemory()).append(" MB\n");

        result.append("MEMORIE LIBERĂ: ")
                .append(getFreeMemory()).append(" MB\n");

        result.append("ALGORITM: ")
                .append(algorithm).append("\n\n");

        result.append("DISTRIBUȚIA BLOCURILOR:\n");

        for (MemoryBlock block : blocks) {

            result.append("Bloc ")
                    .append(block.start)
                    .append(" - ")
                    .append(block.start + block.size - 1)
                    .append(" | ")
                    .append(block.size)
                    .append(" MB | ");

            if (block.isFree()) {
                result.append("LIBER");
            } else {
                result.append(block.owner.getName());
            }

            result.append("\n");
        }

        return result.toString();
    }
}
