/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.export;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.NonNull;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.export.PageFormat;
import de.schliweb.makeacopy.utils.export.PaperOptions;
import java.util.List;

/**
 * Escanea: the paper size and the images per page on the Export screen itself, beside PDF | JPEG.
 * They read and write the same saved options as the options dialog, and show only with PDF. The
 * closed spinner shows a short label; the list shows the full one.
 */
final class ExportPaperBar {

  /** Paper sizes in the order offered. */
  private static final List<PageFormat> FORMATS =
      List.of(
          PageFormat.FIT_TO_IMAGE,
          PageFormat.A4,
          PageFormat.A5,
          PageFormat.A3,
          PageFormat.US_LETTER,
          PageFormat.LEGAL,
          PageFormat.CUSTOM);

  private final Spinner paper;
  private final Spinner images;

  ExportPaperBar(@NonNull Spinner paper, @NonNull Spinner images) {
    this.paper = paper;
    this.images = images;
  }

  void bind(@NonNull Context ctx) {
    String[] paperShort = new String[FORMATS.size()];
    String[] paperLong = new String[FORMATS.size()];
    for (int i = 0; i < FORMATS.size(); i++) {
      paperShort[i] = ctx.getString(shortLabel(FORMATS.get(i)));
      paperLong[i] = ctx.getString(longLabel(FORMATS.get(i)));
    }
    paper.setAdapter(new TwoLabelAdapter(ctx, paperShort, paperLong));
    images.setAdapter(
        new TwoLabelAdapter(
            ctx,
            new String[] {
              ctx.getString(R.string.images_short_one), ctx.getString(R.string.images_short_many)
            },
            new String[] {
              ctx.getString(R.string.images_per_page_one),
              ctx.getString(R.string.images_per_page_many)
            }));
    refresh(ctx);
    paper.setOnItemSelectedListener(
        new Listener() {
          @Override
          void onSelected(int position) {
            ExportPrefsHelper.setPageFormat(paper.getContext(), FORMATS.get(position));
          }
        });
    images.setOnItemSelectedListener(
        new Listener() {
          @Override
          void onSelected(int position) {
            PaperOptions.setManyPerPage(images.getContext(), position == 1);
          }
        });
  }

  /** Shows the saved options again, after the options dialog changed them. */
  void refresh(@NonNull Context ctx) {
    int i = FORMATS.indexOf(ExportPrefsHelper.resolvePageFormat(ctx));
    paper.setSelection(Math.max(0, i), false);
    images.setSelection(PaperOptions.isManyPerPage(ctx) ? 1 : 0, false);
  }

  /** Paper and images per page only mean something for PDF. */
  void setPdf(boolean pdf) {
    int v = pdf ? View.VISIBLE : View.GONE;
    paper.setVisibility(v);
    images.setVisibility(v);
  }

  /** The spinners also report the selection made in {@link #refresh}: saving it again is fine. */
  private abstract static class Listener implements AdapterView.OnItemSelectedListener {
    abstract void onSelected(int position);

    @Override
    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
      onSelected(position);
    }

    @Override
    public void onNothingSelected(AdapterView<?> parent) {}
  }

  private static int shortLabel(PageFormat f) {
    switch (f) {
      case FIT_TO_IMAGE:
        return R.string.paper_short_fit;
      case A5:
        return R.string.page_format_a5;
      case A3:
        return R.string.page_format_a3;
      case US_LETTER:
        return R.string.paper_short_letter;
      case LEGAL:
        return R.string.paper_short_legal;
      case CUSTOM:
        return R.string.paper_short_custom;
      case A4:
      default:
        return R.string.page_format_a4;
    }
  }

  private static int longLabel(PageFormat f) {
    switch (f) {
      case FIT_TO_IMAGE:
        return R.string.page_format_fit;
      case US_LETTER:
        return R.string.page_format_letter;
      case LEGAL:
        return R.string.page_format_legal;
      case CUSTOM:
        return R.string.page_format_custom;
      default:
        return shortLabel(f);
    }
  }

  /** Short label in the closed spinner, full label in its list. */
  private static final class TwoLabelAdapter extends ArrayAdapter<String> {
    private final String[] longLabels;

    TwoLabelAdapter(Context ctx, String[] shortLabels, String[] longLabels) {
      super(ctx, android.R.layout.simple_spinner_item, shortLabels);
      this.longLabels = longLabels;
      setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
    }

    @NonNull
    @Override
    public View getDropDownView(int position, View convertView, @NonNull ViewGroup parent) {
      View v = super.getDropDownView(position, convertView, parent);
      if (v instanceof TextView) ((TextView) v).setText(longLabels[position]);
      return v;
    }
  }
}
