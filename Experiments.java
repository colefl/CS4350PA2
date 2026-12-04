import java.io.IOException;
import java.util.*;

public class Experiments {
    static final String EMBEDDINGS_FILE = "CleanedEmbedding.csv";

    public static void main(String[] args) throws IOException {
        String file = args.length > 0 ? args[0] : EMBEDDINGS_FILE;
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 7L;
        part41(file, seed);
        part42(file, seed);
    }

    static void part41(String file, long seed) throws IOException {
        int[] ks = {128, 256, 512};
        double[] eps = {0.03, 0.05, 0.1};
        //Bins by exact angular similarity. Check the histogram printed below and adjust.
        double[] edges = {0.0, 0.6, 0.8, 1.0001};
        String[] binNames = {"low [0,0.6)", "med [0.6,0.8)", "high [0.8,1]"};
        int trials = 5;      // independent sets of random hyperplanes
        int perBin = 4000;   // pairs kept per bin (fewer if the bin is small)

        //Exact similarities do not depend on k, so any SimHash object can compute them.
        SimHash base = new SimHash(file, 64);
        String[] names = base.allDocs();
        int n = names.length;
        System.out.println("# Documents: " + n);

        //sampling many random pairs
        Random rng = new Random(seed);
        List<String[]>[] pairs = new List[binNames.length];
        List<Double>[] exacts = new List[binNames.length];
        for (int b = 0; b < binNames.length; b++) { pairs[b] = new ArrayList<>(); exacts[b] = new ArrayList<>(); }
        long maxPairs = (long) n * (n - 1) / 2;
        long draws = Math.min(maxPairs * 2, 400000);
        int[] hist = new int[10];
        for (long t = 0; t < draws; t++) {
            int i = rng.nextInt(n), j = rng.nextInt(n);
            if (i == j) continue;
            double e = base.exactAngular(names[i], names[j]);
            hist[Math.min(9, (int) (e * 10))]++;
            int b = binOf(e, edges);
            if (pairs[b].size() < perBin) { pairs[b].add(new String[]{names[i], names[j]}); exacts[b].add(e); }
        }
        System.out.println("# Histogram of exact angular similarity over random pairs (deciles 0.0-0.1 ... 0.9-1.0):");
        System.out.println("#   " + Arrays.toString(hist));
        for (int b = 0; b < binNames.length; b++)
            System.out.println("# pairs in bin " + binNames[b] + ": " + pairs[b].size());

        System.out.println("\n== 4.1 SimHash accuracy (averaged over " + trials + " independent hyperplane sets) ==");
        System.out.printf("%-5s %-14s %-7s %-9s %-9s %-9s %-9s %-9s %-9s%n",
                "k", "bin", "pairs", "P(>.03)", "P(>.05)", "P(>.10)", "meanAbs", "maxAbs", "theoSD");
        for (int k : ks) {
            long[] cnt = new long[binNames.length];
            long[][] exceed = new long[binNames.length][eps.length];
            double[] sumAbs = new double[binNames.length], maxAbs = new double[binNames.length],
                    sumVar = new double[binNames.length];
            for (int t = 0; t < trials; t++) {
                // New SimHash object with a different seed = new random hyperplanes.
                SimHash sh = new SimHash(file, k);
                for (int b = 0; b < binNames.length; b++) {
                    for (int q = 0; q < pairs[b].size(); q++) {
                        String[] p = pairs[b].get(q);
                        double e = sh.exactAngular(p[0], p[1]);
                        double a = sh.approximateAngular(p[0], p[1]);
                        double err = Math.abs(a - e);
                        cnt[b]++;
                        sumAbs[b] += err;
                        sumVar[b] += e * (1 - e) / k;
                        maxAbs[b] = Math.max(maxAbs[b], err);
                        for (int x = 0; x < eps.length; x++) if (err > eps[x]) exceed[b][x]++;
                    }
                }
            }
            for (int b = 0; b < binNames.length; b++) {
                if (cnt[b] == 0) continue;
                System.out.printf("%-5d %-14s %-7d %-9.4f %-9.4f %-9.4f %-9.4f %-9.4f %-9.4f%n",
                        k, binNames[b], cnt[b] / trials,
                        exceed[b][0] / (double) cnt[b], exceed[b][1] / (double) cnt[b], exceed[b][2] / (double) cnt[b],
                        sumAbs[b] / cnt[b], maxAbs[b], Math.sqrt(sumVar[b] / cnt[b]));
            }
        }

        //Pairs to read by hand
        System.out.println("\n== Pairs to inspect manually (exact similarity closest to target) ==");
        double[] targets = {0.95, 0.85, 0.75, 0.65, 0.55};
        List<String[]> found = new ArrayList<>();
        List<Double> foundTarget = new ArrayList<>(), foundExact = new ArrayList<>();
        for (double target : targets) {
            String bi = null, bj = null;
            double best = 9, bestE = 0;
            for (int t = 0; t < 200000; t++) {
                int i = rng.nextInt(n), j = rng.nextInt(n);
                if (i == j) continue;
                double e = base.exactAngular(names[i], names[j]);
                if (Math.abs(e - target) < best) { best = Math.abs(e - target); bi = names[i]; bj = names[j]; bestE = e; }
            }
            if (bi != null) { found.add(new String[]{bi, bj}); foundTarget.add(target); foundExact.add(bestE); }
        }
        //Approximate similarity of the same pairs at each k
        SimHash[] shs = new SimHash[ks.length];
        for (int x = 0; x < ks.length; x++) shs[x] = new SimHash(file, ks[x]);
        for (int q = 0; q < found.size(); q++) {
            String[] p = found.get(q);
            StringBuilder sb = new StringBuilder(String.format("s~%.2f: %s  <->  %s  exact %.4f  | approx",
                    foundTarget.get(q), p[0], p[1], foundExact.get(q)));
            for (int x = 0; x < ks.length; x++)
                sb.append(String.format("  k=%d: %.4f", ks[x], shs[x].approximateAngular(p[0], p[1])));
            System.out.println(sb);
        }
    }

    static int binOf(double e, double[] edges) {
        for (int b = 0; b < edges.length - 1; b++) if (e >= edges[b] && e < edges[b + 1]) return b;
        return edges.length - 2;
    }

    static void part42(String file, long seed) throws IOException {
        int k = 256;
        int[] bandChoices = {16, 32, 64};
        double[] fixedS = {0.7, 0.8, 0.9};
        int numQueries = 50;

        SimHash sh = new SimHash(file, k);
        String[] names = sh.allDocs();
        int n = names.length;
        BitSet[] matrix = sh.simHashMatrix();
        Map<String, Integer> idx = new HashMap<>();
        for (int i = 0; i < n; i++) idx.put(names[i], i);

        //random sample of documents.
        Random rng = new Random(seed + 1);
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < n; i++) all.add(i);
        Collections.shuffle(all, rng);
        String[] queries = new String[Math.min(numQueries, n)];
        for (int i = 0; i < queries.length; i++) queries[i] = names[all.get(i)];

        //exact angular similarity of every query to every document.
        double[][] ex = new double[queries.length][n];
        for (int qi = 0; qi < queries.length; qi++)
            for (int j = 0; j < n; j++) ex[qi][j] = sh.exactAngular(queries[qi], names[j]);

        System.out.println("\n== 4.2 LSH, k=" + k + ", N=" + n + ", queries=" + queries.length + " ==");
        System.out.printf("%-4s %-4s %-6s %-8s %-9s %-8s %-8s %-9s %-9s %-10s%n",
                "b", "r", "s", "trueSim", "cands", "FP", "FN", "FP_after", "FN_after", "FPremoved");

        for (int b : bandChoices) {
            int r = k / b;
            LSH lsh = new LSH(matrix, names, b);   //required 3-argument constructor
            double natural = Math.round(Math.pow(1.0 / b, 1.0 / r) * 1000) / 1000.0;
            List<Double> ss = new ArrayList<>();
            for (double s : fixedS) ss.add(s);
            ss.add(natural);
            Collections.sort(ss);

            List<ArrayList<String>> cands = new ArrayList<>();
            for (String q : queries) cands.add(lsh.candidateList(q));

            for (double s : ss) {
                long truth = 0, candTotal = 0, fp = 0, fn = 0, fp2 = 0, fn2 = 0;
                for (int qi = 0; qi < queries.length; qi++) {
                    String q = queries[qi];
                    int qIdx = idx.get(q);
                    ArrayList<String> c = cands.get(qi);
                    Set<Integer> cset = new HashSet<>();
                    for (String nm : c) cset.add(idx.get(nm));
                    ArrayList<String> red = lsh.reduceFP(q, new ArrayList<>(c), s);
                    Set<Integer> rset = new HashSet<>();
                    for (String nm : red) rset.add(idx.get(nm));
                    for (int j = 0; j < n; j++) {
                        if (j == qIdx) continue;
                        boolean isSim = ex[qi][j] >= s;
                        if (isSim) truth++;
                        if (cset.contains(j) && !isSim) fp++;
                        if (!cset.contains(j) && isSim) fn++;
                        if (rset.contains(j) && !isSim) fp2++;
                        if (!rset.contains(j) && isSim) fn2++;
                    }
                    candTotal += c.size();
                }
                String tag = (Math.abs(s - natural) < 1e-9) ? "*" : "";
                System.out.printf("%-4d %-4d %-6s %-8d %-9d %-8d %-8d %-9d %-9d %-10s%n",
                        b, r, String.format("%.3f%s", s, tag), truth, candTotal, fp, fn, fp2, fn2,
                        fp == 0 ? "n/a" : String.format("%.1f%%", 100.0 * (fp - fp2) / fp));
            }
            int[] bc = lsh.bucketCounts();
            double avg = Arrays.stream(bc).average().orElse(0);
            System.out.printf("   table stats b=%d: avg non-empty buckets/table=%.1f (min %d, max %d), largest bucket=%d, possible keys per table=2^%d%n",
                    b, avg, Arrays.stream(bc).min().orElse(0), Arrays.stream(bc).max().orElse(0),
                    lsh.maxBucketSize(), r);
        }
        System.out.println("(* marks s = (1/b)^(1/r) for that b. All counts are summed over the query documents;");
        System.out.println(" FP/FN are judged against EXACT angular similarity. FP_after/FN_after follow reduceFP.)");
    }
}