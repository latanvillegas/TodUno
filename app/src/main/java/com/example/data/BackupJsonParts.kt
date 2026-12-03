package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

/** An oversized single document must never be offered as a restorable v1 backup. */
class BackupRequiresPartsException : IOException("Backup exceeds the single-document limits")

internal object BackupJsonParts {
    private fun bytes(value: String): Int = value.toByteArray(Charsets.UTF_8).size

    // Preserve the original portable JSON v1 representation of forward slashes.
    // Use the same rendering for both output and byte accounting.
    private fun render(value: JSONObject): String = value.toString().replace("\\/", "/")

    fun single(root: JSONObject): String {
        if (root.getJSONArray("notes").length() > BackupImportValidator.MAX_NOTES)
            throw BackupRequiresPartsException()
        val json = render(root)
        if (bytes(json) > BackupImportValidator.MAX_BACKUP_BYTES) throw BackupRequiresPartsException()
        BackupImportValidator.validate(json)
        return json
    }

    /**
     * Each part is a complete, independently importable v1 document. Preferences,
     * history and alarm/timer definitions occur only in the first part. The
     * caller must preserve part order and report partial writes.
     */
    fun split(
        root: JSONObject,
        maxNotes: Int = BackupImportValidator.MAX_NOTES,
        maxBytes: Int = BackupImportValidator.MAX_BACKUP_BYTES
    ): Sequence<String> = sequence {
        require(maxNotes in 1..BackupImportValidator.MAX_NOTES)
        require(maxBytes in 1..BackupImportValidator.MAX_BACKUP_BYTES)
        val originalNotes = root.getJSONArray("notes")

        fun envelope(first: Boolean): JSONObject = JSONObject().apply {
            if (first) {
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key != "notes") put(key, root.get(key))
                }
            } else {
                put("app", root.getString("app"))
                put("backupFormatVersion", root.getInt("backupFormatVersion"))
                if (root.has("exportedAtEpochMs")) put("exportedAtEpochMs", root.get("exportedAtEpochMs"))
                put("settings", JSONObject())
                put("calculationHistory", JSONArray())
            }
            put("notes", JSONArray())
        }

        fun checked(document: JSONObject): String {
            val json = render(document)
            require(bytes(json) <= maxBytes && document.getJSONArray("notes").length() <= maxNotes)
            BackupImportValidator.validate(json)
            return json
        }

        var document = envelope(true)
        var notes = document.getJSONArray("notes")
        var used = bytes(render(document))
        require(used <= maxBytes) { "Backup metadata exceeds the document limit" }

        for (i in 0 until originalNotes.length()) {
            val note = originalNotes.getJSONObject(i)
            val noteBytes = bytes(render(note))
            var additional = noteBytes + if (notes.length() == 0) 0 else 1
            if (notes.length() >= maxNotes || additional > maxBytes - used) {
                yield(checked(document))
                document = envelope(false)
                notes = document.getJSONArray("notes")
                used = bytes(render(document))
                additional = noteBytes
            }
            require(additional <= maxBytes - used) { "One note exceeds the document limit" }
            notes.put(note)
            used += additional
        }
        yield(checked(document))
    }
}
