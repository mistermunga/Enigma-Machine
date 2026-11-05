plugins {
    application
    id("org.openjfx.javafxplugin") version "0.1.0"
    id("org.beryx.jlink") version "4.1.1"
}

group = "xyz.ryansbeanfactory"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(27))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(27)
}

application {
    mainModule.set("xyz.ryansbeanfactory.enigmamachine")
    mainClass.set("xyz.ryansbeanfactory.enigmamachine.Launcher")
}

javafx {
    version = "27.0.1"
    modules("javafx.controls", "javafx.fxml")
}

jlink {
    imageName = "EnigmaMachine"
    options = listOf(
        "--strip-debug",
        "--compress", "2",
        "--no-header-files",
        "--no-man-pages"
    )
    launcher {
        name = "EnigmaMachine"
    }
}