package gr.polytoniko.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.inputmethodservice.InputMethodService;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Πληκτρολόγιο Android: πιάνει τα πλήκτρα του φυσικού πληκτρολογίου και γράφει πολυτονικά. */
public class PolytonicIME extends InputMethodService {

    private final Polytonic poly = new Polytonic();
    private final Set<Integer> consumed = new HashSet<>();
    private boolean greek = true;
    private boolean chord = false;

    private Button langBtn;
    private TextView status;

    private static final Map<Integer, String> KEYS = new HashMap<>();
    static {
        for (int c = KeyEvent.KEYCODE_A; c <= KeyEvent.KEYCODE_Z; c++)
            KEYS.put(c, String.valueOf((char) ('A' + (c - KeyEvent.KEYCODE_A))));
        KEYS.put(KeyEvent.KEYCODE_SEMICOLON, ";");
        KEYS.put(KeyEvent.KEYCODE_APOSTROPHE, "'");
        KEYS.put(KeyEvent.KEYCODE_LEFT_BRACKET, "[");
        KEYS.put(KeyEvent.KEYCODE_RIGHT_BRACKET, "]");
        KEYS.put(KeyEvent.KEYCODE_SLASH, "/");
        KEYS.put(KeyEvent.KEYCODE_BACKSLASH, "\\");
        KEYS.put(KeyEvent.KEYCODE_EQUALS, "=");
        KEYS.put(KeyEvent.KEYCODE_GRAVE, "`");
        KEYS.put(KeyEvent.KEYCODE_5, "5");
        KEYS.put(KeyEvent.KEYCODE_MINUS, "-");
        KEYS.put(KeyEvent.KEYCODE_SPACE, "SPACE");
        KEYS.put(KeyEvent.KEYCODE_ESCAPE, "ESC");
        KEYS.put(KeyEvent.KEYCODE_DEL, "DEL");
    }

    private SharedPreferences prefs() { return getSharedPreferences("poly", Context.MODE_PRIVATE); }

    @Override public void onCreate() {
        super.onCreate();
        greek = prefs().getBoolean("greek", true);
        inputManager = (android.hardware.input.InputManager) getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) inputManager.registerInputDeviceListener(deviceListener, null);
    }

    @Override public void onDestroy() {
        if (inputManager != null) inputManager.unregisterInputDeviceListener(deviceListener);
        super.onDestroy();
    }

    @Override public boolean onEvaluateFullscreenMode() { return false; }

    /** Η μικρή μπάρα φαίνεται πάντα, και με φυσικό πληκτρολόγιο. */
    @Override public boolean onEvaluateInputViewShown() { return true; }

    @Override public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        poly.reset();
        updateBar();
    }

    private static boolean isModifier(int k) {
        return k == KeyEvent.KEYCODE_SHIFT_LEFT || k == KeyEvent.KEYCODE_SHIFT_RIGHT
            || k == KeyEvent.KEYCODE_ALT_LEFT || k == KeyEvent.KEYCODE_ALT_RIGHT
            || k == KeyEvent.KEYCODE_CTRL_LEFT || k == KeyEvent.KEYCODE_CTRL_RIGHT
            || k == KeyEvent.KEYCODE_META_LEFT || k == KeyEvent.KEYCODE_META_RIGHT
            || k == KeyEvent.KEYCODE_CAPS_LOCK || k == KeyEvent.KEYCODE_FUNCTION;
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent e) {
        // Πλήκτρο από πραγματικό πληκτρολόγιο: κλείνει αμέσως το πληκτρολόγιο οθόνης.
        if (!hwKeySeen && e.getDeviceId() != android.view.KeyCharacterMap.VIRTUAL_KEYBOARD
                && (e.getSource() & android.view.InputDevice.SOURCE_KEYBOARD) == android.view.InputDevice.SOURCE_KEYBOARD
                && (e.isPrintingKey() || isModifier(keyCode))) {
            hwKeySeen = true;
            refreshKeyboardMode();
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return super.onKeyDown(keyCode, e);

        // Αριστερό Alt + Shift (όπως στα Windows) αλλάζει γλώσσα όταν αφεθούν.
        if (isModifier(keyCode)) {
            boolean shiftKey = keyCode == KeyEvent.KEYCODE_SHIFT_LEFT || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT;
            boolean altKey = keyCode == KeyEvent.KEYCODE_ALT_LEFT;
            chord = (shiftKey && (e.getMetaState() & KeyEvent.META_ALT_LEFT_ON) != 0)
                 || (altKey && e.isShiftPressed());
            return super.onKeyDown(keyCode, e);
        }
        chord = false;

        if (e.isCtrlPressed() && keyCode == KeyEvent.KEYCODE_SPACE) {
            toggleLang();
            consumed.add(keyCode);
            return true;
        }
        if (e.isCtrlPressed() || e.isMetaPressed()) return super.onKeyDown(keyCode, e);
        if (!greek) {
            // Λατινικά: γράφουμε εμείς τον χαρακτήρα της αμερικανικής διάταξης,
            // ανεξάρτητα από τη διάταξη φυσικού πληκτρολογίου του Android.
            String s = e.isAltPressed() ? null : latin(keyCode, e.isShiftPressed(), e.isCapsLockOn());
            if (s == null) return super.onKeyDown(keyCode, e);
            ic.commitText(s, 1);
            consumed.add(keyCode);
            return true;
        }

        String key = KEYS.get(keyCode);
        Polytonic.Result r;
        if (key != null) {
            r = poly.onKey(key, e.isShiftPressed(), e.isAltPressed(), e.isCapsLockOn());
        } else if (poly.pending() != null && e.getUnicodeChar() != 0) {
            r = poly.onKey("OTHER", false, false, false);
        } else {
            return super.onKeyDown(keyCode, e);
        }

        if (!r.commit.isEmpty()) ic.commitText(r.commit, 1);
        updateBar();
        if (r.consumed) {
            consumed.add(keyCode);
            return true;
        }
        return super.onKeyDown(keyCode, e);
    }

    @Override public boolean onKeyUp(int keyCode, KeyEvent e) {
        if (isModifier(keyCode) && chord) {
            chord = false;
            toggleLang();
            return super.onKeyUp(keyCode, e);
        }
        if (consumed.remove(keyCode)) return true;
        return super.onKeyUp(keyCode, e);
    }

    private static final Map<Integer, String[]> US = new HashMap<>();
    static {
        String plain = "1234567890", shifted = "!@#$%^&*()";
        for (int i = 0; i < 10; i++) {
            int code = i == 9 ? KeyEvent.KEYCODE_0 : KeyEvent.KEYCODE_1 + i;
            US.put(code, new String[]{String.valueOf(plain.charAt(i)), String.valueOf(shifted.charAt(i))});
        }
        US.put(KeyEvent.KEYCODE_MINUS, new String[]{"-", "_"});
        US.put(KeyEvent.KEYCODE_EQUALS, new String[]{"=", "+"});
        US.put(KeyEvent.KEYCODE_LEFT_BRACKET, new String[]{"[", "{"});
        US.put(KeyEvent.KEYCODE_RIGHT_BRACKET, new String[]{"]", "}"});
        US.put(KeyEvent.KEYCODE_BACKSLASH, new String[]{"\\", "|"});
        US.put(KeyEvent.KEYCODE_SEMICOLON, new String[]{";", ":"});
        US.put(KeyEvent.KEYCODE_APOSTROPHE, new String[]{"'", "\""});
        US.put(KeyEvent.KEYCODE_COMMA, new String[]{",", "<"});
        US.put(KeyEvent.KEYCODE_PERIOD, new String[]{".", ">"});
        US.put(KeyEvent.KEYCODE_SLASH, new String[]{"/", "?"});
        US.put(KeyEvent.KEYCODE_GRAVE, new String[]{"`", "~"});
    }

    /** Χαρακτήρας αμερικανικής διάταξης για ένα πλήκτρο, ή null. */
    private static String latin(int keyCode, boolean shift, boolean caps) {
        if (keyCode >= KeyEvent.KEYCODE_A && keyCode <= KeyEvent.KEYCODE_Z) {
            char c = (char) ('a' + (keyCode - KeyEvent.KEYCODE_A));
            return String.valueOf(shift != caps ? Character.toUpperCase(c) : c);
        }
        String[] p = US.get(keyCode);
        return p == null ? null : p[shift ? 1 : 0];
    }

    private void toggleLang() {
        greek = !greek;
        poly.reset();
        prefs().edit().putBoolean("greek", greek).apply();
        updateBar();
        if (soft != null) soft.build();
    }

    // ---------- Η μπάρα στην οθόνη ----------

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private Button makeButton(String text, float sp) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.rgb(0x3a, 0x37, 0x33));
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setMinWidth(dp(48));
        b.setMinimumWidth(dp(48));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, dp(44));
        lp.setMargins(dp(2), dp(2), dp(2), dp(2));
        b.setLayoutParams(lp);
        return b;
    }

    // ---------- Φυσικό πληκτρολόγιο ή πληκτρολόγιο οθόνης ----------

    private SoftKeyboard soft;
    private boolean lastHw;
    private boolean forceSoft = false;

    /** Πατήθηκε πλήκτρο από φυσικό πληκτρολόγιο (μηδενίζεται όταν αποσυνδεθεί συσκευή). */
    private boolean hwKeySeen = false;
    private android.hardware.input.InputManager inputManager;
    private final android.hardware.input.InputManager.InputDeviceListener deviceListener =
        new android.hardware.input.InputManager.InputDeviceListener() {
            @Override public void onInputDeviceAdded(int id) { refreshKeyboardMode(); }
            @Override public void onInputDeviceRemoved(int id) { hwKeySeen = false; refreshKeyboardMode(); }
            @Override public void onInputDeviceChanged(int id) { refreshKeyboardMode(); }
        };

    /** Υπάρχει εξωτερικό πληκτρολόγιο με γράμματα (Bluetooth, USB, θήκη); */
    private static boolean externalKeyboardPresent() {
        if (android.os.Build.VERSION.SDK_INT < 29) return false;
        for (int id : android.view.InputDevice.getDeviceIds()) {
            android.view.InputDevice d = android.view.InputDevice.getDevice(id);
            if (d == null || d.isVirtual() || !d.isExternal()) continue;
            if ((d.getSources() & android.view.InputDevice.SOURCE_KEYBOARD) != android.view.InputDevice.SOURCE_KEYBOARD) continue;
            if (d.getKeyboardType() == android.view.InputDevice.KEYBOARD_TYPE_ALPHABETIC) return true;
        }
        return false;
    }

    /** Υπάρχει συνδεδεμένο φυσικό πληκτρολόγιο; */
    private boolean hasHardKeyboard() {
        android.content.res.Configuration c = getResources().getConfiguration();
        boolean config = c.keyboard != android.content.res.Configuration.KEYBOARD_NOKEYS
            && c.hardKeyboardHidden == android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO;
        return config || hwKeySeen || externalKeyboardPresent();
    }

    /** Αν άλλαξε η κατάσταση (συνδέθηκε/αποσυνδέθηκε πληκτρολόγιο), αλλάζει αμέσως η εμφάνιση. */
    private void refreshKeyboardMode() {
        boolean hw = hasHardKeyboard();
        if (hw == lastHw) return;
        if (!hw) forceSoft = false;
        if (hw && forceSoft) { lastHw = hw; return; }
        setInputView(onCreateInputView());
    }

    @Override public View onCreateInputView() {
        lastHw = hasHardKeyboard();
        if (lastHw && !forceSoft) {
            soft = null;
            return createBar();
        }
        langBtn = null;
        status = null;
        soft = new SoftKeyboard(this, new SoftKeyboard.Listener() {
            @Override public void onText(String s) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) ic.commitText(s, 1);
            }
            @Override public void onMark(char mark) { toggleMarkOnPrevious(mark); }
            @Override public void onBackspace() { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); }
            @Override public void onEnter() { sendKeyChar('\n'); }
            @Override public void onToggleLang() { toggleLang(); }
            @Override public void onPicker() { showPicker(); }
            @Override public void onHide() {
                boolean wasForced = forceSoft;
                forceSoft = false;
                requestHideSelf(0);
                if (wasForced && hasHardKeyboard()) setInputView(onCreateInputView());
            }
            @Override public boolean isGreek() { return greek; }
        });
        return soft;
    }

    @Override public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        boolean hw = hasHardKeyboard();
        if (hw != lastHw) {
            if (!hw) forceSoft = false;
            setInputView(onCreateInputView());
        } else if (soft != null) {
            soft.build();
        }
    }

    private void showPicker() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }

    /** Τόνοι στο πληκτρολόγιο οθόνης: ανάβει/σβήνει το σημάδι στο προηγούμενο γράμμα. */
    private void toggleMarkOnPrevious(char mark) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String[] r = Polytonic.toggleOnLast(ic.getTextBeforeCursor(8, 0), mark);
        if (r == null) return;
        ic.beginBatchEdit();
        ic.deleteSurroundingText(Integer.parseInt(r[0]), 0);
        ic.commitText(r[1], 1);
        ic.endBatchEdit();
    }

    private View createBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(Color.rgb(0x1d, 0x1b, 0x18));
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(4), dp(2), dp(4), dp(2));

        langBtn = makeButton("ΕΛ", 16);
        langBtn.setTypeface(Typeface.DEFAULT_BOLD);
        langBtn.setOnClickListener(v -> toggleLang());
        bar.addView(langBtn);

        status = new TextView(this);
        status.setTextColor(Color.rgb(0xff, 0x8a, 0x7a));
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        status.setPadding(dp(8), 0, dp(8), 0);
        status.setMinWidth(dp(40));
        bar.addView(status);

        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] combos = {"O", "V", "C", "P", "D", "PO", "DO", "PV", "DV", "PC", "DC", "Y", "U", "UO", "UC", ""};
        for (String c : combos) {
            String label = c.isEmpty() ? "✕" : Polytonic.compose("α", c);
            Button b = makeButton(label, 22);
            b.setOnClickListener(v -> applyToPrevious(c));
            row.addView(b);
        }
        scroll.addView(row);
        bar.addView(scroll, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button kb = makeButton("⌨", 20);
        kb.setOnClickListener(v -> { forceSoft = true; setInputView(onCreateInputView()); });
        bar.addView(kb);

        Button pick = makeButton("🌐", 18);
        pick.setOnClickListener(v -> showPicker());
        bar.addView(pick);

        Button hide = makeButton("▾", 20);
        hide.setOnClickListener(v -> requestHideSelf(0));
        bar.addView(hide);

        updateBar();
        return bar;
    }

    /** Βάζει τον τόνο στο γράμμα πριν από τον κέρσορα (για χρήση με το δάχτυλο). */
    private void applyToPrevious(String combo) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        CharSequence before = ic.getTextBeforeCursor(8, 0);
        String[] r = Polytonic.applyToLast(before, combo);
        if (r == null) return;
        ic.beginBatchEdit();
        ic.deleteSurroundingText(Integer.parseInt(r[0]), 0);
        ic.commitText(r[1], 1);
        ic.endBatchEdit();
    }

    private void updateBar() {
        if (langBtn == null) return;
        langBtn.setText(greek ? "ΕΛ" : "EN");
        langBtn.setBackgroundColor(greek ? Color.rgb(0xb3, 0x26, 0x1e) : Color.rgb(0x3a, 0x37, 0x33));
        String p = poly.pending();
        status.setText(p == null ? "" : "◌" + Polytonic.marks(p));
    }
}
