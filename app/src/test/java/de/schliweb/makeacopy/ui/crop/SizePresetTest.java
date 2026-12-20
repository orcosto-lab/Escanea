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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class SizePresetTest {

  @Test
  public void idCardAndPassportHaveIsoSizes() {
    assertArrayEquals(new double[] {53.98, 85.6}, SizePreset.ID_CARD.physicalMm(), 1e-9);
    assertArrayEquals(new double[] {88, 125}, SizePreset.PASSPORT.physicalMm(), 1e-9);
    assertEquals(CropAspectRatio.CUSTOM, SizePreset.ID_CARD.aspect());
  }

  @Test
  public void autoAndOriginalHaveNoPhysicalSize() {
    assertNull(SizePreset.AUTO.physicalMm());
    assertNull(SizePreset.ORIGINAL.physicalMm());
  }

  @Test
  public void builtInIdsAreUnique() {
    for (SizePreset p : SizePreset.BUILT_IN) {
      assertEquals(p, SizePreset.builtInById(p.id()));
    }
  }

  @Test
  public void customSwapsToShortThenLong() {
    SizePreset p = SizePreset.custom("Ticket", 200, 80);
    assertNotNull(p);
    assertEquals("custom:Ticket", p.id());
    assertArrayEquals(new double[] {80, 200}, p.physicalMm(), 1e-9);
    assertTrue(p.isCustom());
  }

  @Test
  public void customRejectsBadInput() {
    assertNull(SizePreset.custom("", 100, 100));
    assertNull(SizePreset.custom("x", 5, 100));
    assertNull(SizePreset.custom("x", 100, 2500));
    assertNull(SizePreset.custom("x", 10, 300)); // beyond 1:20
    assertNull(SizePreset.custom("x", Double.NaN, 100));
  }

  @Test
  public void parseAcceptsCommaAndDot() {
    assertEquals(85.6, SizePreset.parseMm("85,6"), 1e-9);
    assertEquals(85.6, SizePreset.parseMm(" 85.6 "), 1e-9);
    assertTrue(Double.isNaN(SizePreset.parseMm("abc")));
  }

  @Test
  public void customListRoundTrips() {
    List<SizePreset> in =
        List.of(SizePreset.custom("Carnet", 85.6, 54), SizePreset.custom("Libro\tA", 150, 230));
    List<SizePreset> out = SizePreset.decodeCustom(SizePreset.encodeCustom(in));
    assertEquals(2, out.size());
    assertEquals("Carnet", out.get(0).name());
    assertEquals("Libro A", out.get(1).name());
    assertArrayEquals(new double[] {150, 230}, out.get(1).physicalMm(), 1e-9);
  }

  @Test
  public void decodeSkipsBrokenLinesAndDuplicates() {
    List<SizePreset> out = SizePreset.decodeCustom("A\t50\t80\nbroken\nA\t60\t90\nB\tx\t9");
    assertEquals(1, out.size());
    assertEquals(50, out.get(0).shortMm(), 1e-9);
  }

  @Test
  public void sizeLabelUsesLocaleDecimalMark() {
    assertEquals("54 × 85,6 mm", SizePreset.ID_CARD.sizeLabel(Locale.forLanguageTag("es-ES")));
    assertEquals("54 × 85.6 mm", SizePreset.ID_CARD.sizeLabel(Locale.US));
  }
}
