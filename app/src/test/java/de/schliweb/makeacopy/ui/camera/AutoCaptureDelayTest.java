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
    for (int c : AutoCaptureDelay.CHOICES_MS) assertEquals(c, AutoCaptureDelay.snap(c));
  }

  @Test
  public void snap_mapsOtherValuesToTheClosest() {
    assertEquals(1000, AutoCaptureDelay.snap(0));
    assertEquals(2000, AutoCaptureDelay.snap(1600));
    assertEquals(5000, AutoCaptureDelay.snap(60000));
  }

  @Test
  public void defaultIsTwoSeconds() {
    assertEquals(2000, AutoCaptureDelay.DEFAULT_MS);
  }
}
