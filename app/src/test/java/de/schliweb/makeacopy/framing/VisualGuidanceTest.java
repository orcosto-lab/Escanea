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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class VisualGuidanceTest {

  @Test
  public void noState_showsNothing() {
    assertNull(VisualGuidance.of(null, GuidanceHint.MOVE_LEFT));
  }

  @Test
  public void noDocument_isNeutral() {
    VisualGuidance.Display d = VisualGuidance.of(A11yStateMachine.State.NO_DOC, null);
    assertEquals(GuidanceHint.NO_DOCUMENT_DETECTED, d.hint());
    assertEquals(VisualGuidance.Tone.NEUTRAL, d.tone());
  }

  @Test
  public void noDocument_keepsOrientationTip() {
    VisualGuidance.Display d =
        VisualGuidance.of(
            A11yStateMachine.State.NO_DOC, GuidanceHint.ORIENTATION_LANDSCAPE_TIP);
    assertEquals(GuidanceHint.ORIENTATION_LANDSCAPE_TIP, d.hint());
  }

  @Test
  public void noDocument_butTooFar_asksToComeCloser() {
    VisualGuidance.Display d =
        VisualGuidance.of(A11yStateMachine.State.NO_DOC, GuidanceHint.TOO_FAR);
    assertEquals(GuidanceHint.TOO_FAR, d.hint());
    assertEquals(VisualGuidance.Tone.ADJUST, d.tone());
  }

  @Test
  public void ready_isGreen() {
    VisualGuidance.Display d =
        VisualGuidance.of(A11yStateMachine.State.READY, GuidanceHint.MOVE_LEFT);
    assertEquals(GuidanceHint.READY_ENTER, d.hint());
    assertEquals(VisualGuidance.Tone.READY, d.tone());
  }

  @Test
  public void aligning_showsCorrection() {
    VisualGuidance.Display d =
        VisualGuidance.of(A11yStateMachine.State.DOC_ALIGNING, GuidanceHint.TILT_FORWARD);
    assertEquals(GuidanceHint.TILT_FORWARD, d.hint());
    assertEquals(VisualGuidance.Tone.ADJUST, d.tone());
  }

  @Test
  public void aligning_withoutCorrection_asksToHoldStill() {
    assertEquals(
        GuidanceHint.HOLD_STILL,
        VisualGuidance.of(A11yStateMachine.State.DOC_ALIGNING, GuidanceHint.OK).hint());
    assertEquals(
        GuidanceHint.HOLD_STILL,
        VisualGuidance.of(A11yStateMachine.State.DOC_UNSTABLE, null).hint());
  }

  @Test
  public void prefix_arrowsForMoves() {
    assertEquals("\u2190 ", VisualGuidance.prefix(GuidanceHint.MOVE_LEFT));
    assertEquals("\u2713 ", VisualGuidance.prefix(GuidanceHint.READY_ENTER));
    assertEquals("", VisualGuidance.prefix(GuidanceHint.TILT_BACK));
    assertEquals("", VisualGuidance.prefix(null));
  }
}
