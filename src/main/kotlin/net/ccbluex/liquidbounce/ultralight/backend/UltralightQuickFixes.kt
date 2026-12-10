package net.ccbluex.liquidbounce.ultralight.backend

import net.ccbluex.liquidbounce.utils.client.error.Instructions
import net.ccbluex.liquidbounce.utils.client.error.QuickFix

internal object UltralightQuickFixes {

    val DOWNLOAD_FAILED = QuickFix(
        description = "Ultralight could not be downloaded",
        whatYouNeed = Instructions(false) { _ ->
            arrayOf(
                "An internet connection",
                "Free space on the disk"
            )
        },
        whatToDo = Instructions(true) { _ ->
            arrayOf(
                "Check your internet connection",
                "Start LiquidBounce again",
                "If that fails, hold Shift while LiquidBounce starts and choose another browser"
            )
        }
    )

    val START_FAILED = QuickFix(
        description = "Ultralight could not start on this system",
        whatToDo = Instructions(false) { _ ->
            arrayOf("Hold Shift while LiquidBounce starts and choose another browser")
        }
    )

}
