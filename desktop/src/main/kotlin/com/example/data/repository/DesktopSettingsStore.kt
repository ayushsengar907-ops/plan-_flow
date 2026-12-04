package com.example.data.repository

import java.util.Properties

object DesktopSettingsStore {
    private val lock = Any()

    fun getString(key: String, defaultValue: String? = null): String? = synchronized(lock) {
        loadProperties().getProperty(key, defaultValue)
    }

    fun getBoolean(key: String, defaultValue: Boolean): Boolean = synchronized(lock) {
        val raw = loadProperties().getProperty(key) ?: return@synchronized defaultValue
        raw.toBooleanStrictOrNull() ?: defaultValue
    }

    fun putStrings(entries: Map<String, String>) = synchronized(lock) {
        val props = loadProperties()
        entries.forEach { (k, v) -> props.setProperty(k, v) }
        saveProperties(props)
    }

    fun putBoolean(key: String, value: Boolean) = synchronized(lock) {
        val props = loadProperties()
        props.setProperty(key, value.toString())
        saveProperties(props)
    }

    private fun loadProperties(): Properties {
        val props = Properties()
        val file = DesktopAppPaths.settingsFile()
        if (file.exists()) {
            runCatching {
                file.inputStream().use { props.load(it) }
            }
        }
        return props
    }

    private fun saveProperties(props: Properties) {
        val file = DesktopAppPaths.settingsFile()
        runCatching {
            file.parentFile?.mkdirs()
            file.outputStream().use { props.store(it, "PlanFlow Desktop Settings") }
        }.onFailure {
            System.err.println("PlanFlow: Failed to save settings: ${it.message}")
        }
    }
}
