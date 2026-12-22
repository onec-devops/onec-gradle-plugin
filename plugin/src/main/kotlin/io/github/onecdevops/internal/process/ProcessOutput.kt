package io.github.onecdevops.internal.process

import java.nio.ByteBuffer
import java.nio.charset.Charset

/**
 * Decodes process output [bytes] as UTF-8, falling back to [fallback] on invalid UTF-8 so native-encoded
 * output is decoded without replacement characters.
 */
internal fun decodeProcessOutput(
    bytes: ByteArray,
    fallback: Charset = Charset.forName(
        System.getProperty("native.encoding") ?: Charset.defaultCharset().name()
    ),
): String = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    String(bytes, fallback)
}
