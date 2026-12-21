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

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;

/** Escanea: shows a book spread with a vertical cut line the user can drag. */
public class BookSplitView extends View {

  private Bitmap bitmap;
  private double fraction = 0.5;
  private boolean horizontal = false;
  private final RectF dst = new RectF();
  private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
  private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint handlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  /** Dashed line through the middle: a centring guide; where to cut is still the user's choice. */
  private final Paint centerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private final float density;

  public BookSplitView(@NonNull Context ctx) {
    super(ctx);
    density = ctx.getResources().getDisplayMetrics().density;
    linePaint.setColor(0xFFFFB300); // amber, as the framing guide
    linePaint.setStrokeWidth(3f * density);
    shadowPaint.setColor(0x99000000);
    shadowPaint.setStrokeWidth(6f * density);
    centerPaint.setColor(0xB3FFFFFF);
    centerPaint.setStrokeWidth(1.5f * density);
    centerPaint.setPathEffect(
        new android.graphics.DashPathEffect(new float[] {8f * density, 6f * density}, 0f));
    handlePaint.setColor(0xFFFFB300);
    setContentDescription(ctx.getString(de.schliweb.makeacopy.R.string.book_split_hint));
  }

  public void setBitmap(Bitmap b) {
    bitmap = b;
    invalidate();
  }

  public void setFraction(double f) {
    fraction = BookSplit.clampFraction(f);
    invalidate();
  }

  public double getFraction() {
    return fraction;
  }

  /** Horizontal: the line runs across and cuts top from bottom. */
  public void setHorizontal(boolean h) {
    horizontal = h;
    invalidate();
  }

  public boolean isHorizontal() {
    return horizontal;
  }

  @Override
  protected void onDraw(@NonNull Canvas canvas) {
    super.onDraw(canvas);
    if (bitmap == null || bitmap.isRecycled()) return;
    float vw = getWidth() - getPaddingLeft() - getPaddingRight();
    float vh = getHeight() - getPaddingTop() - getPaddingBottom();
    if (vw <= 0 || vh <= 0) return;
    float s = Math.min(vw / bitmap.getWidth(), vh / bitmap.getHeight());
    float w = bitmap.getWidth() * s;
    float h = bitmap.getHeight() * s;
    float left = getPaddingLeft() + (vw - w) / 2f;
    float top = getPaddingTop() + (vh - h) / 2f;
    dst.set(left, top, left + w, top + h);
    canvas.drawBitmap(bitmap, null, dst, bmpPaint);
    if (horizontal) {
      canvas.drawLine(dst.left, dst.centerY(), dst.right, dst.centerY(), centerPaint);
    } else {
      canvas.drawLine(dst.centerX(), dst.top, dst.centerX(), dst.bottom, centerPaint);
    }
    if (horizontal) {
      float y = (float) (dst.top + fraction * dst.height());
      canvas.drawLine(dst.left, y, dst.right, y, shadowPaint);
      canvas.drawLine(dst.left, y, dst.right, y, linePaint);
      canvas.drawCircle(dst.centerX(), y, 12f * density, shadowPaint);
      canvas.drawCircle(dst.centerX(), y, 10f * density, handlePaint);
    } else {
      float x = (float) (dst.left + fraction * dst.width());
      canvas.drawLine(x, dst.top, x, dst.bottom, shadowPaint);
      canvas.drawLine(x, dst.top, x, dst.bottom, linePaint);
      canvas.drawCircle(x, dst.centerY(), 12f * density, shadowPaint);
      canvas.drawCircle(x, dst.centerY(), 10f * density, handlePaint);
    }
  }

  @SuppressLint("ClickableViewAccessibility")
  @Override
  public boolean onTouchEvent(MotionEvent e) {
    if (dst.width() <= 0) return super.onTouchEvent(e);
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
      case MotionEvent.ACTION_MOVE:
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
        setFraction(
            horizontal ? (e.getY() - dst.top) / dst.height() : (e.getX() - dst.left) / dst.width());
        return true;
      case MotionEvent.ACTION_UP:
      case MotionEvent.ACTION_CANCEL:
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        return true;
      default:
        return super.onTouchEvent(e);
    }
  }
}
