package com.nothing.glyphbattery.glyph

import com.nothing.glyphbattery.model.AnimationMode
import com.nothing.glyphbattery.model.ChargeCompleteAction
import com.nothing.glyphbattery.model.FillMode
import com.nothing.glyphbattery.model.GlyphSettings
import com.nothing.glyphbattery.model.GlyphZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlyphFramesTest {
    @Test
    fun `off frame clears all 36 channels`() {
        val frame = GlyphFrames.off()

        assertEquals(36, frame.size)
        assertTrue(frame.all { it == 0 })
    }

    @Test
    fun `full circular battery lights all channels`() {
        val frame = GlyphFrames.static(
            100,
            GlyphSettings(fillMode = FillMode.CIRCULAR, brightness = 100)
        )

        assertEquals(36, frame.count { it == 4000 })
    }

    @Test
    fun `zero battery always creates an off frame`() {
        val frame = GlyphFrames.static(
            0,
            GlyphSettings(fillMode = FillMode.SINGLE, selectedZone = GlyphZone.ZONE_C)
        )

        assertTrue(frame.all { it == 0 })
    }

    @Test
    fun `Phone 4a battery mapping fills six white channels in ten-percent steps`() {
        val expectedCounts = mapOf(
            11 to 1, 20 to 1, 21 to 2, 30 to 2, 31 to 3, 40 to 3,
            41 to 4, 50 to 4, 51 to 5, 60 to 5, 61 to 6, 70 to 6, 100 to 6
        )

        expectedCounts.forEach { (percent, count) ->
            val frame = GlyphFrames.phone4aBattery(percent, brightness = 100)

            assertEquals("percent=$percent", GlyphFrames.PHONE_4A_CHANNEL_COUNT, frame.size)
            assertEquals("percent=$percent", count, frame.count { it == 4000 })
            assertEquals(
                "percent=$percent",
                (5 downTo 6 - count).toSet(),
                frame.indices.filter { frame[it] == 4000 }.toSet()
            )
        }
    }

    @Test
    fun `Phone 4a critical warning frame uses only the bottom white channel`() {
        assertTrue(GlyphFrames.phone4aBattery(10, brightness = 100).all { it == 0 })

        val critical = GlyphFrames.phone4aCritical(brightness = 100)

        assertEquals(GlyphFrames.PHONE_4A_CHANNEL_COUNT, critical.size)
        assertEquals(setOf(5), critical.indices.filter { critical[it] > 0 }.toSet())
    }

    @Test
    fun `Phone 4a animation frames use six channels and configured brightness`() {
        val frames = GlyphFrames.phone4aAnimationFrames(
            40,
            GlyphSettings(brightness = 40)
        )

        assertEquals(GlyphFrames.PHONE_4A_CHANNEL_COUNT, frames.channelCount)
        assertEquals(6, frames.staticFrame.size)
        assertEquals(3, frames.staticFrame.count { it == 1600 })
        assertEquals(listOf(5, 4, 3), frames.completedChannels)
        assertEquals(2, frames.nextChannel)
        assertEquals(3, frames.progress(0).count { it == 1600 })
        assertEquals(4, frames.progress(800).count { it > 0 })
        assertTrue(frames.progress(800).all { it in 0..1600 })
    }

    @Test
    fun `Phone 4a charge completion honors the configured turn-off action`() {
        val turnOff = GlyphFrames.phone4aChargeComplete(
            GlyphSettings(chargeCompleteAction = ChargeCompleteAction.TURN_OFF)
        )
        val allZones = GlyphFrames.phone4aChargeComplete(
            GlyphSettings(chargeCompleteAction = ChargeCompleteAction.ALL_ZONES)
        )
        val zoneC = GlyphFrames.phone4aChargeComplete(
            GlyphSettings(
                chargeCompleteAction = ChargeCompleteAction.SINGLE_ZONE,
                chargeCompleteZone = GlyphZone.ZONE_C
            )
        )

        assertTrue(turnOff.all { it == 0 })
        assertEquals(6, allZones.count { it == 400 })
        assertEquals(6, zoneC.count { it == 400 })
    }

    @Test
    fun `low nonzero battery lights exactly one channel without stale channels`() {
        val settings = GlyphSettings(
            fillMode = FillMode.SINGLE,
            selectedZone = GlyphZone.ZONE_B,
            animationMode = AnimationMode.WAVE
        )

        assertEquals(1, GlyphFrames.activeChannels(10, settings).size)
        assertEquals(1, GlyphFrames.static(10, settings).count { it == 4000 })
        assertEquals(35, GlyphFrames.static(10, settings).count { it == 0 })
    }

    @Test
    fun `one percent still lights one channel`() {
        val frame = GlyphFrames.static(
            1,
            GlyphSettings(fillMode = FillMode.SINGLE, selectedZone = GlyphZone.ZONE_C)
        )

        assertEquals(1, frame.count { it == 4000 })
        assertEquals(35, frame.count { it == 0 })
    }

    @Test
    fun `single-zone charge completion lights only selected zone`() {
        val frame = GlyphFrames.chargeComplete(
            GlyphSettings(
                chargeCompleteAction = ChargeCompleteAction.SINGLE_ZONE,
                chargeCompleteZone = GlyphZone.ZONE_B
            )
        )

        assertEquals(5, frame.count { it == 400 })
        assertEquals(31, frame.count { it == 0 })
    }

    @Test
    fun `turn-off charge completion is a complete zero frame`() {
        val frame = GlyphFrames.chargeComplete(
            GlyphSettings(chargeCompleteAction = ChargeCompleteAction.TURN_OFF)
        )

        assertTrue(frame.all { it == 0 })
    }
}
