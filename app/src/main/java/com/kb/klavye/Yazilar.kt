package com.kb.klavye

import android.content.Context
import android.graphics.Typeface

/** Klavyede kullanılan Inter yazı tipi (SIL Open Font License 1.1). Tasarım tuvalindeki yazı tipiyle aynı. */
object Yazilar {
    var normal: Typeface = Typeface.DEFAULT
        private set
    var kalin: Typeface = Typeface.DEFAULT_BOLD
        private set
    private var yuklendi = false

    fun yukle(context: Context) {
        if (yuklendi) return
        runCatching {
            normal = Typeface.createFromAsset(context.assets, "yazi/inter_normal.ttf")
            kalin = Typeface.createFromAsset(context.assets, "yazi/inter_kalin.ttf")
        }
        yuklendi = true
    }
}
