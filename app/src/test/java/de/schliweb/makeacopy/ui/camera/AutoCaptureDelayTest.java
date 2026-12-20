/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.camera;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class AutoCaptureDelayTest {

  @Test
  public void snap_keepsOfferedValues() {
    for (int c : AutoCaptureDelay.choicesMs()) assertEquals(c, AutoCaptureDelay.snap(c));
  }

  @Test
  public void snap_mapsOtherValuesToTheClosest() {
    assertEquals(0, AutoCaptureDelay.snap(-200));
    assertEquals(1500, AutoCaptureDelay.snap(1600));
    assertEquals(3000, AutoCaptureDelay.snap(60000));
  }

  @Test
  public void formatSeconds_halfSteps() {
    java.util.Locale prev = java.util.Locale.getDefault();
    try {
      java.util.Locale.setDefault(java.util.Locale.US);
      assertEquals("0", AutoCaptureDelay.formatSeconds(0));
      assertEquals("1.5", AutoCaptureDelay.formatSeconds(1500));
      assertEquals("3", AutoCaptureDelay.formatSeconds(3000));
    } finally {
      java.util.Locale.setDefault(prev);
    }
  }

  @Test
  public void defaultIsTwoSeconds() {
    assertEquals(2000, AutoCaptureDelay.DEFAULT_MS);
  }
}
