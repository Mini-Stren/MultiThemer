/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package com.ministren.multithemer

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Behaviour of the [MultiThemer] singleton: initialization, theme restoration
 * and theme switching.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
internal class MultiThemerTest {

    private lateinit var application: Application
    private lateinit var preferences: SharedPreferences

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        preferences = application.getSharedPreferences("multithemer_test", Context.MODE_PRIVATE)
        preferences.edit().clear().commit()
        MultiThemer.reset()
        MultiThemer.setLoggingEnabled(false)
    }

    @After
    fun tearDown() {
        MultiThemer.reset()
    }

    @Test
    fun `initialize without themes uses all predefined themes`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .initialize()

        assertEquals(MultiThemer.THEME.entries.size, MultiThemer.getThemesList().size)
        assertEquals(MultiThemer.THEME.INDIGO.tag, MultiThemer.getSavedThemeTag())
        assertEquals(MultiThemer.THEME.INDIGO.styleResID, MultiThemer.getActiveTheme()?.styleResID)
    }

    @Test
    fun `initialize persists the explicit default theme`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.BLUE)
            .addTheme(MultiThemer.THEME.PURPLE, isDefault = true)
            .initialize()

        assertEquals("Purple", MultiThemer.getSavedThemeTag())
        assertEquals(MultiThemer.THEME.PURPLE.styleResID, MultiThemer.getActiveTheme()?.styleResID)
    }

    @Test
    fun `initialize restores the previously saved theme`() {
        preferences.edit().putString(MultiThemer.PREFERENCE_KEY, "Blue").commit()

        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.BLUE)
            .addTheme(MultiThemer.THEME.PURPLE, isDefault = true)
            .initialize()

        assertEquals("Blue", MultiThemer.getSavedThemeTag())
        assertEquals(MultiThemer.THEME.BLUE.styleResID, MultiThemer.getActiveTheme()?.styleResID)
    }

    @Test
    fun `initialize falls back to the default theme when the saved tag is unknown`() {
        preferences.edit().putString(MultiThemer.PREFERENCE_KEY, "No longer there").commit()

        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.RED)
            .initialize()

        assertEquals("Red", MultiThemer.getSavedThemeTag())
    }

    @Test
    fun `saved tag is null before any theme was saved`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.RED)
            .initialize()
        preferences.edit().remove(MultiThemer.PREFERENCE_KEY).commit()

        assertNull(MultiThemer.getSavedThemeTagOrNull())
    }

    @Test(expected = IllegalStateException::class)
    fun `second initialize throws`() {
        MultiThemer.build(application).setSharedPreferences(preferences).initialize()
        MultiThemer.build(application).setSharedPreferences(preferences).initialize()
    }

    @Test(expected = IllegalArgumentException::class)
    fun `duplicate theme tag is rejected`() {
        MultiThemer.build(application)
            .addTheme("Duplicate", R.style.MultiThemer_Red)
            .addTheme("Duplicate", R.style.MultiThemer_Blue)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `duplicate style resource id is rejected`() {
        MultiThemer.build(application)
            .addTheme("First", R.style.MultiThemer_Red)
            .addTheme("Second", R.style.MultiThemer_Red)
    }

    @Test
    fun `changeTheme switches the active theme once`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.RED, isDefault = true)
            .addTheme(MultiThemer.THEME.BLUE)
            .initialize()

        assertTrue(MultiThemer.changeTheme(MultiThemer.THEME.BLUE))
        assertEquals("Blue", MultiThemer.getSavedThemeTag())
        assertEquals(MultiThemer.THEME.BLUE.styleResID, MultiThemer.getActiveTheme()?.styleResID)

        assertFalse(MultiThemer.changeTheme(MultiThemer.THEME.BLUE))
    }

    @Test
    fun `changeTheme by tag and by style resource id`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.RED, isDefault = true)
            .addTheme(MultiThemer.THEME.GREEN)
            .initialize()

        assertTrue(MultiThemer.changeTheme("Green"))
        assertEquals(MultiThemer.THEME.GREEN.styleResID, MultiThemer.getActiveTheme()?.styleResID)

        assertTrue(MultiThemer.changeTheme(MultiThemer.THEME.RED.styleResID))
        assertEquals("Red", MultiThemer.getSavedThemeTag())
    }

    @Test
    fun `changeTheme rejects a theme outside the list`() {
        MultiThemer.build(application)
            .setSharedPreferences(preferences)
            .addTheme(MultiThemer.THEME.RED)
            .initialize()

        assertFalse(MultiThemer.changeTheme("Not a theme"))
        assertFalse(MultiThemer.changeTheme(ColorTheme(application, "Not a theme", R.style.MultiThemer_Red)))
        assertFalse(MultiThemer.changeTheme(null as ColorTheme?))
    }

    @Test
    fun `themes list is a snapshot of the builder list`() {
        val builder = MultiThemer.build(application).setSharedPreferences(preferences)
        val red = ColorTheme(application, "Red", R.style.MultiThemer_Red)

        builder.addTheme(red)
        builder.initialize()

        assertEquals(listOf(red), MultiThemer.getThemesList())

        builder.addTheme(ColorTheme(application, "Blue", R.style.MultiThemer_Blue))
        assertEquals(listOf(red), MultiThemer.getThemesList())
    }

    @Test
    fun `theme with the same tag and style is equal`() {
        val first = ColorTheme(application, "Red", R.style.MultiThemer_Red)
        val second = ColorTheme(application, "Red", R.style.MultiThemer_Red)
        val other = ColorTheme(application, "Red", R.style.MultiThemer_Blue)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertFalse(first == other)
    }

    @Test
    fun `theme resolves its own colors`() {
        val red = ColorTheme(application, "Red", R.style.MultiThemer_Red)

        assertEquals(0xFFF44336.toInt(), red.getColorPrimary())
        assertEquals(0xFFD32F2F.toInt(), red.getColorPrimaryDark())
    }
}
