plugins {
    kotlin("jvm") version "2.3.20"
    id("net.neoforged.moddev") version "2.0.151"
}

group = "dev.rafaelhofstatter.passatempos"
version = "0.1.0-alpha.1"

repositories {
    mavenCentral()
}

kotlin {
    jvmToolchain(25)
}

dependencies {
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
    useJUnitPlatform()
}

tasks.processResources {
    filesMatching("META-INF/neoforge.mods.toml") {
        expand("version" to project.version)
    }
}
