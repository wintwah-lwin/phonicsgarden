package com.example.phonicsgarden.ui.games.blend

import androidx.annotation.DrawableRes
import com.example.phonicsgarden.R

/** The drawn picture for each Sound It Out word (res/drawable/blend_<word>.png). */
object BlendPictures {
    private val pictures: Map<String, Int> = mapOf(
        "cat" to R.drawable.blend_cat, "hat" to R.drawable.blend_hat, "bat" to R.drawable.blend_bat,
        "dog" to R.drawable.blend_dog, "log" to R.drawable.blend_log, "sun" to R.drawable.blend_sun,
        "bus" to R.drawable.blend_bus, "cup" to R.drawable.blend_cup, "pig" to R.drawable.blend_pig,
        "pin" to R.drawable.blend_pin, "bed" to R.drawable.blend_bed, "pen" to R.drawable.blend_pen,
        "hen" to R.drawable.blend_hen, "net" to R.drawable.blend_net, "jam" to R.drawable.blend_jam,
        "box" to R.drawable.blend_box, "mop" to R.drawable.blend_mop, "pot" to R.drawable.blend_pot,
        "van" to R.drawable.blend_van, "bug" to R.drawable.blend_bug, "pan" to R.drawable.blend_pan,
        "ant" to R.drawable.blend_ant, "tap" to R.drawable.blend_tap
    )

    @DrawableRes
    fun drawableFor(word: String): Int? = pictures[word]
}
