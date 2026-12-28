description = "The JSesh application, using jhotdraw as GUI framework."

plugins {
    id("jsesh.java-conventions")
    application
}

dependencies {
    implementation(project(":jsesh"))
    implementation(project(":jseshGlossaryEditor"))
    implementation(project(":jseshPalette"))
    implementation(project(":jseshGlyphs"))
    implementation(project(":jhdfw"))
    implementation(project(":jseshSearch"))
    implementation(project(":qenherkhopeshefUtils"))
    implementation(project(":jseshLabels"))
    implementation(project(":jsesh-texts"))
    implementation(project(":jsesh-templates"))
    
    implementation(libs.miglayout) {
        artifact {
            classifier = "swing"
        }
    }
    implementation(libs.flatlaf)
    // For FlatSVGIcon (brings in JSVG).
    implementation(libs.flatlafExtras)
    // For the "High contrast" theme.
    implementation(libs.flatlafIntellijThemes)
}

application {
    mainClass.set("jsesh.appli.Main")
    applicationName = "JSesh"
    applicationDefaultJvmArgs = listOf("-Xmx2G")
}

if (org.gradle.internal.os.OperatingSystem.current().isMacOsX) {
    tasks.named<JavaExec>("run") {
        jvmArgs("-Xdock:name=${application.applicationName}", "-Dapple.laf.useScreenMenuBar=true")
    }
}

tasks.jar {
    manifest {
        attributes(
            "Main-Class" to application.mainClass,
            "Class-Path" to configurations.runtimeClasspath.get().files.joinToString(" ") { it.name }
        )
    }
}
