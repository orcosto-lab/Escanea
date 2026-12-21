/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.image;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import de.schliweb.makeacopy.settings.SettingsCatalog;
import de.schliweb.makeacopy.ui.export.ExportPrefsHelper;
import de.schliweb.makeacopy.utils.infra.PagePrefs;
import java.util.Collection;
import java.util.Set;

/**
 * Escanea: the {@link PageFilter} of each page (by page id) and the last filter used, which new
 * pages start with. A page without a filter of its own follows the export options, as before.
 */
public final class PageFilterStore {

  /** Runtime file: page id → encoded filter. Not a user setting. */
  private static final String STORE_FILE = "escanea_page_filters";

  /** Setting in {@code export_options}: the filter new pages start with. */
  public static final String KEY_LAST_FILTER = "escanea_last_filter";

  /**
   * Setting in {@code export_options}: what the export options amounted to when the last filter was
   * chosen. Once the export options change, new pages follow them again.
   */
  public static final String KEY_LAST_FILTER_OPTIONS = "escanea_last_filter_options";

  private PageFilterStore() {}

  private static SharedPreferences store(@NonNull Context ctx) {
    return PagePrefs.open(ctx, STORE_FILE);
  }

  private static SharedPreferences main(@NonNull Context ctx) {
    return PagePrefs.open(ctx, SettingsCatalog.PREFS_MAIN);
  }

  /** The page's own filter, or {@code null} when it follows the export options. */
  @Nullable
  public static PageFilter get(@NonNull Context ctx, @Nullable String pageId) {
    if (pageId == null) return null;
    return PageFilter.decode(store(ctx).getString(pageId, null));
  }

  /** Gives the page its filter and makes it the one new pages start with. */
  public static void put(@NonNull Context ctx, @Nullable String pageId, @NonNull PageFilter f) {
    if (pageId == null) return;
    store(ctx).edit().putString(pageId, f.encode()).apply();
    rememberLast(ctx, f.encode());
  }

  /** Gives every page in {@code pageIds} the filter {@code f}. */
  public static void putAll(
      @NonNull Context ctx, @NonNull Collection<String> pageIds, @NonNull PageFilter f) {
    SharedPreferences.Editor e = store(ctx).edit();
    String v = f.encode();
    for (String id : pageIds) if (id != null) e.putString(id, v);
    e.apply();
    rememberLast(ctx, v);
  }

  /**
   * The filter new pages start with, or {@code null} before one was ever chosen or once the export
   * options changed after that choice (then new pages follow the export options again).
   */
  @Nullable
  public static PageFilter last(@NonNull Context ctx) {
    SharedPreferences p = main(ctx);
    String chosenUnder = p.getString(KEY_LAST_FILTER_OPTIONS, null);
    if (chosenUnder == null || !chosenUnder.equals(fromExportOptions(ctx).encode())) return null;
    return PageFilter.decode(p.getString(KEY_LAST_FILTER, null));
  }

  private static void rememberLast(@NonNull Context ctx, @NonNull String encoded) {
    main(ctx)
        .edit()
        .putString(KEY_LAST_FILTER, encoded)
        .putString(KEY_LAST_FILTER_OPTIONS, fromExportOptions(ctx).encode())
        .apply();
  }

  /** A new page takes the last filter used (nothing before the first choice). */
  public static void assignLastTo(@NonNull Context ctx, @Nullable String pageId) {
    PageFilter last = last(ctx);
    if (pageId == null || last == null) return;
    store(ctx).edit().putString(pageId, last.encode()).apply();
  }

  /**
   * The filter the export options amount to, for showing a page without a filter of its own: the
   * cleanup and the output colour.
   */
  @NonNull
  public static PageFilter fromExportOptions(@NonNull Context ctx) {
    if (ExportPrefsHelper.isBlackWhiteOutput(ctx)) {
      return PageFilter.NONE.withKind(PageFilter.Kind.BW);
    }
    if (ExportPrefsHelper.isGrayscaleFromPdfMode(ctx)) {
      return PageFilter.NONE.withKind(PageFilter.Kind.GRAY);
    }
    if (ExportPrefsHelper.resolveCleanupMode(ctx) == DocumentCleanupMode.ENHANCED) {
      return PageFilter.NONE.withKind(PageFilter.Kind.ENHANCED);
    }
    return PageFilter.NONE;
  }

  /** Forgets the filters of pages not in {@code keep}. Call it off the main thread. */
  public static void retainOnly(@NonNull Context ctx, @NonNull Set<String> keep) {
    PagePrefs.retainOnly(store(ctx), keep);
  }
}
