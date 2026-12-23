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
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.ui.DialogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Escanea: the size chooser shared by the camera and crop screens. */
public final class SizePresetDialog {

  private SizePresetDialog() {}

  /** Full name, e.g. "DNI / tarjeta". */
  @NonNull
  public static String name(@NonNull Context ctx, @NonNull SizePreset p) {
    if (p.isCustom() && p.name() != null) return p.name();
    switch (p.id()) {
      case SizePreset.ID_AUTO:
        return ctx.getString(R.string.size_auto);
      case SizePreset.ID_ORIGINAL:
        return ctx.getString(R.string.crop_aspect_original);
      case SizePreset.ID_ID_CARD:
        return ctx.getString(R.string.size_id_card);
      case SizePreset.ID_PASSPORT:
        return ctx.getString(R.string.size_passport);
      case SizePreset.ID_A3:
        return ctx.getString(R.string.crop_aspect_a3);
      case SizePreset.ID_A5:
        return ctx.getString(R.string.crop_aspect_a5);
      case SizePreset.ID_A2:
        return ctx.getString(R.string.size_a2);
      case SizePreset.ID_A1:
        return ctx.getString(R.string.size_a1);
      case SizePreset.ID_LETTER:
        return ctx.getString(R.string.size_letter);
      case SizePreset.ID_LEGAL:
        return ctx.getString(R.string.crop_aspect_legal);
      case SizePreset.ID_A4:
      default:
        return ctx.getString(R.string.crop_aspect_a4);
    }
  }

  /** Shows the active size on a size button: its short name, and its full name for TalkBack. */
  public static void bindButton(@NonNull TextView button) {
    Context ctx = button.getContext();
    SizePreset p = SizePresetStore.getActive(ctx);
    button.setText(shortName(ctx, p));
    button.setContentDescription(ctx.getString(R.string.size_dialog_title) + ": " + name(ctx, p));
  }

  /** Short label for a button, e.g. "DNI". */
  @NonNull
  public static String shortName(@NonNull Context ctx, @NonNull SizePreset p) {
    if (p.isCustom() && p.name() != null) {
      String n = p.name();
      return n.length() <= 8 ? n : n.substring(0, 7) + "…";
    }
    switch (p.id()) {
      case SizePreset.ID_AUTO:
        return ctx.getString(R.string.size_short_auto);
      case SizePreset.ID_ORIGINAL:
        return ctx.getString(R.string.size_short_original);
      case SizePreset.ID_ID_CARD:
        return ctx.getString(R.string.size_short_id_card);
      case SizePreset.ID_PASSPORT:
        return ctx.getString(R.string.size_short_passport);
      case SizePreset.ID_LETTER:
        return ctx.getString(R.string.size_short_letter);
      default:
        return name(ctx, p);
    }
  }

  /** Chooser line: name plus the size, when it has one. */
  @NonNull
  static String itemLabel(@NonNull Context ctx, @NonNull SizePreset p) {
    String n = name(ctx, p);
    if (p.physicalMm() == null) return n;
    return n + " · " + p.sizeLabel(locale(ctx));
  }

  private static Locale locale(Context ctx) {
    return ctx.getResources().getConfiguration().getLocales().get(0);
  }

  /** Shows the chooser; runs {@code onChanged} after the active size or the list changed. */
  public static void showPicker(@NonNull Context ctx, @Nullable Runnable onChanged) {
    final List<SizePreset> presets = SizePresetStore.all(ctx);
    final boolean hasCustom = presets.size() > SizePreset.BUILT_IN.size();
    final String activeId = SizePresetStore.getActive(ctx).id();
    List<String> labels = new ArrayList<>();
    int checked = -1;
    for (int i = 0; i < presets.size(); i++) {
      labels.add(itemLabel(ctx, presets.get(i)));
      if (presets.get(i).id().equals(activeId)) checked = i;
    }
    final int newIdx = labels.size();
    labels.add(ctx.getString(R.string.size_new));
    final int deleteIdx = hasCustom ? labels.size() : -1;
    if (hasCustom) labels.add(ctx.getString(R.string.size_delete));

    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.size_dialog_title)
            .setSingleChoiceItems(
                labels.toArray(new String[0]),
                checked,
                (d, which) -> {
                  d.dismiss();
                  if (which == newIdx) {
                    showCustomDialog(ctx, onChanged);
                  } else if (which == deleteIdx) {
                    showDeleteDialog(ctx, onChanged);
                  } else if (which >= 0 && which < presets.size()) {
                    choose(ctx, presets.get(which), onChanged);
                  }
                })
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }

  private static void choose(Context ctx, SizePreset p, @Nullable Runnable onChanged) {
    SizePresetStore.setActive(ctx, p);
    String msg =
        p.physicalMm() != null
            ? ctx.getString(R.string.size_selected_real, itemLabel(ctx, p))
            : ctx.getString(R.string.size_selected, name(ctx, p));
    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show();
    if (onChanged != null) onChanged.run();
  }

  private static void showCustomDialog(Context ctx, @Nullable Runnable onChanged) {
    int pad = dp(ctx, 20);
    LinearLayout box = new LinearLayout(ctx);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(pad, dp(ctx, 8), pad, 0);
    EditText etName = field(ctx, R.string.size_custom_name, false);
    EditText etW = field(ctx, R.string.size_custom_width, true);
    EditText etH = field(ctx, R.string.size_custom_height, true);
    TextView err = new TextView(ctx);
    err.setText(R.string.size_custom_invalid);
    err.setTextColor(0xFFD32F2F);
    err.setVisibility(View.GONE);
    box.addView(etName);
    box.addView(etW);
    box.addView(etH);
    box.addView(err);

    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.size_custom_title)
            .setView(box)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(
                android.R.string.ok,
                (d, w) -> {
                  SizePreset p = parse(etName, etW, etH);
                  if (p == null) return;
                  SizePresetStore.saveCustom(ctx, p);
                  choose(ctx, p, onChanged);
                })
            .create();
    TextWatcher watcher =
        new TextWatcher() {
          @Override
          public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

          @Override
          public void onTextChanged(CharSequence s, int start, int before, int count) {}

          @Override
          public void afterTextChanged(Editable s) {
            boolean ok = parse(etName, etW, etH) != null;
            boolean anyTyped = etW.length() > 0 && etH.length() > 0 && etName.length() > 0;
            err.setVisibility(ok || !anyTyped ? View.GONE : View.VISIBLE);
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (positive != null) positive.setEnabled(ok);
          }
        };
    etName.addTextChangedListener(watcher);
    etW.addTextChangedListener(watcher);
    etH.addTextChangedListener(watcher);
    dialog.setOnShowListener(
        d -> {
          DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx);
          android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
          if (positive != null) positive.setEnabled(false);
        });
    dialog.show();
  }

  @Nullable
  private static SizePreset parse(EditText name, EditText w, EditText h) {
    return SizePreset.custom(
        name.getText().toString(),
        SizePreset.parseMm(w.getText().toString()),
        SizePreset.parseMm(h.getText().toString()));
  }

  private static void showDeleteDialog(Context ctx, @Nullable Runnable onChanged) {
    final List<SizePreset> customs = SizePresetStore.getCustom(ctx);
    if (customs.isEmpty()) return;
    String[] labels = new String[customs.size()];
    for (int i = 0; i < customs.size(); i++) labels[i] = itemLabel(ctx, customs.get(i));
    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.size_delete_title)
            .setItems(
                labels,
                (d, which) -> {
                  SizePresetStore.removeCustom(ctx, customs.get(which).id());
                  if (onChanged != null) onChanged.run();
                })
            .setNegativeButton(android.R.string.cancel, null)
            .create();
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }

  private static EditText field(Context ctx, int hintRes, boolean numeric) {
    EditText et = new EditText(ctx);
    et.setHint(hintRes);
    et.setSingleLine(true);
    if (numeric) {
      // Some keyboards only offer the dot or the comma; accept both.
      et.setKeyListener(android.text.method.DigitsKeyListener.getInstance("0123456789.,"));
      et.setRawInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    } else {
      et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
      et.setFilters(
          new android.text.InputFilter[] {
            new android.text.InputFilter.LengthFilter(SizePreset.MAX_NAME_LENGTH)
          });
    }
    return et;
  }

  private static int dp(Context ctx, int v) {
    return Math.round(
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, ctx.getResources().getDisplayMetrics()));
  }
}
