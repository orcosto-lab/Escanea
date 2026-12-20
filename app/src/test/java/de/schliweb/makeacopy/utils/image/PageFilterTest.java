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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PageFilterTest {

  @Test
  public void encodeDecodeRoundTrips() {
    PageFilter f = new PageFilter(PageFilter.Kind.VIVID, 10, -5, 30, true);
    assertEquals(f, PageFilter.decode(f.encode()));
    assertEquals("VIVID;10;-5;30;1", f.encode());
  }

  @Test
  public void decodeRejectsGarbage() {
    assertNull(PageFilter.decode(null));
    assertNull(PageFilter.decode("NOPE;0;0;0;0"));
    assertNull(PageFilter.decode("GRAY;x;0;0;0"));
    assertNull(PageFilter.decode("GRAY;0;0"));
  }

  @Test
  public void valuesAreClamped() {
    PageFilter f = new PageFilter(PageFilter.Kind.GRAY, 99, -99, 300, false);
    assertEquals(50, f.brightness());
    assertEquals(-50, f.contrast());
    assertEquals(100, f.sharpness());
  }

  @Test
  public void identityAndAdjustments() {
    assertTrue(PageFilter.NONE.isIdentity());
    assertFalse(PageFilter.NONE.withKind(PageFilter.Kind.GRAY).isIdentity());
    assertFalse(PageFilter.NONE.withKind(PageFilter.Kind.GRAY).hasAdjustments());
    assertTrue(PageFilter.NONE.withKind(PageFilter.Kind.VIVID).hasAdjustments());
    assertTrue(PageFilter.NONE.withAdjustments(0, 0, 0, true).hasAdjustments());
  }

  @Test
  public void kindsMapToTheExportPipeline() {
    assertTrue(PageFilter.NONE.withKind(PageFilter.Kind.BW).toBw());
    assertTrue(PageFilter.NONE.withKind(PageFilter.Kind.GRAY).toGray());
    assertEquals(
        DocumentCleanupMode.ENHANCED,
        PageFilter.NONE.withKind(PageFilter.Kind.ENHANCED).cleanupMode());
    assertEquals(DocumentCleanupMode.ORIGINAL, PageFilter.NONE.cleanupMode());
  }

  @Test
  public void neutralCurveIsIdentity() {
    int[] lut = ImageAdjust.toneCurve(0, 0, 0, 255);
    for (int v = 0; v < 256; v++) assertEquals(v, lut[v]);
  }

  @Test
  public void brightnessAndContrast() {
    int[] bright = ImageAdjust.toneCurve(20, 0, 0, 255);
    assertEquals(51, bright[0]);
    assertEquals(255, bright[250]);
    int[] contrast = ImageAdjust.toneCurve(0, 50, 0, 255);
    assertTrue(contrast[64] < 64);
    assertTrue(contrast[192] > 192);
  }

  @Test
  public void autoLevelsStretchANarrowRange() {
    long[] h = new long[256];
    for (int v = 60; v <= 200; v++) h[v] = 100;
    assertArrayEquals(new int[] {60, 200}, ImageAdjust.autoLevels(h));
    long[] flat = new long[256];
    flat[128] = 1000;
    assertArrayEquals(new int[] {0, 255}, ImageAdjust.autoLevels(flat));
  }

  @Test
  public void sharpenLeavesAFlatImageAlone() {
    int[] px = new int[16 * 16];
    java.util.Arrays.fill(px, 0xFF808080);
    ImageAdjust.apply(px, 16, 16, PageFilter.NONE.withAdjustments(0, 0, 100, false));
    for (int p : px) assertEquals(0xFF808080, p);
  }

  @Test
  public void sharpenRaisesEdgeContrast() {
    int w = 8;
    int[] px = new int[w * w];
    for (int y = 0; y < w; y++) {
      for (int x = 0; x < w; x++) px[y * w + x] = x < 4 ? 0xFF404040 : 0xFFC0C0C0;
    }
    ImageAdjust.apply(px, w, w, PageFilter.NONE.withAdjustments(0, 0, 100, false));
    assertTrue((px[3 * w + 3] & 0xFF) < 0x40);
    assertTrue((px[3 * w + 4] & 0xFF) > 0xC0);
  }

  @Test
  public void vividBoostsSaturation() {
    int[] px = {0xFFC08040};
    ImageAdjust.apply(px, 1, 1, PageFilter.NONE.withKind(PageFilter.Kind.VIVID));
    int r = (px[0] >> 16) & 0xFF;
    int b = px[0] & 0xFF;
    assertTrue(r - b > 0xC0 - 0x40);
  }
}
