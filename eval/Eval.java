import eg.unofficial.weassist.Matcher;
import java.nio.file.*;
import java.util.*;

public class Eval {
    public static void main(String[] args) throws Exception {
        String kb = Files.readString(Paths.get("app/src/main/assets/kb.txt"));
        List<String> tests = Files.readAllLines(Paths.get("eval/tests.tsv"));
        Map<String, float[]> vec = new HashMap<>();
        if (Files.exists(Paths.get("vectors.tsv")))
            for (String l : Files.readAllLines(Paths.get("vectors.tsv"))) {
                String[] p = l.split("\t");
                String[] n = p[1].split(",");
                float[] f = new float[n.length];
                for (int i = 0; i < n.length; i++) f[i] = Float.parseFloat(n[i]);
                vec.put(p[0], f);
            }
        double[] weights = vec.isEmpty() ? new double[]{0} : new double[]{0, 0.15, 0.3, 0.5, 1};
        for (double w : weights) {
            Matcher.semanticWeight = w;
            Matcher m = new Matcher(kb);
            m.useEmbedder(vec::get);
            int ok = 0;
            StringBuilder fails = new StringBuilder();
            for (String t : tests) {
                String[] p = t.split("\t");
                String a = m.answer(p[1]);
                if (p[0].equals("-") ? a.equals(Matcher.UNKNOWN) : a.contains(p[0])) ok++;
                else fails.append("   FAIL ").append(p[1]).append(" => ").append(a).append('\n');
            }
            System.out.print("semanticWeight=" + w + " : " + ok + "/" + tests.size() + "\n" + fails);
        }
    }
}
