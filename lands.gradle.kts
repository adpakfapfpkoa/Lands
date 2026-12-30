// Everything Lands changes in the build. This is a separate file, to not cause conflicts when updating Canvas.
project(":canvas-server") {
    tasks.withType<Jar>().matching { it.name == "jar" }.configureEach {
        inputs.file(rootProject.file("lands.gradle.kts"))
        doFirst {
            manifest.attributes(
                "Implementation-Title" to "Lands",
                "Specification-Title" to "Lands",
                "Specification-Vendor" to "Lands",
                "Brand-Id" to "lands:lands",
                "Brand-Name" to "Lands",
                "Brand-Vendor" to "Lands",
            )
        }
    }
}
