package de.maibornwolff.codecharta.analysers.parsers.gitlog

import org.mozilla.universalchardet.UniversalDetector
import java.io.File
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

internal object LogEncoding {
    private const val UTF8_VALIDATION_CHUNK = 8192

    // Prefer UTF-8; only a log with non-UTF-8 bytes takes the detector's guess, and UTF-8 when it has none.
    // Used because the charset detector misreads a mostly-ASCII log with a few multi-byte paths as a
    // single-byte Western encoding (e.g. WINDOWS-1252), garbling non-ASCII paths and losing their metrics.
    fun determine(pathToLog: File): String {
        if (isValidUtf8(pathToLog)) return "UTF-8"
        return guessEncoding(pathToLog) ?: "UTF-8"
    }

    fun isValidUtf8(file: File): Boolean {
        val decoder = Charsets.UTF_8
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        val readBuffer = ByteArray(UTF8_VALIDATION_CHUNK)
        // +4 headroom holds an incomplete multi-byte sequence carried over between chunks.
        val byteBuffer = ByteBuffer.allocate(UTF8_VALIDATION_CHUNK + 4)
        val charBuffer = CharBuffer.allocate(UTF8_VALIDATION_CHUNK + 4)

        file.inputStream().buffered().use { input ->
            while (true) {
                val read = input.read(readBuffer)
                if (read < 0) break
                byteBuffer.put(readBuffer, 0, read)
                byteBuffer.flip()
                if (decoder.decode(byteBuffer, charBuffer, false).isError) return false
                charBuffer.clear()
                byteBuffer.compact()
            }
        }
        byteBuffer.flip()
        if (decoder.decode(byteBuffer, charBuffer, true).isError) return false
        return !decoder.flush(charBuffer).isError
    }

    private fun guessEncoding(pathToLog: File): String? {
        val buffer = ByteArray(4096)
        val detector = UniversalDetector(null)

        pathToLog.inputStream().use { inputStream ->
            var sizeRead = inputStream.read(buffer)
            while (sizeRead > 0 && !detector.isDone) {
                detector.handleData(buffer, 0, sizeRead)
                sizeRead = inputStream.read(buffer)
            }
        }
        detector.dataEnd()

        return detector.detectedCharset
    }
}
