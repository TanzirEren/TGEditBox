package com.tg.edit.box.jxs;

import android.content.Intent;
import android.net.Uri;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import java.util.function.Consumer;
public class BaseActivity extends AppCompatActivity {
    private Consumer<Uri> folderCb;
    /** Every screen gets the moving aurora backdrop behind its content. */
    @Override public void setContentView(int layoutResID) {
        android.widget.FrameLayout root = new android.widget.FrameLayout(this);
        root.addView(new AuroraView(this), new android.widget.FrameLayout.LayoutParams(-1, -1));
        getLayoutInflater().inflate(layoutResID, root, true);
        super.setContentView(root);
    }
    @Override protected void onCreate(android.os.Bundle b) {
        setTheme(Themes.style(Prefs.theme()));
        super.onCreate(b);
    }
    private final ActivityResultLauncher<Uri> folderLauncher =
        registerForActivityResult(new ActivityResultContracts.OpenDocumentTree(), uri -> {
            if (uri != null) {
                getContentResolver().takePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                Prefs.setFolderUri(uri);
                if (folderCb != null) folderCb.accept(uri);
            }
            folderCb = null;
        });
    /** Callback fires only if the user actually picks a folder. */
    public void pickFolder(Consumer<Uri> cb) { folderCb = cb; folderLauncher.launch(null); }
}
