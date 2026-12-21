/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.camera;

import android.content.Context;
import androidx.annotation.Nullable;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.settings.SettingsCatalog;
import de.schliweb.makeacopy.utils.ui.DialogUtils;

/** Escanea: the configurable countdown of the auto-capture (0 to 3 s in half seconds). */
public final class AutoCaptureDelay {

  /** Preference key in "export_options". */
  public static final String KEY = "escanea_auto_capture_delay_ms";

  /** Offered countdowns in milliseconds. */
  private static final int[] CHOICES_MS = {0, 500, 1000, 1500, 2000, 2500, 3000};

  public static final int DEFAULT_MS = 2000;

  private AutoCaptureDelay() {}

  /** The countdowns offered, in milliseconds (a copy). */
  public static int[] choicesMs() {
    return CHOICES_MS.clone();
  }

  /** The stored countdown, snapped to one of {@link #CHOICES_MS}. */
  public static int get(@Nullable Context ctx) {
    if (ctx == null) return DEFAULT_MS;
    int v =
        ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
            .getInt(KEY, DEFAULT_MS);
    return snap(v);
  }

  /** Returns the offered value closest to {@code ms}. */
  public static int snap(int ms) {
    int best = DEFAULT_MS;
    int bestDiff = Integer.MAX_VALUE;
    for (int c : CHOICES_MS) {
      int d = Math.abs(c - ms);
      if (d < bestDiff) {
        bestDiff = d;
        best = c;
      }
    }
    return best;
  }

  /** Label such as "1,5 s" (decimal separator of the device language). */
  public static String label(Context ctx, int ms) {
    return ctx.getString(R.string.auto_capture_delay_value, formatSeconds(ms));
  }

  /** Seconds with at most one decimal: 0, 0.5, 1, 1.5 … in the default locale. */
  static String formatSeconds(int ms) {
    java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance();
    nf.setMinimumFractionDigits(0);
    nf.setMaximumFractionDigits(1);
    return nf.format(ms / 1000.0);
  }

  /** Shows the single-choice picker; stores the choice and runs {@code onChanged}. */
  public static void showPicker(Context ctx, @Nullable Runnable onChanged) {
    int current = get(ctx);
    String[] labels = new String[CHOICES_MS.length];
    int checked = 0;
    for (int i = 0; i < CHOICES_MS.length; i++) {
      labels[i] = label(ctx, CHOICES_MS[i]);
      if (CHOICES_MS[i] == current) checked = i;
    }
    final androidx.appcompat.app.AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.auto_capture_delay_label)
            .setSingleChoiceItems(
                labels,
                checked,
                (d, which) -> {
                  ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
                      .edit()
                      .putInt(KEY, CHOICES_MS[which])
                      .apply();
                  d.dismiss();
                  if (onChanged != null) onChanged.run();
                })
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }
}
