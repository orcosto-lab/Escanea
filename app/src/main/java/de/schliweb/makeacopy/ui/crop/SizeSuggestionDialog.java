/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.crop;

import android.content.Context;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.ui.DialogUtils;
import java.util.ArrayList;
import java.util.List;

/**
 * Escanea: the "suggested size" screen after a crop with the size on automatic. "None" first (the
 * page stays as cropped), then the matching sizes, then "Other" with the full list.
 */
public final class SizeSuggestionDialog {

  /** Gets the choice exactly once. */
  public interface Callback {
    /**
     * @param preset the size chosen, or {@code null} for "None"
     * @param alsoNext the user asked to use the same answer for the next pages
     */
    void onChosen(@Nullable SizePreset preset, boolean alsoNext);
  }

  private SizeSuggestionDialog() {}

  public static void show(
      @NonNull Context ctx, @NonNull List<SizePreset> suggestions, @NonNull Callback cb) {
    final boolean[] done = {false};
    Callback once =
        (p, next) -> {
          if (done[0]) return;
          done[0] = true;
          cb.onChosen(p, next);
        };
    showMain(ctx, suggestions, once, false);
  }

  private static void showMain(
      Context ctx, List<SizePreset> suggestions, Callback cb, boolean alsoNextChecked) {
    List<String> labels = new ArrayList<>();
    labels.add(ctx.getString(R.string.size_suggest_none));
    for (SizePreset p : suggestions) labels.add(SizePresetDialog.itemLabel(ctx, p));
    final int otherIdx = labels.size();
    labels.add(ctx.getString(R.string.size_suggest_other));

    CheckBox alsoNext = new CheckBox(ctx);
    alsoNext.setText(R.string.size_suggest_also_next);
    alsoNext.setChecked(alsoNextChecked);
    LinearLayout box = new LinearLayout(ctx);
    int pad = Math.round(20 * ctx.getResources().getDisplayMetrics().density);
    box.setPadding(pad, 0, pad, 0);
    box.addView(alsoNext);

    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.size_suggest_title)
            .setItems(
                labels.toArray(new String[0]),
                (d, which) -> {
                  boolean next = alsoNext.isChecked();
                  if (which == 0) {
                    cb.onChosen(null, next);
                  } else if (which == otherIdx) {
                    showOther(ctx, suggestions, cb, next);
                  } else {
                    cb.onChosen(suggestions.get(which - 1), next);
                  }
                })
            .setView(box)
            .setOnCancelListener(d -> cb.onChosen(null, false))
            .create();
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }

  /** The full list; cancelling goes back to the suggestions. */
  private static void showOther(
      Context ctx, List<SizePreset> suggestions, Callback cb, boolean alsoNext) {
    List<SizePreset> all = new ArrayList<>();
    for (SizePreset p : SizePresetStore.all(ctx)) if (p.physicalMm() != null) all.add(p);
    String[] labels = new String[all.size()];
    for (int i = 0; i < labels.length; i++) labels[i] = SizePresetDialog.itemLabel(ctx, all.get(i));
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.size_suggest_other)
            .setItems(labels, (d, which) -> cb.onChosen(all.get(which), alsoNext))
            .setNegativeButton(
                android.R.string.cancel, (d, w) -> showMain(ctx, suggestions, cb, alsoNext))
            .setOnCancelListener(d -> showMain(ctx, suggestions, cb, alsoNext))
            .create();
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }
}
