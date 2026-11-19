package com.patterncast.core

import kotlin.test.Test
import kotlin.test.assertEquals

class BuildSmokeTest {
    @Test
    fun testClassLivesInCorePackage() {
        assertEquals("com.patterncast.core", BuildSmokeTest::class.java.packageName)
    }
}