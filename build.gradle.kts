import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    kotlin("jvm") version "2.3.20"
    id("net.neoforged.moddev") version "2.0.151"
}

group = "dev.rafaelhofstatter.passatempos"
version = "0.1.0-alpha.1"

repositories {
    mavenCentral()
    maven("https://maven.blamejared.com") { content { includeGroup("mezz.jei") } }
    maven("https://api.modrinth.com/maven") { content { includeModule("maven.modrinth", "jade") } }
}

kotlin {
    jvmToolchain(25)
}

dependencies {
    compileOnly("mezz.jei:jei-26.1.2-common-api:29.47.0.111") { isTransitive = false }
    compileOnly("maven.modrinth:jade:Pr1h4azo") // Jade 26.1.12 for NeoForge
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    jarJar("org.jetbrains.kotlin:kotlin-stdlib") {
        version {
            strictly("[2.3.20,3.0.0)")
            prefer("2.3.20")
        }
    }
}

neoForge {
    version = "26.1.2.130"
    runs {
        create("client") { client() }
    }
    mods {
        create("passatempos") { sourceSet(sourceSets.main.get()) }
    }
    unitTest {
        enable()
        testedMod = mods.getByName("passatempos")
    }
}

tasks.test {
    systemProperty("passatempos.resources", file("src/main/resources").absolutePath)
    inputs.dir("src/main/resources/assets/passatempos/items")
    inputs.dir("src/main/resources/assets/passatempos/guides")
    inputs.dir("src/main/resources/data/passatempos/recipe")
    useJUnitPlatform()
}

tasks.processResources {
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to project.version)
    }
}

// Only workspaces with an explicit local profile path install the tested JAR.
val profilePath = providers.fileContents(layout.projectDirectory.file(".curseforge-profile")).asText
if (profilePath.isPresent) {
    val instance = file(profilePath.get().trim())
    val archive = tasks.jar.flatMap { it.archiveFile }
    tasks.build {
        doLast {
            val mods = instance.resolve("mods")
            check(instance.resolve("minecraftinstance.json").isFile && mods.isDirectory) {
                "Invalid CurseForge profile: $instance"
            }
            val target = mods.resolve("passatempos.jar").toPath()
            val temp = Files.createTempFile(mods.toPath(), "passatempos-", ".tmp")
            try {
                Files.copy(archive.get().asFile.toPath(), temp, StandardCopyOption.REPLACE_EXISTING)
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                logger.lifecycle("Passatempos installed in {}", instance)
            } finally {
                Files.deleteIfExists(temp)
            }
        }
    }
}
