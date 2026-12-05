/*
 * Copyright (C) 2025 Vishnu Sanal T
 *
 * This file is part of WhatsAppCleaner.
 *
 * WhatsAppCleaner is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.vishnu.whatsappcleaner.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat

/**
 * Decides how WhatsApp media is accessed and reports whether the required access is granted.
 *
 * The app always uses the direct File API — there is no per-directory IPC, so the heavy folders
 * (Voice/Video Notes) read in a couple of seconds instead of the tens a SAF walk would take:
 *
 * - API <= 29 — legacy external storage via [Manifest.permission.READ_EXTERNAL_STORAGE] (+ the
 *   `requestLegacyExternalStorage` manifest flag, which opts API 29 out of scoped storage).
 * - API >= 30 — All Files Access ([Manifest.permission.MANAGE_EXTERNAL_STORAGE]). All Files
 *   Access also reaches `Android/media/<pkg>` (unlike `Android/data`).
 */
object Storage {

    enum class Mode { FILE_LEGACY, FILE_MANAGE }

    fun mode(): Mode = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q)
        Mode.FILE_LEGACY
    else
        Mode.FILE_MANAGE

    /** Whether the access required by the current [mode] has been granted. */
    fun isReady(context: Context): Boolean = when (mode()) {
        Mode.FILE_LEGACY ->
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED

        Mode.FILE_MANAGE ->
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                Environment.isExternalStorageManager()
    }
}
