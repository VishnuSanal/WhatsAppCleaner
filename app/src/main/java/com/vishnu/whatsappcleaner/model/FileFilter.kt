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

package com.vishnu.whatsappcleaner.model

/** What the file list is sorted by; [label] is the user-facing name shown in the sort dialog. */
enum class SortBy(val label: String) {
    DATE("Date"),
    SIZE("Size"),
    NAME("Name"),
}

/**
 * The sort + date-range filter applied to the walked files before they reach the UI. Pure and
 * self-contained: [apply] never touches disk, so a sort/filter change is pure in-memory work.
 */
data class FileFilter(
    val sortBy: SortBy = SortBy.DATE,
    val descending: Boolean = true,
    val startDate: Long? = null,
    val endDate: Long? = null,
) {
    /** Sorts (and, for date-sort, date-ranges) [files] per this filter's criteria. */
    fun apply(files: List<ListFile>): List<ListFile> {
        val baseComparator: Comparator<ListFile> = when (sortBy) {
            SortBy.NAME -> compareBy { it.name }
            SortBy.SIZE -> compareBy { it.sizeBytes }
            SortBy.DATE -> compareBy { it.dateModified }
        }
        val comparator = if (descending) baseComparator.reversed() else baseComparator

        val filtered =
            if (sortBy == SortBy.DATE && startDate != null && endDate != null)
                files.filter { it.dateModified > startDate && it.dateModified < endDate }
            else files

        return filtered.sortedWith(comparator)
    }
}

const val MILLIS_PER_DAY: Long = 24L * 60L * 60L * 1000L

/**
 * Returns the subset of [files] whose [ListFile.dateModified] is valid (> 0) and strictly older
 * than [days] days before [nowMillis]. Preserves input order and returns the original instances.
 */
fun filesOlderThan(files: List<ListFile>, days: Int, nowMillis: Long): List<ListFile> {
    if (days <= 0) return emptyList()
    val cutoff = nowMillis - days.toLong() * MILLIS_PER_DAY
    return files.filter { it.dateModified > 0L && it.dateModified < cutoff }
}
