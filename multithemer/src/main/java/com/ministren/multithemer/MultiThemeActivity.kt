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

import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.ContentView
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatActivity

/**
 * This activity uses [MultiThemer] to automatically
 * apply the application active theme and restart itself after a theme change.
 *
 * The theme is applied before `super.onCreate`, and the activity recreates itself
 * whenever the active theme changes, either because the preference listener fired
 * or because the persisted tag no longer matches the one this instance was created with.
 *
 * Created by Mini-Stren on 28.08.2017.
 */
public open class MultiThemeActivity : AppCompatActivity,
    SharedPreferences.OnSharedPreferenceChangeListener {

    private lateinit var activeThemeTag: String
    private var restarting: Boolean = false

    public constructor() : super()

    @ContentView
    public constructor(@LayoutRes contentLayoutId: Int) : super(contentLayoutId)

    override fun onCreate(savedInstanceState: Bundle?) {
        MultiThemer.applyThemeTo(this)
        activeThemeTag = MultiThemer.getSavedThemeTag()
        super.onCreate(savedInstanceState)
    }

    override fun onStart() {
        super.onStart()
        MultiThemer.getSharedPreferences().registerOnSharedPreferenceChangeListener(this)

        // The listener is unregistered while the activity is stopped, so a theme change
        // that happened in the meantime has to be picked up here.
        val tag = MultiThemer.getSavedThemeTag()
        if (activeThemeTag != tag) {
            activeThemeTag = tag
            restartActivity()
        }
    }

    override fun onStop() {
        MultiThemer.getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this)
        super.onStop()
    }

    override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
        if (key != MultiThemer.PREFERENCE_KEY) return

        // Preference listeners are invoked on the thread that wrote the value, which is
        // not necessarily the main thread: changeTheme() is a public API.
        if (Looper.myLooper() == Looper.getMainLooper()) {
            activeThemeTag = MultiThemer.getSavedThemeTag()
            restartActivity()
        } else {
            Handler(Looper.getMainLooper()).post {
                if (isFinishing || isDestroyed) return@post
                activeThemeTag = MultiThemer.getSavedThemeTag()
                restartActivity()
            }
        }
    }

    private fun restartActivity() {
        if (restarting || isFinishing || isDestroyed) return
        restarting = true
        if (MultiThemer.loggingEnabled) {
            Log.d(MultiThemer.LOG_TAG, "restarting activity '$this'")
        }
        recreate()
    }
}
