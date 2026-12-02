import me.modmuss50.mpp.ReleaseType

plugins {
    id("net.neoforged.moddev") version "2.0.149" apply false
    id("net.neoforged.moddev.legacyforge") version "2.0.149" apply false
    id("me.modmuss50.mod-publish-plugin") version "2.2.1"
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

stonecutter active "26.4-fabric"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)

    // Makes version- and loader-specific properties apply from `stonecutter.properties.toml`
    properties {
        tags(version, loader)
    }

    // Adds constants to Stonecutter comments (i.e. for `//? if fabric {...`)
    constants {
        match(loader, "fabric", "neoforge", "forge")
    }

    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"

    replacements {
        string(loader == "fabric" && current.parsed >= "1.21.11") {
            replace("ResourceLocation", "Identifier")
            replace(".location()", ".identifier()")
            replace("ResourceKey::location", "ResourceKey::identifier")
        }

        string((loader == "neoforge" || loader == "forge") && current.parsed < "1.21.11") {
            replace("Identifier", "ResourceLocation")
            replace(".identifier()", ".location()")
            replace("ResourceKey::identifier", "ResourceKey::location")
        }

        string(current.parsed >= "26.1") {
            replace("classTweaker v2 named", "classTweaker v2 official")
        }
    }
}

publishMods {
    val token: String? = env.fetchOrNull("GITHUB_TOKEN")
    dryRun = token == null || sc.properties.getAs<Boolean>("publish.dry_run")

    type = ReleaseType.STABLE
    version = sc.properties["mod.version"]
    displayName = "${sc.properties["mod.name"]} ${sc.properties["mod.version"]}"
    changelog = providers.fileContents(layout.projectDirectory.file("CHANGELOG-latest.md")).asText

    github {
        accessToken = token
        repository = "Owner/Repository"
        commitish = "main"
        tagName = "v${sc.properties["mod.version"]}"
        allowEmptyFiles = true
    }
}

stonecutter tasks {
    order("publishModrinth")
}

tasks.register("testAllServerLaunches") {
    group = "verification"
    description = "Runs the dedicated-server launch test for every configured Minecraft/loader profile."
    dependsOn(subprojects.map { "${it.path}:testServerLaunch" })
}

subprojects
    .groupBy { it.name.substringAfterLast('-') }
    .forEach { (loader, loaderProjects) ->
        val taskLoader = when (loader) {
            "neoforge" -> "NeoForge"
            "forge" -> "Forge"
            "fabric" -> "Fabric"
            else -> loader.replaceFirstChar { it.uppercase() }
        }
        tasks.register("test${taskLoader}ServerLaunches") {
            group = "verification"
            description = "Runs the dedicated-server launch test for every configured $loader profile."
            dependsOn(loaderProjects.map { "${it.path}:testServerLaunch" })
        }
    }

if (gradle.startParameter.taskNames.any { it.substringAfterLast(':') in tasks.names.filter { it.startsWith("test") && it.endsWith("ServerLaunches") }.toSet() }) {
    gradle.startParameter.isContinueOnFailure = true
}

subprojects.forEachIndexed { index, subproject ->
    val precedingLaunchChecks = subprojects.take(index)
        .map { "${it.path}:testServerLaunch" }
        .toTypedArray()
    subproject.tasks.matching { it.name == "runTestServer" }.configureEach {
        mustRunAfter(*precedingLaunchChecks)
    }
}
