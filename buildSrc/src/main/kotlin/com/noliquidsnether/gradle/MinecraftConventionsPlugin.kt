package com.noliquidsnether.gradle

import java.io.File
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.bundling.Jar
import org.gradle.api.tasks.testing.Test
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JvmVendorSpec

class MinecraftConventionsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.extensions.create(
            "minecraftConventions",
            MinecraftConventionsExtension::class.java,
            project
        )
    }
}

open class MinecraftConventionsExtension(private val project: Project) {
    fun configureForgeConfigurate(version: String) {
        val configurateRuntime = project.configurations.create("configurateRuntime") {
            exclude(mapOf("group" to "org.checkerframework"))
            exclude(mapOf("group" to "com.google.errorprone"))
        }
        val libraryDirectory = project.layout.buildDirectory.dir("forge-configurate")
        val libraryFile = libraryDirectory.map { it.file("configurate-library.jar").asFile }
        val libraryTask = project.tasks.register("forgeConfigurateLibrary", Jar::class.java) {
            archiveFileName.set("configurate-library.jar")
            destinationDirectory.set(libraryDirectory)
            from(project.provider { configurateRuntime.map { project.zipTree(it) } })
            exclude(
                "META-INF/MANIFEST.MF",
                "META-INF/*.SF",
                "META-INF/*.RSA",
                "META-INF/*.DSA",
                "module-info.class",
                "META-INF/versions/**/module-info.class"
            )
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            manifest.attributes(mapOf(
                "FMLModType" to "LIBRARY",
                "Automatic-Module-Name" to "org.spongepowered.configurate"
            ))
        }

        listOf("configurate-yaml", "configurate-jackson").forEach { artifact ->
            val dependency = "org.spongepowered:$artifact:$version"
            project.dependencies.add("implementation", dependency)
            project.dependencies.add(configurateRuntime.name, dependency)
        }
        project.dependencies.add("runtimeOnly", project.files(libraryFile))
        project.dependencies.add("compileOnly", project.files(libraryTask))
        project.dependencies.add("jarJar", project.files(libraryFile))
        project.tasks.named("jarJar").configure {
            dependsOn(libraryTask)
        }

        project.tasks.withType(JavaExec::class.java).configureEach {
            dependsOn(libraryTask)
        }
        project.tasks.withType(Test::class.java).configureEach {
            dependsOn(libraryTask)
        }
    }

    fun configureJava(requiredJava: JavaVersion) {
        project.extensions.configure(JavaPluginExtension::class.java) {
            withSourcesJar()
            sourceCompatibility = requiredJava
            targetCompatibility = requiredJava
            toolchain.apply {
                vendor.set(JvmVendorSpec.ADOPTIUM)
                languageVersion.set(JavaLanguageVersion.of(requiredJava.majorVersion))
            }
        }
    }

    fun configureServerLaunchTest(serverDirectory: File) {
        val serverLog = serverDirectory.resolve("logs/latest.log")

        project.tasks.withType(JavaExec::class.java)
            .matching { it.name == "runTestServer" }
            .configureEach {
                if (name == "runTestServer") {
                    notCompatibleWithConfigurationCache("Server launch tests use controlled console input.")
                    standardInput = "stop\n".byteInputStream()
                    doFirst {
                        serverDirectory.deleteRecursively()
                        serverDirectory.mkdirs()
                        serverDirectory.resolve("eula.txt").writeText("eula=true\n")
                        serverDirectory.resolve("server.properties").writeText("")
                    }
                }
            }

        project.tasks.register("testServerLaunch") {
            group = "verification"
            description = "Starts a dedicated server, verifies mod/world startup, and shuts it down."
            notCompatibleWithConfigurationCache("Server launch tests inspect the generated server log.")
            dependsOn("runTestServer")
            doLast {
                check(serverLog.isFile) {
                    "Server launch did not produce a log at ${serverLog.absolutePath}"
                }
                val log = serverLog.readText()
                check("No Liquids Nether initialized" in log) {
                    "Mod initialization was not found in ${serverLog.absolutePath}"
                }
                check("Done (" in log) {
                    "The server did not reach the world-ready state; see ${serverLog.absolutePath}"
                }
                val errors = log.lineSequence().filter {
                    "/ERROR]" in it || "/FATAL]" in it
                }.toList()
                check(errors.isEmpty()) {
                    "Server startup logged errors:\n${errors.joinToString("\n")}"
                }
            }
        }
    }

    fun configureMixinResources(requiredJava: JavaVersion, forgeRefmap: Boolean = false) {
        if (forgeRefmap) {
            project.tasks.named("jar", Jar::class.java).configure {
                duplicatesStrategy = DuplicatesStrategy.EXCLUDE
            }

            project.tasks.withType(JavaExec::class.java)
                .matching { it.name == "runServer" || it.name == "runTestServer" }
                .configureEach {
                    dependsOn(project.tasks.named("compileJava"), project.tasks.named("processResources"))
                    doFirst {
                        val refmap = project.layout.buildDirectory
                            .file("mixin/no-liquid-nether.refmap.json")
                            .get()
                            .asFile
                        check(refmap.isFile) { "Forge refmap was not generated at ${refmap.absolutePath}" }
                        refmap.copyTo(
                            project.layout.buildDirectory
                                .file("resources/main/no-liquid-nether.refmap.json")
                                .get()
                                .asFile,
                            overwrite = true
                        )
                    }
                }
        }

        project.tasks.withType(ProcessResources::class.java).configureEach {
            filesMatching("*.mixins.json") {
                expand(mapOf("java" to "JAVA_${requiredJava.majorVersion}"))
                if (forgeRefmap) {
                    filter { line ->
                        if (line.trimStart() == "{") {
                            line.replaceFirst("{", """{ "refmap": "no-liquid-nether.refmap.json",""")
                        } else {
                            line
                        }
                    }
                }
            }
        }
    }
}
