package io.github.onecdevops.tasks

import io.github.onecdevops.installations.EdtInstallationMetadata

/**
 * Represents a task that invokes the 1C:EDT `1cedtcli` command-line interface.
 */
public interface UsesEdtcli : UsesEdt, UsesExecOperations {

    /**
     * Runs `1cedtcli` from [edt] with the given [args] and returns the combined standard output and error output.
     */
    public fun edtcli(vararg args: String): String = edtcli(edt.get(), *args)
}

internal fun UsesExecOperations.edtcli(edt: EdtInstallationMetadata, vararg args: String): String =
    exec(
        executable = edt.edtcli.asFile,
        command = "1cedtcli",
        args = args.toList(),
    )
