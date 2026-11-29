package com.example.phonicsgarden.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class GameRouteTest {

    @Test
    fun `each game kind maps to its own route`() {
        assertEquals(BubblePop("a,s", true), gameRoute(GameKind.BUBBLE_POP, "a,s", true))
        assertEquals(FeedMonster("t", false), gameRoute(GameKind.FEED_MONSTER, "t", false))
        assertEquals(Tracing("", false), gameRoute(GameKind.TRACING, "", false))
        assertEquals(SoundItOut("p,i,n", false), gameRoute(GameKind.SOUND_IT_OUT, "p,i,n", false))
        assertEquals(SoundMatch("", true), gameRoute(GameKind.SOUND_MATCH, "", true))
    }

    @Test
    fun `every game kind has a route`() {
        GameKind.entries.forEach { gameRoute(it, "", false) }
    }
}
