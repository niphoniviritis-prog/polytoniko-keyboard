package gr.polytoniko.keyboard;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Πληκτρολόγιο οθόνης, για όταν δεν είναι συνδεδεμένο το φυσικό πληκτρολόγιο.
 * Οι τόνοι μπαίνουν όπως στο Hoplite: γράφετε το γράμμα και πατάτε τον τόνο στην πάνω σειρά.
 */
public class SoftKeyboard extends LinearLayout {

    /** Τι κάνει το πληκτρολόγιο προς τα έξω. */
    public interface Listener {
        void onText(String s);
        void onMark(char mark);
        void onBackspace();
        void onEnter();
        void onToggleLang();
        void onPicker();
        void onHide();
        boolean isGreek();
    }

    private static final String[][] GREEK = {
        {"ς", "ε", "ρ", "τ", "υ", "θ", "ι", "ο", "π"},
        {"α", "σ", "δ", "φ", "γ", "η", "ξ", "κ", "λ"},
        {"ζ", "χ", "ψ", "ω", "β", "ν", "μ"}
    };
    private static final String[][] LATIN = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l"},
        {"z", "x", "c", "v", "b", "n", "m"}
    };
    private static final String[][] SYMBOLS = {
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"«", "»", "(", ")", "–", "—", "!", "?", ":"},
        {"…", "§", "\"", "'", "-", "/", "*"}
    };
    /** Τα σημάδια της πάνω σειράς: κωδικός και πώς φαίνεται. */
    private static final char[] MARKS = {'P', 'D', 'O', 'V', 'C', 'Y', 'U'};

    private final Listener l;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int shift = 0;            // 0 κανένα, 1 μία φορά, 2 κλείδωμα κεφαλαίων
    private long lastShiftTap = 0;
    private boolean symbols = false;

    public SoftKeyboard(Context c, Listener l) {
        super(c);
        this.l = l;
        setOrientation(VERTICAL);
        setBackgroundColor(Color.rgb(0x1d, 0x1b, 0x18));
        setPadding(dp(3), dp(3), dp(3), dp(6));
        build();
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private StateListDrawable bg(int normal, int pressed) {
        GradientDrawable n = new GradientDrawable();
        n.setColor(normal); n.setCornerRadius(dp(7));
        GradientDrawable p = new GradientDrawable();
        p.setColor(pressed); p.setCornerRadius(dp(7));
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, p);
        s.addState(new int[]{}, n);
        return s;
    }

    private static final int KEY = Color.rgb(0x3a, 0x37, 0x33);
    private static final int SPECIAL = Color.rgb(0x2a, 0x28, 0x25);
    private static final int MARK = Color.rgb(0x5c, 0x22, 0x1d);
    private static final int PRESSED = Color.rgb(0x6b, 0x66, 0x5e);
    private static final int ACTIVE = Color.rgb(0xb3, 0x26, 0x1e);

    private TextView key(LinearLayout row, String label, float weight, int color, float sp, View.OnClickListener click) {
        TextView t = new TextView(getContext());
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setBackground(bg(color, PRESSED));
        t.setClickable(true);
        t.setSoundEffectsEnabled(true);
        t.setOnClickListener(v -> { v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); click.onClick(v); });
        LayoutParams lp = new LayoutParams(0, dp(50), weight);
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        row.addView(t, lp);
        return t;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(HORIZONTAL);
        addView(r, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        return r;
    }

    private String caseOf(String s) {
        if (shift == 0 || symbols) return s;
        return s.equals("ς") ? "Σ" : s.toUpperCase(java.util.Locale.ROOT);
    }

    /** Ξαναχτίζει τα πλήκτρα (μετά από αλλαγή γλώσσας, κεφαλαίων ή συμβόλων). */
    public void build() {
        removeAllViews();
        boolean greek = l.isGreek();

        // Πάνω σειρά: τόνοι και πνεύματα (μόνο στα ελληνικά)
        if (greek && !symbols) {
            LinearLayout r = row();
            for (char m : MARKS) {
                String label = Polytonic.compose("α", String.valueOf(m));
                key(r, label, 1, MARK, 24, v -> l.onMark(m));
            }
        }

        String[][] rows = symbols ? SYMBOLS : (greek ? GREEK : LATIN);

        LinearLayout r1 = row();
        for (String s : rows[0]) key(r1, caseOf(s), 1, KEY, 22, v -> typed(caseOf(s)));
        TextView bs = key(r1, "⌫", 1.4f, SPECIAL, 20, v -> {});
        repeat(bs);

        LinearLayout r2 = row();
        for (String s : rows[1]) key(r2, caseOf(s), 1, KEY, 22, v -> typed(caseOf(s)));
        key(r2, "↵", 1.4f, SPECIAL, 20, v -> l.onEnter());

        LinearLayout r3 = row();
        if (symbols) {
            for (String s : rows[2]) key(r3, s, 1, KEY, 22, v -> typed(s));
            key(r3, ",", 1, KEY, 22, v -> typed(","));
            key(r3, ".", 1, KEY, 22, v -> typed("."));
            key(r3, "@", 1, KEY, 22, v -> typed("@"));
        } else {
            TextView sh = key(r3, shift == 2 ? "⇪" : "⇧", 1.4f, shift > 0 ? ACTIVE : SPECIAL, 20, v -> shiftTap());
            for (String s : rows[2]) key(r3, caseOf(s), 1, KEY, 22, v -> typed(caseOf(s)));
            key(r3, ",", 1, KEY, 22, v -> typed(","));
            key(r3, ".", 1, KEY, 22, v -> typed("."));
        }

        LinearLayout r4 = row();
        key(r4, symbols ? (greek ? "ΑΒΓ" : "ABC") : "123", 1.4f, SPECIAL, 16, v -> { symbols = !symbols; build(); });
        key(r4, greek ? "ΕΛ" : "EN", 1.2f, greek ? ACTIVE : SPECIAL, 16, v -> l.onToggleLang());
        key(r4, greek ? "·" : "'", 1, KEY, 22, v -> typed(greek ? "·" : "'"));
        key(r4, " ", 5, KEY, 16, v -> typed(" "));
        key(r4, ";", 1, KEY, 22, v -> typed(";"));
        key(r4, "🌐", 1.1f, SPECIAL, 18, v -> l.onPicker());
        key(r4, "▾", 1.1f, SPECIAL, 20, v -> l.onHide());
    }

    private void typed(String s) {
        l.onText(s);
        if (shift == 1) { shift = 0; build(); }
    }

    private void shiftTap() {
        long now = System.currentTimeMillis();
        if (shift == 0) shift = 1;
        else if (shift == 1 && now - lastShiftTap < 400) shift = 2;
        else shift = 0;
        lastShiftTap = now;
        build();
    }

    /** Το ⌫ σβήνει συνεχόμενα όσο το κρατάτε πατημένο. */
    @SuppressLint("ClickableViewAccessibility")
    private void repeat(View v) {
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> { l.onBackspace(); handler.postDelayed(tick[0], 60); };
        v.setOnTouchListener((view, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                    l.onBackspace();
                    handler.postDelayed(tick[0], 450);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    handler.removeCallbacks(tick[0]);
                    return true;
                default:
                    return true;
            }
        });
    }
}
