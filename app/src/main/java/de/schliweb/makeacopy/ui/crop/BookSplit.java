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
import androidx.annotation.NonNull;
import de.schliweb.makeacopy.settings.SettingsCatalog;

/**
 * Escanea: book mode. A cropped double-page spread is cut at the gutter into a left and a right
 * page, saved as two pages of the same document.
 */
public final class BookSplit {

  /** Preference in {@code export_options}; off by default. */
  public static final String KEY_BOOK_SPLIT = "escanea_book_split";

  /** The cut line stays within this band around the middle. */
  public static final double MIN_FRACTION = 0.2;

  public static final double MAX_FRACTION = 0.8;

  /** The gutter search looks this far either side of the middle. */
  static final double SEARCH_HALF_WIDTH = 0.15;

  /** A valley must be at least this much darker (0..255) than its surroundings to count. */
  static final double MIN_VALLEY_CONTRAST = 6.0;

  private BookSplit() {}

  public static boolean isEnabled(@NonNull Context ctx) {
    return ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
        .getBoolean(KEY_BOOK_SPLIT, false);
  }

  /** Preference in {@code export_options}: cut top/bottom instead of left/right. */
  public static final String KEY_BOOK_SPLIT_HORIZONTAL = "escanea_book_split_horizontal";

  public static boolean isHorizontal(@NonNull Context ctx) {
    return ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
        .getBoolean(KEY_BOOK_SPLIT_HORIZONTAL, false);
  }

  public static void setHorizontal(@NonNull Context ctx, boolean horizontal) {
    ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_BOOK_SPLIT_HORIZONTAL, horizontal)
        .apply();
  }

  /**
   * Like {@link #findGutter} for a horizontal cut: the darkest row band near the middle.
   *
   * @return the cut position as a fraction of the height
   */
  public static double findHorizontalGutter(@NonNull int[] luma, int width, int height) {
    if (width < 4 || height < 8 || luma.length < width * height) return 0.5;
    int[] t = new int[width * height];
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) t[x * height + y] = luma[y * width + x];
    }
    // Transposed: rows become columns, so width and height swap on purpose
    return findGutter(t, /* width= */ height, /* height= */ width);
  }

  public static void setEnabled(@NonNull Context ctx, boolean on) {
    ctx.getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_BOOK_SPLIT, on)
        .apply();
  }

  public static double clampFraction(double f) {
    if (Double.isNaN(f)) return 0.5;
    return Math.max(MIN_FRACTION, Math.min(MAX_FRACTION, f));
  }

  /**
   * Short/long ratio of a spread of two pages side by side, each with short/long ratio {@code
   * pageRatio} (pages upright, the spread is laid out landscape when wider than tall).
   */
  public static double spreadRatio(double pageRatio) {
    double w = 2.0 * pageRatio; // two short edges side by side
    double h = 1.0; // the long edge
    return Math.min(w, h) / Math.max(w, h);
  }

  /**
   * Finds the gutter in a spread: the darkest column band (the shadow of the fold) near the middle.
   * Columns are averaged over the central 80 % of the rows and smoothed; a slight bias keeps the
   * cut near the middle. Without a clear valley the middle is returned.
   *
   * @param luma grey values 0..255, row by row
   * @return the cut position as a fraction of the width
   */
  public static double findGutter(@NonNull int[] luma, int width, int height) {
    if (width < 8 || height < 4 || luma.length < width * height) return 0.5;
    int y0 = height / 10;
    int y1 = Math.max(y0 + 1, height - height / 10);
    double[] col = new double[width];
    for (int y = y0; y < y1; y++) {
      int row = y * width;
      for (int x = 0; x < width; x++) col[x] += luma[row + x];
    }
    int rows = y1 - y0;
    for (int x = 0; x < width; x++) col[x] /= rows;

    int r = Math.max(1, width / 100);
    double[] smooth = new double[width];
    for (int x = 0; x < width; x++) {
      double sum = 0;
      int n = 0;
      for (int k = x - r; k <= x + r; k++) {
        if (k < 0 || k >= width) continue;
        sum += col[k];
        n++;
      }
      smooth[x] = sum / n;
    }

    int lo = (int) Math.floor(width * (0.5 - SEARCH_HALF_WIDTH));
    int hi = (int) Math.ceil(width * (0.5 + SEARCH_HALF_WIDTH));
    lo = Math.max(0, lo);
    hi = Math.min(width - 1, hi);
    int best = -1;
    double bestScore = Double.MAX_VALUE;
    double sumBand = 0;
    for (int x = lo; x <= hi; x++) {
      sumBand += smooth[x];
      double dist = Math.abs(x / (double) width - 0.5) / SEARCH_HALF_WIDTH; // 0..1
      double score = smooth[x] + 4.0 * dist;
      if (score < bestScore) {
        bestScore = score;
        best = x;
      }
    }
    if (best < 0) return 0.5;
    double meanBand = sumBand / (hi - lo + 1);
    if (meanBand - smooth[best] < MIN_VALLEY_CONTRAST) return 0.5;
    return clampFraction((best + 0.5) / width);
  }

  /**
   * Cut column for a fraction, kept at least one pixel inside the image.
   *
   * @return x in {@code [1, width - 1]}
   */
  public static int cutColumn(double fraction, int width) {
    int x = (int) Math.round(clampFraction(fraction) * width);
    return Math.max(1, Math.min(width - 1, x));
  }

  /**
   * The rectangle of the stored image ({@code srcW} x {@code srcH}) that shows the rectangle {@code
   * [ux0, ux1) x [uy0, uy1)} of the image turned upright by {@code deg} degrees clockwise (0, 90,
   * 180, 270), as {@code {left, top, right, bottom}}. Lets a half be cut and turned in one step,
   * without an upright copy of the whole spread.
   */
  @NonNull
  public static int[] sourceRect(int srcW, int srcH, int deg, int ux0, int uy0, int ux1, int uy1) {
    switch (((deg % 360) + 360) % 360) {
      case 90:
        return new int[] {uy0, srcH - ux1, uy1, srcH - ux0};
      case 180:
        return new int[] {srcW - ux1, srcH - uy1, srcW - ux0, srcH - uy0};
      case 270:
        return new int[] {srcW - uy1, ux0, srcW - uy0, ux1};
      default:
        return new int[] {ux0, uy0, ux1, uy1};
    }
  }
}
