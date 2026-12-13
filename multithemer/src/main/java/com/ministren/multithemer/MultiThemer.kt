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

import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.os.Build
import android.util.Log
import androidx.annotation.AnyThread
import androidx.annotation.DrawableRes
import androidx.annotation.MainThread
import androidx.annotation.StyleRes
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.appcompat.R as AppCompatR

/**
 * Provides easy way to use as many app themes as you would like.
 * Saves the last used application theme and restores it on the next app launch.
 *
 * All you need to do is:
 *
 * 1. Initialize [MultiThemer] in your [Application] class using [build],
 * and call [Builder.initialize] once the themes are configured.
 *
 * 2. Extend your activities from [MultiThemeActivity] to let them
 * automatically apply the active theme and restart after a theme change.
 *
 * 3. Define your themes in application resources, or use the 20 themes predefined in [THEME].
 *
 * Notes on [Builder]:
 *
 * 1. If you do not call any of the [Builder.addTheme] methods, the themes list is filled with
 * all predefined [THEME] themes and [THEME.INDIGO] is used as the default theme.
 * You can override that with [Builder.setDefault].
 * 2. If you add your own themes, pass `isDefault = true` to at least one of [Builder.addTheme]
 * calls; otherwise the first theme in the list becomes the default one.
 * 3. [Builder.setSharedPreferences] is optional,
 * [PreferenceManager.getDefaultSharedPreferences] is used by default.
 *
 * You can use [MultiThemerListFragment] to present all application themes
 * and give users an easy way to switch between them,
 * or use [getThemesList] and [getActiveTheme] to write your own theme chooser.
 *
 * Look at [GitHub repository](https://github.com/Mini-Stren/MultiThemer) for more info, screenshots and demo app.
 *
 * @see Builder.useAppIcon
 * @see THEME
 * @see ColorTheme
 * @see MultiThemeActivity
 *
 * Created by Mini-Stren on 28.08.2017.
 */
public object MultiThemer {

    internal const val LOG_TAG = "MultiThemer"
    internal const val PREFERENCE_KEY = "com.ministren.multithemer.SAVED_TAG"
    private const val PREFERENCE_NO_VALUE = "com.ministren.multithemer.NO_SAVED_TAG_VALUE"

    private lateinit var themesList: List<ColorTheme>
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var activeThemeTag: String

    @DrawableRes
    private var appIconResId: Int? = null
    private var initialized: Boolean = false

    /**
     * Whether info and debug logs are written to logcat.
     * The published artifact is a release build, so this is `false` by default
     * and can be enabled from the host application with [setLoggingEnabled].
     * Warnings and errors are always logged.
     */
    internal var loggingEnabled: Boolean = BuildConfig.DEBUG

    /**
     * Turns info and debug logging of the library on or off.
     * Useful to diagnose theme restoration problems in a release build.
     *
     * @param enabled `true` to write info and debug logs
     */
    public fun setLoggingEnabled(enabled: Boolean) {
        loggingEnabled = enabled
    }

    /**
     * Creates a [Builder] to initialize the library with.
     *
     * @param application [Application] to attach to
     * @return [Builder] to configure the library with
     */
    @MainThread
    public fun build(application: Application): Builder = Builder(application)

    /**
     * Applies the active theme to the specified activity and, if an app icon was set
     * with [Builder.useAppIcon], updates its task description.
     *
     * [MultiThemeActivity] calls this method in its `onCreate`.
     *
     * @param activity [Activity] to apply the theme to
     */
    @MainThread
    public fun applyThemeTo(activity: Activity) {
        val startTime = System.currentTimeMillis()
        checkInit()

        // The persisted tag is the single source of truth: another component or process
        // may have changed it since this process last looked.
        val activeTheme = getTheme(getSavedThemeTag()) ?: getActiveTheme() ?: return
        activeThemeTag = activeTheme.tag

        activity.setTheme(activeTheme.styleResID)

        val iconResId = appIconResId
        if (iconResId != null) {
            val primaryColor = activeTheme.getAttrColor(AppCompatR.attr.colorPrimary)
            val taskDescription = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityManager.TaskDescription.Builder().apply {
                    setIcon(iconResId)
                    setPrimaryColor(primaryColor)
                }.build()
            } else {
                val appIcon = BitmapFactory.decodeResource(activity.resources, iconResId)
                @Suppress("DEPRECATION")
                ActivityManager.TaskDescription(null, appIcon, primaryColor)
            }
            activity.setTaskDescription(taskDescription)
        }

        if (loggingEnabled) {
            val time = System.currentTimeMillis() - startTime
            Log.d(LOG_TAG, "theme applied in $time milliseconds to activity $activity")
        }
    }

    /**
     * Returns a snapshot of the themes list taken when the library was initialized.
     */
    @AnyThread
    public fun getThemesList(): List<ColorTheme> {
        checkInit()
        return themesList
    }

    @AnyThread
    public fun getSharedPreferences(): SharedPreferences {
        checkInit()
        return sharedPreferences
    }

    /**
     * Looks for the theme with the specified tag in the themes list.
     *
     * @param tag theme tag to find
     * @return [ColorTheme], or null if no theme has this tag
     */
    @AnyThread
    public fun getTheme(tag: String): ColorTheme? {
        checkInit()
        val theme = themesList.firstOrNull { it.tag == tag }
        if (theme == null && loggingEnabled) {
            Log.i(LOG_TAG, "theme with tag '$tag' not found")
        }
        return theme
    }

    /**
     * Looks for the theme with the specified style resource id in the themes list.
     *
     * @param styleResID style resource id to find
     * @return [ColorTheme], or null if no theme has this style
     */
    @AnyThread
    public fun getTheme(@StyleRes styleResID: Int): ColorTheme? {
        checkInit()
        val theme = themesList.firstOrNull { it.styleResID == styleResID }
        if (theme == null && loggingEnabled) {
            Log.i(LOG_TAG, "theme with style resource id '$styleResID' not found")
        }
        return theme
    }

    /**
     * Looks for the theme with the active tag in the themes list.
     *
     * @return [ColorTheme], or null if the active tag is not in the themes list
     */
    @AnyThread
    public fun getActiveTheme(): ColorTheme? {
        checkInit()
        return themesList.firstOrNull { it.tag == activeThemeTag }
    }

    /**
     * Returns the tag saved after the last theme change.
     *
     * @return saved theme tag, or a placeholder value if no theme was saved yet.
     * Use [getSavedThemeTagOrNull] to tell both cases apart
     */
    @AnyThread
    public fun getSavedThemeTag(): String =
        getSavedThemeTagOrNull() ?: PREFERENCE_NO_VALUE

    /**
     * Returns the tag saved after the last theme change.
     *
     * @return saved theme tag, or null if no theme was saved yet
     */
    @AnyThread
    public fun getSavedThemeTagOrNull(): String? {
        checkInit()
        return sharedPreferences.getString(PREFERENCE_KEY, null)
    }

    /**
     * Changes the active theme to the specified theme.
     *
     * @param theme [ColorTheme] to set as active
     * @return `true` if the active theme was changed, `false` if the theme is null,
     * is not a part of the themes list or is already active
     */
    @MainThread
    public fun changeTheme(theme: ColorTheme?): Boolean {
        checkInit()

        if (theme == null || theme !in themesList) {
            Log.w(LOG_TAG, "can't change theme to $theme")
            return false
        }

        if (theme.tag == getSavedThemeTagOrNull()) return false

        Log.i(LOG_TAG, "changing theme to $theme")

        activeThemeTag = theme.tag
        sharedPreferences.edit { putString(PREFERENCE_KEY, activeThemeTag) }
        return true
    }

    /**
     * Changes the active theme to the theme with the specified tag.
     *
     * @param tag theme tag
     * @return `true` if the active theme was changed
     */
    @MainThread
    public fun changeTheme(tag: String): Boolean = changeTheme(getTheme(tag))

    /**
     * Changes the active theme to the theme with the specified style resource id.
     *
     * @param styleResID theme style resource id
     * @return `true` if the active theme was changed
     */
    @MainThread
    public fun changeTheme(@StyleRes styleResID: Int): Boolean = changeTheme(getTheme(styleResID))

    /**
     * Changes the active theme to the specified predefined theme.
     *
     * @param theme [THEME] to set as active
     * @return `true` if the active theme was changed
     */
    @MainThread
    public fun changeTheme(theme: THEME): Boolean = changeTheme(getTheme(theme.tag))

    private fun checkInit() {
        check(initialized) { "MultiThemer is not initialized! Call MultiThemer.build(...).initialize() in your Application.onCreate()" }
    }

    /**
     * Reads the themes list, the app icon and the saved theme from [builder].
     *
     * @param builder [Builder] instance
     */
    @MainThread
    private fun install(builder: Builder) {
        check(!initialized) { "MultiThemer is already initialized" }
        check(builder.themesList.isNotEmpty()) { "MultiThemer themes list is empty!" }

        sharedPreferences = builder.sharedPreferences
        themesList = builder.themesList.toList()
        appIconResId = builder.appIconResId

        val savedThemeTag = sharedPreferences.getString(PREFERENCE_KEY, null)
        val containThemeWithTag = savedThemeTag != null && themesList.any { it.tag == savedThemeTag }
        if (containThemeWithTag) {
            if (loggingEnabled) Log.i(LOG_TAG, "restoring theme with saved tag '$savedThemeTag'")
            activeThemeTag = savedThemeTag
        } else {
            if (loggingEnabled) {
                Log.i(LOG_TAG, "theme with saved tag not found")
                Log.i(LOG_TAG, "saving tag '${builder.defaultThemeTag}' as default")
            }
            activeThemeTag = builder.defaultThemeTag
            sharedPreferences.edit { putString(PREFERENCE_KEY, builder.defaultThemeTag) }
        }

        initialized = true

        if (loggingEnabled) {
            val time = System.currentTimeMillis() - builder.initStartTime
            Log.d(
                LOG_TAG,
                "MultiThemer initialized in $time milliseconds to ${builder.application.packageName}"
            )
        }
    }

    /**
     * Clears the initialization state so that the library can be initialized again.
     * Intended for tests only.
     */
    @VisibleForTesting
    internal fun reset() {
        initialized = false
        appIconResId = null
    }

    /**
     * Enumeration of the themes predefined by the library
     */
    public enum class THEME(
        public val tag: String,
        @StyleRes public val styleResID: Int,
    ) {
        RED("Red", R.style.MultiThemer_Red),
        PINK("Pink", R.style.MultiThemer_Pink),
        PURPLE("Purple", R.style.MultiThemer_Purple),
        DEEP_PURPLE("Deep Purple", R.style.MultiThemer_DeepPurple),
        INDIGO("Indigo", R.style.MultiThemer_Indigo),
        BLUE("Blue", R.style.MultiThemer_Blue),
        LIGHT_BLUE("Light Blue", R.style.MultiThemer_LightBlue),
        CYAN("Cyan", R.style.MultiThemer_Cyan),
        TEAL("Teal", R.style.MultiThemer_Teal),
        GREEN("Green", R.style.MultiThemer_Green),
        LIGHT_GREEN("Light Green", R.style.MultiThemer_LightGreen),
        LIME("Lime", R.style.MultiThemer_Lime),
        YELLOW("Yellow", R.style.MultiThemer_Yellow),
        AMBER("Amber", R.style.MultiThemer_Amber),
        ORANGE("Orange", R.style.MultiThemer_Orange),
        DEEP_ORANGE("Deep Orange", R.style.MultiThemer_DeepOrange),
        BROWN("Brown", R.style.MultiThemer_Brown),
        GREY("Grey", R.style.MultiThemer_Grey),
        BLUE_GREY("Blue Grey", R.style.MultiThemer_BlueGrey),
        BLACK("Black", R.style.MultiThemer_Black);

        public fun toColorTheme(context: Context): ColorTheme = ColorTheme(context, tag, styleResID)

        override fun toString(): String = "THEME { tag='$tag', styleResID='$styleResID' }"
    }

    /**
     * Initialization builder
     */
    public class Builder(internal val application: Application) {
        internal val initStartTime: Long = System.currentTimeMillis()

        internal val themesList = mutableListOf<ColorTheme>()
        internal var defaultThemeTag: String = THEME.INDIGO.tag

        @DrawableRes
        internal var appIconResId: Int? = null
        internal var sharedPreferences = PreferenceManager.getDefaultSharedPreferences(application)

        /**
         * Adds the specified theme to the themes list.
         *
         * @param theme [ColorTheme] to add
         * @param isDefault makes the added theme the default one
         * @return this [Builder]
         */
        @JvmOverloads
        public fun addTheme(
            theme: ColorTheme,
            isDefault: Boolean = false,
        ): Builder {
            checkForDuplicates(theme)
            if (isDefault) {
                defaultThemeTag = theme.tag
            }
            themesList.add(theme)

            if (loggingEnabled) {
                Log.d(LOG_TAG, "theme $theme added to list")
            }
            return this
        }

        /**
         * Adds the specified predefined theme to the themes list.
         *
         * @param theme [THEME] to add
         * @param isDefault makes the added theme the default one
         * @return this [Builder]
         */
        @JvmOverloads
        public fun addTheme(
            theme: THEME,
            isDefault: Boolean = false,
        ): Builder = addTheme(theme.toColorTheme(application), isDefault)

        /**
         * Creates a [ColorTheme] with the specified tag and style resource id
         * and adds it to the themes list.
         *
         * @param tag theme tag
         * @param styleResID theme style resource id
         * @param isDefault makes the added theme the default one
         * @return this [Builder]
         */
        @JvmOverloads
        public fun addTheme(
            tag: String,
            @StyleRes styleResID: Int,
            isDefault: Boolean = false,
        ): Builder = addTheme(ColorTheme(application, tag, styleResID), isDefault)

        /**
         * Sets the specified theme as the default one.
         * If no theme with this tag is added to the themes list,
         * [initialize] falls back to the first added theme.
         *
         * @param theme [THEME]
         * @return this [Builder]
         */
        public fun setDefault(theme: THEME): Builder {
            defaultThemeTag = theme.tag
            return this
        }

        /**
         * Sets the drawable used as the app icon in the recent apps list.
         *
         * @param iconResId drawable resource id to use as app icon
         * @return this [Builder]
         */
        public fun useAppIcon(@DrawableRes iconResId: Int): Builder {
            this.appIconResId = iconResId
            return this
        }

        /**
         * Sets the [SharedPreferences] used to persist the active theme tag.
         *
         * @param prefs [SharedPreferences] instance
         * @return this [Builder]
         */
        public fun setSharedPreferences(prefs: SharedPreferences): Builder {
            this.sharedPreferences = prefs
            return this
        }

        /**
         * Initializes [MultiThemer].
         *
         * Adds all predefined [THEME] themes if none was added,
         * falls back to the first added theme if the default theme is not in the list,
         * and restores the saved theme or stores the default tag when no theme was saved yet.
         */
        @MainThread
        public fun initialize() {
            if (themesList.isEmpty()) {
                if (loggingEnabled) {
                    Log.i(LOG_TAG, "no themes was added, initializing with default themes list")
                }
                THEME.entries.forEach(::addTheme)
            }
            if (themesList.none { it.tag == defaultThemeTag }) {
                if (loggingEnabled) {
                    Log.i(
                        LOG_TAG,
                        "theme with default tag not found in themes list, setting first theme as default",
                    )
                }
                defaultThemeTag = themesList.first().tag
            }
            install(this)
        }

        private fun checkForDuplicates(theme: ColorTheme) {
            require(themesList.none { it.tag == theme.tag }) {
                "Theme with tag '${theme.tag}' already in the list."
            }
            require(themesList.none { it.styleResID == theme.styleResID }) {
                "Theme with style resource id '${theme.styleResID}' already in the list."
            }
        }
    }
}
