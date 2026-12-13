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

import android.content.Context
import androidx.annotation.AttrRes
import androidx.annotation.ColorInt
import androidx.annotation.StyleRes
import androidx.appcompat.R as AppCompatR
import com.google.android.material.R as MaterialR

/**
 * Single theme of an application.
 *
 * Two themes are considered equal when both their [tag] and [styleResID] match,
 * so a theme can be rebuilt by hand and still be recognized by [MultiThemer].
 *
 * @property tag stable, non-localized identifier of the theme.
 * It is persisted in [android.content.SharedPreferences], so changing a tag
 * of an already shipped theme resets the saved selection of existing users.
 * @property styleResID style resource id of the theme.
 *
 * Created by Mini-Stren on 28.08.2017.
 */
public class ColorTheme(
    context: Context,
    public val tag: String,
    @StyleRes public val styleResID: Int,
) {

    /**
     * Only the [Context.getApplicationContext] is retained, so a theme created
     * with an Activity context can never leak it.
     */
    private val resourceContext: Context = context.applicationContext ?: context

    public override fun toString(): String = "ColorTheme { tag='$tag', styleResID='$styleResID' }"

    public override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ColorTheme

        if (tag != other.tag) return false
        if (styleResID != other.styleResID) return false

        return true
    }

    public override fun hashCode(): Int {
        var result = styleResID
        result = 31 * result + tag.hashCode()
        return result
    }

    /**
     * Resolves a theme attribute declared by [styleResID].
     *
     * @param attr attribute to resolve
     * @return resolved color, or [android.graphics.Color.TRANSPARENT]
     * if the theme does not declare the attribute
     */
    @ColorInt
    public fun getAttrColor(@AttrRes attr: Int): Int {
        val typedArray = resourceContext.obtainStyledAttributes(styleResID, intArrayOf(attr))
        val color = typedArray.getColor(0, 0)
        typedArray.recycle()
        return color
    }

    @ColorInt
    public fun getColorPrimary(): Int = getAttrColor(AppCompatR.attr.colorPrimary)

    @ColorInt
    public fun getColorPrimaryDark(): Int = getAttrColor(AppCompatR.attr.colorPrimaryDark)

    /**
     * Requires the theme to be based on a Material Components theme,
     * otherwise [android.graphics.Color.TRANSPARENT] is returned.
     */
    @ColorInt
    public fun getColorSecondary(): Int = getAttrColor(MaterialR.attr.colorSecondary)
}
