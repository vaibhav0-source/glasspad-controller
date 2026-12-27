package com.glasspad.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Persists user-created layout copies as individual JSON files in internal app storage.
 * Built-in presets are strictly read-only and never overwritten.
 */
class LayoutRepository(context: Context) {
    private val dir = File(context.filesDir, "layouts").apply { mkdirs() }

    fun builtIns(): List<LayoutProfile> = BuiltInLayouts.all()

    fun loadCopies(): List<LayoutProfile> {
        val files = dir.listFiles { f -> f.isFile && f.extension == "json" } ?: return emptyList()
        return files
            .sortedBy { it.lastModified() }
            .mapNotNull { file ->
                runCatching {
                    LayoutProfile.fromJson(JSONObject(file.readText(Charsets.UTF_8)))
                }.getOrNull()
            }
    }

    /**
     * Always creates a brand-new editable copy with a unique name and ID.
     */
    fun createCopyFrom(source: LayoutProfile, existingCopies: List<LayoutProfile>): LayoutProfile {
        val baseName = source.name.replace(Regex("""\s+Copy\s+\d+$"""), "").trim()
        val usedNames = existingCopies.map { it.name.lowercase() }.toSet()
        var idx = 1
        while ("$baseName copy $idx".lowercase() in usedNames) {
            idx++
        }
        val copyName = "$baseName Copy $idx"
        val copyId = "copy_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        return source.copy(
            id = copyId,
            name = copyName,
            subtitle = "Copy of $baseName",
            isBuiltIn = false,
            controls = source.controls.map { it.copy(bindings = it.bindings.toList()) },
        )
    }

    fun saveCopy(profile: LayoutProfile) {
        require(!profile.isBuiltIn) { "Built-in layouts are read-only and cannot be overwritten." }
        val file = File(dir, "${profile.id}.json")
        file.writeText(profile.toJson().toString(2), Charsets.UTF_8)
    }

    fun deleteCopy(profileId: String) {
        val file = File(dir, "$profileId.json")
        if (file.exists()) {
            file.delete()
        }
    }
}
