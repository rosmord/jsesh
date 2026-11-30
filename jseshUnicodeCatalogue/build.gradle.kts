description = """
    Produces a PDF catalogue of the JSesh signs which have a Unicode equivalent,
    showing the JSesh glyph next to the glyph of a Unicode font, to check the
    MdC → Unicode table.
    """

plugins {
    id("jsesh.java-conventions")
}

dependencies {
    implementation(project(":jsesh"))
    implementation(project(":jseshGlyphs"))
    implementation(libs.itext)
}

/// Default Unicode font: Mark-Jan Nederhof's NewGardiner, as installed for the user.
/// NewGardinerOmni covers the Unicode 16 signs; NewGardinerSMP only the basic block.
val userFonts = File(System.getProperty("user.home"), "Library/Fonts")
val defaultFont = listOf("NewGardinerOmni4.ttf", "NewGardinerOmni.ttf", "NewGardinerSMP.ttf")
    .map { File(userFonts, it) }
    .firstOrNull { it.isFile } ?: File(userFonts, "NewGardinerOmni4.ttf")

tasks.register<JavaExec>("unicodeCatalogue") {
    group = "jsesh"
    description = "Writes a PDF catalogue comparing JSesh signs with their Unicode equivalents. " +
        "Options: -Pfont=<path to a .ttf/.otf font> -Poutput=<pdf file>."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("jsesh.unicodecatalogue.UnicodeCatalogue")
    systemProperty("java.awt.headless", "true")
    val font = providers.gradleProperty("font").orElse(defaultFont.absolutePath)
    val output = providers.gradleProperty("output")
        .orElse(layout.buildDirectory.file("unicode-catalogue.pdf").map { it.asFile.absolutePath })
    argumentProviders.add(CommandLineArgumentProvider { listOf(font.get(), output.get()) })
}
