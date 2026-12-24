package com.example.themekit.data.ringtone

/** Một nhạc chuông. [tone] mô tả giai điệu để [ToneSynth] tạo file âm thanh (bản demo, chưa có server). */
data class Ringtone(
    val id: String,
    val title: String,
    /** Nhóm lọc: Bhakti / Mantras / Nature / Meditation. */
    val category: String,
    /** Dòng phụ ở màn Now playing, vd "Instrumental". */
    val subtitle: String,
    val durationSec: Int,
    /** Hai màu ARGB của ảnh bìa (gradient). */
    val coverColors: Pair<Long, Long>,
    val tone: ToneSpec,
)

/** Hành động người dùng chọn ở bottom sheet "Set as ...". */
enum class RingtoneAction { RINGTONE, NOTIFICATION, CONTACT }

/** Danh mục demo. Khi có API thật chỉ cần thay [RingtoneRepository.all]. */
internal object RingtoneCatalog {
    val categories = listOf("Bhakti", "Mantras", "Nature")

    private const val DURATION = 30

    val all: List<Ringtone> = listOf(
        Ringtone(
            id = "krishna_flute", title = "Krishna Flute", category = "Bhakti",
            subtitle = "Instrumental", durationSec = DURATION,
            coverColors = 0xFF3A2A6B to 0xFFE08A2B,
            tone = ToneSpec(
                bpm = 84, timbre = Timbre.FLUTE,
                melody = notes(
                    74 to 2f, 77 to 1f, 76 to 1f, 74 to 2f, 72 to 1f, 69 to 1f, 67 to 3f, -1 to 1f,
                    69 to 1f, 72 to 1f, 74 to 2f, 77 to 2f, 76 to 1f, 74 to 1f, 72 to 2f, 69 to 2f, -1 to 2f,
                ),
            ),
        ),
        Ringtone(
            id = "om_namah_shivaya", title = "Om Namah Shivaya", category = "Mantras",
            subtitle = "Chant", durationSec = DURATION,
            coverColors = 0xFF0F3B4C to 0xFF5E8BFF,
            tone = ToneSpec(
                bpm = 58, timbre = Timbre.PAD,
                melody = notes(50 to 4f, 57 to 4f, 50 to 2f, 53 to 2f, 57 to 4f, 55 to 4f, 50 to 4f),
            ),
        ),
        Ringtone(
            id = "morning_aarti", title = "Morning Aarti", category = "Bhakti",
            subtitle = "Devotional", durationSec = DURATION,
            coverColors = 0xFF7A2E1B to 0xFFFFB340,
            tone = ToneSpec(
                bpm = 96, timbre = Timbre.BELL,
                melody = notes(
                    72 to 1f, 76 to 1f, 79 to 1f, 76 to 1f, 72 to 2f, 67 to 2f,
                    69 to 1f, 72 to 1f, 76 to 2f, 74 to 2f, -1 to 2f,
                ),
            ),
        ),
        Ringtone(
            id = "evening_aarti", title = "Evening Aarti", category = "Bhakti",
            subtitle = "Devotional", durationSec = DURATION,
            coverColors = 0xFF3B1B52 to 0xFFFF7A59,
            tone = ToneSpec(
                bpm = 88, timbre = Timbre.BELL,
                melody = notes(
                    67 to 1f, 71 to 1f, 74 to 2f, 71 to 1f, 67 to 1f, 62 to 2f,
                    64 to 1f, 67 to 1f, 71 to 2f, 69 to 2f, -1 to 2f,
                ),
            ),
        ),
        Ringtone(
            id = "temple_bells", title = "Temple Bells", category = "Mantras",
            subtitle = "Meditation", durationSec = DURATION,
            coverColors = 0xFF1B3A2E to 0xFFD9B24C,
            tone = ToneSpec(
                bpm = 70, timbre = Timbre.BELL,
                melody = notes(84 to 2f, 79 to 2f, 76 to 2f, 72 to 3f, -1 to 1f, 84 to 1f, 88 to 1f, 84 to 2f, -1 to 2f),
            ),
        ),
        Ringtone(
            id = "gayatri_chant", title = "Gayatri Chant", category = "Mantras",
            subtitle = "Chant", durationSec = DURATION,
            coverColors = 0xFF4A1F2E to 0xFFFF8A3D,
            tone = ToneSpec(
                bpm = 64, timbre = Timbre.PAD,
                melody = notes(
                    55 to 3f, 59 to 1f, 62 to 4f, 59 to 2f, 57 to 2f, 55 to 4f, -1 to 1f,
                ),
            ),
        ),
        Ringtone(
            id = "forest_birds", title = "Forest Birds", category = "Nature",
            subtitle = "Ambient", durationSec = DURATION,
            coverColors = 0xFF0E3B2B to 0xFF7BD389,
            tone = ToneSpec(
                bpm = 120, timbre = Timbre.FLUTE,
                melody = notes(
                    88 to .5f, 91 to .5f, 88 to .5f, -1 to 1f, 93 to .5f, 91 to .5f, 88 to 1f, -1 to 2f,
                    91 to .5f, 95 to .5f, 93 to .5f, 91 to .5f, 88 to 1f, -1 to 2f,
                ),
            ),
        ),
        Ringtone(
            id = "ocean_calm", title = "Ocean Calm", category = "Nature",
            subtitle = "Ambient", durationSec = DURATION,
            coverColors = 0xFF0B2A4A to 0xFF3FC1C9,
            tone = ToneSpec(
                bpm = 56, timbre = Timbre.PAD,
                melody = notes(57 to 4f, 60 to 4f, 64 to 4f, 62 to 4f),
            ),
        ),
    )

    private fun notes(vararg n: Pair<Int, Float>) = n.map { Note(it.first, it.second) }
}
