package com.tg.edit.box.jxs;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class LoginActivity extends BaseActivity implements TdManager.AuthListener {
    private View s1, s2, s3, card;
    private EditText apiId, apiHash, phone, code, pass;
    private TextView btn, msg;
    private MascotView mascot;
    private String pendingPhone;
    private int shown = -1;
    private final TdManager td = TdManager.get();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        s1 = findViewById(R.id.step1); s2 = findViewById(R.id.step2); s3 = findViewById(R.id.step3); card = findViewById(R.id.card);
        apiId = findViewById(R.id.etApiId); apiHash = findViewById(R.id.etApiHash); phone = findViewById(R.id.etPhone);
        code = findViewById(R.id.etCode); pass = findViewById(R.id.etPass);
        btn = findViewById(R.id.btn); msg = findViewById(R.id.msg);
        mascot = findViewById(R.id.mascot);
        if (Prefs.apiId() != 0) { apiId.setText(String.valueOf(Prefs.apiId())); apiHash.setText(Prefs.apiHash()); }

        letters();
        wireMascot();
        Anim.popIn(card, 350); Anim.popIn(btn, 480); Anim.press(btn);
        btn.setOnClickListener(v -> next());
        td.addAuth(this);
        onAuth(td.state());
    }

    /** "TG EditBox" pops in letter by letter, then every letter keeps a gentle wave. */
    private void letters() {
        LinearLayout row = findViewById(R.id.letters);
        final String title = "TG EditBox";
        for (int i = 0; i < title.length(); i++) {
            final int idx = i;
            final TextView t = new TextView(this);
            char ch = title.charAt(i);
            t.setText(ch == ' ' ? "\u00A0" : String.valueOf(ch));
            t.setTextSize(27);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setTextColor(UI.attr(this, idx < 2 ? R.attr.appAccent : R.attr.appText));
            row.addView(t);
            t.setAlpha(0f); t.setTranslationY(UI.dp(this, 22));
            t.animate().alpha(1f).translationY(0f).setStartDelay(150 + idx * 60L).setDuration(520)
                .setInterpolator(new OvershootInterpolator(2.6f))
                .withEndAction(() -> {
                    ObjectAnimator w = ObjectAnimator.ofFloat(t, "translationY", 0f, -UI.dp(LoginActivity.this, 4));
                    w.setDuration(850); w.setRepeatCount(ObjectAnimator.INFINITE); w.setRepeatMode(ObjectAnimator.REVERSE);
                    w.setStartDelay(idx * 95L);
                    w.start();
                }).start();
        }
    }

    private float lookFor(EditText e) { return Math.min(1f, e.length() / 20f) * 2f - 1f; }

    private void wireMascot() {
        final EditText[] all = {apiId, apiHash, phone, code, pass};
        View.OnFocusChangeListener fl = (v, has) -> {
            if (!has) return;
            boolean hide = v == apiHash || v == pass;
            mascot.setCover(hide);
            if (!hide) mascot.setLook(lookFor((EditText) v));
        };
        for (final EditText e : all) {
            e.setOnFocusChangeListener(fl);
            e.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                    if (e != apiHash && e != pass) mascot.setLook(lookFor(e));
                }
                @Override public void afterTextChanged(Editable s) { }
            });
        }
    }

    private void fail(String e) { busy(false); msg.setText(e); mascot.shake(); }

    @Override public void onAuth(int s) {
        if (s == TdManager.S_READY) {
            mascot.celebrate();
            startActivity(new Intent(this, MainActivity.class)); finish(); return;
        }
        int step = s == TdManager.S_CODE ? 2 : s == TdManager.S_PASSWORD ? 3 : 1;
        if (step != shown) {
            shown = step;
            View in = step == 1 ? s1 : step == 2 ? s2 : s3;
            s1.setVisibility(View.GONE); s2.setVisibility(View.GONE); s3.setVisibility(View.GONE);
            in.setVisibility(View.VISIBLE); Anim.popIn(in, 0);
            mascot.setCover(step == 3);
        }
        busy(false);
        if (s == TdManager.S_PHONE && pendingPhone != null) sendPhone();
    }
    @Override public void onError(String e) { fail(e); }

    private void busy(boolean on) { btn.setEnabled(!on); btn.setAlpha(on ? .6f : 1f); btn.setText(on ? "Please wait..." : shown == 1 ? "Continue" : "Verify"); }

    private void sendPhone() {
        String p = pendingPhone; pendingPhone = null; busy(true);
        td.submitPhone(p, (r, e) -> { if (e != null) fail(e); });
    }

    private void next() {
        msg.setText("");
        if (shown == 1) {
            int id; String hash = apiHash.getText().toString().trim(), ph = phone.getText().toString().trim();
            try { id = Integer.parseInt(apiId.getText().toString().trim()); } catch (Exception e) { fail("Enter a valid api_id"); return; }
            if (hash.length() < 10 || ph.length() < 6) { fail("Check api_hash and phone number"); return; }
            Prefs.setApi(id, hash); pendingPhone = ph; busy(true);
            if (td.state() == TdManager.S_PHONE) sendPhone(); else td.applyApi();
        } else if (shown == 2) {
            busy(true);
            td.submitCode(code.getText().toString().trim(), (r, e) -> { if (e != null) fail(e); });
        } else {
            busy(true);
            td.submitPassword(pass.getText().toString(), (r, e) -> { if (e != null) fail(e); });
        }
    }
    @Override protected void onDestroy() { td.removeAuth(this); super.onDestroy(); }
}
