package sixtm;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * Extraction du texte d'un PDF, page par page, sans bibliothèque externe.
 * Sert uniquement à vérifier que les citations de l'IA figurent bien dans le cahier des charges :
 * la mise en forme n'a pas d'importance, seules les lettres comptent.
 * Gère les flux compressés (FlateDecode), les flux d'objets (PDF 1.5+) et les tables ToUnicode des polices.
 */
final class PdfText {
    private final byte[] pdf;
    private final String raw;
    private final Map<Integer, String> dicts = new HashMap<>();
    private final Map<Integer, byte[]> streams = new HashMap<>();
    private final Map<Integer, Font> fonts = new HashMap<>();
    private static final Charset L1 = StandardCharsets.ISO_8859_1;
    private static final Charset WIN = Charset.forName("windows-1252");

    private PdfText(byte[] b) {
        this.pdf = b;
        this.raw = new String(b, L1);
    }

    /** Texte de chaque page, dans l'ordre. Liste vide si le PDF est chiffré ou illisible. */
    static List<String> pages(byte[] b) {
        try {
            PdfText p = new PdfText(b);
            if (p.raw.contains("/Encrypt")) return List.of();
            p.parseObjects();
            return p.extract();
        } catch (Exception | StackOverflowError e) {
            return List.of();
        }
    }

    // ------------------------------------------------------------------ objets

    private static final Pattern STREAM = Pattern.compile(">>\\s*stream");
    private static final Pattern OBJ = Pattern.compile("(?<![0-9])(\\d+)\\s+(\\d+)\\s+obj\\b");

    private void parseObjects() {
        Matcher m = OBJ.matcher(raw);
        List<int[]> starts = new ArrayList<>();
        while (m.find()) starts.add(new int[]{Integer.parseInt(m.group(1)), m.end()});
        for (int k = 0; k < starts.size(); k++) {
            int num = starts.get(k)[0], s = starts.get(k)[1];
            int e = raw.indexOf("endobj", s);
            if (e < 0) e = k + 1 < starts.size() ? starts.get(k + 1)[1] : raw.length();
            String body = raw.substring(s, e);
            Matcher sm = STREAM.matcher(body);
            if (sm.find()) {
                int st = sm.start() + 2;
                String dict = body.substring(0, st);
                int ds = s + sm.end();
                if (ds < raw.length() && raw.charAt(ds) == '\r') ds++;
                if (ds < raw.length() && raw.charAt(ds) == '\n') ds++;
                int len = -1;
                Matcher lm = Pattern.compile("/Length\\s+(\\d+)(\\s+\\d+\\s+R)?").matcher(dict);
                if (lm.find() && lm.group(2) == null) len = Integer.parseInt(lm.group(1));
                int de;
                if (len >= 0 && ds + len <= raw.length() && raw.startsWith("endstream", skipWs(ds + len))) de = ds + len;
                else {
                    de = raw.indexOf("endstream", ds);
                    if (de < 0) de = e;
                    while (de > ds && (raw.charAt(de - 1) == '\n' || raw.charAt(de - 1) == '\r')) de--;
                }
                byte[] data = java.util.Arrays.copyOfRange(pdf, ds, Math.max(ds, de));
                dicts.put(num, dict);
                byte[] dec = decode(dict, data);
                if (dec != null) streams.put(num, dec);
            } else {
                dicts.putIfAbsent(num, body);
            }
        }
        // flux d'objets
        for (Map.Entry<Integer, String> en : new ArrayList<>(dicts.entrySet())) {
            if (!en.getValue().contains("/ObjStm")) continue;
            byte[] d = streams.get(en.getKey());
            if (d == null) continue;
            String s = new String(d, L1);
            int n = intOf(en.getValue(), "/N"), first = intOf(en.getValue(), "/First");
            if (n <= 0 || first <= 0 || first > s.length()) continue;
            String[] hdr = s.substring(0, first).trim().split("\\s+");
            for (int i = 0; i + 1 < hdr.length && i / 2 < n; i += 2) {
                int on = Integer.parseInt(hdr[i]), off = first + Integer.parseInt(hdr[i + 1]);
                int end = i + 3 < hdr.length ? first + Integer.parseInt(hdr[i + 3]) : s.length();
                if (off < s.length() && end <= s.length() && off <= end) dicts.putIfAbsent(on, s.substring(off, end));
            }
        }
    }

    private int skipWs(int i) {
        while (i < raw.length() && Character.isWhitespace(raw.charAt(i))) i++;
        return i;
    }

    private static int intOf(String d, String key) {
        Matcher m = Pattern.compile(Pattern.quote(key) + "\\s+(\\d+)").matcher(d);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static byte[] decode(String dict, byte[] data) {
        if (!dict.contains("/Filter")) return data;
        if (!dict.contains("/FlateDecode") && !dict.contains("/Fl ") && !dict.contains("/Fl]")) return null;
        if (dict.matches("(?s).*/Filter\\s*\\[[^\\]]*/[A-Z][A-Za-z0-9]*\\s*/[A-Z].*")) {
            // plusieurs filtres : on n'accepte que Flate seul
            Matcher fm = Pattern.compile("/Filter\\s*\\[([^\\]]*)\\]").matcher(dict);
            if (fm.find() && fm.group(1).trim().split("\\s*/").length > 2) return null;
        }
        try {
            Inflater inf = new Inflater();
            inf.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream(data.length * 4);
            byte[] buf = new byte[65536];
            while (!inf.finished()) {
                int n = inf.inflate(buf);
                if (n == 0) {
                    if (inf.needsInput() || inf.needsDictionary()) break;
                }
                out.write(buf, 0, n);
            }
            inf.end();
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ références

    private static final Pattern REF = Pattern.compile("(\\d+)\\s+\\d+\\s+R");

    private String deref(String v) {
        if (v == null) return null;
        Matcher m = REF.matcher(v.trim());
        if (m.matches()) return dicts.get(Integer.parseInt(m.group(1)));
        return v;
    }

    /** Valeur brute d'une clé dans un dictionnaire (référence, nom, nombre, tableau ou dictionnaire). */
    private static String val(String dict, String key) {
        if (dict == null) return null;
        int depth = 0;
        for (int i = 0; i < dict.length(); i++) {
            char c = dict.charAt(i);
            if (c == '<' && i + 1 < dict.length() && dict.charAt(i + 1) == '<') { depth++; i++; continue; }
            if (c == '>' && i + 1 < dict.length() && dict.charAt(i + 1) == '>') { depth--; i++; continue; }
            if (c == '(') { i = skipString(dict, i); continue; }
            if (depth == 1 && c == '/' && dict.startsWith(key, i + 1)) {
                int a = i + 1 + key.length();
                if (a < dict.length() && (Character.isLetterOrDigit(dict.charAt(a)) || dict.charAt(a) == '_')) continue;
                a = skipWsS(dict, a);
                return readValue(dict, a);
            }
        }
        return null;
    }

    private static int skipString(String s, int i) {
        int d = 0;
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') { i++; continue; }
            if (c == '(') d++;
            else if (c == ')' && --d == 0) return i;
        }
        return i;
    }

    private static int skipWsS(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
        return i;
    }

    private static String readValue(String s, int a) {
        if (a >= s.length()) return null;
        char c = s.charAt(a);
        if (c == '<' && a + 1 < s.length() && s.charAt(a + 1) == '<') {
            int d = 0;
            for (int i = a; i < s.length() - 1; i++) {
                if (s.charAt(i) == '<' && s.charAt(i + 1) == '<') { d++; i++; }
                else if (s.charAt(i) == '>' && s.charAt(i + 1) == '>') { d--; i++; if (d == 0) return s.substring(a, i + 1); }
                else if (s.charAt(i) == '(') i = skipString(s, i);
            }
            return s.substring(a);
        }
        if (c == '[') {
            int d = 0;
            for (int i = a; i < s.length(); i++) {
                if (s.charAt(i) == '[') d++;
                else if (s.charAt(i) == ']' && --d == 0) return s.substring(a, i + 1);
                else if (s.charAt(i) == '(') i = skipString(s, i);
            }
            return s.substring(a);
        }
        Matcher m = Pattern.compile("\\G(\\d+\\s+\\d+\\s+R|/[^\\s/\\[\\]<>()]+|[-+0-9.]+|true|false|null)").matcher(s);
        if (m.find(a)) return m.group(1);
        return null;
    }

    private static List<Integer> refs(String v) {
        List<Integer> r = new ArrayList<>();
        if (v == null) return r;
        Matcher m = REF.matcher(v);
        while (m.find()) r.add(Integer.parseInt(m.group(1)));
        return r;
    }

    // ------------------------------------------------------------------ pages

    private List<String> extract() {
        Integer root = null;
        for (Map.Entry<Integer, String> e : dicts.entrySet()) {
            String d = e.getValue();
            if (d.matches("(?s).*/Type\\s*/Pages\\b.*") && val(d, "Parent") == null) { root = e.getKey(); break; }
        }
        List<String> out = new ArrayList<>();
        if (root == null) return out;
        walk(root, null, out, 0);
        return out;
    }

    private void walk(int id, String inheritedRes, List<String> out, int depth) {
        if (depth > 40 || out.size() > 3000) return;
        String d = dicts.get(id);
        if (d == null) return;
        String res = val(d, "Resources");
        if (res == null) res = inheritedRes;
        if (d.matches("(?s).*/Type\\s*/Pages\\b.*")) {
            for (int k : refs(val(d, "Kids"))) walk(k, res, out, depth + 1);
            return;
        }
        StringBuilder sb = new StringBuilder();
        Map<String, Font> pf = fontsOf(deref(res));
        for (int c : refs(val(d, "Contents"))) {
            byte[] s = streams.get(c);
            if (s != null) run(s, pf, sb);
        }
        out.add(sb.toString());
    }

    private Map<String, Font> fontsOf(String res) {
        Map<String, Font> m = new HashMap<>();
        String fd = deref(val(res, "Font"));
        if (fd == null) return m;
        Matcher nm = Pattern.compile("/([^\\s/\\[\\]<>()]+)\\s+(\\d+)\\s+\\d+\\s+R").matcher(fd);
        while (nm.find()) m.put(nm.group(1), font(Integer.parseInt(nm.group(2))));
        return m;
    }

    // ------------------------------------------------------------------ polices

    static final class Font {
        boolean twoBytes;
        final Map<Integer, String> uni = new HashMap<>();
        boolean hasMap;
    }

    private Font font(int id) {
        Font f = fonts.get(id);
        if (f != null) return f;
        f = new Font();
        fonts.put(id, f);
        String d = dicts.get(id);
        if (d == null) return f;
        f.twoBytes = d.contains("/Type0");
        List<Integer> tu = refs(val(d, "ToUnicode"));
        if (!tu.isEmpty() && streams.containsKey(tu.get(0))) cmap(new String(streams.get(tu.get(0)), L1), f);
        return f;
    }

    private static final Pattern HEX = Pattern.compile("<([0-9A-Fa-f\\s]*)>");

    private static void cmap(String s, Font f) {
        for (Matcher b = Pattern.compile("beginbfchar(.*?)endbfchar", Pattern.DOTALL).matcher(s); b.find(); ) {
            Matcher h = HEX.matcher(b.group(1));
            while (h.find()) {
                String src = h.group(1).replaceAll("\\s", "");
                if (!h.find()) break;
                f.uni.put(Integer.parseInt(src.isEmpty() ? "0" : src, 16), utf16(h.group(1)));
                if (src.length() >= 4) f.twoBytes = true;
            }
        }
        for (Matcher b = Pattern.compile("beginbfrange(.*?)endbfrange", Pattern.DOTALL).matcher(s); b.find(); ) {
            String body = b.group(1);
            Matcher line = Pattern.compile("<([0-9A-Fa-f]+)>\\s*<([0-9A-Fa-f]+)>\\s*(<[0-9A-Fa-f\\s]*>|\\[[^\\]]*\\])").matcher(body);
            while (line.find()) {
                int lo = Integer.parseInt(line.group(1), 16), hi = Integer.parseInt(line.group(2), 16);
                if (line.group(1).length() >= 4) f.twoBytes = true;
                if (hi - lo > 65535 || hi < lo) continue;
                String dst = line.group(3);
                if (dst.startsWith("[")) {
                    Matcher h = HEX.matcher(dst);
                    for (int c = lo; c <= hi && h.find(); c++) f.uni.put(c, utf16(h.group(1)));
                } else {
                    String hx = dst.substring(1, dst.length() - 1).replaceAll("\\s", "");
                    if (hx.isEmpty()) continue;
                    String base = utf16(hx);
                    if (base.isEmpty()) continue;
                    for (int c = lo; c <= hi; c++) {
                        char[] ch = base.toCharArray();
                        ch[ch.length - 1] += (char) (c - lo);
                        f.uni.put(c, new String(ch));
                    }
                }
            }
        }
        f.hasMap = !f.uni.isEmpty();
    }

    private static String utf16(String hex) {
        hex = hex.replaceAll("\\s", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 4 <= hex.length(); i += 4) sb.append((char) Integer.parseInt(hex.substring(i, i + 4), 16));
        if (hex.length() == 2) sb.append((char) Integer.parseInt(hex, 16));
        return sb.toString();
    }

    private static String show(byte[] b, Font f) {
        StringBuilder sb = new StringBuilder();
        if (f != null && f.twoBytes) {
            for (int i = 0; i + 1 < b.length; i += 2) {
                int c = ((b[i] & 255) << 8) | (b[i + 1] & 255);
                String u = f.uni.get(c);
                if (u != null) sb.append(u);
            }
        } else {
            for (byte x : b) {
                int c = x & 255;
                String u = f != null && f.hasMap ? f.uni.get(c) : null;
                sb.append(u != null ? u : new String(new byte[]{x}, WIN));
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ contenu des pages

    private void run(byte[] s, Map<String, Font> fonts, StringBuilder out) {
        List<Object> ops = new ArrayList<>();
        Font cur = null;
        double lastY = Double.NaN;
        int n = s.length, i = 0;
        while (i < n) {
            int c = s[i] & 255;
            if (c <= 32) { i++; continue; }
            if (c == '%') { while (i < n && s[i] != '\n' && s[i] != '\r') i++; continue; }
            if (c == '(') {
                ByteArrayOutputStream b = new ByteArrayOutputStream();
                int d = 1;
                i++;
                while (i < n && d > 0) {
                    int x = s[i] & 255;
                    if (x == '\\' && i + 1 < n) {
                        int y = s[++i] & 255;
                        switch (y) {
                            case 'n' -> b.write('\n');
                            case 'r' -> b.write('\r');
                            case 't' -> b.write('\t');
                            case 'b', 'f' -> { }
                            case '\r', '\n' -> { if (y == '\r' && i + 1 < n && s[i + 1] == '\n') i++; }
                            default -> {
                                if (y >= '0' && y <= '7') {
                                    int v = y - '0', k = 1;
                                    while (k < 3 && i + 1 < n && s[i + 1] >= '0' && s[i + 1] <= '7') { v = v * 8 + (s[++i] - '0'); k++; }
                                    b.write(v & 255);
                                } else b.write(y);
                            }
                        }
                        i++;
                        continue;
                    }
                    if (x == '(') d++;
                    else if (x == ')' && --d == 0) { i++; break; }
                    b.write(x);
                    i++;
                }
                ops.add(b.toByteArray());
                continue;
            }
            if (c == '<' && i + 1 < n && s[i + 1] == '<') { i += 2; ops.add("<<"); continue; }
            if (c == '>' && i + 1 < n && s[i + 1] == '>') { i += 2; ops.add(">>"); continue; }
            if (c == '<') {
                int e = i + 1;
                StringBuilder h = new StringBuilder();
                while (e < n && s[e] != '>') { if (!Character.isWhitespace(s[e])) h.append((char) s[e]); e++; }
                if (h.length() % 2 == 1) h.append('0');
                byte[] b = new byte[h.length() / 2];
                try { for (int k = 0; k < b.length; k++) b[k] = (byte) Integer.parseInt(h.substring(2 * k, 2 * k + 2), 16); } catch (NumberFormatException ex) { b = new byte[0]; }
                ops.add(b);
                i = e + 1;
                continue;
            }
            if (c == '[') { ops.add("["); i++; continue; }
            if (c == ']') {
                List<Object> arr = new ArrayList<>();
                int k = ops.size() - 1;
                while (k >= 0 && !"[".equals(ops.get(k))) k--;
                if (k >= 0) { arr.addAll(ops.subList(k + 1, ops.size())); while (ops.size() > k) ops.remove(ops.size() - 1); }
                ops.add(arr);
                i++;
                continue;
            }
            int e = i;
            if (c == '/') e++;
            while (e < n && (s[e] & 255) > 32 && "()<>[]{}/%".indexOf(s[e]) < 0) e++;
            if (e == i) { i++; continue; }
            String tok = new String(s, i, e - i, L1);
            i = e;
            if (tok.startsWith("/") || tok.matches("[-+]?[0-9]*\\.?[0-9]+") || tok.equals("true") || tok.equals("false") || tok.equals("null")) { ops.add(tok); continue; }
            switch (tok) {
                case "BI" -> {
                    // image en ligne : on saute jusqu'à EI
                    while (i + 2 < n && !(s[i] == 'E' && s[i + 1] == 'I' && (s[i + 2] & 255) <= 32 && (s[i - 1] & 255) <= 32)) i++;
                    i += 2;
                }
                case "Tf" -> { if (ops.size() >= 2 && ops.get(ops.size() - 2) instanceof String fn && fn.startsWith("/")) cur = fonts.get(fn.substring(1)); }
                case "Tj", "'", "\"" -> {
                    if (!tok.equals("Tj")) out.append('\n');
                    if (!ops.isEmpty() && ops.get(ops.size() - 1) instanceof byte[] b) out.append(show(b, cur));
                }
                case "TJ" -> {
                    if (!ops.isEmpty() && ops.get(ops.size() - 1) instanceof List<?> arr) {
                        for (Object o : arr) {
                            if (o instanceof byte[] b) out.append(show(b, cur));
                            else if (o instanceof String num && !num.startsWith("/")) {
                                try { if (Double.parseDouble(num) < -180) out.append(' '); } catch (NumberFormatException ignored) { }
                            }
                        }
                    }
                }
                case "Td", "TD" -> {
                    double ty = num(ops, 1), tx = num(ops, 2);
                    if (Math.abs(ty) > 0.5) out.append('\n');
                    else if (tx > 0.5) out.append(' ');
                }
                case "Tm" -> {
                    double y = num(ops, 1);
                    if (Double.isNaN(lastY) || Math.abs(y - lastY) > 0.5) out.append('\n');
                    else out.append(' ');
                    lastY = y;
                }
                case "T*" -> out.append('\n');
                case "ET" -> out.append(' ');
                default -> { }
            }
            ops.clear();
        }
    }

    private static double num(List<Object> ops, int fromEnd) {
        int k = ops.size() - fromEnd;
        if (k < 0) return 0;
        try { return Double.parseDouble(String.valueOf(ops.get(k))); } catch (NumberFormatException e) { return 0; }
    }

    public static void main(String[] a) throws Exception {
        List<String> p = pages(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[0])));
        for (int i = 0; i < p.size(); i++) System.out.println("=== page " + (i + 1) + "\n" + p.get(i));
    }
}
