/*
 * Copyright 2026 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.camera;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import de.schliweb.makeacopy.ui.BaseViewModel;

/**
 * ViewModel for managing camera-related operations within a specific fragment or activity. Inherits
 * from BaseViewModel to provide lifecycle-aware operations and LiveData management. This ViewModel
 * handles the state of camera permissions and image path updates.
 */
public class CameraViewModel extends BaseViewModel {

  private final MutableLiveData<Boolean> mCameraPermissionGranted;
  private final MutableLiveData<String> mImagePath = new MutableLiveData<>();

  public CameraViewModel() {
    super("Camera Fragment");

    mCameraPermissionGranted = new MutableLiveData<>();
    mCameraPermissionGranted.setValue(false);
  }

  /**
   * Checks whether the camera permission is granted.
   *
   * @return A LiveData object containing a Boolean value indicating if the camera permission is
   *     granted. Returns true if the permission is granted, false otherwise.
   */
  public LiveData<Boolean> isCameraPermissionGranted() {
    return mCameraPermissionGranted;
  }

  /**
   * Updates the camera permission status.
   *
   * @param granted A boolean value indicating whether the camera permission has been granted. Pass
   *     true if the permission is granted, false otherwise.
   */
  public void setCameraPermissionGranted(boolean granted) {
    mCameraPermissionGranted.setValue(granted);
  }

  /**
   * Retrieves the LiveData object representing the image path. The image path is expected to be
   * updated when a new image is captured or selected.
   *
   * @return A MutableLiveData object containing the current image path as a String.
   */
  public MutableLiveData<String> getImagePath() {
    return mImagePath;
  }

  /**
   * Updates the image path stored in the ViewModel.
   *
   * @param path The new image path as a String. This value is used to update the current image
   *     path.
   */
  public void setImagePath(String path) {
    mImagePath.setValue(path);
  }

  /**
   * Holds an incoming Uri (image or PDF) shared from another app via ACTION_SEND/ACTION_VIEW. The
   * CameraFragment consumes this once on startup to feed the existing import pipeline.
   */
  private Uri pendingShareUri;

  /** Optional MIME type associated with {@link #pendingShareUri}. May be null. */
  private String pendingShareMime;

  public void setPendingShare(Uri uri, String mime) {
    this.pendingShareUri = uri;
    this.pendingShareMime = mime;
  }

  public Uri getPendingShareUri() {
    return pendingShareUri;
  }

  public String getPendingShareMime() {
    return pendingShareMime;
  }

  public void clearPendingShare() {
    this.pendingShareUri = null;
    this.pendingShareMime = null;
  }

  // Escanea: photos picked together wait here and go through Crop -> OCR -> Export one by one,
  // each appended to the open document as a new page.
  private final java.util.ArrayDeque<Uri> importQueue = new java.util.ArrayDeque<>();
  private int importQueueTotal = 0;
  private final java.util.Set<Uri> bookHalves = new java.util.HashSet<>();

  /** Escanea: queues the photos that follow the first one of a multi-photo pick. */
  public void setImportQueue(java.util.List<Uri> rest, int total) {
    importQueue.clear();
    if (rest != null) importQueue.addAll(rest);
    importQueueTotal = importQueue.isEmpty() ? 0 : total;
  }

  /** Escanea: next queued photo, or null when none is left. */
  public Uri pollImportQueue() {
    Uri next = importQueue.poll();
    if (next == null) importQueueTotal = 0;
    return next;
  }

  public boolean hasQueuedImports() {
    return !importQueue.isEmpty();
  }

  /** Escanea: 1-based position of the photo that {@link #pollImportQueue()} returned last. */
  public int importQueuePosition() {
    return importQueueTotal - importQueue.size();
  }

  public int importQueueTotal() {
    return importQueueTotal;
  }

  /**
   * Escanea: puts {@code uris} at the front of the import queue, in order (the halves of a split
   * book spread: left, then right). They are marked as book halves, so they are not split again.
   */
  public void prependBookHalves(java.util.List<Uri> uris) {
    if (uris == null || uris.isEmpty()) return;
    int pending = importQueue.size();
    for (int i = uris.size() - 1; i >= 0; i--) importQueue.addFirst(uris.get(i));
    bookHalves.addAll(uris);
    importQueueTotal = (pending == 0) ? uris.size() : importQueueTotal + uris.size();
  }

  /** Escanea: true when {@code uri} is one half of a split book spread. */
  public boolean isBookHalf(Uri uri) {
    return uri != null && bookHalves.contains(uri);
  }

  // Escanea: "use for the next pages too" with "None" on the suggested-size screen; lasts until
  // the document is closed.
  private volatile boolean sizeSuggestionsMuted;

  public boolean isSizeSuggestionsMuted() {
    return sizeSuggestionsMuted;
  }

  public void setSizeSuggestionsMuted(boolean muted) {
    sizeSuggestionsMuted = muted;
  }

  /** Escanea: forgets the queued photos and the book halves (a pick that was given up). */
  public void clearImportQueue() {
    importQueue.clear();
    importQueueTotal = 0;
    bookHalves.clear();
  }

  /**
   * True when the current image was loaded via gallery import or share (ACTION_SEND/ACTION_VIEW),
   * false when it originated from a live camera capture or PDF rendering. Used by the cropping UI
   * to decide whether to apply the "already-cropped" detector fallback heuristic, which must only
   * affect imported/shared images and never live scans.
   */
  private boolean imageSourceIsImported = false;

  public void setImageSourceIsImported(boolean imported) {
    this.imageSourceIsImported = imported;
  }

  public boolean isImageSourceImported() {
    return imageSourceIsImported;
  }
}
