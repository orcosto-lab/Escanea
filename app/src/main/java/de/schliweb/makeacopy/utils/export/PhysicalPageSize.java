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
import java.util.Locale;

/**
 * Escanea: real paper size of a page, so the PDF prints at 100 % in that size.
 *
 * <p>The size comes from the size preset active when the page joined the document and is kept per
 * page id in a small runtime file. The orientation follows the image: a landscape image gets a
 * landscape page.
 */
public final class PhysicalPageSize {

  /** Runtime file: page id → "short,long" in millimetres. Not a user setting. */
  private static final String STORE_FILE = "escanea_page_sizes";

  private static final float MM_TO_PT = 72f / 25.4f;

  private PhysicalPageSize() {}

  /**
   * Page size in PDF points for a physical size {@code {a, b}} mm, turned to match the image's
   * orientation.
   */
  @NonNull
  public static float[] pageSizePt(@NonNull double[] mm, int imageWidth, int imageHeight) {
    double s = Math.min(mm[0], mm[1]);
    double l = Math.max(mm[0], mm[1]);
    boolean landscape = imageWidth > imageHeight;
    double w = landscape ? l : s;
    double h = landscape ? s : l;
    return new float[] {(float) (w * MM_TO_PT), (float) (h * MM_TO_PT)};
  }

  /** True when {@code mm} holds two positive sizes. */
  public static boolean isValid(@Nullable double[] mm) {
    return mm != null && mm.length == 2 && mm[0] > 0 && mm[1] > 0;
  }

  @Nullable
  static double[] decode(@Nullable String v) {
    if (v == null) return null;
    String[] p = v.split(",", -1);
    if (p.length != 2) return null;
    try {
      double[] mm = {Double.parseDouble(p[0]), Double.parseDouble(p[1])};
      return isValid(mm) ? mm : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  @NonNull
  static String encode(@NonNull double[] mm) {
    return String.format(Locale.ROOT, "%.2f,%.2f", mm[0], mm[1]);
  }

  private static SharedPreferences store(@NonNull Context ctx) {
    return ctx.getApplicationContext().getSharedPreferences(STORE_FILE, Context.MODE_PRIVATE);
  }

  /** Records the page's physical size; {@code null} removes it (the page fits its image). */
  public static void put(@NonNull Context ctx, @Nullable String pageId, @Nullable double[] mm) {
    if (pageId == null) return;
    SharedPreferences.Editor e = store(ctx).edit();
    if (isValid(mm)) e.putString(pageId, encode(mm));
    else e.remove(pageId);
    e.apply();
  }

  /** The page's physical size in millimetres, or {@code null}. */
  @Nullable
  public static double[] get(@NonNull Context ctx, @Nullable String pageId) {
    if (pageId == null) return null;
    return decode(store(ctx).getString(pageId, null));
  }

  /**
   * Forgets every page not in {@code keep}, so the store does not grow with each scan. Call it off
   * the main thread.
   */
  public static void retainOnly(@NonNull Context ctx, @NonNull java.util.Set<String> keep) {
    SharedPreferences s = store(ctx);
    SharedPreferences.Editor e = s.edit();
    boolean changed = false;
    for (String id : s.getAll().keySet()) {
      if (!keep.contains(id)) {
        e.remove(id);
        changed = true;
      }
    }
    if (changed) e.apply();
  }
}
