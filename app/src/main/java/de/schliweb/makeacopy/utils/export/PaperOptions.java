/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.export;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import de.schliweb.makeacopy.settings.SettingsCatalog;
import java.util.Locale;

/**
 * Escanea: the PDF paper options beyond the page format: one image per page or several, and the
 * size of the custom paper format.
 */
public final class PaperOptions {

  /** {@code true}: several images per sheet, one under the other. */
  static final String KEY_MANY_PER_PAGE = "escanea_many_images_per_page";

  /** Custom paper size {@code "width;height"} in millimetres. */
  static final String KEY_CUSTOM_PAPER_MM = "escanea_custom_paper_mm";

  private PaperOptions() {}

  private static SharedPreferences prefs(@NonNull Context ctx) {
    return ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE);
  }

  public static boolean isManyPerPage(@NonNull Context ctx) {
    return prefs(ctx).getBoolean(KEY_MANY_PER_PAGE, false);
  }

  public static void setManyPerPage(@NonNull Context ctx, boolean many) {
    prefs(ctx).edit().putBoolean(KEY_MANY_PER_PAGE, many).apply();
  }

  /** The saved custom paper size {@code {width, height}} mm, A4 when none is saved. */
  @NonNull
  public static double[] customPaperMm(@NonNull Context ctx) {
    double[] mm = decode(prefs(ctx).getString(KEY_CUSTOM_PAPER_MM, null));
    return mm != null ? mm : new double[] {210, 297};
  }

  /** Saves the custom paper size; returns {@code false} when it is out of range. */
  public static boolean setCustomPaperMm(@NonNull Context ctx, double widthMm, double heightMm) {
    if (!PageFormat.isValidCustomMm(widthMm) || !PageFormat.isValidCustomMm(heightMm)) {
      return false;
    }
    prefs(ctx)
        .edit()
        .putString(KEY_CUSTOM_PAPER_MM, String.format(Locale.ROOT, "%.1f;%.1f", widthMm, heightMm))
        .apply();
    PageFormat.setCustomSizeMm(widthMm, heightMm);
    return true;
  }

  /** Makes {@link PageFormat#CUSTOM} stand for the saved size; call before an export. */
  public static void applyCustomPaper(@NonNull Context ctx) {
    double[] mm = customPaperMm(ctx);
    PageFormat.setCustomSizeMm(mm[0], mm[1]);
  }

  @Nullable
  static double[] decode(@Nullable String v) {
    if (v == null) return null;
    String[] p = v.split(";", -1);
    if (p.length != 2) return null;
    try {
      double w = Double.parseDouble(p[0]);
      double h = Double.parseDouble(p[1]);
      return PageFormat.isValidCustomMm(w) && PageFormat.isValidCustomMm(h)
          ? new double[] {w, h}
          : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }
}
