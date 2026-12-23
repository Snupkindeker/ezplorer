package com.snupkindeker.ezplorer.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FileUtilsTest {

    @Test fun zeroBytes() {
        assertEquals("0 Б", formatFileSize(0))
    }

    @Test fun negativeSize_returnsDash() {
        assertEquals("—", formatFileSize(-1))
    }

    @Test fun bytesBelowKilo() {
        assertEquals("1023 Б", formatFileSize(1023))
    }

    @Test fun exactlyOneKilo() {
        assertEquals("1.00 КБ", formatFileSize(1024))
    }

    @Test fun oneAndHalfKilo() {
        assertEquals("1.50 КБ", formatFileSize(1536))
    }

    @Test fun oneMegabyte() {
        assertEquals("1.00 МБ", formatFileSize(1024L * 1024))
    }

    @Test fun oneGigabyte() {
        assertEquals("1.00 ГБ", formatFileSize(1024L * 1024 * 1024))
    }

    @Test fun oneTerabyte() {
        assertEquals("1.00 ТБ", formatFileSize(1024L * 1024 * 1024 * 1024))
    }

    @Test fun largeValueStaysInTerabytes() {
        assertEquals("2.00 ТБ", formatFileSize(2L * 1024 * 1024 * 1024 * 1024))
    }
}