package net.ccbluex.liquidbounce.ultralight.gametest

import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.sun.net.httpserver.HttpServer
import net.ccbluex.liquidbounce.integration.backend.BrowserBackend
import net.ccbluex.liquidbounce.integration.backend.BrowserBackendManager
import net.ccbluex.liquidbounce.integration.backend.browser.BrowserState
import net.ccbluex.liquidbounce.integration.backend.isBrowserSkipped
import net.ccbluex.liquidbounce.integration.screen.ScreenManager
import net.ccbluex.liquidbounce.integration.theme.ThemeManager
import net.ccbluex.liquidbounce.render.splash.SplashPhaseScreen
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions
import net.minecraft.client.InactivityFpsLimit
import net.minecraft.client.Options
import net.minecraft.client.gui.screens.TitleScreen
import org.apache.logging.log4j.LogManager
import java.net.InetSocketAddress
import java.nio.file.Files

internal object BrowserBenchmark {

    val backend: String? = System.getProperty("liquidbounce.ultralight.benchmark")

    private val logger = LogManager.getLogger("LiquidBounce/Benchmark")

    private val page = """
        <!doctype html>
        <html><head><style>
        html, body { margin: 0; height: 100%; overflow: hidden; background: transparent; font: 600 20px sans-serif; }
        #frame { position: fixed; left: 60%; top: 45%; width: 5%; height: 10%; z-index: 1; }
        .panel { position: absolute; left: 0; top: 0; width: 18vw; height: 12vh; padding: 16px; box-sizing: border-box;
            border-radius: 12px; color: #fff; background: linear-gradient(135deg, #4677ffcc, #0a0e1acc);
            box-shadow: 0 8px 32px #0008; }
        </style></head><body><div id="frame"></div>
        <script>
        const panels = Array.from({ length: 24 }, (_, index) => {
            const panel = document.createElement('div');
            panel.className = 'panel';
            panel.textContent = 'Panel ' + index;
            document.body.append(panel);
            return panel;
        });
        const marker = document.getElementById('frame');
        let frames = 0;
        function draw(time) {
            frames++;
            marker.style.background = 'rgb(' + (frames & 255) + ',' + (frames >> 8 & 255) + ',255)';
            panels.forEach((panel, index) => {
                const x = 41 + 40 * Math.sin(time / 700 + index);
                const y = 44 + 42 * Math.cos(time / 900 + index * 2);
                panel.style.transform = 'translate(' + x + 'vw,' + y + 'vh) rotate(' + (time / 40 + index * 15) + 'deg)';
            });
            requestAnimationFrame(draw);
        }
        requestAnimationFrame(draw);
        </script></body></html>
    """.trimIndent()

    fun run(context: ClientGameTestContext) {
        context.input.resizeWindow(1920, 1080)
        context.waitFor(
            {
                (isBrowserSkipped || ScreenManager.mainBrowser?.state is BrowserState.Success) &&
                    it.gui.screen() != null && it.gui.screen() !is SplashPhaseScreen && it.gui.overlay() == null
            },
            20 * 180
        )
        context.runOnClient<RuntimeException> { client ->
            client.options.enableVsync().set(false)
            client.options.framerateLimit().set(Options.UNLIMITED_FRAMERATE_CUTOFF)
            client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED)
        }

        context.worldBuilder().create().use { world ->
            world.connection.waitForChunksRender()
            context.waitTicks(100)

            val info = RenderSystem.getDevice().deviceInfo
            val hud = context.fps()
            val animated = BrowserBackendManager.backend?.let { context.animatedPage(it) }
            logger.info(
                "$backend on ${info.backendName()} (${info.name()}): $hud FPS with the HUD" +
                    animated?.let { (game, page) ->
                        ", $game FPS with an animated page drawing %.0f FPS".format(page)
                    }.orEmpty()
            )
        }

        context.runOnClient<RuntimeException> { client ->
            ThemeManager.basicMode = true
            client.gui.setScreen(TitleScreen())
        }
        context.waitFor { it.gui.screen() is TitleScreen }
    }

    private fun ClientGameTestContext.fps(): Int {
        waitTicks(20)
        return List(11) {
            waitTicks(20)
            computeOnClient<Int, RuntimeException> { it.fps }
        }.sorted()[5]
    }

    private fun ClientGameTestContext.animatedPage(backend: BrowserBackend): Pair<Int, Double> {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val body = page.toByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        val browser = computeOnClient<_, RuntimeException> {
            backend.createBrowser("http://127.0.0.1:${server.address.port}/")
        }
        try {
            waitFor({ browser.state is BrowserState.Success }, 20 * 60)
            waitTicks(40)

            val firstFrame = pageFrame()
            val start = System.nanoTime()
            val fps = fps()
            val frames = pageFrame() - firstFrame and 0xFFFF
            return fps to frames * 1e9 / (System.nanoTime() - start)
        } finally {
            runOnClient<RuntimeException> { browser.close() }
            server.stop(0)
        }
    }

    private fun ClientGameTestContext.pageFrame(): Int {
        val screenshot = takeScreenshot(TestScreenshotOptions.of("benchmark").disableCounterPrefix())
        val color = Files.newInputStream(screenshot).use(NativeImage::read).use { image ->
            image.getPixel(image.width * 5 / 8, image.height / 2)
        }
        check(color and 0xFF == 0xFF) { "The animated page isn't shown, its marker is #${Integer.toHexString(color)}" }
        return (color shr 16 and 0xFF) or (color and 0xFF00)
    }

}
