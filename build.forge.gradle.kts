import me.modmuss50.mpp.ReleaseType
import dev.kikugie.stonecutter.controller.task.StonecutterTaskMutexService

plugins {
    id("no-liquid-minecraft-conventions")
    id("net.neoforged.moddev.legacyforge")
    id("me.modmuss50.mod-publish-plugin")
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-forge"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    else -> JavaVersion.VERSION_16
}

// This can be used for publishing on Modrinth and Curseforge
val compatibleVersions: List<String> = sc.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }
val serverLaunchTestDirectory = layout.buildDirectory.dir("server-launch-test/${project.name}").get().asFile

extensions.configure<com.noliquidsnether.gradle.MinecraftConventionsExtension>("minecraftConventions") {
    configureJava(requiredJava)
    configureServerLaunchTest(serverLaunchTestDirectory)
    configureMixinResources(requiredJava, forgeRefmap = true)
    configureForgeConfigurate(sc.properties["deps.configurate"])
}

dependencies {
    // Mixin
    annotationProcessor("org.spongepowered:mixin:${sc.properties["deps.mixin"]}:processor")
    compileOnly(annotationProcessor("io.github.llamalad7:mixinextras-common:${sc.properties["deps.mixinextras"]}")!!)
    implementation(jarJar("io.github.llamalad7:mixinextras-forge:${sc.properties["deps.mixinextras"]}")!!)
}

legacyForge {
    enable {
        forgeVersion = sc.properties["deps.forge_loader"]
    }

    mods {
        register(sc.properties["mod.forge_id"]) {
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

mixin {
    add(sourceSets.main.get(), "no-liquid-nether.refmap.json")
    config("no-liquid-nether.mixins.json")
    config("no-liquid-nether.forge.mixins.json")
}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.forge_id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
        }

        filesMatching("META-INF/mods.toml") { expand(props) }

        exclude(
            "fabric.mod.json",
            "*.ct",
            "META-INF/neoforge.mods.toml",
            "no-liquid-nether.fabric.mixins.json",
            "no-liquid-nether.neoforge.mixins.json"
        )
    }

    jar {
        manifest.attributes(
            "MixinConfigs" to "no-liquid-nether.mixins.json,no-liquid-nether.forge.mixins.json"
        )
    }

    named("createMinecraftArtifacts") {
        dependsOn("stonecutterGenerate")

        // Forge recompiling multiple versions in parallel can slow down the system
        usesService(StonecutterTaskMutexService.create(gradle, name))
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        from(named<Jar>("reobfJar").flatMap { it.archiveFile }, named<Jar>("sourcesJar").flatMap { it.archiveFile })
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
    file = tasks.named<Jar>("reobfJar").flatMap { it.archiveFile }
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("forge")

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
