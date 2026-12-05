plugins {
    // Apply the foojay-resolver plugin to allow automatic download of JDKs
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "jsesh-all"

include("qenherkhopeshefUtils")
include("jsesh")
include("jseshPalette")
include("jseshGlossaryEditor")
include("jsesh-installer")
include("jseshGlyphs")
include("jhotdrawfw")
include("jseshSearch")
include("jseshAppli")
include("signInfoAppli")
include("jseshLabels")
include("jseshTests")
include("jsesh-texts")
include("jsesh-templates")
include("mdwlexer")
include("jseshJsExport")
include("jseshUnicodeCatalogue")

