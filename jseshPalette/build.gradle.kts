description = "The hieroglyphic palette, a Swing component to browse and insert signs."

plugins {
    java
    id("jsesh.java-conventions")
}

dependencies {
    // "api": types from jsesh and qenherkhopeshefUtils appear in the palette's public API.
    api(project(":jsesh"))
    api(project(":qenherkhopeshefUtils"))
    implementation(project(":jseshLabels"))
    implementation(libs.miglayout) {
        artifact {
            classifier = "swing"
        }
    }
}
