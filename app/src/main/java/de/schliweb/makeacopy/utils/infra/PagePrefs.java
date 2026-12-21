/*
 * Copyright 2026 orcosto-lab (Escanea)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.utils.infra;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import java.util.Set;

/** Escanea: a small runtime preferences file that maps page ids to one value each. */
public final class PagePrefs {

  private PagePrefs() {}

  /** The private preferences file {@code fileName}. */
  @NonNull
  public static SharedPreferences open(@NonNull Context ctx, @NonNull String fileName) {
    return ctx.getApplicationContext().getSharedPreferences(fileName, Context.MODE_PRIVATE);
  }

  /** Forgets every page id not in {@code keep}. Call it off the main thread. */
  public static void retainOnly(@NonNull SharedPreferences prefs, @NonNull Set<String> keep) {
    SharedPreferences.Editor e = prefs.edit();
    boolean changed = false;
    for (String id : prefs.getAll().keySet()) {
      if (!keep.contains(id)) {
        e.remove(id);
        changed = true;
      }
    }
    if (changed) e.apply();
  }
}
