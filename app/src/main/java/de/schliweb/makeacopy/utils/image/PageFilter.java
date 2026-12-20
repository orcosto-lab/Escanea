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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Locale;

/**
 * Escanea: the filter and adjustments of one page. The photo itself is never changed; the export
 * and the preview apply this on the fly.
 *
 * @param kind the base filter
 * @param brightness -50..50 (0: unchanged)
 * @param contrast -50..50 (0: unchanged)
 * @param sharpness 0..100 (0: none)
 * @param auto automatic levels (stretches the darkest and lightest tones to black and white)
 */
public record PageFilter(
    @NonNull Kind kind, int brightness, int contrast, int sharpness, boolean auto) {

  /** Base filters, in the order the filter bar shows them. */
  public enum Kind {
    ORIGINAL,
    /** Shadows removed, paper white: the existing "Enhanced" cleanup. */
    ENHANCED,
    GRAY,
    BW,
    /** Stronger colours and a little contrast, for photos and colour documents. */
    VIVID
  }

  public static final int MIN_ADJUST = -50;
  public static final int MAX_ADJUST = 50;
  public static final int MAX_SHARPNESS = 100;

  public static final PageFilter NONE = new PageFilter(Kind.ORIGINAL, 0, 0, 0, false);

  public PageFilter {
    if (kind == null) kind = Kind.ORIGINAL;
    brightness = clamp(brightness, MIN_ADJUST, MAX_ADJUST);
    contrast = clamp(contrast, MIN_ADJUST, MAX_ADJUST);
    sharpness = clamp(sharpness, 0, MAX_SHARPNESS);
  }

  private static int clamp(int v, int lo, int hi) {
    return Math.max(lo, Math.min(hi, v));
  }

  /** Pixel changes beyond the base cleanup and colour conversion. */
  public boolean hasAdjustments() {
    return brightness != 0 || contrast != 0 || sharpness > 0 || auto || kind == Kind.VIVID;
  }

  /** The page comes out exactly as photographed. */
  public boolean isIdentity() {
    return kind == Kind.ORIGINAL && !hasAdjustments();
  }

  public boolean toGray() {
    return kind == Kind.GRAY;
  }

  public boolean toBw() {
    return kind == Kind.BW;
  }

  @NonNull
  public DocumentCleanupMode cleanupMode() {
    return kind == Kind.ENHANCED ? DocumentCleanupMode.ENHANCED : DocumentCleanupMode.ORIGINAL;
  }

  @NonNull
  public PageFilter withKind(@NonNull Kind k) {
    return new PageFilter(k, brightness, contrast, sharpness, auto);
  }

  @NonNull
  public PageFilter withAdjustments(int b, int c, int s, boolean a) {
    return new PageFilter(kind, b, c, s, a);
  }

  /** {@code KIND;brightness;contrast;sharpness;auto}, e.g. {@code VIVID;10;-5;30;1}. */
  @NonNull
  public String encode() {
    return String.format(
        Locale.ROOT, "%s;%d;%d;%d;%d", kind.name(), brightness, contrast, sharpness, auto ? 1 : 0);
  }

  /** Reverse of {@link #encode()}; {@code null} for anything it cannot read. */
  @Nullable
  public static PageFilter decode(@Nullable String s) {
    if (s == null || s.isEmpty()) return null;
    String[] p = s.split(";", -1);
    if (p.length != 5) return null;
    try {
      return new PageFilter(
          Kind.valueOf(p[0]),
          Integer.parseInt(p[1]),
          Integer.parseInt(p[2]),
          Integer.parseInt(p[3]),
          "1".equals(p[4]));
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
