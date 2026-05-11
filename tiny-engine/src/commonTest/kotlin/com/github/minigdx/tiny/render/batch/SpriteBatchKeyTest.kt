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

class SpriteBatchKeyTest {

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
    private val clipper1 = Clipper(100, 100).set(0, 0, 50, 50)
    private val clipper2 = Clipper(100, 100).set(10, 10, 30, 30)
    private val palette1 = arrayOf(0, 1, 2, 3)
    private val palette2 = arrayOf(3, 2, 1, 0)

    @Test
    fun equals_two_keys_with_same_values_are_equal() {
        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette1.copyOf(), clipper1)

        assertTrue(key1 == key2)
        assertEquals(key1.hashCode(), key2.hashCode())
    }

    @Test
    fun equals_two_keys_with_different_spritesheet_are_not_equal() {
        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet2, 0xFFFF, palette1, clipper1)

        assertFalse(key1 == key2)
    }

    @Test
    fun equals_two_keys_with_different_dither_are_not_equal() {
        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0x0000, palette1, clipper1)

        assertFalse(key1 == key2)
    }

    @Test
    fun equals_two_keys_with_different_palette_are_not_equal() {
        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette2, clipper1)

        assertFalse(key1 == key2)
    }

    @Test
    fun equals_two_keys_with_different_clipper_are_not_equal() {
        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette1, clipper2)

        assertFalse(key1 == key2)
    }

    @Test
    fun hashCode_null_clipper_does_not_throw_NPE() {
        val key = SpriteBatchKey()
        key.reset()

        val hashCode = key.hashCode()

        assertTrue(hashCode >= 0)
    }

    @Test
    fun equals_null_clipper_comparison() {
        val key1 = SpriteBatchKey()
        key1.reset()

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette1, clipper1)

        assertFalse(key1 == key2)
        assertFalse(key2 == key1)
    }

    @Test
    fun set_creates_palette_copy() {
        val originalPalette = arrayOf(0, 1, 2, 3)
        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, originalPalette, clipper1)

        originalPalette[0] = 99

        val keyPalette = key.palette
        assertEquals(0, keyPalette[0])
        assertNotEquals(originalPalette[0], keyPalette[0])
    }

    @Test
    fun reset_clears_all_fields() {
        val key = SpriteBatchKey()
        key.set(sheet1, 0xFFFF, palette1, clipper1)

        key.reset()

        assertEquals(null, key._spriteSheet)
        assertEquals(0, key.dither)
        assertTrue(key.palette.isEmpty())
        assertEquals(null, key.clipper)
    }

    @Test
    fun hashCode_properly_batches_different_spritesheets() {
        val map = mutableMapOf<SpriteBatchKey, String>()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet2, 0xFFFF, palette1, clipper1)

        map[key1] = "sheet1"
        map[key2] = "sheet2"

        assertEquals(2, map.size)
        assertEquals("sheet1", map[key1])
        assertEquals("sheet2", map[key2])
    }

    @Test
    fun hashCode_properly_batches_different_clippers() {
        val map = mutableMapOf<SpriteBatchKey, String>()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette1, clipper2)

        map[key1] = "clipper1"
        map[key2] = "clipper2"

        assertEquals(2, map.size)
        assertEquals("clipper1", map[key1])
        assertEquals("clipper2", map[key2])
    }

    @Test
    fun hashCode_properly_batches_different_palettes() {
        val map = mutableMapOf<SpriteBatchKey, String>()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette2, clipper1)

        map[key1] = "palette1"
        map[key2] = "palette2"

        assertEquals(2, map.size)
        assertEquals("palette1", map[key1])
        assertEquals("palette2", map[key2])
    }

    @Test
    fun hashCode_properly_groups_same_keys() {
        val map = mutableMapOf<SpriteBatchKey, MutableList<Int>>()

        val key1 = SpriteBatchKey()
        key1.set(sheet1, 0xFFFF, palette1, clipper1)

        val key2 = SpriteBatchKey()
        key2.set(sheet1, 0xFFFF, palette1.copyOf(), clipper1)

        map.getOrPut(key1) { mutableListOf() }.add(1)
        map.getOrPut(key2) { mutableListOf() }.add(2)

        assertEquals(1, map.size)
        assertEquals(listOf(1, 2), map.values.first())
    }
}
