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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Escanea: a document size the user picks before cropping. It fixes the crop's aspect ratio and,
 * when it has a physical size, the PDF page size, so the page prints at real size.
 *
 * <p>Built-in presets have a fixed id; custom presets use {@code custom:<name>}. Sizes are the
 * short and long edge in millimetres; the page orientation follows the cropped image.
 */
public record SizePreset(
    @NonNull String id,
    @Nullable String name,
    double shortMm,
    double longMm,
    @NonNull CropAspectRatio aspect) {

  public static final String ID_AUTO = "AUTO";
  public static final String ID_ORIGINAL = "ORIGINAL";
  public static final String ID_A4 = "A4";
  public static final String ID_A5 = "A5";
  public static final String ID_A3 = "A3";
  public static final String ID_A2 = "A2";
  public static final String ID_A1 = "A1";
  public static final String ID_LETTER = "LETTER";
  public static final String ID_LEGAL = "LEGAL";
  public static final String ID_ID_CARD = "ID_CARD";
  public static final String ID_PASSPORT = "PASSPORT";
  public static final String CUSTOM_PREFIX = "custom:";

  /** Smallest and largest edge accepted for a custom size, in millimetres. */
  public static final double MIN_MM = 10.0;

  public static final double MAX_MM = 2000.0;

  /** Longest name kept for a custom size. */
  public static final int MAX_NAME_LENGTH = 30;

  public static final SizePreset AUTO = new SizePreset(ID_AUTO, null, 0, 0, CropAspectRatio.AUTO);
  public static final SizePreset ORIGINAL =
      new SizePreset(ID_ORIGINAL, null, 0, 0, CropAspectRatio.ORIGINAL);
  public static final SizePreset A4 = new SizePreset(ID_A4, null, 210, 297, CropAspectRatio.A4);
  public static final SizePreset A5 = new SizePreset(ID_A5, null, 148, 210, CropAspectRatio.A5);
  public static final SizePreset A3 = new SizePreset(ID_A3, null, 297, 420, CropAspectRatio.A3);
  public static final SizePreset A2 = new SizePreset(ID_A2, null, 420, 594, CropAspectRatio.CUSTOM);
  public static final SizePreset A1 = new SizePreset(ID_A1, null, 594, 841, CropAspectRatio.CUSTOM);
  public static final SizePreset LETTER =
      new SizePreset(ID_LETTER, null, 215.9, 279.4, CropAspectRatio.US_LETTER);
  public static final SizePreset LEGAL =
      new SizePreset(ID_LEGAL, null, 215.9, 355.6, CropAspectRatio.LEGAL);

  /** ISO/IEC 7810 ID-1 (DNI, bank and driving-licence cards): 85.60 × 53.98 mm. */
  public static final SizePreset ID_CARD =
      new SizePreset(ID_ID_CARD, null, 53.98, 85.6, CropAspectRatio.CUSTOM);

  /** ISO/IEC 7810 ID-3 (passport page): 125 × 88 mm. */
  public static final SizePreset PASSPORT =
      new SizePreset(ID_PASSPORT, null, 88, 125, CropAspectRatio.CUSTOM);

  /** Built-in presets in the order the chooser shows them. */
  public static final List<SizePreset> BUILT_IN =
      Collections.unmodifiableList(
          List.of(AUTO, ID_CARD, PASSPORT, A4, A5, A3, A2, A1, LETTER, LEGAL, ORIGINAL));

  public SizePreset {
    if (shortMm > longMm) {
      double t = shortMm;
      shortMm = longMm;
      longMm = t;
    }
  }

  /** A custom preset, or {@code null} when the name or the size is not acceptable. */
  @Nullable
  public static SizePreset custom(@Nullable String name, double widthMm, double heightMm) {
    String n = cleanName(name);
    if (n == null || !isValidMm(widthMm) || !isValidMm(heightMm)) return null;
    if (!CropPrefsHelper.isValidCustom(widthMm, heightMm)) return null;
    return new SizePreset(CUSTOM_PREFIX + n, n, widthMm, heightMm, CropAspectRatio.CUSTOM);
  }

  public boolean isCustom() {
    return id.startsWith(CUSTOM_PREFIX);
  }

  /** Long edge over short edge, or 0 for AUTO and ORIGINAL. */
  public double ratio() {
    return shortMm > 0 && longMm > 0 ? longMm / shortMm : 0;
  }

  /** Physical size {@code {short, long}} in millimetres, or {@code null} for AUTO and ORIGINAL. */
  @Nullable
  public double[] physicalMm() {
    if (shortMm <= 0 || longMm <= 0) return null;
    return new double[] {shortMm, longMm};
  }

  /** "85,6 × 54 mm" in the given locale. */
  @NonNull
  public String sizeLabel(@NonNull Locale locale) {
    return formatMm(shortMm, locale) + " × " + formatMm(longMm, locale) + " mm";
  }

  /** Millimetres with at most one decimal. */
  @NonNull
  public static String formatMm(double mm, @NonNull Locale locale) {
    java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(locale);
    nf.setMaximumFractionDigits(1);
    nf.setMinimumFractionDigits(0);
    nf.setGroupingUsed(false);
    return nf.format(mm);
  }

  /** Parses a size typed by the user; accepts a comma or a dot as decimal mark. */
  public static double parseMm(@Nullable String text) {
    if (text == null) return Double.NaN;
    String t = text.trim().replace(',', '.');
    if (t.isEmpty()) return Double.NaN;
    try {
      return Double.parseDouble(t);
    } catch (NumberFormatException e) {
      return Double.NaN;
    }
  }

  public static boolean isValidMm(double mm) {
    return !Double.isNaN(mm) && mm >= MIN_MM && mm <= MAX_MM;
  }

  /** Trimmed name without tabs or line breaks, or {@code null} when empty. */
  @Nullable
  public static String cleanName(@Nullable String name) {
    if (name == null) return null;
    String n = name.replaceAll("[\\t\\r\\n]+", " ").trim();
    if (n.isEmpty()) return null;
    if (n.length() > MAX_NAME_LENGTH) n = n.substring(0, MAX_NAME_LENGTH).trim();
    return n;
  }

  @Nullable
  public static SizePreset builtInById(@Nullable String id) {
    if (id == null) return null;
    for (SizePreset p : BUILT_IN) if (p.id.equals(id)) return p;
    return null;
  }

  /** Custom presets as text, one per line: {@code name<TAB>short<TAB>long}. */
  @NonNull
  public static String encodeCustom(@NonNull List<SizePreset> customs) {
    StringBuilder sb = new StringBuilder();
    for (SizePreset p : customs) {
      if (!p.isCustom() || p.name == null) continue;
      if (sb.length() > 0) sb.append('\n');
      sb.append(p.name)
          .append('\t')
          .append(String.format(Locale.ROOT, "%.2f", p.shortMm))
          .append('\t')
          .append(String.format(Locale.ROOT, "%.2f", p.longMm));
    }
    return sb.toString();
  }

  /** Reverse of {@link #encodeCustom}; broken lines and duplicate names are skipped. */
  @NonNull
  public static List<SizePreset> decodeCustom(@Nullable String text) {
    List<SizePreset> out = new ArrayList<>();
    if (text == null || text.isEmpty()) return out;
    for (String line : text.split("\n", -1)) {
      String[] parts = line.split("\t", -1);
      if (parts.length != 3) continue;
      SizePreset p = custom(parts[0], parseMm(parts[1]), parseMm(parts[2]));
      if (p == null) continue;
      boolean dup = false;
      for (SizePreset q : out) dup |= q.id.equals(p.id);
      if (!dup) out.add(p);
    }
    return out;
  }
}
