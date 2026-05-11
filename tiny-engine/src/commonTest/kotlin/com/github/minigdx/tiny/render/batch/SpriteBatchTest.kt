package com.github.minigdx.tiny.render.batch

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpriteBatchTest {

    @Test
    fun new_batch_has_zero_vertices() {
        val batch = SpriteBatch()

        assertEquals(0, batch.vertexIndex)
        assertEquals(0, batch.uvsIndex)
        assertEquals(0, batch.numberOfVertex)
    }

    @Test
    fun add_sprite_increases_vertex_count() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)

        batch.add(instance)

        assertEquals(6, batch.numberOfVertex)
        assertEquals(18, batch.vertexIndex)
        assertEquals(12, batch.uvsIndex)
    }

    @Test
    fun add_multiple_sprites_increases_vertex_count() {
        val batch = SpriteBatch()
        val instance1 = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        val instance2 = SpriteBatchInstance().set(16, 0, 16, 16, 120, 100, false, false, 0f)

        batch.add(instance1)
        batch.add(instance2)

        assertEquals(12, batch.numberOfVertex)
        assertEquals(36, batch.vertexIndex)
        assertEquals(24, batch.uvsIndex)
    }

    @Test
    fun reset_clears_all_indices() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)

        batch.add(instance)
        batch.reset()

        assertEquals(0, batch.vertexIndex)
        assertEquals(0, batch.uvsIndex)
        assertEquals(0, batch.numberOfVertex)
    }

    @Test
    fun reset_clears_vertex_array() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)

        batch.add(instance)

        assertTrue(batch.vertex.any { it != 0f })

        batch.reset()

        assertTrue(batch.vertex.all { it == 0f })
    }

    @Test
    fun reset_clears_uvs_array() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)

        batch.add(instance)

        assertTrue(batch.uvs.any { it != 0f })

        batch.reset()

        assertTrue(batch.uvs.all { it == 0f })
    }

    @Test
    fun canAddInto_returns_true_when_not_full() {
        val batch = SpriteBatch()

        assertTrue(batch.canAddInto())
    }

    @Test
    fun add_writes_correct_vertex_data() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(0, 0, 16, 16, 100, 200, false, false, 0.5f)

        batch.add(instance)

        assertEquals(100f, batch.vertex[0])
        assertEquals(200f, batch.vertex[1])
        assertEquals(0.5f, batch.vertex[2])
    }

    @Test
    fun add_writes_correct_uv_data() {
        val batch = SpriteBatch()
        val instance = SpriteBatchInstance().set(10, 20, 16, 16, 100, 200, false, false, 0f)

        batch.add(instance)

        assertEquals(10f, batch.uvs[0])
        assertEquals(20f, batch.uvs[1])
    }

    @Test
    fun add_respects_flipX() {
        val batch1 = SpriteBatch()
        val batch2 = SpriteBatch()

        val normal = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        val flipped = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, true, false, 0f)

        batch1.add(normal)
        batch2.add(flipped)

        val uvs1 = batch1.uvs.take(12).toList()
        val uvs2 = batch2.uvs.take(12).toList()

        assertFalse(uvs1 == uvs2)
    }

    @Test
    fun add_respects_flipY() {
        val batch1 = SpriteBatch()
        val batch2 = SpriteBatch()

        val normal = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        val flipped = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, true, 0f)

        batch1.add(normal)
        batch2.add(flipped)

        val uvs1 = batch1.uvs.take(12).toList()
        val uvs2 = batch2.uvs.take(12).toList()

        assertFalse(uvs1 == uvs2)
    }

    @Test
    fun reset_then_add_starts_fresh() {
        val batch = SpriteBatch()
        val instance1 = SpriteBatchInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        val instance2 = SpriteBatchInstance().set(32, 32, 16, 16, 200, 200, false, false, 0f)

        batch.add(instance1)
        batch.reset()
        batch.add(instance2)

        assertEquals(200f, batch.vertex[0])
        assertEquals(200f, batch.vertex[1])
    }

    @Test
    fun max_sprite_per_batch_is_1000() {
        assertEquals(1000, SpriteBatch.MAX_SPRITE_PER_BATCH)
    }
}
