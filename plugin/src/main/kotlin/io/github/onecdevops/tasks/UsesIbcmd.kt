package io.github.onecdevops.tasks

/**
 * Represents a task that invokes the 1C:Enterprise `ibcmd` utility.
 */
public interface UsesIbcmd : UsesPlatform, UsesExecOperations {

    /**
     * Runs `ibcmd` from [platform] with the given [args].
     */
    public fun ibcmd(vararg args: String) {
        val command = args.takeWhile { !it.startsWith("--") }.joinToString(" ")

        exec(
            executable = platform.get().ibcmd.asFile,
            command = "ibcmd $command",
            args = args.toList(),
        )
    }
}
