import org.gradle.plugins.ide.eclipse.model.SourceFolder
import org.gradle.plugins.ide.eclipse.model.Classpath

description = "The core JSesh library"

plugins {
    java
    id("jsesh.java-conventions")
}

dependencies {
    implementation(project(":qenherkhopeshefUtils"))
    implementation(project(":jseshLabels"))
    implementation(project(":mdwlexer"))
    implementation(libs.itext)
    implementation(libs.jvectclipboard)
    // SVG pictures included in documents (%picture).
    implementation(libs.jsvg)
    implementation(libs.miglayout) {
        artifact {
            classifier = "swing"
        }
    }
}

// Pass the build directory to the tests, so that they can create files there if needed.
// used to test bitmap creation.
tasks.test {
    // Tests must run without a display: JMDCEditor has to work in headless mode.
    systemProperty("java.awt.headless", "true")
    systemProperty("buildDir", layout.buildDirectory.get().asFile.absolutePath)
}

val projectVersionToken = version.toString()

// Filtered resources: replace ${project.version} (Maven token) with the actual version
tasks.processResources {
    from("src/main/filtered-resources") {
        filter { line -> line.replace("\${project.version}", projectVersionToken) }
    }
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

eclipse {
    // Run when the IDE synchronises the project, so that the folder below exists.
    synchronizationTasks(tasks.processResources)
    classpath {
        file.whenMerged (Action<Classpath> {
            val generatedResourcesDir = layout.buildDirectory.dir("resources/main").get().asFile
            val generatedResources = SourceFolder(project.relativePath(generatedResourcesDir), null)
            // The folder is missing after a "clean": this must not break the whole IDE build.
            generatedResources.entryAttributes["optional"] = "true"
            entries.add(generatedResources)
        })
    }
}
