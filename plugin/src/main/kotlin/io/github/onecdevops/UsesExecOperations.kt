package io.github.onecdevops

import org.gradle.api.GradleException
import org.gradle.api.Task
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.Charset
import javax.inject.Inject

/**
 * Represents a task that executes external processes using [ExecOperations].
 */
public interface UsesExecOperations : Task {

    /**
     * Gradle's [ExecOperations] service for executing external processes.
     */
    @get:Inject
    public val execOperations: ExecOperations

    /**
     * Executes [executable] with the given [args] and returns the combined standard output and error output.
     *
     * Uses [command] in the error message if the process exits with a non-zero exit code.
     */
    public fun exec(executable: File, command: String, args: List<String>): String {
        val stdout = ByteArrayOutputStream()
        val stderr = ByteArrayOutputStream()

        val result = execOperations.exec { spec ->
            spec.executable(executable)
            spec.args(args)
            spec.standardOutput = stdout
            spec.errorOutput = stderr
            spec.isIgnoreExitValue = true
        }

        val text = listOf(stdout, stderr)
            .map { decodeProcessOutput(it.toByteArray()).trim() }
            .filter(String::isNotEmpty)
            .joinToString("\n")

        if (result.exitValue != 0) {
            throw GradleException("$command failed with exit code ${result.exitValue}:\n$text")
        }

        if (text.isNotEmpty()) logger.info(text)
        return text
    }
}

// Reject invalid UTF-8 so output in the native encoding can be decoded without replacement characters.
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
