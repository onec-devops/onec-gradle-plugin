package io.github.onecdevops.internal.os

internal enum class OperatingSystem {
    WINDOWS, LINUX, OTHER;

    companion object {
        fun current(): OperatingSystem = when {
            isWindows() -> WINDOWS
            isLinux() -> LINUX
            else -> OTHER
        }
    }
}

internal fun isWindows(): Boolean =
    System.getProperty("os.name").startsWith("Windows", ignoreCase = true)

internal fun isLinux(): Boolean =
    System.getProperty("os.name").equals("Linux", ignoreCase = true)

internal fun executableName(name: String): String =
    if (isWindows()) "$name.exe" else name
