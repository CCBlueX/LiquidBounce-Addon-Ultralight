package net.ccbluex.liquidbounce.ultralight

import net.ccbluex.liquidbounce.features.addon.LiquidBounceAddon
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendProvider
import net.ccbluex.liquidbounce.ultralight.backend.UltralightBrowserBackend

/**
 * Offers Ultralight as the browser of the client's interface, next to Chromium.
 */
public class UltralightAddon : LiquidBounceAddon() {

    override fun onInitialize() {
        registerBrowserBackend(
            BrowserBackendProvider(
                "ultralight",
                "Ultralight",
                "An alternative browser engine, added by the Ultralight add-on.",
                create = ::UltralightBrowserBackend
            )
        )
    }

}
