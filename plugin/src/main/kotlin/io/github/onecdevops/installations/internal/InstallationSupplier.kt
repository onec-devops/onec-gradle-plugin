package io.github.onecdevops.installations.internal

import java.util.function.Supplier

/**
 * Supplies candidate [InstallationLocation]s from a single discovery source.
 */
internal interface InstallationSupplier : Supplier<Set<InstallationLocation>> {

    val sourceName: String
}
