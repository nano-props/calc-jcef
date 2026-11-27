import java.nio.file.Files

plugins {
    application
}

group = "properties.nano"
version = "1.0.0"

val isMac = System.getProperty("os.name").startsWith("Mac")
val macJcefPlatform = when (System.getProperty("os.arch")) {
    "aarch64", "arm64" -> "macosx-arm64"
    "x86_64", "amd64" -> "macosx-amd64"
    else -> null
}
val macJcefNatives = configurations.dependencyScope("macJcefNatives")
val macJcefNativeJars = configurations.resolvable("macJcefNativeJars") {
    extendsFrom(macJcefNatives.get())
    isTransitive = false
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation("me.friwi:jcefmaven:152.0.6")
    if (isMac && macJcefPlatform != null) {
        // Match the jcef-api build selected by jcefmaven 152.0.6.
        add(macJcefNatives.name, "me.friwi:jcef-natives-$macJcefPlatform:jcef-17e805a+cef-152.0.6+g708dc14+chromium-152.0.7977.83")
    }
}

application {
    mainClass = "properties.nano.calc.CalcApp"
    applicationDefaultJvmArgs = buildList {
        add("--enable-native-access=ALL-UNNAMED")
        if (isMac) {
            add("--add-opens=java.desktop/sun.awt=ALL-UNNAMED")
            add("--add-opens=java.desktop/sun.lwawt=ALL-UNNAMED")
            add("--add-opens=java.desktop/sun.lwawt.macosx=ALL-UNNAMED")
        }
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.processResources {
    val webRoot = layout.projectDirectory.dir("src/main/resources")
    val scripts = listOf("vendor/decimal.js", "calculator-model.js", "calculator-ui.js")
    val scriptsByTag = scripts.associate { path ->
        "<script src=\"$path\"></script>" to webRoot.file(path).asFile
    }
    // Embed scripts in the page that JCEF loads from a data URL.
    inputs.files(scriptsByTag.values).withPathSensitivity(PathSensitivity.RELATIVE)
    exclude(scripts)
    filteringCharset = "UTF-8"
    filesMatching("calculator.html") {
        filter { line: String ->
            val script = scriptsByTag[line.trim()]
            if (script == null) line else "<script>\n${script.readText()}\n</script>"
        }
    }
}

val macAppInput = layout.buildDirectory.dir("macos/input")
val stageMacApp = tasks.register<Sync>("stageMacApp") {
    val supportedHost = isMac && macJcefPlatform != null
    onlyIf("packaging on a supported Mac") { supportedHost }
    from(tasks.jar, configurations.runtimeClasspath, macJcefNativeJars)
    into(macAppInput)
}

tasks.register<PackageMacApp>("packageMacApp") {
    val appInput = macAppInput
    val appBundle = layout.buildDirectory.dir("macos/calc-jcef.app")
    val appVersion = project.version.toString()
    val appJar = tasks.jar.flatMap { it.archiveFileName }
    val appMainClass = application.mainClass
    val appJvmOptions = application.applicationDefaultJvmArgs.toList()
    val jpackage = file("${System.getProperty("java.home")}/bin/jpackage")
    val usesJdk25 = JavaVersion.current() == JavaVersion.VERSION_25
    val supportedHost = isMac && macJcefPlatform != null

    group = "distribution"
    description = "Packages a macOS .app with Java 25 and the matching JCEF native libraries."
    dependsOn(stageMacApp)
    inputs.files(stageMacApp).withPropertyName("applicationJars")
    inputs.property("appVersion", appVersion)
    inputs.property("appMainClass", appMainClass)
    inputs.property("appJvmOptions", appJvmOptions)
    inputs.property("packagingJdk", "${System.getProperty("java.vendor")} ${System.getProperty("java.runtime.version")}")
    inputs.property("packagingOnMac", isMac)
    inputs.property("packagingArchitecture", macJcefPlatform ?: "unsupported")
    outputs.dir(appBundle)

    doFirst {
        check(supportedHost) {
            "Run packageMacApp on an Apple Silicon or Intel Mac."
        }
        check(usesJdk25 && jpackage.isFile) {
            "Set JAVA_HOME to a macOS JDK 25 installation with jpackage and run Gradle with that JDK."
        }
        val packageOutput = temporaryDir.resolve("image")
        deletePackagingFiles(packageOutput)
        commandLine(
            jpackage, "--type", "app-image", "--name", "calc-jcef",
            "--mac-package-identifier", "properties.nano.calc",
            "--app-version", appVersion,
            "--input", appInput.get().asFile,
            "--main-jar", appJar.get(), "--main-class", appMainClass.get(),
            "--dest", packageOutput, "--add-modules", "ALL-MODULE-PATH",
        )
        args(appJvmOptions.flatMap { listOf("--java-options", it) })
    }
    doLast {
        val bundle = appBundle.get().asFile
        val packagedApp = temporaryDir.resolve("image").resolve(bundle.name)
        check(packagedApp.isDirectory) { "jpackage did not create ${bundle.name}." }
        deletePackagingFiles(bundle)
        Files.move(packagedApp.toPath(), bundle.toPath())
    }
}

abstract class PackageMacApp : Exec() {
    @get:Inject
    protected abstract val fileSystemOperations: FileSystemOperations

    fun deletePackagingFiles(directory: File) {
        fileSystemOperations.delete { delete(directory) }
    }
}
