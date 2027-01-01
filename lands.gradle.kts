// Everything Lands changes in the build. This is a separate file, to not cause conflicts when updating Canvas.
project(":canvas-server") {
    // Canvas passes a flag to the tests which only the JetBrains Runtime knows, other JDKs refuse to start with it
    tasks.withType<Test>().configureEach {
        jvmArgs("-XX:+IgnoreUnrecognizedVMOptions")
    }

    // copies the jar with the name of this fork, the original task isn't changed
    tasks.register<Copy>("createLandsJar") {
        group = "bundling"
        description = "Build a runnable Lands jar"
        from(tasks.named("createPaperclipJar"))
        include("*.jar")
        into(rootProject.layout.projectDirectory.dir("build/libs"))
        val jarName = "lands-${rootProject.providers.gradleProperty("mcVersion").get()}.jar"
        rename { jarName }
    }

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
