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

import androidx.annotation.Nullable;

/**
 * Escanea: places images one under the other on sheets of paper for "several images per page". An
 * image with a real size (ID card, A5, …) is drawn at that size; one without fills the width but
 * stays within half the sheet's height, so at least two fit. Images are centred, never cut and
 * never enlarged beyond that; one that no longer fits starts the next sheet. Coordinates are PDF
 * points with the origin at the bottom left.
 */
public final class SheetPacker {

  /** Where one image goes; {@code newSheet} asks to close the current sheet first. */
  public record Placement(boolean newSheet, float x, float y, float width, float height) {}

  private static final float MM_TO_PT = 72f / 25.4f;

  /** Margin around the sheet and space between images. */
  public static final float MARGIN_PT = 10 * MM_TO_PT;

  public static final float GAP_PT = 5 * MM_TO_PT;

  private final float sheetW;
  private final float sheetH;
  private float cursorTop;
  private boolean sheetEmpty = true;

  public SheetPacker(float sheetWidthPt, float sheetHeightPt) {
    this.sheetW = sheetWidthPt;
    this.sheetH = sheetHeightPt;
    this.cursorTop = sheetHeightPt - MARGIN_PT;
  }

  public float sheetWidth() {
    return sheetW;
  }

  public float sheetHeight() {
    return sheetH;
  }

  /**
   * Places the next image of {@code imageW x imageH} pixels.
   *
   * @param physicalMm its real size {@code {a, b}} mm, or {@code null}
   */
  public Placement next(int imageW, int imageH, @Nullable double[] physicalMm) {
    float contentW = sheetW - 2 * MARGIN_PT;
    float contentH = sheetH - 2 * MARGIN_PT;
    float boxW;
    float boxH;
    if (PhysicalPageSize.isValid(physicalMm)) {
      float[] box = PhysicalPageSize.pageSizePt(physicalMm, imageW, imageH);
      boxW = box[0];
      boxH = box[1];
    } else {
      boxW = contentW;
      boxH = (contentH - GAP_PT) / 2f;
    }
    // A real size larger than the sheet is shrunk to fit; the aspect ratio always stays
    boxW = Math.min(boxW, contentW);
    boxH = Math.min(boxH, contentH);
    float scale = Math.min(boxW / Math.max(1, imageW), boxH / Math.max(1, imageH));
    float w = imageW * scale;
    float h = imageH * scale;
    boolean newSheet = false;
    if (!sheetEmpty && cursorTop - h < MARGIN_PT - 0.01f) {
      newSheet = true;
      cursorTop = sheetH - MARGIN_PT;
    }
    float y = cursorTop - h;
    cursorTop = y - GAP_PT;
    sheetEmpty = false;
    return new Placement(newSheet, (sheetW - w) / 2f, y, w, h);
  }
}
