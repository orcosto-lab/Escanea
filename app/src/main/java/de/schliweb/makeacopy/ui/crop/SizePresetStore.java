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

  /** Physical size of the active preset, {@code {short, long}} mm, or {@code null}. */
  @Nullable
  public static double[] activePhysicalMm(@NonNull Context ctx) {
    return getActive(ctx).physicalMm();
  }
}
