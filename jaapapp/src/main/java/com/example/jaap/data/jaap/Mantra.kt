package com.example.jaap.data.jaap

/** Một mantra để tụng. [coverAsset] là ảnh bìa trong `assets/content/` (ảnh thu nhỏ 328x284 cùng chủ đề). */
data class Mantra(
    val id: String,
    val title: String,
    val description: String,
    val coverAsset: String,
)

object MantraCatalog {
    val all: List<Mantra> = listOf(
        Mantra(
            id = "om_namah_shivaya", title = "Om Namah Shivaya",
            description = "“I bow to Shiva.” A sacred five-syllable mantra to quiet the mind and reconnect with your inner stillness.",
            coverAsset = "thumbs_328x284/shiva/9.jpg",
        ),
        Mantra(
            id = "ganesh_gayatri", title = "Ganesh Gayatri Mantra",
            description = "A prayer to Lord Ganesha, the remover of obstacles, chanted before beginning anything new.",
            coverAsset = "thumbs_328x284/ganesh/54.jpg",
        ),
        Mantra(
            id = "hare_krishna", title = "Hare Krishna Mahamantra",
            description = "The great mantra of devotion. Repeat it to fill the heart with joy, peace and love.",
            coverAsset = "thumbs_328x284/krishna/14.jpg",
        ),
        Mantra(
            id = "gayatri", title = "Gayatri Mantra",
            description = "A timeless Vedic hymn to the sun, invoking clarity, wisdom and light for the mind.",
            coverAsset = "thumbs_328x284/mantra_bhakti/87.jpg",
        ),
        Mantra(
            id = "mahamrityunjaya", title = "Mahamrityunjaya Mantra",
            description = "The healing mantra for protection, courage and well-being, offered to Shiva.",
            coverAsset = "thumbs_328x284/shiva/6.jpg",
        ),
    )

    fun get(id: String): Mantra? = all.firstOrNull { it.id == id }
}

/** Các mốc mục tiêu có sẵn ở màn chọn. */
val JaapTargets = listOf(11, 21, 51, 108)
