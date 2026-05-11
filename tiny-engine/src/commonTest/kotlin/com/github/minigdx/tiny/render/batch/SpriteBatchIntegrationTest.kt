package com.github.minigdx.tiny.render.batch

import com.github.minigdx.tiny.ColorIndex
import com.github.minigdx.tiny.graphic.Clipper
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.SpriteSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SpriteBatchIntegrationTest {

    private fun createSpriteSheet(index: Int): SpriteSheet {
        return SpriteSheet(
            version = 1,
            index = index,
            name = "test$index",
            type = ResourceType.GAME_SPRITESHEET,
            pixels = PixelArray(16, 16),
            width = 16,
            height = 16,
        )
    }

    private val sheet1 = createSpriteSheet(1)
    private val sheet2 = createSpriteSheet(2)

    @Test
    fun different_spritesheets_create_different_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet2, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 200, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(6, batch.numberOfVertex)
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun different_clippers_create_different_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper1 = Clipper(100, 100).set(0, 0, 50, 50)
        val clipper2 = Clipper(100, 100).set(10, 10, 30, 30)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper1)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper2)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 200, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun different_palettes_create_different_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette1 = arrayOf(0, 1, 2, 3)
        val palette2 = arrayOf(3, 2, 1, 0)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette2, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 200, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun palette_modification_does_not_pollute_submitted_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)

        palette[0] = 99
        palette[1] = 98

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette.copyOf(), clipper)

        assertFalse(key1 == key2)
        assertNotEquals(key1.palette[0], key2.palette[0])
        assertEquals(0, key1.palette[0])
        assertEquals(99, key2.palette[0])
    }

    @Test
    fun same_key_groups_instances_together() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        for (i in 0..9) {
            val key = manager.createKey()
            key.set(sheet1, 0xFFFF, palette.copyOf(), clipper)
            val instance = manager.createInstance()
            instance.set(0, 0, 16, 16, i * 16, 100, false, false, 0f)
            manager.submit(key, instance)
        }

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(60, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun flipX_does_not_affect_batch_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 200, 100, true, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun flipY_does_not_affect_batch_key() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 200, 100, false, true, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun same_frame_multiple_render_states() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 10, 10, false, false, 0f)
        manager.submit(key1, instance1)

        val clipper2 = Clipper(100, 100).set(10, 10, 50, 50)
        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper2)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 20, 20, true, false, 0f)
        manager.submit(key2, instance2)

        val palette2 = arrayOf(3, 2, 1, 0)
        val key3 = manager.createKey()
        key3.set(sheet2, 0x0000, palette2, clipper)
        val instance3 = manager.createInstance().set(0, 0, 16, 16, 30, 30, false, true, 0f)
        manager.submit(key3, instance3)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
        }

        assertEquals(3, batchCount)
    }

    @Test
    fun batch_reset_clears_data() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper = Clipper(100, 100)
        val palette = arrayOf(0, 1, 2, 3)

        val key = manager.createKey()
        key.set(sheet1, 0xFFFF, palette, clipper)
        val instance = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key, instance)

        manager.consumeAllBatches { _, batch ->
            assertTrue(batch.vertex.any { it != 0f })
            assertTrue(batch.uvs.any { it != 0f })
        }

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(32, 32, 16, 16, 200, 200, false, false, 0f)
        manager.submit(key2, instance2)

        manager.consumeAllBatches { _, batch ->
            assertEquals(200f, batch.vertex[0])
            assertEquals(200f, batch.vertex[1])
            assertTrue(batch.vertex.slice(18 until batch.vertex.size).all { it == 0f })
        }
    }

    @Test
    fun key_hashCode_does_not_throw_with_null_clipper() {
        val key = SpriteBatchKey()
        key.reset()

        val hashCode = key.hashCode()

        assertTrue(hashCode >= 0)
    }

    @Test
    fun key_equals_handles_null_clipper() {
        val key1 = SpriteBatchKey()
        key1.reset()

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, arrayOf(0, 1, 2, 3), Clipper(100, 100))

        assertFalse(key1 == key2)
        assertFalse(key2 == key1)
    }

    @Test
    fun spriteBatchInstance_flipX_affects_uvs() {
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
    fun spriteBatchInstance_flipY_affects_uvs() {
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
}
