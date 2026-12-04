import java.util.*;

public class LSH {
    private final BitSet[] sigs;
    private final String[] names;
    private final Map<String, Integer> index = new HashMap<>();
    private final int bands, rows, k;
    private final List<Map<BitSet, List<Integer>>> tables = new ArrayList<>();

    // Required constructor. Infers k from the signatures, which can undercount if
    // every signature ends in zero bits; prefer the 4-argument constructor.
    public LSH(BitSet[] simHashMatrix, String[] docNames, int bands) {
        this(simHashMatrix, docNames, bands, inferK(simHashMatrix, bands));
    }

    public LSH(BitSet[] simHashMatrix, String[] docNames, int bands, int k) {
        this.sigs = simHashMatrix;
        this.names = docNames;
        this.bands = bands;
        this.k = k;
        this.rows = k / bands;
        for (int i = 0; i < docNames.length; i++) index.put(docNames[i], i);
        for (int j = 0; j < bands; j++) {
            Map<BitSet, List<Integer>> t = new HashMap<>();
            for (int i = 0; i < sigs.length; i++) {
                BitSet key = sigs[i].get(j * rows, (j + 1) * rows);
                t.computeIfAbsent(key, x -> new ArrayList<>()).add(i);
            }
            tables.add(t);
        }
    }

    public ArrayList<String> candidateList(String docName) {
        int id = index.get(docName);
        Set<Integer> found = new LinkedHashSet<>();
        for (int j = 0; j < bands; j++) {
            BitSet key = sigs[id].get(j * rows, (j + 1) * rows);
            List<Integer> bucket = tables.get(j).get(key);
            if (bucket != null) found.addAll(bucket);
        }
        found.remove(id);
        ArrayList<String> out = new ArrayList<>();
        for (int i : found) out.add(names[i]);
        return out;
    }

    public ArrayList<String> reduceFP(String docName, ArrayList<String> possibleSimilar, double s) {
        BitSet a = sigs[index.get(docName)];
        ArrayList<String> out = new ArrayList<>();
        for (String c : possibleSimilar) {
            BitSet x = (BitSet) a.clone();
            x.xor(sigs[index.get(c)]);
            double est = (k - x.cardinality()) / (double) k;
            if (est >= s) out.add(c);
        }
        return out;
    }

    // Statistics for the report: number of non-empty buckets in each table.
    public int[] bucketCounts() {
        int[] c = new int[bands];
        for (int j = 0; j < bands; j++) c[j] = tables.get(j).size();
        return c;
    }

    public int maxBucketSize() {
        int m = 0;
        for (Map<BitSet, List<Integer>> t : tables)
            for (List<Integer> l : t.values()) m = Math.max(m, l.size());
        return m;
    }

    private static int inferK(BitSet[] m, int bands) {
        int max = 0;
        for (BitSet b : m) max = Math.max(max, b.length());
        return ((max + bands - 1) / bands) * bands;
    }
}