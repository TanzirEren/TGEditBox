package com.tg.edit.box.jxs;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import java.util.ArrayList;
import java.util.List;

public class SettingsFragment extends Fragment {
    private TextView desc, folder;
    private final List<NeuLayout> chips = new ArrayList<>();
    private final List<NeuLayout> parChips = new ArrayList<>();
    private static final int[] PAR = {1, 2, 4, 6, 8, 12};

    @Nullable @Override public View onCreateView(@NonNull LayoutInflater i, @Nullable ViewGroup c, @Nullable Bundle b) {
        View v = i.inflate(R.layout.fragment_settings, c, false);
        desc = v.findViewById(R.id.modeDesc); folder = v.findViewById(R.id.folderName);
        LinearLayout modes = v.findViewById(R.id.modes);
        for (int k = 0; k < DownloadHelper.MODE_NAMES.length; k++) {
            final int m = k;
            NeuLayout chip = UI.chip(requireContext(), DownloadHelper.MODE_NAMES[k]);
            chip.setOnClickListener(x -> { Prefs.setFolderMode(m); refresh(); });
            modes.addView(chip); chips.add(chip);
        }
        LinearLayout par = v.findViewById(R.id.par);
        for (int k = 0; k < PAR.length; k++) {
            final int n = PAR[k];
            NeuLayout chip = UI.chip(requireContext(), n + (n == 1 ? " file" : " files"));
            chip.setOnClickListener(x -> { Prefs.setParallel(n); DownloadStore.pumpNow(); refresh(); });
            par.addView(chip); parChips.add(chip);
        }
        View pick = v.findViewById(R.id.pick); Anim.press(pick);
        pick.setOnClickListener(x -> ((BaseActivity) requireActivity()).pickFolder(u -> refresh()));
        View out = v.findViewById(R.id.logout); Anim.press(out);
        out.setOnClickListener(x -> TdManager.get().logout());
        Anim.popIn(v.findViewById(R.id.cardFolder), 50); Anim.popIn(v.findViewById(R.id.cardAcc), 150);
        refresh();
        return v;
    }

    private void refresh() {
        int m = Prefs.folderMode();
        for (int k = 0; k < chips.size(); k++) UI.chipActive(chips.get(k), k == m);
        desc.setText(DownloadHelper.MODE_DESC[m]);
        for (int k = 0; k < parChips.size(); k++) UI.chipActive(parChips.get(k), PAR[k] == Prefs.parallel());
        Uri u = Prefs.folderUri();
        String name = "Not chosen yet";
        if (u != null) { DocumentFile d = DocumentFile.fromTreeUri(requireContext(), u); if (d != null && d.getName() != null) name = d.getName(); }
        folder.setText("Saved folder: " + name + "   |   Default: Download/TG EditBox");
    }
}
