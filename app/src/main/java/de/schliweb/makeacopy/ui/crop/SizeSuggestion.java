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

import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Escanea: sizes whose proportion matches a cropped page, for the "suggested size" screen shown
 * after a crop with the size on automatic. A photo gives the proportion, never the real size, so
 * A3, A4, A5 and the passport page (all about 1.41) cannot be told apart: they are offered as one
 * block in a fixed order, A4 first as the most used.
 */
public final class SizeSuggestion {

  /** Largest difference of long/short proportion that still counts as a match. */
  public static final double TOLERANCE = 0.05;

  /** Same proportion, offered together and always in this order. */
  static final List<String> A_GROUP =
      List.of(SizePreset.ID_A4, SizePreset.ID_A3, SizePreset.ID_A5, SizePreset.ID_PASSPORT);

  /** Never suggested: no size, or too rare (A2 and A1 stay under "Other"). */
  private static final Set<String> NOT_SUGGESTED =
      Set.of(SizePreset.ID_AUTO, SizePreset.ID_ORIGINAL, SizePreset.ID_A2, SizePreset.ID_A1);

  private SizeSuggestion() {}

  /** Long edge over short edge of a {@code width x height} image, or 0 when empty. */
  public static double ratioOf(int width, int height) {
    if (width <= 0 || height <= 0) return 0;
    return (double) Math.max(width, height) / Math.min(width, height);
  }

  /**
   * The candidates whose proportion is within {@link #TOLERANCE} of {@code ratio}, closest first;
   * the A block takes the place of its closest member.
   */
  @NonNull
  public static List<SizePreset> suggest(double ratio, @NonNull List<SizePreset> candidates) {
    List<SizePreset> singles = new ArrayList<>();
    List<SizePreset> aBlock = new ArrayList<>();
    double aBest = Double.MAX_VALUE;
    if (ratio > 0) {
      for (SizePreset p : candidates) {
        if (NOT_SUGGESTED.contains(p.id()) || p.ratio() <= 0) continue;
        double d = Math.abs(p.ratio() - ratio);
        if (d > TOLERANCE) continue;
        if (A_GROUP.contains(p.id())) {
          aBlock.add(p);
          aBest = Math.min(aBest, d);
        } else {
          singles.add(p);
        }
      }
    }
    aBlock.sort(Comparator.comparingInt(p -> A_GROUP.indexOf(p.id())));
    // Stable sort: equally close sizes keep the candidates' order
    singles.sort(Comparator.comparingDouble(p -> Math.abs(p.ratio() - ratio)));
    List<SizePreset> out = new ArrayList<>(singles.size() + aBlock.size());
    boolean aPlaced = aBlock.isEmpty();
    for (SizePreset p : singles) {
      if (!aPlaced && aBest <= Math.abs(p.ratio() - ratio)) {
        out.addAll(aBlock);
        aPlaced = true;
      }
      out.add(p);
    }
    if (!aPlaced) out.addAll(aBlock);
    return out;
  }

  /**
   * Target pixel size for giving a {@code width x height} image the exact proportion of {@code
   * preset}: the long edge is kept, the short one follows, and the orientation stays.
   *
   * @return {@code {width, height}}
   */
  @NonNull
  public static int[] exactSize(int width, int height, @NonNull SizePreset preset) {
    double r = preset.ratio();
    if (r <= 0 || width <= 0 || height <= 0) return new int[] {width, height};
    if (width >= height) {
      return new int[] {width, Math.max(1, (int) Math.round(width / r))};
    }
    return new int[] {Math.max(1, (int) Math.round(height / r)), height};
  }
}
