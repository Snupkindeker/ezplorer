package com.snupkindeker.ezplorer.util

object FileTypeUtils {

    fun extensionOf(fileName: String): String =
        fileName.substringAfterLast('.', "").lowercase()

    fun matchesExtensions(fileName: String, extensions: Set<String>): Boolean {
        val lower = fileName.lowercase()
        val ext = extensionOf(lower)

        if (ext in extensions) return true
        if (lower.endsWith(".tar.gz") && ("tar.gz" in extensions || "gz" in extensions)) return true
        if (lower.endsWith(".tar.xz") && ("tar.xz" in extensions || "xz" in extensions)) return true

        return false
    }
}