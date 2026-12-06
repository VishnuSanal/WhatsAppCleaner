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

package com.vishnu.whatsappcleaner.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailsHeaderVisibilityTest {

    @Test
    fun deadZoneContentDoesNotCollapseHeader() {
        val snapshot = HeaderScrollSnapshot(
            isAtTop = false,
            viewportHeightPx = 500,
            estimatedContentHeightPx = 650
        )

        val visible = nextHeaderVisibility(
            currentlyVisible = true,
            snapshot = snapshot,
            bannerHeightPx = 200,
            collapseMarginPx = 24
        )

        assertTrue(visible)
    }

    @Test
    fun boundaryAndMarginControlCollapseThreshold() {
        val viewportHeightPx = 500
        val bannerHeightPx = 200
        val collapseMarginPx = 24
        val threshold = viewportHeightPx + bannerHeightPx + collapseMarginPx

        assertTrue(
            nextHeaderVisibility(
                currentlyVisible = true,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = false,
                    viewportHeightPx = viewportHeightPx,
                    estimatedContentHeightPx = threshold
                ),
                bannerHeightPx = bannerHeightPx,
                collapseMarginPx = collapseMarginPx
            )
        )

        assertFalse(
            nextHeaderVisibility(
                currentlyVisible = true,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = false,
                    viewportHeightPx = viewportHeightPx,
                    estimatedContentHeightPx = threshold + 1
                ),
                bannerHeightPx = bannerHeightPx,
                collapseMarginPx = collapseMarginPx
            )
        )

        assertFalse(
            nextHeaderVisibility(
                currentlyVisible = true,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = false,
                    viewportHeightPx = viewportHeightPx,
                    estimatedContentHeightPx = viewportHeightPx + bannerHeightPx + 1
                ),
                bannerHeightPx = bannerHeightPx
            )
        )
    }

    @Test
    fun hysteresisKeepsHeaderCollapsedUntilReturnedToTop() {
        val bannerHeightPx = 200
        val collapseMarginPx = 24

        // Enough content to collapse while banner is shown (viewport = 500, threshold = 724)
        var visible = nextHeaderVisibility(
            currentlyVisible = true,
            snapshot = HeaderScrollSnapshot(
                isAtTop = false,
                viewportHeightPx = 500,
                estimatedContentHeightPx = 750
            ),
            bannerHeightPx = bannerHeightPx,
            collapseMarginPx = collapseMarginPx
        )
        assertFalse(visible)

        // Viewport grows during banner shrink animation; threshold would now exceed content,
        // but header must remain collapsed while not at top.
        visible = nextHeaderVisibility(
            currentlyVisible = visible,
            snapshot = HeaderScrollSnapshot(
                isAtTop = false,
                viewportHeightPx = 700,
                estimatedContentHeightPx = 750
            ),
            bannerHeightPx = bannerHeightPx,
            collapseMarginPx = collapseMarginPx
        )
        assertFalse(visible)

        // Returning to top (scrolling back, switching to unscrolled/empty tab) expands header.
        visible = nextHeaderVisibility(
            currentlyVisible = visible,
            snapshot = HeaderScrollSnapshot(
                isAtTop = true,
                viewportHeightPx = 700,
                estimatedContentHeightPx = 750
            ),
            bannerHeightPx = bannerHeightPx,
            collapseMarginPx = collapseMarginPx
        )
        assertTrue(visible)

        // Empty tab snapshot also restores header from collapsed state.
        assertTrue(
            nextHeaderVisibility(
                currentlyVisible = false,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = true,
                    viewportHeightPx = 0,
                    estimatedContentHeightPx = 0
                ),
                bannerHeightPx = bannerHeightPx,
                collapseMarginPx = collapseMarginPx
            )
        )
    }

    @Test
    fun unmeasuredBannerOrViewportNeverCollapsesHeader() {
        assertTrue(
            nextHeaderVisibility(
                currentlyVisible = true,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = false,
                    viewportHeightPx = 500,
                    estimatedContentHeightPx = 2000
                ),
                bannerHeightPx = 0,
                collapseMarginPx = 24
            )
        )

        assertTrue(
            nextHeaderVisibility(
                currentlyVisible = true,
                snapshot = HeaderScrollSnapshot(
                    isAtTop = false,
                    viewportHeightPx = 0,
                    estimatedContentHeightPx = 2000
                ),
                bannerHeightPx = 200,
                collapseMarginPx = 24
            )
        )
    }

    @Test
    fun estimateListContentHeightHandlesEmptyAllVisibleAndPartialVisible() {
        assertEquals(0, estimateListContentHeight(0, emptyList(), 8))
        assertEquals(0, estimateListContentHeight(5, emptyList(), 8))

        // All 3 items visible: 100 + 140 + 120 + 2 * 10 = 380
        assertEquals(380, estimateListContentHeight(3, listOf(100, 140, 120), 10))

        // 6 total items, 3 visible with mixed heights (min = 90):
        // (120 + 90 + 150) + 3 * 90 + 5 * 8 = 360 + 270 + 40 = 670
        assertEquals(670, estimateListContentHeight(6, listOf(120, 90, 150), 8))
    }

    @Test
    fun estimateGridContentHeightHandlesEmptyInvalidColumnsPartialAndExactRows() {
        assertEquals(0, estimateGridContentHeight(0, 3, emptyList(), 8))
        assertEquals(0, estimateGridContentHeight(10, 0, listOf(150), 8))
        assertEquals(0, estimateGridContentHeight(10, -2, listOf(150), 8))
        assertEquals(0, estimateGridContentHeight(10, 3, emptyList(), 8))

        // 10 items across 3 columns = 4 rows: 4 * 150 + 3 * 8 = 624
        assertEquals(624, estimateGridContentHeight(10, 3, listOf(150, 155, 150), 8))

        // 9 items across 3 columns = 3 rows: 3 * 150 + 2 * 8 = 466
        assertEquals(466, estimateGridContentHeight(9, 3, listOf(150, 150), 8))

        // Single row: 2 items across 3 columns = 1 row, no inter-row spacing
        assertEquals(150, estimateGridContentHeight(2, 3, listOf(150, 150), 8))
    }
}
