package io.github.onecdevops

/** Provides access to the 1C:Enterprise infobase administration utility. */
interface UsesIbcmd : UsesPlatform, UsesExecOperations {

    fun ibcmd(vararg args: String) {
        val command = args.takeWhile { !it.startsWith("--") }.joinToString(" ")

        exec(
            executable = platform.get().ibcmd.asFile,
            command = "ibcmd $command",
            args = args.toList(),
        )
    }
}
