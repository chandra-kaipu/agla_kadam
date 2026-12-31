package com.aglakadam.app

import com.aglakadam.app.core.i18n.StringCatalog
import com.aglakadam.app.core.model.AppErrorCatalog
import com.aglakadam.app.core.model.AppErrorKind
import com.aglakadam.app.core.model.AppLanguage
import com.aglakadam.app.core.network.BackendClient
import com.aglakadam.app.core.network.BackendErrorMapper
import com.aglakadam.app.core.network.BackendHttpException
import com.aglakadam.app.core.scanning.LiveScanGuidance
import com.aglakadam.app.core.scanning.PrecheckOutcome
import com.aglakadam.app.core.scanning.PrivacyInspectionResult
import com.aglakadam.app.core.scanning.PrivacyScanVerdict
import com.aglakadam.app.core.scanning.ScanSessionState
import com.aglakadam.app.core.scanning.ScannedFormPage
import java.io.BufferedInputStream
import java.net.ConnectException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StageThreeBackendConnectionTest {

    @Test
    fun clientReadTimeoutExceedsBothProviderTimeoutsCombined() {
        assertTrue(
            "OkHttp readTimeout (${BackendClient.CLIENT_READ_TIMEOUT_SECONDS}s) must exceed 2x provider timeout",
            BackendClient.CLIENT_READ_TIMEOUT_SECONDS > BackendClient.PROVIDER_CALL_TIMEOUT_SECONDS * 2
        )
    }

    @Test
    fun isDummyFormTrueOnlyForBuiltInPracticeSlipPages() {
        val precheck = PrecheckOutcome(220f, 15f, 0.05f, 0f, false, LiveScanGuidance.READY_TO_CAPTURE)
        val inspection = PrivacyInspectionResult(
            verdict = PrivacyScanVerdict.APPROVED_BLANK_FORM,
            maskedSensitiveRegionsCount = 0,
            detectedOcrSnippetCount = 6,
            precheck = precheck,
            reasonMessage = "Approved"
        )
        val practicePage = ScannedFormPage("p1", 1, "a.jpg", "b.jpg", inspection, isPracticeDummy = true)
        val cameraPage = ScannedFormPage("p2", 1, "c.jpg", "d.jpg", inspection, isPracticeDummy = false)

        val practiceOnlySession = ScanSessionState("s1", "BANK_DEPOSIT", "Practice", listOf(practicePage))
        val cameraSession = ScanSessionState("s2", "BANK_DEPOSIT", "Real", listOf(cameraPage))
        val mixedSession = ScanSessionState("s3", "BANK_DEPOSIT", "Mixed", listOf(practicePage, cameraPage))

        assertTrue(practiceOnlySession.isPracticeDummySession)
        assertFalse(cameraSession.isPracticeDummySession)
        assertFalse(mixedSession.isPracticeDummySession)
    }

    @Test
    fun errorMappingCoversOfflineUnreachable403AndBusyWithoutRawServerText() {
        assertEquals(
            AppErrorKind.NO_INTERNET,
            BackendErrorMapper.mapErrorKind(ConnectException("refused"), networkAvailable = false)
        )
        assertEquals(
            AppErrorKind.NO_INTERNET,
            BackendErrorMapper.mapErrorKind(UnknownHostException("dns"), networkAvailable = true)
        )
        assertEquals(
            AppErrorKind.SERVER_UNREACHABLE,
            BackendErrorMapper.mapErrorKind(ConnectException("refused"), networkAvailable = true)
        )
        assertEquals(
            AppErrorKind.SERVER_UNREACHABLE,
            BackendErrorMapper.mapErrorKind(SocketTimeoutException("timeout"), networkAvailable = true)
        )
        assertEquals(
            AppErrorKind.BACKEND_NOT_CONFIGURED,
            BackendErrorMapper.mapErrorKind(BackendHttpException(403), networkAvailable = true)
        )
        assertEquals(
            AppErrorKind.BACKEND_BUSY,
            BackendErrorMapper.mapErrorKind(BackendHttpException(429), networkAvailable = true)
        )
        assertEquals(
            AppErrorKind.BACKEND_BUSY,
            BackendErrorMapper.mapErrorKind(BackendHttpException(503), networkAvailable = true)
        )

        val leakedToken = "RAW_INTERNAL_DETAIL_KEY"
        for (lang in AppLanguage.entries) {
            for (kind in listOf(
                AppErrorKind.NO_INTERNET,
                AppErrorKind.SERVER_UNREACHABLE,
                AppErrorKind.BACKEND_NOT_CONFIGURED,
                AppErrorKind.BACKEND_BUSY,
                AppErrorKind.MODEL_FAILURE
            )) {
                val rec = AppErrorCatalog.build(kind, lang, leakedToken)
                assertTrue(rec.title.isNotBlank())
                assertTrue(rec.message.isNotBlank())
                assertTrue(rec.spokenNextStep.isNotBlank())
                assertFalse("Raw detail leaked into message!", rec.message.contains(leakedToken))
                assertFalse("HTTP code leaked into message!", rec.message.contains("403"))
                assertFalse("HTTP code leaked into message!", rec.message.contains("503"))
            }
        }
    }

    @Test
    fun backendClientSendsExactIsDummyFormFlagAndMaps429Status() {
        val capturedRequestBody = AtomicReference("")
        val server = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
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
                        val len = Regex("""Content-Length:\s*(\d+)""", RegexOption.IGNORE_CASE)
                            .find(headers.toString())?.groupValues?.get(1)?.toIntOrNull() ?: 0
                        val reqBytes = ByteArray(len)
                        var readTotal = 0
                        while (readTotal < len) {
                            val r = input.read(reqBytes, readTotal, len - readTotal)
                            if (r == -1) break
                            readTotal += r
                        }
                        capturedRequestBody.set(String(reqBytes, Charsets.UTF_8))

                        val respBytes = """{"detail":"Secret server text must not appear"}""".toByteArray(Charsets.UTF_8)
                        val respHeaders =
                            "HTTP/1.1 429 Too Many Requests\r\n" +
                                "Content-Type: application/json\r\n" +
                                "Content-Length: ${respBytes.size}\r\n" +
                                "Connection: close\r\n\r\n"
                        s.getOutputStream().apply {
                            write(respHeaders.toByteArray(Charsets.US_ASCII))
                            write(respBytes)
                            flush()
                        }
                    }
                }
            }
        }

        val tempImg = Files.createTempFile("dummy_flag", ".jpg").toFile()
        tempImg.writeBytes(byteArrayOf(0x01, 0x02))
        try {
            val client = BackendClient("http://127.0.0.1:${server.localPort}/")
            val practiceRes = client.analyzeMaskedPagesSync("en", "BANK_DEPOSIT", listOf(tempImg), isDummyForm = true)
            assertTrue(capturedRequestBody.get().contains("\"is_dummy_form\":true"))
            val ex = practiceRes.exceptionOrNull()
            assertTrue(ex is BackendHttpException)
            assertEquals(429, (ex as BackendHttpException).statusCode)
            assertEquals(AppErrorKind.BACKEND_BUSY, BackendErrorMapper.mapErrorKind(ex, networkAvailable = true))

            client.analyzeMaskedPagesSync("en", "BANK_DEPOSIT", listOf(tempImg), isDummyForm = false)
            assertTrue(capturedRequestBody.get().contains("\"is_dummy_form\":false"))
        } finally {
            tempImg.delete()
            server.close()
            worker.join(1000)
        }
    }
}
