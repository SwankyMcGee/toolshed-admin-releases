package com.learningtoolshed.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/* When the sync reads everything, and where a delta read starts. */
class SyncPlanTest {

    private val hour = 60 * 60 * 1000L
    private val now = 1_800_000_000_000L

    @Test
    fun `an empty cache always reads everything`() {
        assertTrue(SyncPlan.isFull(true, now - hour, now - hour, now))
    }

    @Test
    fun `no server mark reads everything`() {
        assertTrue(SyncPlan.isFull(false, 0L, now - hour, now))
    }

    @Test
    fun `a build that never ran a full read runs one`() {
        assertTrue(SyncPlan.isFull(false, now - hour, 0L, now))
    }

    @Test
    fun `a recent full read means a delta`() {
        assertFalse(SyncPlan.isFull(false, now - hour, now - hour, now))
    }

    @Test
    fun `twelve hours on, everything is read again`() {
        assertTrue(SyncPlan.isFull(false, now - hour, now - 12 * hour, now))
    }

    @Test
    fun `a clock that went backwards reads everything`() {
        assertTrue(SyncPlan.isFull(false, now - hour, now + hour, now))
    }

    @Test
    fun `a delta overlaps the last mark`() {
        assertEquals(now - SyncPlan.OVERLAP_MS, SyncPlan.since(now))
    }

    @Test
    fun `a delta never asks from zero, which means everything`() {
        assertEquals(1L, SyncPlan.since(1000L))
    }
}
