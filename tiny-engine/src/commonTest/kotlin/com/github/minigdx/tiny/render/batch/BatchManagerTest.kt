package com.github.minigdx.tiny.render.batch

import com.github.minigdx.tiny.graphic.Clipper
import com.github.minigdx.tiny.graphic.PixelArray
import com.github.minigdx.tiny.resources.ResourceType
import com.github.minigdx.tiny.resources.SpriteSheet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class BatchManagerTest {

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
    private val clipper = Clipper(100, 100)
    private val palette = arrayOf(0, 1, 2, 3)

    @Test
    fun submit_same_key_groups_into_same_batch() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette.copyOf(), clipper)
        val instance2 = manager.createInstance().set(16, 0, 16, 16, 120, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
            assertEquals(12, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun submit_different_spritesheet_creates_separate_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet2, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
            assertEquals(6, batch.numberOfVertex)
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun submit_different_clipper_creates_separate_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val clipper1 = Clipper(100, 100).set(0, 0, 50, 50)
        val clipper2 = Clipper(100, 100).set(10, 10, 30, 30)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper1)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette, clipper2)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun submit_different_palette_creates_separate_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val palette1 = arrayOf(0, 1, 2, 3)
        val palette2 = arrayOf(3, 2, 1, 0)

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0xFFFF, palette2, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun submit_different_dither_creates_separate_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)

        val key2 = manager.createKey()
        key2.set(sheet1, 0x0000, palette, clipper)
        val instance2 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
        }

        assertEquals(2, batchCount)
    }

    @Test
    fun consumeAllBatches_clears_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key = manager.createKey()
        key.set(sheet1, 0xFFFF, palette, clipper)
        val instance = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key, instance)

        var firstConsumeCount = 0
        manager.consumeAllBatches { _, _ -> firstConsumeCount++ }

        var secondConsumeCount = 0
        manager.consumeAllBatches { _, _ -> secondConsumeCount++ }

        assertEquals(1, firstConsumeCount)
        assertEquals(0, secondConsumeCount)
    }

    @Test
    fun clear_clears_all_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key = manager.createKey()
        key.set(sheet1, 0xFFFF, palette, clipper)
        val instance = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key, instance)

        manager.clear()

        var consumeCount = 0
        manager.consumeAllBatches { _, _ -> consumeCount++ }

        assertEquals(0, consumeCount)
    }

    @Test
    fun multiple_frames_isolate_batches() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key1 = manager.createKey()
        key1.set(sheet1, 0xFFFF, palette, clipper)
        val instance1 = manager.createInstance().set(0, 0, 16, 16, 100, 100, false, false, 0f)
        manager.submit(key1, instance1)
        manager.consumeAllBatches { _, batch ->
            assertEquals(6, batch.numberOfVertex)
        }

        val key2 = manager.createKey()
        key2.set(sheet2, 0xFFFF, palette, clipper)
        val instance2 = manager.createInstance().set(16, 16, 16, 16, 200, 200, false, false, 0f)
        manager.submit(key2, instance2)

        var batchCount = 0
        manager.consumeAllBatches { key, batch ->
            batchCount++
            assertEquals(sheet2.index, key.spriteSheet.index)
            assertEquals(6, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }

    @Test
    fun batch_is_reused_from_pool() {
        val manager = BatchManager(
            keyGenerator = { SpriteBatchKey() },
            instanceGenerator = { SpriteBatchInstance() },
            batchGenerator = { SpriteBatch() },
        )

        val key = manager.createKey()
        key.set(sheet1, 0xFFFF, palette, clipper)

        for (i in 1..10) {
            val instance = manager.createInstance()
            instance.set(0, 0, 16, 16, i * 10, 100, false, false, 0f)
            manager.submit(key, instance)
        }

        var batchCount = 0
        manager.consumeAllBatches { _, batch ->
            batchCount++
            assertEquals(60, batch.numberOfVertex)
        }

        assertEquals(1, batchCount)
    }
}
