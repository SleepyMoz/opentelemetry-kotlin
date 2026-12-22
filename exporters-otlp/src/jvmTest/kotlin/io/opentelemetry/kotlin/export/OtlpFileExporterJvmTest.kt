package io.opentelemetry.kotlin.export

import io.opentelemetry.kotlin.Clock
import io.opentelemetry.kotlin.clock.FakeClock
import io.opentelemetry.kotlin.error.NoopSdkErrorHandler
import io.opentelemetry.kotlin.init.ExportConfigDsl
import io.opentelemetry.kotlin.logging.data.FakeLogRecordData
import io.opentelemetry.kotlin.logging.export.otlpFileLogRecordExporter
import io.opentelemetry.kotlin.tracing.data.FakeSpanData
import io.opentelemetry.kotlin.tracing.export.otlpFileSpanExporter
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class OtlpFileExporterJvmTest {

    @Test
    fun testSpanFileExporterAppendsJsonLines() = runBlocking {
        val file = Files.createTempFile("otlp-spans", ".jsonl")
        try {
            val exporter = fakeConfig().otlpFileSpanExporter {
                sink = { error("sink must not be called when filePath is set") }
                filePath = file.toString()
            }
            assertEquals(
                OperationResultCode.Success,
                exporter.export(listOf(FakeSpanData(), FakeSpanData())),
            )
            assertEquals(
                OperationResultCode.Success,
                exporter.export(listOf(FakeSpanData())),
            )
            assertEquals(OperationResultCode.Success, exporter.shutdown())

            val contents = Files.readString(file)
            assertTrue(contents.endsWith("\n"))
            val lines = contents.split("\n").dropLast(1)
            assertEquals(3, lines.size)
            lines.forEach { line ->
                assertIs<JsonObject>(Json.parseToJsonElement(line))
            }
        } finally {
            Files.deleteIfExists(file)
        }
    }

    @Test
    fun testLogRecordFileExporterAppendsJsonLines() = runBlocking {
        val file = Files.createTempFile("otlp-logs", ".jsonl")
        try {
            val exporter = fakeConfig().otlpFileLogRecordExporter {
                filePath = file.toString()
            }
            assertEquals(
                OperationResultCode.Success,
                exporter.export(listOf(FakeLogRecordData(), FakeLogRecordData())),
            )
            assertEquals(OperationResultCode.Success, exporter.shutdown())

            val contents = Files.readString(file)
            assertTrue(contents.endsWith("\n"))
            val lines = contents.split("\n").dropLast(1)
            assertEquals(2, lines.size)
            lines.forEach { line ->
                assertIs<JsonObject>(Json.parseToJsonElement(line))
            }
        } finally {
            Files.deleteIfExists(file)
        }
    }
}

private fun fakeConfig(): ExportConfigDsl = object : ExportConfigDsl {
    override val clock: Clock = FakeClock()
    override val sdkErrorHandler = NoopSdkErrorHandler
}
