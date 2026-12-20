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
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.ui.DialogUtils;

/**
 * Escanea: asks where to cut a cropped book spread and splits it into the left and the right page.
 */
public final class BookSplitDialog {

  private static final String TAG = "BookSplitDialog";
  private static final int PREVIEW_MAX = 1400;
  private static final int ANALYSIS_WIDTH = 320;

  /** Result: {@code {left, right}}, or {@code null} to keep the spread as one page. */
  public interface Callback {
    void onResult(@Nullable Bitmap[] pages);

    /** Back, Cancel or a tap outside: nothing was decided. */
    default void onCancel() {}
  }

  private BookSplitDialog() {}

  /**
   * @param cropped the crop result, as stored (before the user rotation)
   * @param userRotationDeg the rotation the user sees (0, 90, 180, 270)
   */
  public static void show(
      @NonNull Context ctx, @NonNull Bitmap cropped, int userRotationDeg, @NonNull Callback cb) {
    final int deg = ((userRotationDeg % 360) + 360) % 360;
    Bitmap preview;
    try {
      preview = upright(scaledToMax(cropped, PREVIEW_MAX), deg);
    } catch (Throwable t) {
      Log.w(TAG, "preview failed", t);
      cb.onResult(null);
      return;
    }
    final Bitmap shown = preview;
    BookSplitView view = new BookSplitView(ctx);
    view.setBitmap(shown);
    view.setFraction(detectGutter(shown));
    // Leaves room for the title, the hint and the buttons, also on short screens and in landscape
    android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
    int h = Math.round(Math.min(dm.heightPixels * 0.42f, dm.widthPixels * 1.1f));
    FrameLayout box = new FrameLayout(ctx);
    int pad = Math.round(16 * ctx.getResources().getDisplayMetrics().density);
    box.setPadding(pad, pad / 2, pad, 0);
    box.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, h));

    AlertDialog dialog =
        new MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.book_split_title)
            .setMessage(R.string.book_split_hint)
            .setView(box)
            .setCancelable(true)
            .setNeutralButton(android.R.string.cancel, (d, w) -> d.cancel())
            .setPositiveButton(
                R.string.book_split_do,
                (d, w) -> {
                  Bitmap[] pages = null;
                  try {
                    pages = split(cropped, deg, view.getFraction());
                  } catch (Throwable t) {
                    Log.w(TAG, "split failed", t);
                  }
                  recycleIfCopy(shown, cropped);
                  cb.onResult(pages);
                })
            .setNegativeButton(
                R.string.book_split_keep,
                (d, w) -> {
                  recycleIfCopy(shown, cropped);
                  cb.onResult(null);
                })
            .create();
    dialog.setCanceledOnTouchOutside(true);
    dialog.setOnCancelListener(
        d -> {
          recycleIfCopy(shown, cropped);
          cb.onCancel();
        });
    dialog.setOnShowListener(
        d -> DialogUtils.improveAlertDialogButtonContrastForNight(dialog, ctx));
    dialog.show();
  }

  /** Cuts the spread at {@code fraction} of its upright width into upright left and right pages. */
  @NonNull
  static Bitmap[] split(@NonNull Bitmap cropped, int deg, double fraction) {
    Bitmap up = upright(cropped, deg);
    int x = BookSplit.cutColumn(fraction, up.getWidth());
    Bitmap left = Bitmap.createBitmap(up, 0, 0, x, up.getHeight());
    Bitmap right = Bitmap.createBitmap(up, x, 0, up.getWidth() - x, up.getHeight());
    if (up != cropped) up.recycle();
    return new Bitmap[] {left, right};
  }

  /** Folder in the cache for the saved halves; files older than a day are removed. */
  private static final String HALVES_DIR = "book_halves";

  private static final long HALVES_MAX_AGE_MS = 24L * 60 * 60 * 1000;

  /**
   * Saves the halves as JPEG files in the app cache, for the import queue. Runs off the main
   * thread.
   *
   * @return their file URIs, left first, or {@code null} when saving failed
   */
  @Nullable
  static java.util.List<android.net.Uri> saveHalves(@NonNull Context app, @NonNull Bitmap[] pages) {
    java.io.File dir = new java.io.File(app.getCacheDir(), HALVES_DIR);
    if (!dir.isDirectory() && !dir.mkdirs()) return null;
    java.io.File[] old = dir.listFiles();
    long now = System.currentTimeMillis();
    if (old != null) {
      for (java.io.File f : old) {
        if (now - f.lastModified() > HALVES_MAX_AGE_MS && !f.delete()) {
          Log.w(TAG, "could not delete " + f.getName());
        }
      }
    }
    String base = java.util.UUID.randomUUID().toString();
    java.util.List<android.net.Uri> uris = new java.util.ArrayList<>();
    String[] side = {"L", "R"};
    for (int i = 0; i < pages.length; i++) {
      java.io.File f = new java.io.File(dir, base + "_" + side[Math.min(i, 1)] + i + ".jpg");
      try (java.io.FileOutputStream out = new java.io.FileOutputStream(f)) {
        if (!pages[i].compress(Bitmap.CompressFormat.JPEG, 95, out)) return null;
      } catch (java.io.IOException | RuntimeException e) {
        Log.w(TAG, "saving half failed", e);
        return null;
      }
      uris.add(android.net.Uri.fromFile(f));
    }
    return uris;
  }

  private static double detectGutter(Bitmap shown) {
    try {
      int w = Math.min(ANALYSIS_WIDTH, shown.getWidth());
      int h = Math.max(1, Math.round(shown.getHeight() * (w / (float) shown.getWidth())));
      Bitmap small = Bitmap.createScaledBitmap(shown, w, h, true);
      int[] px = new int[w * h];
      small.getPixels(px, 0, w, 0, 0, w, h);
      if (small != shown) small.recycle();
      for (int i = 0; i < px.length; i++) {
        int c = px[i];
        px[i] = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000;
      }
      return BookSplit.findGutter(px, w, h);
    } catch (Throwable t) {
      return 0.5;
    }
  }

  private static Bitmap upright(Bitmap b, int deg) {
    return rotate(b, deg);
  }

  private static Bitmap rotate(Bitmap b, int deg) {
    if (deg == 0) return b;
    Matrix m = new Matrix();
    m.postRotate(deg);
    return Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
  }

  private static Bitmap scaledToMax(Bitmap b, int max) {
    int longEdge = Math.max(b.getWidth(), b.getHeight());
    if (longEdge <= max) return b;
    float s = max / (float) longEdge;
    return Bitmap.createScaledBitmap(
        b, Math.max(1, Math.round(b.getWidth() * s)), Math.max(1, Math.round(b.getHeight() * s)),
        true);
  }

  private static void recycleIfCopy(Bitmap shown, Bitmap original) {
    if (shown != original && !shown.isRecycled()) shown.recycle();
  }
}
