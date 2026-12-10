package net.ccbluex.liquidbounce.ultralight.gametest

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger

internal object TestPages {

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply { start() }
    private val count = AtomicInteger()

    fun serve(markup: String): String {
        val path = "/${count.incrementAndGet()}"
        server.createContext(path) { exchange ->
            val body = markup.toByteArray()
            exchange.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        return "http://127.0.0.1:${server.address.port}$path"
    }

}
