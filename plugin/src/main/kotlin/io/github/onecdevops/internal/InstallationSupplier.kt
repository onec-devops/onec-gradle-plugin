package io.github.onecdevops.internal

import java.util.function.Supplier

/** Supplies candidate installation locations from a single source. */
internal interface InstallationSupplier : Supplier<Set<InstallationLocation>> {

    val sourceName: String
}
