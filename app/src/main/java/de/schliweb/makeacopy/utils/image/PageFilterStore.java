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
import java.util.Collection;

/**
 * Escanea: the {@link PageFilter} of each page (by page id) and the last filter used, which new
 * pages start with. A page without a filter of its own follows the export options, as before.
 */
public final class PageFilterStore {

  /** Runtime file: page id → encoded filter. Not a user setting. */
  private static final String STORE_FILE = "escanea_page_filters";

  /** Setting in {@code export_options}: the filter new pages start with. */
  public static final String KEY_LAST_FILTER = "escanea_last_filter";

  private PageFilterStore() {}

  private static SharedPreferences store(@NonNull Context ctx) {
    return ctx.getApplicationContext().getSharedPreferences(STORE_FILE, Context.MODE_PRIVATE);
  }

  private static SharedPreferences main(@NonNull Context ctx) {
    return ctx.getApplicationContext()
        .getSharedPreferences(SettingsCatalog.PREFS_MAIN, Context.MODE_PRIVATE);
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
    main(ctx).edit().putString(KEY_LAST_FILTER, f.encode()).apply();
  }

  /** Gives every page in {@code pageIds} the filter {@code f}. */
  public static void putAll(
      @NonNull Context ctx, @NonNull Collection<String> pageIds, @NonNull PageFilter f) {
    SharedPreferences.Editor e = store(ctx).edit();
    String v = f.encode();
    for (String id : pageIds) if (id != null) e.putString(id, v);
    e.apply();
    main(ctx).edit().putString(KEY_LAST_FILTER, v).apply();
  }

  /** The filter new pages start with, or {@code null} before one was ever chosen. */
  @Nullable
  public static PageFilter last(@NonNull Context ctx) {
    return PageFilter.decode(main(ctx).getString(KEY_LAST_FILTER, null));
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
    SharedPreferences p = main(ctx);
    String mode = p.getString("pdf_bw_mode", null);
    if ("ROBUST".equalsIgnoreCase(mode) || "CLASSIC".equalsIgnoreCase(mode)) {
      return PageFilter.NONE.withKind(PageFilter.Kind.BW);
    }
    if ("GRAYSCALE".equalsIgnoreCase(mode)) return PageFilter.NONE.withKind(PageFilter.Kind.GRAY);
    if (DocumentCleanupMode.fromPreference(p.getString("document_cleanup_mode", null))
        == DocumentCleanupMode.ENHANCED) {
      return PageFilter.NONE.withKind(PageFilter.Kind.ENHANCED);
    }
    return PageFilter.NONE;
  }

  /**
   * Forgets every page not in {@code keep}, so the store does not grow with each scan. Call it off
   * the main thread.
   */
  public static void retainOnly(@NonNull Context ctx, @NonNull java.util.Set<String> keep) {
    SharedPreferences s = store(ctx);
    SharedPreferences.Editor e = s.edit();
    boolean changed = false;
    for (String id : s.getAll().keySet()) {
      if (!keep.contains(id)) {
        e.remove(id);
        changed = true;
      }
    }
    if (changed) e.apply();
  }
}
