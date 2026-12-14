package eg.unofficial.weassist;

import java.util.*;

/** Offline retrieval: Arabic word/trigram matching, optionally blended with Needle embeddings. */
public class Matcher {
    public static final String UNKNOWN = "أنا لا أعرف";
    static final double THRESHOLD = 0.50;
    // Needle only breaks near-ties between entries that already passed the text gate:
    // blending it into the score itself made Arabic accuracy much worse.
    public static double tieMargin = 0.05;
    public interface Embedder { float[] embed(String text); }

    public static final class Item {
        public final String question, answer;
        final List<String> words; final Set<String> numbers; float[] vector;
        Item(String q, String a) { question = q; answer = a; words = words(q); numbers = numbers(q); }
    }
    public final List<Item> items = new ArrayList<>();
    private final Map<String, Integer> df = new HashMap<>();
    private Embedder embedder;

    public Matcher(String kb) {
        List<String> qs = new ArrayList<>();
        for (String line : kb.split("\n")) {
            if (line.startsWith("Q: ")) qs.add(line.substring(3).trim());
            else if (line.startsWith("A: ")) {
                for (String q : qs) items.add(new Item(q, line.substring(3).trim()));
                qs.clear();
            }
        }
        for (Item i : items) for (String w : new HashSet<>(i.words)) df.merge(w, 1, Integer::sum);
    }

    public void useEmbedder(Embedder e) {
        if (tieMargin <= 0) return;
        for (Item i : items) i.vector = e.embed(i.question);
        embedder = e;
    }

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
        "ايه", "مين", "هو", "هي", "في", "من", "علي", "عن", "يا", "لو", "ممكن", "عايز", "عاوز", "انا", "دي", "ده", "مع", "هل", "بتاع", "بتاعت", "سمحت", "فضلك"));
    private static final String[][] SYNONYMS = {
        {"تمن", "سعر"}, {"تكلفه", "سعر"}, {"تكلفتها", "سعر"}, {"بكام", "سعر"}, {"كام", "سعر"}, {"سعرها", "سعر"}, {"سعره", "سعر"},
        {"نت", "انترنت"}, {"بيت", "منزلي"}, {"للبيت", "منزلي"}, {"جيجابايت", "جيجا"}, {"باقتي", "باقه"}, {"رصيدي", "رصيد"},
        {"رقمي", "رقم"}, {"خطي", "خط"}, {"اتواصل", "اكلم"}, {"فاضلي", "المتبقي"}};

    static String normalize(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toLowerCase(Locale.ROOT).toCharArray()) {
            if (c >= '\u064B' && c <= '\u065F' || c == '\u0640') continue;
            if (c >= '٠' && c <= '٩') c = (char) ('0' + c - '٠');
            if (c == 'أ' || c == 'إ' || c == 'آ') c = 'ا';
            if (c == 'ى') c = 'ي';
            if (c == 'ة') c = 'ه';
            b.append(Character.isLetterOrDigit(c) ? c : ' ');
        }
        return b.toString().replaceAll("(?<=\\d)(?=\\D)|(?<=\\D)(?=\\d)", " ").trim();
    }

    static List<String> words(String s) {
        List<String> out = new ArrayList<>();
        for (String w : normalize(s).split("\\s+")) {
            if (w.startsWith("ال") && w.length() > 4 && !w.equals("المتبقي")) w = w.substring(2);
            for (String[] p : SYNONYMS) if (w.equals(p[0])) { w = p[1]; break; }
            if (!w.isEmpty() && !STOP.contains(w)) out.add(w);
        }
        return out;
    }

    static Set<String> numbers(String s) {
        Set<String> n = new HashSet<>();
        for (String w : normalize(s).split("\\s+")) if (w.matches("\\d+")) n.add(w);
        return n;
    }

    private static Set<String> grams(String w) {
        String p = " " + w + " ";
        Set<String> g = new HashSet<>();
        for (int i = 0; i + 3 <= p.length(); i++) g.add(p.substring(i, i + 3));
        return g;
    }

    private static double similar(String a, String b) {
        if (a.equals(b)) return 1;
        if (a.matches("\\d+") || b.matches("\\d+")) return 0;
        Set<String> x = grams(a), y = grams(b);
        int common = 0;
        for (String g : x) if (y.contains(g)) common++;
        double d = 2.0 * common / (x.size() + y.size());
        return d >= 0.45 ? d : 0;
    }

    private double idf(String w) { return Math.log(1 + (double) items.size() / (1 + df.getOrDefault(w, 0))); }

    private double coverage(List<String> from, List<String> to) {
        double got = 0, all = 0;
        for (String w : from) {
            double best = 0;
            for (String o : to) best = Math.max(best, similar(w, o));
            got += best * idf(w); all += idf(w);
        }
        return all == 0 ? 0 : got / all;
    }

    private static double cosine(float[] a, float[] b) {
        double d = 0, x = 0, y = 0;
        for (int i = 0; i < a.length; i++) { d += a[i] * b[i]; x += a[i] * a[i]; y += b[i] * b[i]; }
        return d / Math.sqrt(x * y + 1e-12);
    }

    public String answer(String query) {
        List<String> q = words(query);
        Set<String> nums = numbers(query);
        float[] v = embedder == null ? null : embedder.embed(query);
        double[] score = new double[items.size()];
        double top = 0;
        for (int k = 0; k < score.length; k++) {
            Item i = items.get(k);
            if (!i.numbers.containsAll(nums)) continue;   // never answer about a different package
            score[k] = 0.65 * coverage(q, i.words) + 0.35 * coverage(i.words, q);
            top = Math.max(top, score[k]);
        }
        if (top < THRESHOLD) return UNKNOWN;
        Item best = null; double bestRank = -9;
        for (int k = 0; k < score.length; k++) {
            if (score[k] < THRESHOLD || score[k] < top - (v == null ? 0 : tieMargin)) continue;
            double rank = v == null ? score[k] : cosine(v, items.get(k).vector);
            if (rank > bestRank) { bestRank = rank; best = items.get(k); }
        }
        return best.answer;
    }
}
