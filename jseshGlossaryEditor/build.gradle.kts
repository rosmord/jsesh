description = "The glossary editor, a Swing component to edit the user's glossary."

plugins {
    java
    id("jsesh.java-conventions")
}

dependencies {
    // "api": types from jsesh appear in the editor's public API.
    api(project(":jsesh"))
    implementation(project(":qenherkhopeshefUtils"))
    implementation(project(":jseshLabels"))
    implementation(libs.miglayout) {
        artifact {
            classifier = "swing"
        }
    }
}

tasks.test {
    // The tests run without a display.
    systemProperty("java.awt.headless", "true")
}
