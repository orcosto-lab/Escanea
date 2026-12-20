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

/** Escanea: the configurable countdown of the auto-capture (1, 2, 3 or 5 seconds). */
public final class AutoCaptureDelay {

  /** Preference key in "export_options". */
  public static final String KEY = "escanea_auto_capture_delay_ms";

  /** Offered countdowns in milliseconds. */
  public static final int[] CHOICES_MS = {1000, 2000, 3000, 5000};

  public static final int DEFAULT_MS = 2000;

  private AutoCaptureDelay() {}

  /** The stored countdown, snapped to one of {@link #CHOICES_MS}. */
  public static int get(@Nullable Context ctx) {
    if (ctx == null) return DEFAULT_MS;
    int v =
        ctx.getSharedPreferences("export_options", Context.MODE_PRIVATE).getInt(KEY, DEFAULT_MS);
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

  /** Label such as "2 s". */
  public static String label(Context ctx, int ms) {
    return ctx.getString(R.string.auto_capture_delay_value, ms / 1000);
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
    new MaterialAlertDialogBuilder(ctx)
        .setTitle(R.string.auto_capture_delay_label)
        .setSingleChoiceItems(
            labels,
            checked,
            (d, which) -> {
              ctx.getSharedPreferences("export_options", Context.MODE_PRIVATE)
                  .edit()
                  .putInt(KEY, CHOICES_MS[which])
                  .apply();
              d.dismiss();
              if (onChanged != null) onChanged.run();
            })
        .setNegativeButton(android.R.string.cancel, null)
        .show();
  }
}
