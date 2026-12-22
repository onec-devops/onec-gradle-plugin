package io.github.onecdevops.internal.build

import io.github.onecdevops.dsl.onecExtension
import io.github.onecdevops.tasks.OnecBuildTask
import io.github.onecdevops.tasks.OnecCreateInfobaseTask
import org.gradle.api.Project
import org.gradle.api.plugins.BasePluginExtension

/**
 * Configures 1C:Enterprise artifact building for this project.
 */
internal fun Project.configureBuild() {
    val onec = onecExtension
    val buildDirectory = layout.buildDirectory
    val binDirectory = buildDirectory.dir("bin")
    val infobase = tasks.register("onecCreateInfobase", OnecCreateInfobaseTask::class.java) { task ->
        task.description = "Creates an empty template infobase for 1C:Enterprise builds."
        task.infobaseDirectory.convention(buildDirectory.dir("infobases/build"))
    }

    tasks.withType(OnecBuildTask::class.java).configureEach { task ->
        task.group = "build"
        task.edtVersion.convention(onec.edtVersion)
        task.infobaseDirectory.convention(infobase.flatMap { it.infobaseDirectory })
        // infobaseDirectory is @Internal, so Gradle does not infer the task dependency from its provider.
        task.dependsOn(infobase)
        task.outputDirectory.convention(binDirectory)
    }

    // A project builds one file; like a jar, it is named after base.archivesName, the project name by default.
    onec.sourceDirectory.convention(layout.projectDirectory.dir("src"))
    val archivesName = extensions.getByType(BasePluginExtension::class.java).archivesName
    val build = tasks.register("onecBuild", OnecBuildTask::class.java) { task ->
        task.description = "Builds the project into a 1C:Enterprise artifact."
        task.sourceDirectory.convention(onec.sourceDirectory)
        task.baseName.convention(archivesName)
    }
    tasks.named("assemble") { it.dependsOn(build) }
}
