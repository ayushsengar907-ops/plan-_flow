package com.example.data.repository

import java.io.File

object DesktopAppPaths {
    val dataDir: File by lazy {
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        val userHome = System.getProperty("user.home").orEmpty().ifBlank { "." }
        val baseDir = when {
            osName.contains("win") -> {
                val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                if (appData != null) File(appData, "PlanFlow") else File(userHome, ".planflow")
            }
            osName.contains("mac") -> {
                File(userHome, "Library/Application Support/PlanFlow")
            }
            else -> {
                File(userHome, ".planflow")
            }
        }
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        baseDir
    }

    fun tasksFile(): File = File(dataDir, "tasks.json")
    fun columnsFile(): File = File(dataDir, "columns.json")
    fun settingsFile(): File = File(dataDir, "settings.properties")
}
