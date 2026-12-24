package gr.polytoniko.keyboard;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Map;

/**
 * Η λογική του πολυτονικού πληκτρολογίου, όπως το «Ελληνικά Πολυτονικά» των Windows.
 * Δεν εξαρτάται από το Android, ώστε να ελέγχεται εύκολα.
 *
 * Τα πλήκτρα δίνονται με το όνομά τους σε αγγλικό (US) πληκτρολόγιο:
 * "A".."Z", ";", "'", "[", "]", "/", "\\", "=", "`", "5", "-", "SPACE", "ESC", "DEL".
 */
public class Polytonic {

    /** Αποτέλεσμα ενός πατήματος: τι κείμενο να γραφτεί και αν «καταναλώθηκε» το πλήκτρο. */
    public static final class Result {
        public final String commit;
        public final boolean consumed;
        Result(String commit, boolean consumed) { this.commit = commit; this.consumed = consumed; }
        static final Result PASS = new Result("", false);
        static Result eat(String s) { return new Result(s, true); }
    }

    // Συνδυαστικά σημάδια. Η σειρά στους κωδικούς είναι πάντα: πνεύμα/διαλυτικά, τόνος, υπογεγραμμένη.
    static final Map<Character, String> MARK = new HashMap<>();
    static final Map<Character, String> NAME = new HashMap<>();
    static {
        MARK.put('P', "̓"); NAME.put('P', "ψιλή");
        MARK.put('D', "̔"); NAME.put('D', "δασεία");
        MARK.put('U', "̈"); NAME.put('U', "διαλυτικά");
        MARK.put('O', "́"); NAME.put('O', "οξεία");
        MARK.put('V', "̀"); NAME.put('V', "βαρεία");
        MARK.put('C', "͂"); NAME.put('C', "περισπωμένη");
        MARK.put('Y', "ͅ"); NAME.put('Y', "υπογεγραμμένη");
    }

    static final Map<String, String> SPACING = new HashMap<>();
    static {
        String[][] s = {
            {"O", "΄"}, {"V", "`"}, {"C", "῀"}, {"P", "᾿"}, {"D", "῾"},
            {"PO", "῎"}, {"DO", "῞"}, {"PV", "῍"}, {"DV", "῝"}, {"PC", "῏"}, {"DC", "῟"},
            {"Y", "ͺ"}, {"U", "¨"}, {"UO", "΅"}, {"UV", "῭"}, {"UC", "῁"}
        };
        for (String[] p : s) SPACING.put(p[0], p[1]);
    }

    /** Τόνος + διάστημα με ειδική σημασία. */
    static final Map<String, String> SPECIAL_SPACE = new HashMap<>();
    static {
        SPECIAL_SPACE.put("CY", "«");   // Alt+[ και διάστημα
        SPECIAL_SPACE.put("VY", "»");   // Alt+] και διάστημα
        SPECIAL_SPACE.put("POY", "…");  // Alt+/ και διάστημα
        // Πλήκτρα με χρήσιμο σύμβολο: τόνος + διάστημα δίνει το σύμβολο του πλήκτρου
        SPECIAL_SPACE.put("PO", "/");   // /
        SPECIAL_SPACE.put("DO", "?");   // Shift+/
        SPECIAL_SPACE.put("PV", "\\");  // \
        SPECIAL_SPACE.put("DV", "|");   // Shift+\
        SPECIAL_SPACE.put("PC", "=");   // =
        SPECIAL_SPACE.put("DC", "+");   // Shift+=
    }

    /**
     * Για κάθε πλήκτρο: [απλό, Shift, Alt, Alt+Shift].
     * "#x" = γράφει κατευθείαν το x, κάτι άλλο = νεκρό πλήκτρο (τόνος σε αναμονή), null = κανονική συμπεριφορά.
     */
    static final Map<String, String[]> DEAD = new HashMap<>();
    static {
        DEAD.put(";",  new String[]{"O", "U", "UO", "UV"});
        DEAD.put("]",  new String[]{"V", null, "VY", "#·"});
        DEAD.put("[",  new String[]{"C", "Y", "CY", null});
        DEAD.put("'",  new String[]{"P", "D", "PY", "DY"});
        DEAD.put("/",  new String[]{"PO", "DO", "POY", "DOY"});
        DEAD.put("\\", new String[]{"PV", "DV", "PVY", "DVY"});
        DEAD.put("=",  new String[]{"PC", "DC", "PCY", "DCY"});
        DEAD.put("Q",  new String[]{"#;", "#:", "OY", null});
        DEAD.put("`",  new String[]{null, null, "UC", null});
        DEAD.put("5",  new String[]{null, null, "#§", null});
        DEAD.put("-",  new String[]{null, null, "#–", "#—"});
    }

    static final String LAT = "ABCDEFGHIJKLMNOPRSTUVWXYZ";
    static final String GR  = "αβψδεφγηιξκλμνοπρστθωςχυζ";

    private String pending = null;

    public String pending() { return pending; }
    public void reset() { pending = null; }

    public static String marks(String combo) {
        StringBuilder b = new StringBuilder();
        for (char c : combo.toCharArray()) b.append(MARK.get(c));
        return b.toString();
    }

    public static String nameOf(String combo) {
        StringBuilder b = new StringBuilder();
        for (char c : combo.toCharArray()) {
            if (b.length() > 0) b.append(" + ");
            b.append(NAME.get(c));
        }
        return b.toString();
    }

    public static String compose(String base, String combo) {
        return Normalizer.normalize(base + marks(combo), Normalizer.Form.NFC);
    }

    static String upper(char g) {
        return g == 'ς' ? "Σ" : String.valueOf(g).toUpperCase(java.util.Locale.ROOT);
    }

    static String spacing(String combo) {
        String s = SPACING.get(combo);
        return s != null ? s : Normalizer.normalize(" " + marks(combo), Normalizer.Form.NFC);
    }

    /** Ελληνικό γράμμα για ένα λατινικό πλήκτρο, ή null. */
    public static String letter(String key, boolean capital) {
        if (key.length() != 1) return null;
        int i = LAT.indexOf(key.charAt(0));
        if (i < 0) return null;
        char g = GR.charAt(i);
        return capital ? upper(g) : String.valueOf(g);
    }

    /** Ένα πάτημα πλήκτρου σε ελληνική λειτουργία. */
    public Result onKey(String key, boolean shift, boolean alt, boolean caps) {
        if (("ESC".equals(key) || "DEL".equals(key)) && pending != null) {
            pending = null;
            return Result.eat("");
        }

        String[] d = DEAD.get(key);
        if (d != null) {
            String v = d[(alt ? 2 : 0) + (shift ? 1 : 0)];
            if (v != null) {
                String before = pending != null ? spacing(pending) : "";
                if (v.startsWith("#")) { pending = null; return Result.eat(before + v.substring(1)); }
                pending = v;
                return Result.eat(before);
            }
        }

        if ("SPACE".equals(key) && pending != null) {
            String c = pending; pending = null;
            String sp = SPECIAL_SPACE.get(c);
            return Result.eat(sp != null ? sp : spacing(c));
        }

        if (!alt) {
            String g = letter(key, shift != caps);
            if (g != null) {
                if (pending != null) {
                    String out = compose(g, pending);
                    pending = null;
                    return Result.eat(out);
                }
                return Result.eat(g);
            }
        }

        // Οποιοδήποτε άλλο πλήκτρο: αν υπάρχει τόνος σε αναμονή, γράφεται μόνος του,
        // και το πλήκτρο συνεχίζει κανονικά.
        if (pending != null && !"DEL".equals(key) && !"ESC".equals(key)) {
            String sp = spacing(pending);
            pending = null;
            return new Result(sp, false);
        }
        return Result.PASS;
    }

    /**
     * Όπως στο Hoplite: ανάβει ή σβήνει ένα σημάδι (P, D, O, V, C, Y, U) στο τελευταίο γράμμα.
     * Τα αντίθετα σημάδια αντικαθιστούν το ένα το άλλο (ψιλή/δασεία, οξεία/βαρεία/περισπωμένη).
     * Επιστρέφει {πόσοι χαρακτήρες σβήνονται, τι γράφεται} ή null αν δεν γίνεται.
     */
    public static String[] toggleOnLast(CharSequence text, char mark) {
        if (text == null) return null;
        int end = text.length(), i = end;
        while (i > 0 && Character.getType(text.charAt(i - 1)) == Character.NON_SPACING_MARK) i--;
        if (i == 0) return null;
        i--;
        String cluster = text.subSequence(i, end).toString();
        String nfd = Normalizer.normalize(cluster, Normalizer.Form.NFD);
        char b = nfd.charAt(0);
        if (b < 0x0370 || b > 0x03FF) return null;
        char breath = 0, accent = 0; boolean y = false, u = false;
        for (int k = 1; k < nfd.length(); k++) {
            switch (nfd.charAt(k)) {
                case '̓': breath = 'P'; break;
                case '̔': breath = 'D'; break;
                case '́': accent = 'O'; break;
                case '̀': accent = 'V'; break;
                case '͂': accent = 'C'; break;
                case 'ͅ': y = true; break;
                case '̈': u = true; break;
                default: break;
            }
        }
        switch (mark) {
            case 'P': case 'D': breath = breath == mark ? 0 : mark; break;
            case 'O': case 'V': case 'C': accent = accent == mark ? 0 : mark; break;
            case 'Y': y = !y; break;
            case 'U': u = !u; break;
            default: return null;
        }
        StringBuilder combo = new StringBuilder();
        if (breath != 0) combo.append(breath);
        if (u) combo.append('U');
        if (accent != 0) combo.append(accent);
        if (y) combo.append('Y');
        String out = compose(String.valueOf(b), combo.toString());
        if (out.codePointCount(0, out.length()) != 1) return null; // δεν υπάρχει τέτοιος χαρακτήρας
        return new String[]{String.valueOf(cluster.length()), out};
    }

    /**
     * Βάζει τον τόνο combo στο τελευταίο γράμμα του text (αντικαθιστώντας όποιον τόνο είχε).
     * Επιστρέφει {πόσοι χαρακτήρες σβήνονται, τι γράφεται} ή null αν δεν γίνεται.
     */
    public static String[] applyToLast(CharSequence text, String combo) {
        if (text == null) return null;
        int end = text.length(), i = end;
        while (i > 0 && Character.getType(text.charAt(i - 1)) == Character.NON_SPACING_MARK) i--;
        if (i == 0) return null;
        i--;
        String cluster = text.subSequence(i, end).toString();
        String base = Normalizer.normalize(cluster, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        if (base.length() != 1) return null;
        char b = base.charAt(0);
        if (b < 0x0370 || b > 0x03FF) return null;
        return new String[]{String.valueOf(cluster.length()), compose(base, combo)};
    }
}
