import java.util.Arrays;

public class EmpiricalAnalyzer {
    private final SortingAlgorithms sorter = new SortingAlgorithms();

    // Recommend best algorithm for dataset
    public String recommendAlgorithm(int[] data) {
        if (data == null || data.length == 0) return "No data available";

        int n = data.length;
        boolean sorted = isSorted(data);
        boolean nearlySorted = isNearlySorted(data);
        double duplicateRatio = getDuplicateRatio(data);

        if (sorted) return "Already Sorted → No sorting needed.";
        if (nearlySorted) return "Insertion Sort (best for nearly sorted data)";
        if (duplicateRatio > 0.5) return "Merge Sort (efficient with many duplicates)";
        if (n < 50) return "Insertion Sort (small dataset)";
        if (n <= 2000) return "Merge Sort (medium dataset)";
        return "Quick Sort (large or random dataset)";
    }

    private boolean isSorted(int[] data) {
        for (int i = 0; i < data.length - 1; i++)
            if (data[i] > data[i + 1]) return false;
        return true;
    }

    private boolean isNearlySorted(int[] data) {
        int misplaced = 0;
        for (int i = 0; i < data.length - 1; i++) {
            if (data[i] > data[i + 1]) misplaced++;
            if (misplaced > data.length * 0.05) return false;
        }
        return misplaced > 0 && misplaced <= data.length * 0.05;
    }

    private double getDuplicateRatio(int[] data) {
        int duplicates = 0;
        int[] copy = Arrays.copyOf(data, data.length);
        Arrays.sort(copy);
        for (int i = 0; i < copy.length - 1; i++)
            if (copy[i] == copy[i + 1]) duplicates++;
        return (double) duplicates / data.length;
    }

    /** Returns number of available CPU cores */
    public int getAvailableCores() {
        return Runtime.getRuntime().availableProcessors();
    }

    /** Dynamic core assignment based on dataset size */
    public int getCoresForDataset(int datasetSize) {
        int available = getAvailableCores();
        int cores;

        if (datasetSize < 1000) {
            cores = Math.min(2, available);
        } else if (datasetSize <= 10000) {
            cores = Math.max(2, available / 2);
        } else {
            cores = available;
        }

        System.out.println("Dataset size: " + datasetSize + " → Using " + cores + " core(s)");
        return cores;
    }

    /** Recommend algorithm for a chunk */
    public String recommendAlgorithmForChunk(int[] chunk) {
        return recommendAlgorithm(chunk);
    }
}
