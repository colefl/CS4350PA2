import java.io.*;
import java.util.*;

public class SimHash {
    private final int k, d;
    private final String[] names;
    private final double[][] vecs;
    private final double[][] planes;          // k x d
    private final BitSet[] sigs;
    private final Map<String,Integer> index = new HashMap<>();

    public SimHash(String embeddingsFile, int k) throws IOException {
        this.k = k;
        List<String> nameList = new ArrayList<>();
        List<double[]> vecList = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(embeddingsFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split(",");
                nameList.add(parts[0].trim());
                double[] v = new double[parts.length - 1];
                for (int j = 1; j < parts.length; j++)
                    v[j - 1] = Double.parseDouble(parts[j].trim());
                vecList.add(v);
            }
        }
        int n = nameList.size();
        names = nameList.toArray(new String[0]);
        vecs = vecList.toArray(new double[0][]);
        d = vecs[0].length;
        for (int i = 0; i < n; i++) index.put(names[i], i);

        Random rng = new Random(12345); //fixed seed for reproducibility. Can change to commented if want to show it working on different seeds
        //Random rng = new Random();
        planes = new double[k][d];
        for (int i = 0; i < k; i++)
            for (int j = 0; j < d; j++)
                planes[i][j] = rng.nextGaussian();

        sigs = new BitSet[n];
        for (int i = 0; i < n; i++) sigs[i] = computeSig(vecs[i]);
    }

    private BitSet computeSig(double[] v) {
        BitSet b = new BitSet(k);
        for (int i = 0; i < k; i++) {
            double dot = 0;
            for (int j = 0; j < d; j++) dot += planes[i][j] * v[j];
            if (dot >= 0) b.set(i);
        }
        return b;
    }

    public String[] allDocs()            
    { return names.clone(); }
    public BitSet simHashSig(String doc) { return sigs[index.get(doc)]; }
    public BitSet[] simHashMatrix()      { return sigs; }
    public double[] documentVector(String doc) { return vecs[index.get(doc)]; }
    public int sigSize()                 { return k; }

    public double exactAngular(String f1, String f2) {
        double[] a = documentVector(f1), b = documentVector(f2);
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < d; i++) { dot += a[i]*b[i]; na += a[i]*a[i]; nb += b[i]*b[i]; }
        double cos = dot / Math.sqrt(na * nb); //safe even if not exactly unit
        cos = Math.max(-1.0, Math.min(1.0, cos));
        return 1.0 - Math.acos(cos) / Math.PI;
    }

    public double approximateAngular(String f1, String f2) {
        BitSet x = (BitSet) simHashSig(f1).clone();
        x.xor(simHashSig(f2)); //clone so stored sig isn't modified
        return (k - x.cardinality()) / (double) k;
    }
}