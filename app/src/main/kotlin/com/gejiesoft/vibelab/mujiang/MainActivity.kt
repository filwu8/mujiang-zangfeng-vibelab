package com.gejiesoft.vibelab.mujiang

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * PICO Vibe Lab host for "暮江藏锋（单人）".
 *
 * The pre-built Three.js / WebXR web bundle lives in app/src/main/assets/web and
 * is served from a loopback-only HTTP server. 127.0.0.1 is a secure context, so
 * the WebXR Device API (navigator.xr) is available inside PICO OS 6 WebView,
 * which is one of PICO OS 6's three Web Runtimes with full WebXR support.
 *
 * Cloud build never invokes Node: all web assets are committed pre-built.
 */
class MainActivity : Activity() {

    private lateinit var webView: WebView
    private var server: LoopbackAssetServer? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        webView = WebView(this)
        setContentView(webView)

        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        settings.javaScriptCanOpenWindowsAutomatically = false
        settings.cacheMode = WebSettings.LOAD_NO_CACHE
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                // Only loopback navigation is allowed; external links never open here.
                return url == null || !url.startsWith("http://127.0.0.1:")
            }
        }
        webView.webChromeClient = WebChromeClient()

        val localServer = LoopbackAssetServer(this.applicationContext)
        server = localServer
        localServer.start()
        webView.loadUrl("http://127.0.0.1:${localServer.port}/index.html")
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        server?.stop()
        server = null
        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.destroy()
        super.onDestroy()
    }

    /** Loopback-only static file server for committed web assets. */
    private class LoopbackAssetServer(private val context: Context) {
        private val serverSocket = ServerSocket()
        private val executor = Executors.newCachedThreadPool()
        private val running = AtomicBoolean(true)

        val port: Int get() = serverSocket.localPort

        init {
            serverSocket.reuseAddress = true
            serverSocket.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 8)
        }

        fun start() {
            executor.execute {
                while (running.get()) {
                    try {
                        val client = serverSocket.accept()
                        if (client.inetAddress?.isLoopbackAddress != true) {
                            client.close()
                            continue
                        }
                        executor.execute { handle(client) }
                    } catch (_: IOException) {
                        if (running.get()) Unit
                    }
                }
            }
        }

        fun stop() {
            running.set(false)
            try { serverSocket.close() } catch (_: IOException) { }
            executor.shutdownNow()
        }

        private fun handle(socket: Socket) {
            socket.use { client ->
                try {
                    client.soTimeout = 5000
                    val reader = BufferedReader(InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8))
                    val requestLine = reader.readLine() ?: return
                    val parts = requestLine.split(" ")
                    if (parts.size < 2 || parts[0] != "GET") {
                        writeResponse(client, 405, "Method Not Allowed".toByteArray(StandardCharsets.UTF_8))
                        return
                    }
                    var line: String?
                    do {
                        line = reader.readLine()
                    } while (line != null && line.isNotEmpty())

                    val rawPath = parts[1].substringBefore('?')
                    val decoded = try {
                        URLDecoder.decode(rawPath, "UTF-8")
                    } catch (_: IllegalArgumentException) {
                        writeResponse(client, 400, "Bad Request".toByteArray(StandardCharsets.UTF_8))
                        return
                    }
                    val rel = if (decoded == "/" || decoded.isEmpty()) "index.html" else decoded.trimStart('/')
                    if (rel.isEmpty() || rel.contains("..") || rel.contains('\\') || rel.startsWith("/")) {
                        writeResponse(client, 403, "Forbidden".toByteArray(StandardCharsets.UTF_8))
                        return
                    }
                    val input: InputStream = try {
                        context.assets.open("web/$rel")
                    } catch (_: IOException) {
                        writeResponse(client, 404, "Not Found".toByteArray(StandardCharsets.UTF_8))
                        return
                    }
                    input.use { stream ->
                        writeResponse(client, 200, stream.readBytes(), contentTypeFor(rel))
                    }
                } catch (_: IOException) {
                    // Client disconnected before response completed.
                }
            }
        }

        private fun writeResponse(socket: Socket, code: Int, body: ByteArray, contentType: String = "text/plain; charset=utf-8") {
            val reason = when (code) {
                200 -> "OK"
                400 -> "Bad Request"
                403 -> "Forbidden"
                404 -> "Not Found"
                else -> "Method Not Allowed"
            }
            val header = "HTTP/1.1 $code $reason\r\n" +
                "Content-Type: $contentType\r\n" +
                "Content-Length: ${body.size}\r\n" +
                "Cache-Control: no-store\r\n" +
                "Connection: close\r\n\r\n"
            val out = socket.getOutputStream()
            out.write(header.toByteArray(StandardCharsets.US_ASCII))
            out.write(body)
            out.flush()
        }

        private fun contentTypeFor(path: String): String = when {
            path.endsWith(".html") -> "text/html; charset=utf-8"
            path.endsWith(".js") || path.endsWith(".mjs") -> "text/javascript; charset=utf-8"
            path.endsWith(".css") -> "text/css; charset=utf-8"
            path.endsWith(".json") || path.endsWith(".rsc") || path.endsWith(".map") -> "application/json; charset=utf-8"
            path.endsWith(".wasm") -> "application/wasm"
            path.endsWith(".glb") -> "model/gltf-binary"
            path.endsWith(".gltf") -> "model/gltf+json"
            path.endsWith(".ktx2") -> "image/ktx2"
            path.endsWith(".webp") -> "image/webp"
            path.endsWith(".png") -> "image/png"
            path.endsWith(".jpg") || path.endsWith(".jpeg") -> "image/jpeg"
            path.endsWith(".svg") -> "image/svg+xml"
            path.endsWith(".woff2") -> "font/woff2"
            path.endsWith(".ttf") -> "font/ttf"
            path.endsWith(".mp3") -> "audio/mpeg"
            path.endsWith(".ogg") -> "audio/ogg"
            path.endsWith(".wav") -> "audio/wav"
            path.endsWith(".txt") -> "text/plain; charset=utf-8"
            else -> "application/octet-stream"
        }
    }
}
