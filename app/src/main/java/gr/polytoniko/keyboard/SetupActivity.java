package gr.polytoniko.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Η οθόνη της εφαρμογής: οδηγίες ενεργοποίησης και πεδίο δοκιμής. */
public class SetupActivity extends Activity {

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private TextView text(String s, float sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(Color.rgb(0x1b, 0x1a, 0x17));
        if (bold) t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(8), 0, dp(4));
        return t;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(20), dp(20), dp(40));
        col.setBackgroundColor(Color.WHITE);

        col.addView(text("Πολυτονικό πληκτρολόγιο", 26, true));
        col.addView(text("Γράφει πολυτονικά με το φυσικό πληκτρολόγιο, με τις συντομεύσεις του «Ελληνικά Πολυτονικά» των Windows.", 16, false));

        col.addView(text("1. Ενεργοποίηση", 19, true));
        col.addView(text("Πατήστε το κουμπί και ανάψτε το «Πολυτονικό πληκτρολόγιο» στη λίστα. Το Android θα δείξει μια γενική προειδοποίηση για πληκτρολόγια· η εφαρμογή δεν στέλνει τίποτα πουθενά, δεν έχει καν άδεια διαδικτύου.", 15, false));
        Button enable = new Button(this);
        enable.setText("Άνοιγμα ρυθμίσεων πληκτρολογίων");
        enable.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
        col.addView(enable);

        col.addView(text("2. Επιλογή", 19, true));
        col.addView(text("Διαλέξτε το «Πολυτονικό πληκτρολόγιο» ως ενεργό πληκτρολόγιο.", 15, false));
        Button pick = new Button(this);
        pick.setText("Επιλογή πληκτρολογίου");
        pick.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        });
        col.addView(pick);

        col.addView(text("3. Δοκιμή", 19, true));
        EditText test = new EditText(this);
        test.setHint("Γράψτε εδώ, π.χ.  '  α  ε  ;  ι  → ἀεί");
        test.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        test.setMinLines(3);
        col.addView(test);

        col.addView(text("Συντομεύσεις", 19, true));
        col.addView(text(
            "Πατάτε τον τόνο, αφήνετε, μετά το φωνήεν.\n\n" +
            ";  οξεία    ]  βαρεία    [  περισπωμένη\n" +
            "'  ψιλή    Shift+'  δασεία\n" +
            "/  ψιλή+οξεία    Shift+/  δασεία+οξεία\n" +
            "\\  ψιλή+βαρεία    Shift+\\  δασεία+βαρεία\n" +
            "=  ψιλή+περισπ.    Shift+=  δασεία+περισπ.\n" +
            "Shift+[  υπογεγραμμένη\n" +
            "Alt + τα παραπάνω  ίδιο με υπογεγραμμένη (Alt+Q οξεία+υπογ.)\n" +
            "Shift+;  διαλυτικά    Alt+;  ΐ ΰ    Alt+`  ῗ ῧ    Alt+Shift+;  ῒ ῢ\n\n" +
            "Q  ;    Shift+Q  :    Alt+Shift+]  ·    Alt+5  §\n" +
            "Alt+[ και διάστημα  «    Alt+] και διάστημα  »    Alt+/ και διάστημα  …\n" +
            "Alt+-  –    Alt+Shift+-  —\n" +
            "Τόνος και διάστημα: ο τόνος μόνος του, εκτός από / ? \\ | = + που δίνουν το σύμβολο του πλήκτρου.  Esc: ακύρωση τόνου.\n\n" +
            "Χωρίς φυσικό πληκτρολόγιο εμφανίζεται μόνο του το πληκτρολόγιο οθόνης: γράφετε το γράμμα και πατάτε από πάνω τον τόνο ή το πνεύμα (ξανά πάτημα τον βγάζει). Με φυσικό πληκτρολόγιο, το κουμπί ⌨ της μπάρας το εμφανίζει.\n\n" +
            "Ελληνικά / λατινικά: Ctrl+Space, ή αριστερό Alt+Shift, ή το κουμπί ΕΛ στη μπάρα.\n\n" +
            "Συμβουλή: στις ρυθμίσεις «Φυσικό πληκτρολόγιο» αφήστε τη διάταξη στα Αγγλικά (ΗΠΑ).",
            15, false));

        ScrollView sv = new ScrollView(this);
        sv.addView(col);
        setContentView(sv);
    }
}
