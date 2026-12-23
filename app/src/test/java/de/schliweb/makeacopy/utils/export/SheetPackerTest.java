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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SheetPackerTest {

  private static final float A4_W = 210f / 25.4f * 72f;
  private static final float A4_H = 297f / 25.4f * 72f;
  private static final float MM = 72f / 25.4f;
  private static final double[] ID_CARD = {53.98, 85.6};

  @Test
  public void idCardsAreDrawnAtRealSizeAndCentred() {
    SheetPacker p = new SheetPacker(A4_W, A4_H);
    SheetPacker.Placement front = p.next(1586, 1000, ID_CARD);
    SheetPacker.Placement back = p.next(1586, 1000, ID_CARD);
    assertFalse(front.newSheet());
    assertFalse(back.newSheet());
    assertEquals(85.6f * MM, front.width(), 0.5f);
    assertEquals(54f * MM, front.height(), 0.5f);
    assertEquals((A4_W - front.width()) / 2f, front.x(), 0.01f);
    // From the top, the second one under the first with the gap between them
    assertEquals(A4_H - SheetPacker.MARGIN_PT - front.height(), front.y(), 0.01f);
    assertEquals(front.y() - SheetPacker.GAP_PT - back.height(), back.y(), 0.01f);
  }

  @Test
  public void imagesWithoutSizeTakeAtMostHalfASheet() {
    SheetPacker p = new SheetPacker(A4_W, A4_H);
    SheetPacker.Placement a = p.next(2480, 3508, null); // a portrait A4 photo
    SheetPacker.Placement b = p.next(2480, 3508, null);
    SheetPacker.Placement c = p.next(2480, 3508, null);
    float half = (A4_H - 2 * SheetPacker.MARGIN_PT - SheetPacker.GAP_PT) / 2f;
    assertEquals(half, a.height(), 0.01f);
    assertFalse(b.newSheet());
    assertTrue(c.newSheet());
    assertEquals(a.y(), c.y(), 0.01f);
  }

  @Test
  public void wideImageWithoutSizeFillsTheWidth() {
    SheetPacker p = new SheetPacker(A4_W, A4_H);
    SheetPacker.Placement a = p.next(3000, 1000, null);
    assertEquals(A4_W - 2 * SheetPacker.MARGIN_PT, a.width(), 0.01f);
    assertEquals(a.width() / 3f, a.height(), 0.01f);
  }

  @Test
  public void realSizeLargerThanTheSheetIsShrunk() {
    SheetPacker p = new SheetPacker(A4_W, A4_H);
    SheetPacker.Placement a = p.next(2970, 4200, new double[] {297, 420}); // A3 on A4
    assertTrue(a.width() <= A4_W - 2 * SheetPacker.MARGIN_PT + 0.01f);
    assertTrue(a.height() <= A4_H - 2 * SheetPacker.MARGIN_PT + 0.01f);
    assertEquals(2970f / 4200f, a.width() / a.height(), 0.001f);
  }
}
