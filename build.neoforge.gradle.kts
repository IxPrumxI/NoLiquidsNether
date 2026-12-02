import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("no-liquid-minecraft-conventions")
    id("net.neoforged.moddev")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.mixin)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-neoforge"
sc.properties.tags(sc.current.version, "neoforge")

configurations.configureEach {
    resolutionStrategy {
        if (sc.current.parsed >= "1.21.4" && sc.current.parsed < "1.21.11") {
            force(
                "com.fasterxml.jackson.core:jackson-databind:2.13.4.2",
                "com.fasterxml.jackson.core:jackson-annotations:2.13.4",
                "com.fasterxml.jackson.core:jackson-core:2.13.4"
            )
        }
    }
}

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    else -> JavaVersion.VERSION_17
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }
val serverLaunchTestDirectory = layout.buildDirectory.dir("server-launch-test/${project.name}").get().asFile

extensions.configure<com.noliquidsnether.gradle.MinecraftConventionsExtension>("minecraftConventions") {
    configureJava(requiredJava)
    configureServerLaunchTest(serverLaunchTestDirectory)
    configureMixinResources(requiredJava)
}

fletchingTable {
    mixins.configure(sourceSets.main.get()) {
        mixin("no-liquid-nether.mixins.json")
        mixin("no-liquid-nether.neoforge.mixins.json", "neoforge")
    }
}

neoForge {
    version = sc.properties["deps.neo_loader"]

    mods {
        register(sc.properties["mod.neoforge_id"]) {
            sourceSet(sourceSets.main.get())
        }
    }

    runs {
        configureEach {
            if (name == "server" || name == "testServer") programArgument("--nogui")
        }

        register("client") {
            gameDirectory = rootProject.file("run") // Shares the run directory between versions
            client()
        }

        register("server") {
            gameDirectory = rootProject.file("run")
            server()
        }

        register("testServer") {
            gameDirectory = serverLaunchTestDirectory
            server()
        }
    }
}

dependencies {
    implementation(jarJar("org.spongepowered:configurate-yaml:${sc.properties["deps.configurate"]}")!!)
    implementation(jarJar("org.spongepowered:configurate-jackson:${sc.properties["deps.configurate"]}")!!)
    if (sc.current.parsed < "1.21.9") {
        add("additionalRuntimeClasspath", "org.spongepowered:configurate-yaml:${sc.properties["deps.configurate"]}")
        add("additionalRuntimeClasspath", "org.spongepowered:configurate-jackson:${sc.properties["deps.configurate"]}")
    }
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.neoforge_id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
        }

        val legacyNeoForge = sc.current.parsed < "1.20.5"
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(props)
            if (legacyNeoForge) path = "META-INF/mods.toml"
        }

        exclude(
            "fabric.mod.json",
            "*.ct",
            "META-INF/mods.toml",
            "no-liquid-nether.fabric.mixins.json",
            "no-liquid-nether.forge.mixins.json",
            "pack.mcmeta"
        )
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // NeoForge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(jar.flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
        into(rootProject.layout.buildDirectory.file("libs/${sc.properties["mod.version"]}"))
    }
}

publishMods {
    val modrinthToken: String? = env.fetchOrNull("MODRINTH_TOKEN")
    val publishMr: Boolean = sc.properties.getAs("publish.modrinth")
    val releaseToken: String? = env.fetchOrNull("GITHUB_TOKEN")
    val publishRelease: Boolean = sc.properties.getAs("publish.github")

    dryRun = sc.properties.getAs<Boolean>("publish.dry_run")
        || (publishMr && modrinthToken == null)
        || (publishRelease && releaseToken == null)
    type = ReleaseType.of(sc.properties["publish.status"])
    file = tasks.jar.flatMap { it.archiveFile }
    displayName = "${sc.properties["mod.name"]} NeoForge ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("neoforge")

    if (publishMr) modrinth {
        additionalFile(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile }) { type = SOURCES_JAR }
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
        environment = SERVER_ONLY_CLIENT_OPTIONAL
    }

    if (publishRelease) {
        additionalFiles.from(tasks.named<Jar>("sourcesJar").flatMap { it.archiveFile })
        github {
            accessToken = releaseToken
            parent(rootProject.tasks.named("publishGithub"))
        }
    }
}
