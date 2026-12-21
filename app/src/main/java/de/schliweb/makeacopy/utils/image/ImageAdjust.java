/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.image;

import android.graphics.Bitmap;
import androidx.annotation.NonNull;

/**
 * Escanea: brightness, contrast, automatic levels, vivid colour and sharpening of a page ({@link
 * PageFilter}). Plain Java on ARGB pixels; bitmaps are worked on in strips of rows to keep memory
 * low on full-resolution pages.
 */
public final class ImageAdjust {

  /** Saturation factor of the vivid filter, and the contrast it adds. */
  static final float VIVID_SATURATION = 1.35f;

  static final int VIVID_CONTRAST = 10;

  /** Share of the darkest and of the lightest pixels the automatic levels ignore. */
  static final double AUTO_CLIP = 0.005;

  /** Below this tone range the automatic levels leave the page alone (blank or flat pages). */
  static final int AUTO_MIN_RANGE = 32;

  private static final int STRIP_ROWS = 256;

  private ImageAdjust() {}

  /**
   * Tone curve for brightness, contrast and the levels {@code lo..hi} (0..255): first the levels
   * are stretched to 0..255, then contrast turns around mid grey, then brightness is added.
   */
  @NonNull
  public static int[] toneCurve(int brightness, int contrast, int lo, int hi) {
    int[] lut = new int[256];
    double range = Math.max(1, hi - lo);
    double f = Math.pow(2.0, contrast / 50.0); // 0.5 .. 2
    double add = brightness * 2.55;
    for (int v = 0; v < 256; v++) {
      double x = (v - lo) * 255.0 / range;
      x = (x - 127.5) * f + 127.5 + add;
      lut[v] = (int) Math.round(Math.max(0, Math.min(255, x)));
    }
    return lut;
  }

  /**
   * Levels for the automatic setting from a luma histogram: the tones below and above which {@link
   * #AUTO_CLIP} of the pixels lie, or {@code {0, 255}} when the range is too small.
   */
  @NonNull
  public static int[] autoLevels(@NonNull long[] histogram) {
    long total = 0;
    for (long c : histogram) total += c;
    if (total == 0) return new int[] {0, 255};
    long clip = (long) Math.floor(total * AUTO_CLIP);
    int lo = 0;
    long acc = 0;
    for (int v = 0; v < 256; v++) {
      acc += histogram[v];
      if (acc > clip) {
        lo = v;
        break;
      }
    }
    int hi = 255;
    acc = 0;
    for (int v = 255; v >= 0; v--) {
      acc += histogram[v];
      if (acc > clip) {
        hi = v;
        break;
      }
    }
    if (hi - lo < AUTO_MIN_RANGE) return new int[] {0, 255};
    return new int[] {lo, hi};
  }

  /** Luma (0..255) of an ARGB colour, Rec. 601 weights. */
  public static int luma(int c) {
    return (((c >> 16) & 0xFF) * 299 + ((c >> 8) & 0xFF) * 587 + (c & 0xFF) * 114) / 1000;
  }

  /** Applies the tone curve to each channel and, with {@code saturation != 1}, the saturation. */
  static void tone(@NonNull int[] px, int from, int to, @NonNull int[] lut, float saturation) {
    for (int i = from; i < to; i++) {
      int c = px[i];
      int a = c & 0xFF000000;
      int r = lut[(c >> 16) & 0xFF];
      int g = lut[(c >> 8) & 0xFF];
      int b = lut[c & 0xFF];
      if (saturation != 1f) {
        float l = (r * 299 + g * 587 + b * 114) / 1000f;
        r = clamp255(Math.round(l + (r - l) * saturation));
        g = clamp255(Math.round(l + (g - l) * saturation));
        b = clamp255(Math.round(l + (b - l) * saturation));
      }
      px[i] = a | (r << 16) | (g << 8) | b;
    }
  }

  private static int clamp255(int v) {
    return v < 0 ? 0 : (v > 255 ? 255 : v);
  }

  /**
   * Unsharp mask with a 3×3 box blur on rows {@code y0..y1} of {@code src} (width {@code w}, {@code
   * rows} rows), written to {@code dst}. Edge pixels use their nearest neighbours.
   *
   * @param amount 0 (none) .. 1.5 (strong)
   */
  static void sharpen(
      @NonNull int[] src, @NonNull int[] dst, int w, int rows, int y0, int y1, float amount) {
    for (int y = y0; y < y1; y++) {
      int rm = Math.max(0, y - 1) * w;
      int r0 = y * w;
      int rp = Math.min(rows - 1, y + 1) * w;
      for (int x = 0; x < w; x++) {
        int xm = x > 0 ? x - 1 : 0;
        int xp = x < w - 1 ? x + 1 : w - 1;
        int sr = 0;
        int sg = 0;
        int sb = 0;
        for (int k = 0; k < 9; k++) {
          int row = k < 3 ? rm : (k < 6 ? r0 : rp);
          int col = (k % 3 == 0) ? xm : (k % 3 == 1 ? x : xp);
          int c = src[row + col];
          sr += (c >> 16) & 0xFF;
          sg += (c >> 8) & 0xFF;
          sb += c & 0xFF;
        }
        int c = src[r0 + x];
        int r = (c >> 16) & 0xFF;
        int g = (c >> 8) & 0xFF;
        int b = c & 0xFF;
        r = clamp255(Math.round(r + amount * (r - sr / 9f)));
        g = clamp255(Math.round(g + amount * (g - sg / 9f)));
        b = clamp255(Math.round(b + amount * (b - sb / 9f)));
        dst[r0 + x] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
      }
    }
  }

  /** Applies {@code f}'s adjustments to {@code px} (width {@code w}, height {@code h}) in place. */
  public static void apply(@NonNull int[] px, int w, int h, @NonNull PageFilter f) {
    if (!f.hasAdjustments()) return;
    int[] lut = curveFor(f, histogramOf(px, f));
    tone(px, 0, w * h, lut, f.kind() == PageFilter.Kind.VIVID ? VIVID_SATURATION : 1f);
    if (f.sharpness() > 0) {
      int[] out = new int[px.length];
      sharpen(px, out, w, h, 0, h, sharpAmount(f));
      System.arraycopy(out, 0, px, 0, px.length);
    }
  }

  private static float sharpAmount(PageFilter f) {
    return f.sharpness() / 100f * 1.5f;
  }

  private static long[] histogramOf(int[] px, PageFilter f) {
    if (!f.auto()) return null;
    long[] hist = new long[256];
    int step = px.length > 400_000 ? 4 : 1;
    for (int i = 0; i < px.length; i += step) hist[luma(px[i])]++;
    return hist;
  }

  private static int[] curveFor(PageFilter f, long[] hist) {
    int[] lv = hist != null ? autoLevels(hist) : new int[] {0, 255};
    int contrast = f.contrast() + (f.kind() == PageFilter.Kind.VIVID ? VIVID_CONTRAST : 0);
    return toneCurve(f.brightness(), Math.max(-50, Math.min(50, contrast)), lv[0], lv[1]);
  }

  /**
   * A new bitmap with {@code f}'s adjustments; {@code src} is never changed. Returns {@code src}
   * itself when there is nothing to adjust.
   */
  @NonNull
  public static Bitmap apply(@NonNull Bitmap src, @NonNull PageFilter f) {
    if (!f.hasAdjustments()) return src;
    final int w = src.getWidth();
    final int h = src.getHeight();
    Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    long[] hist = null;
    if (f.auto()) {
      hist = new long[256];
      int[] row = new int[w];
      int stepY = h > 1000 ? 2 : 1;
      for (int y = 0; y < h; y += stepY) {
        src.getPixels(row, 0, w, 0, y, w, 1);
        for (int x = 0; x < w; x += stepY) hist[luma(row[x])]++;
      }
    }
    int[] lut = curveFor(f, hist);
    float sat = f.kind() == PageFilter.Kind.VIVID ? VIVID_SATURATION : 1f;
    boolean sharp = f.sharpness() > 0;
    float amount = sharpAmount(f);
    // Strips with one row of context above and below for the sharpening
    int[] buf = new int[w * (STRIP_ROWS + 2)];
    int[] dst = sharp ? new int[w * (STRIP_ROWS + 2)] : null;
    for (int y = 0; y < h; y += STRIP_ROWS) {
      int y1 = Math.min(h, y + STRIP_ROWS);
      int top = sharp ? Math.max(0, y - 1) : y;
      int bottom = sharp ? Math.min(h, y1 + 1) : y1;
      int rows = bottom - top;
      src.getPixels(buf, 0, w, 0, top, w, rows);
      tone(buf, 0, w * rows, lut, sat);
      if (sharp) {
        sharpen(buf, dst, w, rows, y - top, y - top + (y1 - y), amount);
        out.setPixels(dst, (y - top) * w, w, 0, y, w, y1 - y);
      } else {
        out.setPixels(buf, 0, w, 0, y, w, y1 - y);
      }
    }
    return out;
  }
}
