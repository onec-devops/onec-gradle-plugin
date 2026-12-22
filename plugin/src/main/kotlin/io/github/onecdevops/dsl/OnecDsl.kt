package io.github.onecdevops.dsl

/**
 * Marks a 1C:Enterprise Gradle plugin DSL.
 *
 * @see DslMarker
 */
@DslMarker
@MustBeDocumented
@Target(AnnotationTarget.CLASS, AnnotationTarget.TYPE)
public annotation class OnecDsl
