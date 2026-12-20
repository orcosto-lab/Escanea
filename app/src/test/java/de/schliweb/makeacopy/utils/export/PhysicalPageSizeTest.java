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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PhysicalPageSizeTest {

  private static final float PT_PER_MM = 72f / 25.4f;

  @Test
  public void idCardLandscapeImageGetsLandscapePage() {
    float[] pt = PhysicalPageSize.pageSizePt(new double[] {53.98, 85.6}, 1600, 1009);
    assertEquals(85.6f * PT_PER_MM, pt[0], 0.01f);
    assertEquals(53.98f * PT_PER_MM, pt[1], 0.01f);
  }

  @Test
  public void portraitImageGetsPortraitPage() {
    float[] pt = PhysicalPageSize.pageSizePt(new double[] {297, 210}, 2480, 3508);
    assertEquals(210f * PT_PER_MM, pt[0], 0.01f);
    assertEquals(297f * PT_PER_MM, pt[1], 0.01f);
  }

  @Test
  public void encodeDecodeRoundTrips() {
    double[] mm = PhysicalPageSize.decode(PhysicalPageSize.encode(new double[] {88, 125}));
    assertArrayEquals(new double[] {88, 125}, mm, 1e-9);
  }

  @Test
  public void decodeRejectsGarbage() {
    assertNull(PhysicalPageSize.decode(null));
    assertNull(PhysicalPageSize.decode("1,2,3"));
    assertNull(PhysicalPageSize.decode("a,b"));
    assertNull(PhysicalPageSize.decode("0,10"));
  }

  @Test
  public void validity() {
    assertTrue(PhysicalPageSize.isValid(new double[] {1, 2}));
    assertFalse(PhysicalPageSize.isValid(null));
    assertFalse(PhysicalPageSize.isValid(new double[] {1}));
  }
}
