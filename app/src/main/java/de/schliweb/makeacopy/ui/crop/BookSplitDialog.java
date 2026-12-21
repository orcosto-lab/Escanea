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
import android.graphics.Matrix;
import android.util.Log;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import de.schliweb.makeacopy.R;
import de.schliweb.makeacopy.utils.image.BitmapUtils;
import de.schliweb.makeacopy.utils.image.ImageAdjust;
import de.schliweb.makeacopy.utils.image.ImageOps;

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
   * Shows the full-screen dialog that asks where to cut the spread.
   *
   * @param cropped the crop result, as stored (before the user rotation)
   * @param userRotationDeg the rotation the user sees (0, 90, 180, 270)
   */
  public static void show(
      @NonNull Context ctx, @NonNull Bitmap cropped, int userRotationDeg, @NonNull Callback cb) {
    final int deg = BitmapUtils.normalizeDegreesSafe(userRotationDeg);
    // The preview and the fold search work on the full-size crop: off the main thread
    final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    new Thread(
            () -> {
              Bitmap preview = null;
              int[] analysis = null;
              try {
                preview =
                    BitmapUtils.maybeRotate(
                        BitmapUtils.ensureDisplaySafe(cropped, PREVIEW_MAX, Long.MAX_VALUE), deg);
                analysis = analysisLuma(preview);
              } catch (Throwable t) {
                Log.w(TAG, "preview failed", t);
              }
              final Bitmap shown = preview;
              final int[] luma = analysis;
              main.post(
                  () -> {
                    if (shown == null || !canShowDialog(ctx)) {
                      cb.onResult(null);
                      return;
                    }
                    showPrepared(ctx, cropped, deg, shown, luma, cb, main);
                  });
            },
            "book-split-preview")
        .start();
  }

  /** The dialog needs a live activity window. */
  private static boolean canShowDialog(Context ctx) {
    android.app.Activity a = null;
    Context c = ctx;
    while (c instanceof android.content.ContextWrapper) {
      if (c instanceof android.app.Activity) {
        a = (android.app.Activity) c;
        break;
      }
      c = ((android.content.ContextWrapper) c).getBaseContext();
    }
    return a != null && !a.isFinishing() && !a.isDestroyed();
  }

  private static void showPrepared(
      Context ctx,
      Bitmap cropped,
      int deg,
      Bitmap shown,
      @Nullable int[] analysis,
      Callback cb,
      android.os.Handler main) {
    BookSplitView view = new BookSplitView(ctx);
    view.setBitmap(shown);
    final boolean startHorizontal = BookSplit.isHorizontal(ctx);
    view.setHorizontal(startHorizontal);
    view.setFraction(gutter(analysis, startHorizontal));
    // Escanea: full-screen window: title, hint, the turn button, the preview taking all the room
    // left, then the buttons on full-width rows so every label stays readable.
    final android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
    final int pad = Math.round(16 * dm.density);
    android.widget.LinearLayout root = new android.widget.LinearLayout(ctx);
    root.setOrientation(android.widget.LinearLayout.VERTICAL);
    root.setPadding(pad, pad, pad, pad);
    // Keeps the content clear of the status and navigation bars (edge-to-edge windows)
    androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(
        root,
        (v, insets) -> {
          androidx.core.graphics.Insets bars =
              insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
          v.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom);
          return insets;
        });

    android.widget.TextView title = new android.widget.TextView(ctx);
    title.setText(R.string.book_split_title);
    title.setTextAppearance(
        com.google.android.material.R.style.TextAppearance_Material3_TitleLarge);
    root.addView(title, wrap());

    android.widget.TextView hint = new android.widget.TextView(ctx);
    hint.setText(R.string.book_split_hint);
    hint.setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium);
    android.widget.LinearLayout.LayoutParams hintLp = matchWidth();
    hintLp.topMargin = pad / 4;
    root.addView(hint, hintLp);

    // Turns the cut line: left/right or top/bottom; the choice is remembered
    com.google.android.material.button.MaterialButton turn =
        new com.google.android.material.button.MaterialButton(
            ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    turn.setText(
        startHorizontal ? R.string.book_split_to_vertical : R.string.book_split_to_horizontal);
    turn.setOnClickListener(
        v -> {
          boolean hz = !view.isHorizontal();
          view.setHorizontal(hz);
          view.setFraction(gutter(analysis, hz));
          BookSplit.setHorizontal(ctx, hz);
          turn.setText(hz ? R.string.book_split_to_vertical : R.string.book_split_to_horizontal);
        });
    root.addView(turn, matchWidth());

    android.widget.LinearLayout.LayoutParams previewLp =
        new android.widget.LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
    previewLp.topMargin = pad / 2;
    previewLp.bottomMargin = pad / 2;
    root.addView(view, previewLp);

    com.google.android.material.button.MaterialButton doSplit =
        new com.google.android.material.button.MaterialButton(ctx);
    doSplit.setText(R.string.book_split_do);
    root.addView(doSplit, matchWidth());

    android.widget.LinearLayout row = new android.widget.LinearLayout(ctx);
    row.setOrientation(android.widget.LinearLayout.HORIZONTAL);
    com.google.android.material.button.MaterialButton keep =
        new com.google.android.material.button.MaterialButton(
            ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    keep.setText(R.string.book_split_keep);
    com.google.android.material.button.MaterialButton cancel =
        new com.google.android.material.button.MaterialButton(
            ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
    cancel.setText(android.R.string.cancel);
    android.widget.LinearLayout.LayoutParams half =
        new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    half.setMarginEnd(pad / 4);
    row.addView(keep, half);
    android.widget.LinearLayout.LayoutParams half2 =
        new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    half2.setMarginStart(pad / 4);
    row.addView(cancel, half2);
    root.addView(row, matchWidth());

    // Full-screen dialog in the app theme (day and night)
    final androidx.appcompat.app.AppCompatDialog dialog =
        new androidx.appcompat.app.AppCompatDialog(ctx, R.style.Theme_MakeACopy);
    dialog.setContentView(root);
    dialog.setCancelable(true);
    final boolean[] answered = {false};
    cancel.setOnClickListener(v -> dialog.cancel());
    keep.setOnClickListener(
        v -> {
          answered[0] = true;
          dialog.dismiss();
          recycleIfCopy(shown, cropped);
          cb.onResult(null);
        });
    doSplit.setOnClickListener(
        v -> {
          answered[0] = true;
          dialog.dismiss();
          recycleIfCopy(shown, cropped);
          final double fraction = view.getFraction();
          final boolean horizontal = view.isHorizontal();
          // Cutting the full-size crop takes a moment: off the main thread
          new Thread(
                  () -> {
                    Bitmap[] pages = null;
                    try {
                      pages = split(cropped, deg, fraction, horizontal);
                    } catch (Throwable t) {
                      Log.w(TAG, "split failed", t);
                    }
                    final Bitmap[] result = pages;
                    main.post(() -> cb.onResult(result));
                  },
                  "book-split")
              .start();
        });
    dialog.setOnCancelListener(
        d -> {
          if (answered[0]) return;
          recycleIfCopy(shown, cropped);
          cb.onCancel();
        });
    dialog.show();
    android.view.Window win = dialog.getWindow();
    if (win != null) {
      win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }
  }

  private static android.widget.LinearLayout.LayoutParams wrap() {
    return new android.widget.LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  private static android.widget.LinearLayout.LayoutParams matchWidth() {
    return new android.widget.LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
  }

  /**
   * Cuts the upright spread at {@code fraction} into two upright pages: left and right, or top and
   * bottom when {@code horizontal}. The first page is always left or top.
   */
  @NonNull
  static Bitmap[] split(@NonNull Bitmap cropped, int deg, double fraction, boolean horizontal) {
    int sw = cropped.getWidth();
    int sh = cropped.getHeight();
    boolean turned = deg == 90 || deg == 270;
    int uw = turned ? sh : sw;
    int uh = turned ? sw : sh;
    int[] a;
    int[] b;
    if (horizontal) {
      int y = BookSplit.cutColumn(fraction, uh);
      a = BookSplit.sourceRect(sw, sh, deg, 0, 0, uw, y);
      b = BookSplit.sourceRect(sw, sh, deg, 0, y, uw, uh);
    } else {
      int x = BookSplit.cutColumn(fraction, uw);
      a = BookSplit.sourceRect(sw, sh, deg, 0, 0, x, uh);
      b = BookSplit.sourceRect(sw, sh, deg, x, 0, uw, uh);
    }
    return new Bitmap[] {cutUpright(cropped, a, deg), cutUpright(cropped, b, deg)};
  }

  /** The part {@code r} of {@code src}, turned upright in the same step. */
  private static Bitmap cutUpright(Bitmap src, int[] r, int deg) {
    Matrix m = new Matrix();
    if (deg != 0) m.postRotate(deg);
    return Bitmap.createBitmap(src, r[0], r[1], r[2] - r[0], r[3] - r[1], m, true);
  }

  /** Folder in the cache for the saved halves; CacheCleanupService clears old files there. */
  private static final String HALVES_DIR = "book_halves";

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

  /** Small grey copy for the fold search: {@code {w, h, luma...}}, or {@code null}. */
  @Nullable
  private static int[] analysisLuma(Bitmap shown) {
    try {
      int w = Math.min(ANALYSIS_WIDTH, shown.getWidth());
      int h = Math.max(1, Math.round(shown.getHeight() * (w / (float) shown.getWidth())));
      Bitmap small = Bitmap.createScaledBitmap(shown, w, h, true);
      int[] px = ImageOps.pixels(small);
      if (small != shown) small.recycle();
      int[] out = new int[2 + px.length];
      out[0] = w;
      out[1] = h;
      for (int i = 0; i < px.length; i++) out[2 + i] = ImageAdjust.luma(px[i]);
      return out;
    } catch (Throwable t) {
      return null;
    }
  }

  private static double gutter(@Nullable int[] a, boolean horizontal) {
    if (a == null) return 0.5;
    int w = a[0];
    int h = a[1];
    int[] luma = java.util.Arrays.copyOfRange(a, 2, a.length);
    return horizontal
        ? BookSplit.findHorizontalGutter(luma, w, h)
        : BookSplit.findGutter(luma, w, h);
  }

  private static void recycleIfCopy(Bitmap shown, Bitmap original) {
    if (shown != original && !shown.isRecycled()) shown.recycle();
  }
}
