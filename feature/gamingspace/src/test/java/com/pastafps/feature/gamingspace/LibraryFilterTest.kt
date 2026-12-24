package com.pastafps.feature.gamingspace

import com.pastafps.core.model.GameProfile
import com.pastafps.core.model.LibraryGame
import com.pastafps.feature.gamingspace.state.LibraryFilter
import com.pastafps.feature.gamingspace.state.applyFilter
import com.pastafps.feature.gamingspace.state.matchesSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterTest {

    private fun game(
        pkg: String,
        label: String,
        favorite: Boolean = false,
        categoryId: Long? = null,
        lastLaunch: Long? = null,
    ) = LibraryGame(
        packageName = pkg,
        label = label,
        addedAt = 0L,
        isFavorite = favorite,
        profile = GameProfile(categoryId = categoryId),
        categoryName = null,
        lastLaunchedAt = lastLaunch,
        launchCount = if (lastLaunch == null) 0 else 1,
    )

    private val library = listOf(
        game("com.a.alpha", "Alpha Racer", favorite = true, categoryId = 1L, lastLaunch = 100L),
        game("com.b.beta", "Beta Shooter", categoryId = 2L, lastLaunch = 300L),
        game("com.c.gamma", "Gamma Puzzle", favorite = true),
    )

    @Test
    fun all_filter_with_empty_query_keeps_everything() {
        assertEquals(3, library.applyFilter("", LibraryFilter.All).size)
    }

    @Test
    fun favorites_filter_keeps_only_favorites() {
        val result = library.applyFilter("", LibraryFilter.Favorites).map { it.packageName }
        assertEquals(listOf("com.a.alpha", "com.c.gamma"), result)
    }

    @Test
    fun recent_filter_excludes_never_played_and_sorts_newest_first() {
        val result = library.applyFilter("", LibraryFilter.Recent).map { it.packageName }
        assertEquals(listOf("com.b.beta", "com.a.alpha"), result)
    }

    @Test
    fun category_filter_matches_category_id() {
        val result = library.applyFilter("", LibraryFilter.Category(2L)).map { it.packageName }
        assertEquals(listOf("com.b.beta"), result)
    }

    @Test
    fun search_is_case_insensitive_and_matches_package_name() {
        assertEquals(listOf("com.c.gamma"), library.applyFilter("PUZZLE", LibraryFilter.All).map { it.packageName })
        assertEquals(listOf("com.b.beta"), library.applyFilter("b.beta", LibraryFilter.All).map { it.packageName })
    }

    @Test
    fun search_combines_with_filter() {
        assertTrue(library.applyFilter("beta", LibraryFilter.Favorites).isEmpty())
    }

    @Test
    fun matchesSearch_ignores_surrounding_whitespace() {
        assertTrue(matchesSearch("Alpha Racer", "com.a.alpha", "   alpha  "))
        assertFalse(matchesSearch("Alpha Racer", "com.a.alpha", "zzz"))
    }
}
