package com.luniva

import com.luniva.audio.timer.SleepTimerState
import com.luniva.data.models.SoundCategory
import com.luniva.data.models.SoundIllustrationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pure JVM unit verification suite (runs fully offline without Robolectric network downloads).
 */
class LunivaUnitVerificationTest {

    private val expectedSoundFiles = listOf(
        "hair_dryer.wav",
        "washing_machine.wav",
        "vacuum_cleaner.wav",
        "electric_fan.wav",
        "shower.wav",
        "air_conditioner.wav",
        "car_engine.wav",
        "train.wav",
        "heartbeat.wav",
        "womb_sound.wav",
        "gentle_shushing.wav",
        "soft_breathing.wav",
        "white_noise.wav",
        "rain.wav",
        "ocean_waves.wav",
        "flowing_water.wav",
        "forest.wav",
        "wind.wav",
        "birds.wav",
        "music_box.wav",
        "gentle_piano.wav",
        "lullaby.wav"
    )

    @Test
    fun all22LocalWavAssetsExistAndHaveValidRiffWaveHeaders() {
        val soundsDir = File("src/main/assets/sounds")
        assertTrue("Expected assets/sounds directory to exist at ${soundsDir.absolutePath}", soundsDir.isDirectory)

        expectedSoundFiles.forEach { fileName ->
            val wavFile = File(soundsDir, fileName)
            assertTrue("Missing audio asset: $fileName", wavFile.exists())
            assertTrue("Audio asset $fileName must be non-empty", wavFile.length() > 4096L)

            val header = wavFile.inputStream().use { input ->
                val bytes = ByteArray(12)
                assertEquals(12, input.read(bytes))
                String(bytes, 0, 4) + String(bytes, 8, 4)
            }
            assertEquals("Invalid WAV header for $fileName", "RIFFWAVE", header)
        }
    }

    @Test
    fun catalogDefines4CategoriesAnd22UniqueIllustrations() {
        assertEquals(4, SoundCategory.entries.size)
        assertEquals(22, SoundIllustrationType.entries.size)
    }

    @Test
    fun sleepTimerFormatsMinutesAndHoursAccurately() {
        val fifteenMin = SleepTimerState(isActive = true, totalDurationMs = 900_000L, remainingMs = 899_100L)
        assertEquals("15:00", fifteenMin.formattedRemaining())

        val ninetyMin = SleepTimerState(isActive = true, totalDurationMs = 5_400_000L, remainingMs = 5_400_000L)
        assertEquals("1:30:00", ninetyMin.formattedRemaining())

        val inactive = SleepTimerState()
        assertEquals("00:00", inactive.formattedRemaining())
    }

    @Test
    fun designSpecMarkdownExistsInProjectRoot() {
        val specFile = File("../LUNIVA_DESIGN_SPEC.md")
        assertTrue("LUNIVA_DESIGN_SPEC.md must exist in project root", specFile.exists() && specFile.length() > 1000L)
    }

    @Test
    fun miniPlayerComponentContainsNoProgressOrSeekBar() {
        val componentsFile = File("src/main/java/com/luniva/features/common/LunivaComponents.kt")
        assertTrue(componentsFile.exists())
        val content = componentsFile.readText()
        val miniPlayerSource = content.substringAfter("fun LunivaMiniPlayer(")
        assertTrue("Mini-player must not use LinearProgressIndicator", !miniPlayerSource.contains("LinearProgressIndicator"))
        assertTrue("Mini-player must not use CircularProgressIndicator", !miniPlayerSource.contains("CircularProgressIndicator"))
        assertTrue("Mini-player must not use Slider", !miniPlayerSource.contains("Slider("))
    }
}
