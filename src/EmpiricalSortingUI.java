import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;

public class EmpiricalSortingUI extends JFrame {
    private final JRadioButton quickSortBtn, mergeSortBtn, insertionSortBtn;
    private final JButton uploadButton, sortButton, generateButton, smartSortButton;
    private final JTextArea unsortedArea, sortedArea;
    private final JLabel timeLabel, iterationLabel, comparisonLabel, spaceLabel, dataInfoLabel, complexityLabel;

    private int[] dataArray;
    private String algoUsed;
    private long iterationCount, comparisonCount;
    private double execTime;

    private final SortingAlgorithms sorter = new SortingAlgorithms();
    private final EmpiricalAnalyzer analyzer = new EmpiricalAnalyzer();

    public EmpiricalSortingUI() {
        setTitle("Empirical Study of Sorting Algorithm Performance");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(950, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Top Panel
        JPanel topPanel = new JPanel(new GridLayout(2, 4, 10, 10));
        quickSortBtn = new JRadioButton("Quick Sort", true);
        mergeSortBtn = new JRadioButton("Merge Sort");
        insertionSortBtn = new JRadioButton("Insertion Sort");
        ButtonGroup group = new ButtonGroup();
        group.add(quickSortBtn);
        group.add(mergeSortBtn);
        group.add(insertionSortBtn);

        uploadButton = new JButton("Upload CSV File");
        generateButton = new JButton("Generate Random Data");
        smartSortButton = new JButton("Smart Sort (Auto Select)");
        sortButton = new JButton("Start Sorting");

        topPanel.add(new JLabel("Algorithm:"));
        topPanel.add(quickSortBtn);
        topPanel.add(mergeSortBtn);
        topPanel.add(insertionSortBtn);
        topPanel.add(uploadButton);
        topPanel.add(generateButton);
        topPanel.add(smartSortButton);
        topPanel.add(sortButton);
        add(topPanel, BorderLayout.NORTH);

        // Text Areas
        unsortedArea = createTextArea("Unsorted Data");
        sortedArea = createTextArea("Sorted Data");
        JPanel dataPanel = new JPanel(new GridLayout(1, 2, 10, 10));
        dataPanel.add(new JScrollPane(unsortedArea));
        dataPanel.add(new JScrollPane(sortedArea));
        add(dataPanel, BorderLayout.CENTER);

        // Metrics Panel
        dataInfoLabel = new JLabel("Data Source: None");
        timeLabel = new JLabel("Execution Time: -");
        iterationLabel = new JLabel("Iterations (Moves): -");
        comparisonLabel = new JLabel("Comparisons: -");
        spaceLabel = new JLabel("Approx. Memory: -");
        complexityLabel = new JLabel("Complexity: -");

        JPanel infoPanel = new JPanel(new GridLayout(6, 1, 5, 5));
        infoPanel.setBorder(BorderFactory.createTitledBorder("Performance Metrics"));
        infoPanel.add(dataInfoLabel);
        infoPanel.add(timeLabel);
        infoPanel.add(iterationLabel);
        infoPanel.add(comparisonLabel);
        infoPanel.add(spaceLabel);
        infoPanel.add(complexityLabel);
        add(infoPanel, BorderLayout.SOUTH);

        // Button Actions
        uploadButton.addActionListener(e -> loadCSVFile());
        generateButton.addActionListener(e -> generateRandomData());
        sortButton.addActionListener(e -> startSorting());
        smartSortButton.addActionListener(e -> startSmartSort());

        setVisible(true);
    }

    private JTextArea createTextArea(String title) {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFont(new Font("Monospaced", Font.PLAIN, 12));
        area.setBorder(BorderFactory.createTitledBorder(title));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    /** Single-threaded sorting */
    private void startSorting() {
        if (dataArray == null) {
            JOptionPane.showMessageDialog(this, "Please upload or generate data first!");
            return;
        }

        sortButton.setEnabled(false);
        unsortedArea.setText(Arrays.toString(dataArray));
        sortedArea.setText("Sorting... Please wait...");

        new SwingWorker<int[], Void>() {
            @Override
            protected int[] doInBackground() {
                int[] arr = Arrays.copyOf(dataArray, dataArray.length);
                sorter.resetCounts();

                algoUsed = quickSortBtn.isSelected() ? "Quick Sort"
                        : mergeSortBtn.isSelected() ? "Merge Sort"
                        : "Insertion Sort";

                long startTime = System.nanoTime();
                switch (algoUsed) {
                    case "Quick Sort" -> sorter.quickSort(arr, 0, arr.length - 1);
                    case "Merge Sort" -> sorter.mergeSort(arr, 0, arr.length - 1);
                    case "Insertion Sort" -> sorter.insertionSort(arr);
                }
                execTime = (System.nanoTime() - startTime) / 1e6;
                iterationCount = sorter.iterationCount;
                comparisonCount = sorter.comparisonCount;
                return arr;
            }

            @Override
            protected void done() {
                try {
                    int[] sorted = get();
                    sortedArea.setText(Arrays.toString(sorted));
                    updateMetrics();
                } catch (Exception e) {
                    sortedArea.setText("Error during sorting!");
                } finally {
                    sortButton.setEnabled(true);
                }
            }
        }.execute();
    }

    /** Parallel Smart Sort */
    private void startSmartSort() {
        if (dataArray == null) {
            JOptionPane.showMessageDialog(this, "Please upload or generate data first!");
            return;
        }

        String recommendation = analyzer.recommendAlgorithm(dataArray);
        String algo = recommendation.contains("Insertion") ? "Insertion Sort"
                : recommendation.contains("Merge") ? "Merge Sort"
                : recommendation.contains("Quick") ? "Quick Sort"
                : "Quick Sort";

        JOptionPane.showMessageDialog(this, "Smart Sort selected: " + algo);

        switch (algo) {
            case "Insertion Sort" -> insertionSortBtn.setSelected(true);
            case "Merge Sort" -> mergeSortBtn.setSelected(true);
            case "Quick Sort" -> quickSortBtn.setSelected(true);
        }

        new SwingWorker<int[], Void>() {
            @Override
            protected int[] doInBackground() throws Exception {
                int[] arr = Arrays.copyOf(dataArray, dataArray.length);
                sorter.resetCounts();
                long startTime = System.nanoTime();
                arr = smartSortParallel(arr, algo);
                execTime = (System.nanoTime() - startTime) / 1e6;
                iterationCount = sorter.iterationCount;
                comparisonCount = sorter.comparisonCount;
                return arr;
            }

            @Override
            protected void done() {
                try {
                    int[] sorted = get();
                    sortedArea.setText(Arrays.toString(sorted));
                    updateMetrics();
                } catch (Exception e) {
                    sortedArea.setText("Error during Smart Sort!");
                }
            }
        }.execute();
    }

    /** Parallel Smart Sort Implementation */
    private int[] smartSortParallel(int[] data, String algorithm) throws InterruptedException, ExecutionException {
        int cores = analyzer.getCoresForDataset(data.length);
        System.out.println("Dataset size: " + data.length + " → Using " + cores + " core(s)");
        int chunkSize = (int) Math.ceil((double) data.length / cores);
        int[][] chunks = new int[cores][];

        for (int i = 0; i < cores; i++) {
            int start = i * chunkSize;
            int end = Math.min(data.length, start + chunkSize);
            chunks[i] = Arrays.copyOfRange(data, start, end);
        }

        ExecutorService executor = Executors.newFixedThreadPool(cores);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < cores; i++) {
            final int index = i;
            futures.add(executor.submit(() -> {
                String recommended = analyzer.recommendAlgorithmForChunk(chunks[index]);
                String algoToUse = recommended.contains("Insertion") ? "Insertion Sort"
                        : recommended.contains("Merge") ? "Merge Sort"
                        : recommended.contains("Quick") ? "Quick Sort"
                        : algorithm;

                System.out.println(Thread.currentThread().getName()
                        + " sorting chunk " + index + " using " + algoToUse);

                switch (algoToUse) {
                    case "Quick Sort" -> sorter.quickSort(chunks[index], 0, chunks[index].length - 1);
                    case "Merge Sort" -> sorter.mergeSort(chunks[index], 0, chunks[index].length - 1);
                    case "Insertion Sort" -> sorter.insertionSort(chunks[index]);
                }
            }));
        }

        for (Future<?> f : futures) f.get();
        executor.shutdown();

        return mergeChunks(chunks);
    }

    /** Merge sorted chunks */
    private int[] mergeChunks(int[][] chunks) {
        int[] result = chunks[0];
        for (int i = 1; i < chunks.length; i++)
            result = mergeTwoArrays(result, chunks[i]);
        return result;
    }

    private int[] mergeTwoArrays(int[] a, int[] b) {
        int[] merged = new int[a.length + b.length];
        int i = 0, j = 0, k = 0;
        while (i < a.length && j < b.length) {
            sorter.comparisonCount++;
            merged[k++] = (a[i] <= b[j]) ? a[i++] : b[j++];
            sorter.iterationCount++;
        }
        while (i < a.length) merged[k++] = a[i++];
        while (j < b.length) merged[k++] = b[j++];
        return merged;
    }

    /** CSV and random data */
    private void loadCSVFile() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (BufferedReader br = new BufferedReader(new FileReader(chooser.getSelectedFile()))) {
                String line = br.readLine();
                if (line != null) {
                    dataArray = Arrays.stream(line.split(","))
                            .map(String::trim)
                            .mapToInt(Integer::parseInt)
                            .toArray();
                    updateDataDisplay("CSV", dataArray.length);
                }
            } catch (Exception e) {
                JOptionPane.showMessageDialog(this, "Error reading file!");
            }
        }
    }

    private void generateRandomData() {
        String sizeStr = JOptionPane.showInputDialog(this, "Enter number of elements:");
        if (sizeStr == null) return;

        try {
            int size = Integer.parseInt(sizeStr);
            if (size <= 0) throw new NumberFormatException();
            dataArray = new Random().ints(size, 1, 1000).toArray();
            updateDataDisplay("Random", size);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Enter a valid number!");
        }
    }

    private void updateDataDisplay(String source, int size) {
        unsortedArea.setText(Arrays.toString(dataArray));
        sortedArea.setText("");
        dataInfoLabel.setText("Data Source: " + source + " (" + size + " elements)");

        String recommendation = analyzer.recommendAlgorithm(dataArray);
        JOptionPane.showMessageDialog(this,
                "Smart Analysis Result:\n\n" + recommendation,
                "Algorithm Recommendation",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void updateMetrics() {
        timeLabel.setText(String.format("Execution Time: %.3f ms", execTime));
        iterationLabel.setText("Iterations (Moves): " + iterationCount);
        comparisonLabel.setText("Comparisons: " + comparisonCount);
        spaceLabel.setText(String.format("Approx. Memory: %.0f bytes", estimateMemory()));
        complexityLabel.setText(getDynamicComplexity());
    }

    private double estimateMemory() {
        double base = dataArray.length * Integer.BYTES;
        return "Merge Sort".equals(algoUsed) ? base * 2 : base;
    }

    private String getDynamicComplexity() {
        int n = dataArray.length;
        return switch (algoUsed) {
            case "Quick Sort" -> (comparisonCount < n * Math.log(n) * 1.5)
                    ? "Time: O(n log n) | Space: O(log n)"
                    : "Time: O(n²) (worst case)";
            case "Merge Sort" -> "Time: O(n log n) | Space: O(n)";
            case "Insertion Sort" -> (comparisonCount < n * n * 0.1)
                    ? "Time: O(n) (nearly sorted)"
                    : "Time: O(n²)";
            default -> "-";
        };
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(EmpiricalSortingUI::new);
    }
}
