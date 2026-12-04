import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.2.10"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
    id("org.jetbrains.compose") version "1.9.3"
}

group = "com.aistudio.planner"
version = "1.0.0"

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2")
    implementation("org.json:json:20240303")
}

tasks.named<ProcessResources>("processResources") {
    from("../app/src/main/res/font") {
        include("*.ttf")
        into("font")
    }
    from("../app/src/main/res/mipmap-xxxhdpi") {
        include("ic_launcher.png")
        into("icon")
        rename("ic_launcher.png", "planflow.png")
    }
}

compose.desktop {
    application {
        mainClass = "com.example.desktop.MainKt"

        jvmArgs += listOf(
            "-Dapple.awt.application.appearance=system",
            "-Dapple.laf.useScreenMenuBar=true",
            "-Dapple.awt.application.name=PlanFlow"
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)

            packageName = "PlanFlow"
            packageVersion = "1.0.0"
            description = "PlanFlow — Offline Glassmorphism Productivity Planner"
            vendor = "PlanFlow"
            copyright = "Copyright © 2026 PlanFlow"
            includeAllModules = true

            val winIcon = file("packaging/planflow.ico")
            val macIcon = file("packaging/planflow.icns")
            val linuxIcon = file("../app/src/main/res/mipmap-xxxhdpi/ic_launcher.png")

            windows {
                menu = true
                menuGroup = "PlanFlow"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "8f43b2c6-9e1a-4b7f-a523-7e6f4a8d9102"
                if (winIcon.exists()) {
                    iconFile.set(winIcon)
                }
            }

            macOS {
                bundleID = "com.aistudio.planner.vxkj"
                appStore = false
                dockName = "PlanFlow"
                if (macIcon.exists()) {
                    iconFile.set(macIcon)
                }
            }

            linux {
                packageName = "planflow"
                debMaintainer = "ayushsengar907@gmail.com"
                menuGroup = "Office"
                appCategory = "Office"
                shortcut = true
                if (linuxIcon.exists()) {
                    iconFile.set(linuxIcon)
                }
            }
        }
    }
}
