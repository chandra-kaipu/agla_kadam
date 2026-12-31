package com.aglakadam.app

import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.scanning.BlankFormPrecheck
import com.aglakadam.app.core.scanning.ScanFlowLog
import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class StageZeroScanFlowLogTest {

    private val captured = mutableListOf<String>()

    @Before
    fun setUp() {
        captured.clear()
        ScanFlowLog.testListener = { level, message ->
            captured += "$level:$message"
        }
    }

    @After
    fun tearDown() {
        ScanFlowLog.testListener = null
    }

    @Test
    fun precheckLogsInkRatiosWithoutImageOrText() {
        val w = 120
        val h = 160
        val white = (0xFF shl 24) or (250 shl 16) or (250 shl 8) or 250
        val pixels = IntArray(w * h) { white }

        BlankFormPrecheck.inspectPixelGrid(pixels, w, h)

        assertTrue(captured.any { it.contains("darkInkRatio=") && it.contains("blueInkRatio=") })
    }

    @Test
    fun backendClientLogsUrlStatusAndFieldCountWithoutImageOrSecretPayload() {
        val successJson = """
            {
              "provider_used": "google",
              "model_used": "gemini-3.8-flash",
              "analysis": {
                "form_name": "Deposit Slip",
                "category": "BANK_DEPOSIT",
                "total_pages": 1,
                "overall_confidence": 0.92,
                "fields": [
                  {
                    "field_id": "f1",
                    "field_name": "Date",
                    "page": 1,
                    "box": {"ymin": 100, "xmin": 100, "ymax": 160, "xmax": 400},
                    "instruction": "Write date",
                    "confidence": 0.95,
                    "input_kind": "date"
                  }
                ],
                "needs_rescan": false
              },
              "warnings": []
            }
        """.trimIndent()

        val statusCode = AtomicInteger(200)
        val server = ServerSocket(0, 10, InetAddress.getByName("127.0.0.1"))
        val worker = thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                runCatching {
                    socket.use { s ->
                        val input = BufferedInputStream(s.getInputStream())
                        val headers = StringBuilder()
                        var prev4 = ""
                        while (true) {
                            val b = input.read()
                            if (b == -1) break
                            val ch = b.toChar()
                            headers.append(ch)
                            prev4 = (prev4 + ch).takeLast(4)
                            if (prev4 == "\r\n\r\n") break
                        }
                        val lenMatch = Regex("""Content-Length:\s*(\d+)""", RegexOption.IGNORE_CASE)
                            .find(headers.toString())
                        val contentLength = lenMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
                        if (contentLength > 0) {
                            var remaining = contentLength
                            val buf = ByteArray(1024)
                            while (remaining > 0) {
                                val read = input.read(buf, 0, minOf(buf.size, remaining))
                                if (read == -1) break
                                remaining -= read
                            }
                        }

                        val code = statusCode.get()
                        val bodyStr = if (code == 200) {
                            successJson
                        } else {
                            """{"detail":"Secret OCR leak should not log"}"""
                        }
                        val bodyBytes = bodyStr.toByteArray(Charsets.UTF_8)
                        val reason = if (code == 200) "OK" else "Forbidden"
                        val respHeaders =
                            "HTTP/1.1 $code $reason\r\n" +
                                "Content-Type: application/json\r\n" +
                                "Content-Length: ${bodyBytes.size}\r\n" +
                                "Connection: close\r\n\r\n"
                        s.getOutputStream().apply {
                            write(respHeaders.toByteArray(Charsets.US_ASCII))
                            write(bodyBytes)
                            flush()
                        }
                    }
                }
            }
        }

        val tempImg = Files.createTempFile("scan_test", ".jpg").toFile()
        tempImg.writeBytes(byteArrayOf(0x01, 0x02, 0x03, 0x04)) // base64: AQIDBA==

        try {
            val client = BackendClient(baseUrl = "http://127.0.0.1:${server.localPort}/")

            val okRes = client.analyzeMaskedPagesSync("en", "BANK_DEPOSIT", listOf(tempImg), isDummyForm = false)
            assertTrue("Expected success but got ${okRes.exceptionOrNull()}", okRes.isSuccess)

            statusCode.set(403)
            val errRes = client.analyzeMaskedPagesSync("en", "BANK_DEPOSIT", listOf(tempImg), isDummyForm = false)
            assertTrue("Expected HTTP 403 failure", errRes.isFailure)

            assertTrue(captured.any { it.contains("/v1/forms/analyze") && it.contains("status=200") })
            assertTrue(captured.any { it.contains("fieldCount=1") })
            assertTrue(captured.any { it.contains("status=403") })
            assertTrue(captured.none { it.contains("AQIDBA==") })
            assertTrue(captured.none { it.contains("Secret OCR leak") })
            assertFalse(captured.any { it.contains("Write date") })
        } finally {
            tempImg.delete()
            server.close()
            worker.join(1000)
        }
    }
}
