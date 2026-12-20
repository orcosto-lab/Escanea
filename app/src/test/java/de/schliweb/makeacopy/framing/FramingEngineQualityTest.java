/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.framing;

import android.graphics.PointF;
import org.junit.Assert;
import org.junit.Test;

/** Escanea: the framing quality reaches READY for a well framed document. */
public class FramingEngineQualityTest {

  private static final int W = 1000;
  private static final int H = 800;
  private static final float MODEL_H = 0.70f * H;

  private static PointF pt(float x, float y) {
    PointF p = new PointF();
    p.x = x;
    p.y = y;
    return p;
  }

  private static FramingResult centered(float height) {
    float w = height * 0.75f;
    float cx = W * 0.5f;
    float cy = H * 0.5f;
    PointF[] q = {
      pt(cx - w / 2, cy - height / 2),
      pt(cx + w / 2, cy - height / 2),
      pt(cx + w / 2, cy + height / 2),
      pt(cx - w / 2, cy + height / 2)
    };
    return new FramingEngine().evaluate(new FramingEngine.Input(W, H, q, null, MODEL_H));
  }

  @Test
  public void idealDocument_hasFullQuality() {
    FramingResult r = centered(MODEL_H);
    Assert.assertEquals(GuidanceHint.OK, r.hint);
    Assert.assertEquals(1f, r.quality, 1e-4f);
    Assert.assertTrue(r.quality >= A11yStateMachine.READY_QGEOM_MIN);
  }

  @Test
  public void slightlySmaller_isStillReady() {
    FramingResult r = centered(MODEL_H * 0.95f); // 5 % smaller
    Assert.assertEquals(GuidanceHint.OK, r.hint);
    Assert.assertTrue(r.quality >= A11yStateMachine.READY_QGEOM_MIN);
  }

  @Test
  public void atTheCloserLimit_isAboutHalf() {
    FramingResult r = centered(MODEL_H * 0.85f);
    Assert.assertEquals(0.5f, r.quality, 0.02f);
    Assert.assertTrue(r.quality < A11yStateMachine.READY_QGEOM_MIN);
  }
}
