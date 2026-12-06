package io.github.onecdevops

/** Provides access to the 1C:EDT command-line interface. */
interface UsesEdtcli : UsesEdt, UsesExecOperations {

    fun edtcli(vararg args: String): String = edtcli(edt.get(), *args)
}

internal fun UsesExecOperations.edtcli(edt: EdtInstallationMetadata, vararg args: String): String =
    exec(
        executable = edt.cli.asFile,
        command = "1cedtcli",
        args = args.toList(),
    )
