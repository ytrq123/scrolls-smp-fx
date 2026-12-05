plugins { id("net.fabricmc.fabric-loom-remap") version "1.19.3" }

group = "dev.scrollsmp"
version = "0.2.2"

base { archivesName.set("scrollsfx") }

repositories {
    maven("https://maven.fabricmc.net/")
    mavenCentral()
}

val minecraftVersion = "1.21.11"
val loaderVersion = "0.20.1"
val fabricApiVersion = "0.141.6+1.21.11"

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings(loom.officialMojangMappings())
    modImplementation("net.fabricmc:fabric-loader:$loaderVersion")
    modImplementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
}

val dev: SourceSet = sourceSets.create("dev") {
    compileClasspath += sourceSets["main"].compileClasspath + sourceSets["main"].output
    runtimeClasspath += sourceSets["main"].runtimeClasspath + sourceSets["main"].output
}

loom {
    mods {
        register("scrollsfx") { sourceSet(sourceSets["main"]) }
        register("scrollsfx_dev") { sourceSet(dev) }
    }
    runs {
        named("client") {
            client()
            runDir("run")
            source(dev)
            property("fabric.log.level", "info")
            programArgs("--username", "FxDev", "--uuid", "00000000-0000-0000-0000-00000000f0f0", "--userType", "legacy",
                    "--accessToken", "0", "--width", "960", "--height", "540")
        }
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
    options.encoding = "UTF-8"
}

tasks.processResources {
    includeEmptyDirs = false
    inputs.property("version", project.version)
    inputs.property("minecraft", minecraftVersion)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version, "minecraft" to minecraftVersion)
    }
    filesMatching("assets/scrollsfx/models/giant/*.png") {
        path = path.replace("assets/scrollsfx/models/giant/", "assets/scrollsfx/textures/giant/")
    }
}

val pluginSources = file(providers.gradleProperty("pluginSources").getOrElse("../src/main/java"))
if (pluginSources.resolve("dev/scrollsmp/scrolls/f98/FxWire.java").isFile) {
    val protocolTest: SourceSet = sourceSets.create("protocolTest") {
        java {
            srcDir("src/protocolTest/java")
            srcDir(pluginSources)
            include("dev/scrollsmp/fx/**", "dev/scrollsmp/scrolls/f98/FxWire.java",
                    "dev/scrollsmp/scrolls/f98/KatanaWire.java")
        }
        compileClasspath += sourceSets["main"].output
        runtimeClasspath += sourceSets["main"].output + sourceSets["main"].compileClasspath
    }
    val runProtocolTest = tasks.register<JavaExec>("protocolTest") {
        description = "Round trip of the scrolls:fx wire format between plugin and mod."
        group = "verification"
        classpath = protocolTest.runtimeClasspath
        mainClass.set("dev.scrollsmp.fx.test.ProtocolRoundTrip")
    }
    tasks.check { dependsOn(runProtocolTest) }
}
