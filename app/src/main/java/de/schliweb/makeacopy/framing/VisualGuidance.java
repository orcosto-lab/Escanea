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

import androidx.annotation.Nullable;

/**
 * Escanea: turns the state of the {@link A11yStateMachine} into the on-screen framing guidance of
 * the normal camera mode: which hint to show and in which tone. Pure logic, no Android types, so it
 * can be unit tested.
 */
public final class VisualGuidance {

  /** How the hint is shown: neutral (no document), adjust (amber) or ready (green). */
  public enum Tone {
    NEUTRAL,
    ADJUST,
    READY
  }

  /** What to show: a hint and its tone. */
  public record Display(GuidanceHint hint, Tone tone) {}

  private VisualGuidance() {}

  /**
   * Maps the state machine's state and its last stable hint to the guidance on screen.
   *
   * @return the guidance, or {@code null} if nothing should be shown
   */
  @Nullable
  public static Display of(@Nullable A11yStateMachine.State state, @Nullable GuidanceHint stable) {
    if (state == null) return null;
    switch (state) {
      case NO_DOC:
        if (stable == GuidanceHint.TOO_FAR) return new Display(stable, Tone.ADJUST);
        if (stable == GuidanceHint.ORIENTATION_PORTRAIT_TIP
            || stable == GuidanceHint.ORIENTATION_LANDSCAPE_TIP) {
          return new Display(stable, Tone.NEUTRAL);
        }
        return new Display(GuidanceHint.NO_DOCUMENT_DETECTED, Tone.NEUTRAL);
      case READY:
        return new Display(GuidanceHint.READY_ENTER, Tone.READY);
      case DOC_UNSTABLE:
      case DOC_ALIGNING:
      default:
        return new Display(isCorrection(stable) ? stable : GuidanceHint.HOLD_STILL, Tone.ADJUST);
    }
  }

  /** True for hints that ask the user to move, tilt or change the distance. */
  static boolean isCorrection(@Nullable GuidanceHint hint) {
    if (hint == null) return false;
    switch (hint) {
      case MOVE_LEFT:
      case MOVE_RIGHT:
      case MOVE_UP:
      case MOVE_DOWN:
      case MOVE_CLOSER:
      case MOVE_BACK:
      case TOO_FAR:
      case TILT_LEFT:
      case TILT_RIGHT:
      case TILT_FORWARD:
      case TILT_BACK:
        return true;
      default:
        return false;
    }
  }

  /** A short arrow or mark shown before the text, or an empty string. */
  public static String prefix(@Nullable GuidanceHint hint) {
    if (hint == null) return "";
    switch (hint) {
      case MOVE_LEFT:
        return "\u2190 ";
      case MOVE_RIGHT:
        return "\u2192 ";
      case MOVE_UP:
        return "\u2191 ";
      case MOVE_DOWN:
        return "\u2193 ";
      case READY_ENTER:
        return "\u2713 ";
      default:
        return "";
    }
  }
}
