package io.github.onecdevops.internal.process

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.nio.charset.Charset
import kotlin.test.assertEquals

class DecodeProcessOutputTest {

    @ParameterizedTest
    @ValueSource(strings = ["UTF-8", "windows-1251"])
    fun `decodes output in UTF-8 or the fallback encoding`(encoding: String) {
        val text = "Ошибка"
        val bytes = text.toByteArray(Charset.forName(encoding))
        val fallback = Charset.forName("windows-1251")

        val decoded = decodeProcessOutput(bytes, fallback)

        assertEquals(text, decoded)
    }
}
