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

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BookSplitTest {

  private static int[] page(int w, int h, int gutterX, int gutterHalfWidth, int dark) {
    int[] px = new int[w * h];
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        int v = 230;
        int d = Math.abs(x - gutterX);
        if (d <= gutterHalfWidth) v = 230 - dark * (gutterHalfWidth - d) / gutterHalfWidth;
        // some "text" noise
        if ((x * 7 + y * 13) % 29 == 0) v = 40;
        px[y * w + x] = v;
      }
    }
    return px;
  }

  @Test
  public void findsShadowedGutterOffCentre() {
    int[] px = page(320, 220, 176, 6, 120); // fold at 55 %
    assertEquals(176.5 / 320, BookSplit.findGutter(px, 320, 220), 0.01);
  }

  @Test
  public void plainPageCutsInTheMiddle() {
    int[] px = page(320, 220, 0, 1, 0);
    assertEquals(0.5, BookSplit.findGutter(px, 320, 220), 1e-9);
  }

  @Test
  public void gutterOutsideTheSearchBandIsIgnored() {
    int[] px = page(320, 220, 40, 6, 150); // dark band at 12 %: not a fold
    assertEquals(0.5, BookSplit.findGutter(px, 320, 220), 1e-9);
  }

  @Test
  public void spreadOfTwoA5IsLandscapeA4Ratio() {
    double a = 1.0 / Math.sqrt(2.0);
    assertEquals(a, BookSplit.spreadRatio(a), 1e-9);
  }

  @Test
  public void spreadOfTwoIdCardsIsWide() {
    double r = 53.98 / 85.6;
    assertEquals(85.6 / (2 * 53.98), BookSplit.spreadRatio(r), 1e-9);
  }

  @Test
  public void cutColumnStaysInside() {
    assertEquals(160, BookSplit.cutColumn(0.5, 320));
    assertEquals(64, BookSplit.cutColumn(0.0, 320)); // clamped to 0.2
    assertEquals(1, BookSplit.cutColumn(0.2, 4));
  }

  @Test
  public void findsHorizontalFold() {
    int w = 220;
    int h = 320;
    int[] px = new int[w * h];
    for (int y = 0; y < h; y++) {
      int d = Math.abs(y - 150);
      int v = d <= 6 ? 230 - 120 * (6 - d) / 6 : 230;
      for (int x = 0; x < w; x++) px[y * w + x] = v;
    }
    assertEquals(150.5 / 320, BookSplit.findHorizontalGutter(px, w, h), 0.01);
  }
}
