package com.snupkindeker.ezplorer.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsDefaultsTest {

    @Test fun defaultCategories_notEmpty() {
        assertTrue(DEFAULT_CATEGORIES.isNotEmpty())
    }

    @Test fun defaultCategories_idsAreUnique() {
        val ids = DEFAULT_CATEGORIES.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test fun defaultCategories_allBuiltin() {
        assertTrue(DEFAULT_CATEGORIES.all { it.isBuiltin })
    }

    @Test fun defaultCategories_titlesNotBlank() {
        assertTrue(DEFAULT_CATEGORIES.all { it.title.isNotBlank() })
    }

    @Test fun defaultCategories_extensionsLowerCase() {
        DEFAULT_CATEGORIES.forEach { cat ->
            assertTrue(
                "Категория ${cat.title} содержит расширения не в нижнем регистре",
                cat.extensions.all { it == it.lowercase() }
            )
        }
    }

    @Test fun defaultCategories_noDuplicateExtensions() {
        DEFAULT_CATEGORIES.forEach { cat ->
            assertEquals(
                "Дубликаты в категории ${cat.title}",
                cat.extensions.size,
                cat.extensions.distinct().size
            )
        }
    }

    @Test fun defaultCategories_extensionsNotEmpty() {
        assertTrue(DEFAULT_CATEGORIES.all { it.extensions.isNotEmpty() })
    }

    @Test fun defaultCategories_containExpectedIds() {
        val ids = DEFAULT_CATEGORIES.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("documents", "images", "videos", "music", "archives", "apk")))
    }

    @Test fun defaultAccents_notEmpty() {
        assertTrue(DEFAULT_ACCENTS.isNotEmpty())
    }

    @Test fun defaultAccents_namesNotBlank() {
        assertTrue(DEFAULT_ACCENTS.all { it.name.isNotBlank() })
    }

    @Test fun defaultAccents_argbInRange() {
        DEFAULT_ACCENTS.forEach { preset ->
            assertTrue(preset.argb in 0L..0xFFFFFFFFL)
        }
    }

    @Test fun defaultAccents_noDuplicateArgb() {
        val colors = DEFAULT_ACCENTS.map { it.argb }
        assertEquals(colors.size, colors.distinct().size)
    }

    @Test fun themeModes_haveLabels() {
        ThemeMode.entries.forEach { mode ->
            assertFalse(mode.label.isBlank())
        }
    }
}