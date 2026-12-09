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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class OlderMediaSelectionTest {
    private val now = 1_700_000_000_000L

    private fun fileAt(name: String, dateModified: Long): ListFile = ListFile(
        path = "/storage/emulated/0/WhatsApp/Media/$name",
        name = name,
        sizeBytes = 1024L,
        dateModified = dateModified,
    )

    @Test
    fun selectsOnlyStrictlyOlderFileAndPreservesInstance() {
        val older = fileAt("older.mp4", now - 366L * MILLIS_PER_DAY)
        val exactBoundary = fileAt("exact.mp4", now - 365L * MILLIS_PER_DAY)
        val recent = fileAt("recent.mp4", now - 1L * MILLIS_PER_DAY)

        val result = filesOlderThan(listOf(older, exactBoundary, recent), days = 365, nowMillis = now)

        assertEquals(1, result.size)
        assertSame(older, result[0])
    }

    @Test
    fun omitsZeroDateModifiedEvenWhenBelowCutoff() {
        val unknownDate = fileAt("unknown.mp4", 0L)
        val negativeDate = fileAt("negative.mp4", -1L)
        val validOld = fileAt("old.mp4", now - 400L * MILLIS_PER_DAY)

        val result = filesOlderThan(listOf(unknownDate, negativeDate, validOld), days = 365, nowMillis = now)

        assertEquals(1, result.size)
        assertSame(validOld, result[0])
    }

    @Test
    fun nonPositiveDaysReturnsEmptyListWithoutThrowing() {
        val old = fileAt("old.mp4", now - 400L * MILLIS_PER_DAY)
        val files = listOf(old)

        assertTrue(filesOlderThan(files, days = 0, nowMillis = now).isEmpty())
        assertTrue(filesOlderThan(files, days = -1, nowMillis = now).isEmpty())
        assertTrue(filesOlderThan(files, days = Int.MIN_VALUE, nowMillis = now).isEmpty())
    }

    @Test
    fun cutoffBeforeEpochSelectsNothingWithPositiveDateModified() {
        val earliestPositive = fileAt("epoch_plus_1.mp4", 1L)
        val recent = fileAt("recent.mp4", now - 1L * MILLIS_PER_DAY)
        val files = listOf(earliestPositive, recent)

        // 36,500 days (~100 years) before 2023 yields a negative cutoff
        assertTrue(filesOlderThan(files, days = 36_500, nowMillis = now).isEmpty())
        // Also verify with a small nowMillis where 365 days is already before the epoch
        assertTrue(filesOlderThan(files, days = 365, nowMillis = 100L * MILLIS_PER_DAY).isEmpty())
    }

    @Test
    fun preservesInputOrderAndDoesNotMutateInputList() {
        val oldFirst = fileAt("old_first.mp4", now - 100L * MILLIS_PER_DAY)
        val recent = fileAt("recent.mp4", now - 5L * MILLIS_PER_DAY)
        val oldSecond = fileAt("old_second.mp4", now - 400L * MILLIS_PER_DAY)
        val exactBoundary = fileAt("exact.mp4", now - 30L * MILLIS_PER_DAY)
        val oldThird = fileAt("old_third.mp4", now - 31L * MILLIS_PER_DAY)

        val input = mutableListOf(oldFirst, recent, oldSecond, exactBoundary, oldThird)
        val snapshot = input.toList()

        val result = filesOlderThan(input, days = 30, nowMillis = now)

        assertEquals(listOf(oldFirst, oldSecond, oldThird), result)
        assertSame(oldFirst, result[0])
        assertSame(oldSecond, result[1])
        assertSame(oldThird, result[2])
        assertEquals(snapshot, input)
    }
}
