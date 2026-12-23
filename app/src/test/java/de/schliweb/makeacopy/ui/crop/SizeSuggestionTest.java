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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class SizeSuggestionTest {

  private static List<String> ids(List<SizePreset> list) {
    List<String> out = new ArrayList<>();
    for (SizePreset p : list) out.add(p.id());
    return out;
  }

  @Test
  public void idCardProportionSuggestsTheCardOnly() {
    // 85.6 / 54 = 1.585; Legal (1.647) is just outside the tolerance
    List<SizePreset> s = SizeSuggestion.suggest(1.585, SizePreset.BUILT_IN);
    assertEquals(List.of(SizePreset.ID_ID_CARD), ids(s));
  }

  @Test
  public void aSeriesComesAsOneBlockInFixedOrder() {
    List<SizePreset> s = SizeSuggestion.suggest(1.41, SizePreset.BUILT_IN);
    assertEquals(
        List.of(SizePreset.ID_A4, SizePreset.ID_A3, SizePreset.ID_A5, SizePreset.ID_PASSPORT),
        ids(s));
  }

  @Test
  public void a2AndA1AreNeverSuggested() {
    List<String> s = ids(SizeSuggestion.suggest(1.414, SizePreset.BUILT_IN));
    assertTrue(!s.contains(SizePreset.ID_A2) && !s.contains(SizePreset.ID_A1));
  }

  @Test
  public void closerSizeComesFirst() {
    // 1.62 sits between the card (1.586, 0.034 away) and Legal (1.647, 0.027 away)
    List<SizePreset> s = SizeSuggestion.suggest(1.62, SizePreset.BUILT_IN);
    assertEquals(List.of(SizePreset.ID_LEGAL, SizePreset.ID_ID_CARD), ids(s));
  }

  @Test
  public void aBlockTakesThePlaceOfItsClosestMember() {
    SizePreset custom = SizePreset.custom("Ficha", 100, 145); // 1.45
    List<SizePreset> all = new ArrayList<>(SizePreset.BUILT_IN);
    all.add(custom);
    List<String> s = ids(SizeSuggestion.suggest(1.44, all));
    assertEquals(custom.id(), s.get(0));
    assertEquals(SizePreset.ID_A4, s.get(1));
  }

  @Test
  public void nothingMatchesFarFromEverySize() {
    assertTrue(SizeSuggestion.suggest(1.0, SizePreset.BUILT_IN).isEmpty());
    assertTrue(SizeSuggestion.suggest(0, SizePreset.BUILT_IN).isEmpty());
  }

  @Test
  public void ratioIsLongOverShort() {
    assertEquals(1.5, SizeSuggestion.ratioOf(200, 300), 1e-9);
    assertEquals(1.5, SizeSuggestion.ratioOf(300, 200), 1e-9);
    assertEquals(0, SizeSuggestion.ratioOf(0, 200), 1e-9);
  }

  @Test
  public void exactSizeKeepsLongEdgeAndOrientation() {
    assertArrayEquals(
        new int[] {1000, 631}, SizeSuggestion.exactSize(1000, 640, SizePreset.ID_CARD));
    assertArrayEquals(
        new int[] {631, 1000}, SizeSuggestion.exactSize(640, 1000, SizePreset.ID_CARD));
  }
}
