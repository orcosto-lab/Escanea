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

  /** Turns a stored point (x, y) clockwise by deg, as the upright image shows it. */
  private static int[] upright(int w, int h, int deg, int x, int y) {
    switch (deg) {
      case 90:
        return new int[] {h - 1 - y, x};
      case 180:
        return new int[] {w - 1 - x, h - 1 - y};
      case 270:
        return new int[] {y, w - 1 - x};
      default:
        return new int[] {x, y};
    }
  }

  @Test
  public void sourceRect_matchesTheUprightRectangle() {
    int w = 40;
    int h = 30;
    for (int deg : new int[] {0, 90, 180, 270}) {
      int uw = (deg % 180 == 0) ? w : h;
      int uh = (deg % 180 == 0) ? h : w;
      int ux0 = 3, uy0 = 5, ux1 = uw / 2, uy1 = uh - 2;
      int[] r = BookSplit.sourceRect(w, h, deg, ux0, uy0, ux1, uy1);
      int inside = 0;
      for (int y = 0; y < h; y++) {
        for (int x = 0; x < w; x++) {
          boolean inSrc = x >= r[0] && x < r[2] && y >= r[1] && y < r[3];
          int[] u = upright(w, h, deg, x, y);
          boolean inUp = u[0] >= ux0 && u[0] < ux1 && u[1] >= uy0 && u[1] < uy1;
          assertEquals("deg " + deg + " at " + x + "," + y, inUp, inSrc);
          if (inSrc) inside++;
        }
      }
      assertEquals((long) (ux1 - ux0) * (uy1 - uy0), (long) inside);
    }
  }
}
