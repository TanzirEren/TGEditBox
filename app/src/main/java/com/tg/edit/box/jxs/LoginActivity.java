package com.tg.edit.box.jxs;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity implements TdManager.AuthListener {
    private View s1, s2, s3, card;
    private EditText apiId, apiHash, phone, code, pass;
    private TextView btn, msg;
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
        if (Prefs.apiId() != 0) { apiId.setText(String.valueOf(Prefs.apiId())); apiHash.setText(Prefs.apiHash()); }
        Anim.popIn(card, 100); Anim.popIn(btn, 250); Anim.press(btn);
        btn.setOnClickListener(v -> next());
        td.addAuth(this);
        onAuth(td.state());
    }

    @Override public void onAuth(int s) {
        if (s == TdManager.S_READY) { startActivity(new Intent(this, MainActivity.class)); finish(); return; }
        int step = s == TdManager.S_CODE ? 2 : s == TdManager.S_PASSWORD ? 3 : 1;
        if (step != shown) {
            shown = step;
            View in = step == 1 ? s1 : step == 2 ? s2 : s3;
            s1.setVisibility(View.GONE); s2.setVisibility(View.GONE); s3.setVisibility(View.GONE);
            in.setVisibility(View.VISIBLE); Anim.popIn(in, 0);
        }
        busy(false);
        if (s == TdManager.S_PHONE && pendingPhone != null) sendPhone();
    }
    @Override public void onError(String e) { busy(false); msg.setText(e); }

    private void busy(boolean on) { btn.setEnabled(!on); btn.setAlpha(on ? .6f : 1f); btn.setText(on ? "Please wait..." : shown == 1 ? "Continue" : "Verify"); }

    private void sendPhone() {
        String p = pendingPhone; pendingPhone = null; busy(true);
        td.submitPhone(p, (r, e) -> { if (e != null) { busy(false); msg.setText(e); } });
    }

    private void next() {
        msg.setText("");
        if (shown == 1) {
            int id; String hash = apiHash.getText().toString().trim(), ph = phone.getText().toString().trim();
            try { id = Integer.parseInt(apiId.getText().toString().trim()); } catch (Exception e) { msg.setText("Enter a valid api_id"); return; }
            if (hash.length() < 10 || ph.length() < 6) { msg.setText("Check api_hash and phone number"); return; }
            Prefs.setApi(id, hash); pendingPhone = ph; busy(true);
            if (td.state() == TdManager.S_PHONE) sendPhone(); else td.applyApi();
        } else if (shown == 2) {
            busy(true);
            td.submitCode(code.getText().toString().trim(), (r, e) -> { if (e != null) { busy(false); msg.setText(e); } });
        } else {
            busy(true);
            td.submitPassword(pass.getText().toString(), (r, e) -> { if (e != null) { busy(false); msg.setText(e); } });
        }
    }
    @Override protected void onDestroy() { td.removeAuth(this); super.onDestroy(); }
}
