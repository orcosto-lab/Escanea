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

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Escanea: keeps the active {@link SizePreset} and the user's saved custom sizes in the crop
 * preferences. Choosing a preset also sets the crop aspect ratio in {@link CropPrefsHelper}, so the
 * existing warp code honours it unchanged.
 */
public final class SizePresetStore {

  static final String KEY_SIZE_PRESET = "escanea_size_preset";
  static final String KEY_CUSTOM_SIZES = "escanea_custom_sizes";

  private SizePresetStore() {}

  private static SharedPreferences prefs(@NonNull Context ctx) {
    return ctx.getApplicationContext()
        .getSharedPreferences(CropPrefsHelper.PREFS_NAME, Context.MODE_PRIVATE);
  }

  /** The saved custom sizes, in the order they were added. */
  @NonNull
  public static List<SizePreset> getCustom(@NonNull Context ctx) {
    return SizePreset.decodeCustom(prefs(ctx).getString(KEY_CUSTOM_SIZES, ""));
  }

  /** Saves {@code preset}, replacing a custom size with the same name. */
  public static void saveCustom(@NonNull Context ctx, @NonNull SizePreset preset) {
    if (!preset.isCustom()) return;
    List<SizePreset> list = new ArrayList<>();
    for (SizePreset p : getCustom(ctx)) if (!p.id().equals(preset.id())) list.add(p);
    list.add(preset);
    prefs(ctx).edit().putString(KEY_CUSTOM_SIZES, SizePreset.encodeCustom(list)).apply();
  }

  /** Removes a custom size; when it was active, the active size goes back to automatic. */
  public static void removeCustom(@NonNull Context ctx, @NonNull String id) {
    List<SizePreset> list = new ArrayList<>();
    for (SizePreset p : getCustom(ctx)) if (!p.id().equals(id)) list.add(p);
    prefs(ctx).edit().putString(KEY_CUSTOM_SIZES, SizePreset.encodeCustom(list)).apply();
    if (id.equals(prefs(ctx).getString(KEY_SIZE_PRESET, null))) setActive(ctx, SizePreset.AUTO);
  }

  /** Every preset the chooser offers: built-in ones first, then the custom ones. */
  @NonNull
  public static List<SizePreset> all(@NonNull Context ctx) {
    List<SizePreset> out = new ArrayList<>(SizePreset.BUILT_IN);
    out.addAll(getCustom(ctx));
    return out;
  }

  @Nullable
  public static SizePreset byId(@NonNull Context ctx, @Nullable String id) {
    if (id == null) return null;
    SizePreset b = SizePreset.builtInById(id);
    if (b != null) return b;
    for (SizePreset p : getCustom(ctx)) if (p.id().equals(id)) return p;
    return null;
  }

  /**
   * The active preset. Without an Escanea choice yet, it follows the crop aspect ratio picked
   * before (A4, A5, …); an old custom ratio has no size, so it is switched to automatic.
   */
  @NonNull
  public static SizePreset getActive(@NonNull Context ctx) {
    SizePreset p = byId(ctx, prefs(ctx).getString(KEY_SIZE_PRESET, null));
    if (p != null) return p;
    switch (CropPrefsHelper.getLastAspect(ctx)) {
      case ORIGINAL:
        return SizePreset.ORIGINAL;
      case A3:
        return SizePreset.A3;
      case A4:
        return SizePreset.A4;
      case A5:
        return SizePreset.A5;
      case US_LETTER:
        return SizePreset.LETTER;
      case LEGAL:
        return SizePreset.LEGAL;
      case CUSTOM:
        // An old custom ratio has no paper size: switch the crop to automatic as the button says
        setActive(ctx, SizePreset.AUTO);
        return SizePreset.AUTO;
      default:
        return SizePreset.AUTO;
    }
  }

  /** Makes {@code preset} active and sets the matching crop aspect ratio. */
  public static void setActive(@NonNull Context ctx, @NonNull SizePreset preset) {
    prefs(ctx).edit().putString(KEY_SIZE_PRESET, preset.id()).apply();
    if (preset.aspect() == CropAspectRatio.CUSTOM) {
      CropPrefsHelper.setCustomRatio(ctx, preset.shortMm(), preset.longMm());
    }
    CropPrefsHelper.setLastAspect(ctx, preset.aspect());
  }

  /**
   * Size chosen on the "suggested size" screen for the page just cropped; the page takes it when it
   * joins the document. Runtime state, not a setting.
   */
  static final String KEY_PENDING_PAGE_MM = "escanea_pending_page_mm";

  /** Records (or with {@code null} clears) the size chosen for the page just cropped. */
  public static void setPendingPhysicalMm(@NonNull Context ctx, @Nullable double[] mm) {
    SharedPreferences.Editor e = prefs(ctx).edit();
    if (mm != null && mm.length == 2 && mm[0] > 0 && mm[1] > 0) {
      e.putString(KEY_PENDING_PAGE_MM, mm[0] + ";" + mm[1]);
    } else {
      e.remove(KEY_PENDING_PAGE_MM);
    }
    e.apply();
  }

  /** The size chosen for the page just cropped, or {@code null}; read without clearing it. */
  @Nullable
  public static double[] peekPendingPhysicalMm(@NonNull Context ctx) {
    String v = prefs(ctx).getString(KEY_PENDING_PAGE_MM, null);
    if (v == null) return null;
    String[] p = v.split(";", -1);
    if (p.length != 2) return null;
    try {
      double a = Double.parseDouble(p[0]);
      double b = Double.parseDouble(p[1]);
      return a > 0 && b > 0 ? new double[] {a, b} : null;
    } catch (NumberFormatException e) {
      return null;
    }
  }

  /**
   * Physical size for the page joining the document now: the one chosen on the suggestion screen,
   * which is used up, else the active preset's.
   */
  @Nullable
  public static double[] takePagePhysicalMm(@NonNull Context ctx) {
    double[] pending = peekPendingPhysicalMm(ctx);
    if (pending == null) return activePhysicalMm(ctx);
    setPendingPhysicalMm(ctx, null);
    return pending;
  }

  /** Physical size of the active preset, {@code {short, long}} mm, or {@code null}. */
  @Nullable
  public static double[] activePhysicalMm(@NonNull Context ctx) {
    return getActive(ctx).physicalMm();
  }
}
