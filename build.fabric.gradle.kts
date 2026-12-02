import me.modmuss50.mpp.ReleaseType

plugins {
    id("no-liquid-minecraft-conventions")
    // This plugin applies the correct loom variant based on the Minecraft version
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin")
    alias(ft.plugins.mixin)
}

// DO NOT set group = ...!
version = "${sc.properties["mod.version"]}+${sc.current.version}"
base.archivesName = "${sc.properties["mod.id"]}-fabric"

val requiredJava: JavaVersion = when {
    sc.current.parsed >= "26.1" -> JavaVersion.VERSION_25
    sc.current.parsed >= "1.20.5" -> JavaVersion.VERSION_21
    sc.current.parsed >= "1.18" -> JavaVersion.VERSION_17
    sc.current.parsed >= "1.17" -> JavaVersion.VERSION_16
    else -> JavaVersion.VERSION_1_8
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

loom {
    fabricModJsonPath = rootProject.file("src/main/resources/fabric.mod.json") // Useful for interface injection
    accessWidenerPath = sc.process(
        rootProject.file("src/main/resources/no-liquid-nether.ct"),
        "build/processed.ct"
    )

    decompilerOptions.named("vineflower") {
        options.put("mark-corresponding-synthetics", "1") // Adds names to lambdas - useful for mixins
    }

    runConfigs.all {
        preferGradleTask = true
        generateRunConfig = true
        runDirectory = rootProject.file("run") // Shares the run directory between versions
        jvmArguments.add("-Dmixin.debug.export=true") // Exports transformed classes for debugging
        if (name == "server" || name == "testServer") programArguments.add("--nogui")
    }

    runConfigs.register("testServer") {
        server()
        runDirectory = serverLaunchTestDirectory
        preferGradleTask = true
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    // Applies Mojang Mappings on obfuscated versions
    loomx.applyMojangMappings()

    // Use `mod{dependency type}` even on 26.1+ - loom-back-compat converts them
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    val configurateYaml = "org.spongepowered:configurate-yaml:${sc.properties["deps.configurate"]}"
    modImplementation(configurateYaml)
    include(configurateYaml)
    val configurateJackson = "org.spongepowered:configurate-jackson:${sc.properties["deps.configurate"]}"
    modImplementation(configurateJackson)
    include(configurateJackson)

}

//fletchingTable {
//    mixins.configure(sourceSets.main.get()) {
//        mixin("no-liquid-nether.mixins.json")
//        mixin("no-liquid-nether.fabric.mixins.json", "fabric")
//    }
//}

tasks {
    processResources {
        fun MutableMap<String, String>.register(key: String, property: String) {
            val value: String = sc.properties[property]
            inputs.property(key, value)
            set(key, value)
        }

        val props = buildMap {
            register("id", "mod.id")
            register("name", "mod.name")
            register("version", "mod.version")
            register("minecraft", "mod.mc_compat")
        }

        filesMatching("fabric.mod.json") { expand(props) }

        exclude(
            "META-INF/neoforge.mods.toml",
            "META-INF/mods.toml",
            "META-INF/accesstransformer.cfg",
            "no-liquid-nether.neoforge.mixins.json",
            "no-liquid-nether.forge.mixins.json",
            "pack.mcmeta"
        )
    }

    register<Copy>("buildAndCollect") {
        group = "build"
        description = "Builds mod jars and copies results to `build/libs/{mod version}/`"

        inputs.property("version", sc.properties["mod.version"])
        // loomx.mod(Sources)Jar returns the jar task for the applied loom variant
        from(loomx.modJar.flatMap { it.archiveFile }, loomx.modSourcesJar.flatMap { it.archiveFile })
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
    file = loomx.modJar.flatMap { it.archiveFile }
    displayName = "${sc.properties["mod.name"]} Fabric ${sc.properties["mod.version"]} for ${sc.current.version}"
    changelog = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG-latest.md")).asText
    modLoaders.add("fabric")

    if (publishMr) modrinth {
        additionalFile(loomx.modSourcesJar.flatMap { it.archiveFile }) { type = SOURCES_JAR }
        projectId = sc.properties["publish.modrinth_id"]
        accessToken = modrinthToken
        minecraftVersions.addAll(compatibleVersions)
        environment = SERVER_ONLY_CLIENT_OPTIONAL
    }

    if (publishRelease) {
        additionalFiles.from(loomx.modSourcesJar.flatMap { it.archiveFile })
        github {
            accessToken = releaseToken
            parent(rootProject.tasks.named("publishGithub"))
        }
    }
}
