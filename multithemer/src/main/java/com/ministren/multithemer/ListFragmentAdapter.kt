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

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.ministren.multithemer.databinding.MultithemerListItemBinding

/**
 * Presents every theme of [MultiThemer.getThemesList] as a card colored with the
 * theme's primary color and marked with a check circle when active.
 *
 * Call [refreshSelection] when the active theme may have changed while this adapter
 * is attached to a host that is not a [MultiThemeActivity]
 * (which recreates itself and therefore rebuilds the list).
 *
 * @param themesList themes to present, [MultiThemer.getThemesList] by default
 *
 * Created by Mini-Stren on 28.08.2017.
 */
public class ListFragmentAdapter(
    private val themesList: List<ColorTheme> = MultiThemer.getThemesList(),
) : RecyclerView.Adapter<ListFragmentAdapter.ViewHolder>() {

    private var activeTheme: ColorTheme? = MultiThemer.getActiveTheme()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = MultithemerListItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val theme = themesList[position]
        holder.bind(theme, isActive = theme == activeTheme)
        holder.cardView.setOnClickListener { onThemeClicked(theme) }
    }

    override fun getItemCount(): Int = themesList.size

    /**
     * Re-reads the active theme and refreshes the check circle if it changed.
     */
    public fun refreshSelection() {
        val newActiveTheme = MultiThemer.getActiveTheme()
        if (newActiveTheme == activeTheme) return
        activeTheme = newActiveTheme
        notifyItemRangeChanged(0, itemCount)
    }

    private fun onThemeClicked(theme: ColorTheme) {
        if (!MultiThemer.changeTheme(theme)) return
        activeTheme = theme
        notifyItemRangeChanged(0, itemCount)
    }

    public class ViewHolder(
        binding: MultithemerListItemBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        public val cardView: CardView = binding.multithemerThemeCard

        public val textView: TextView = binding.multithemerThemeCardText

        public val checkCircle: ImageView = binding.multithemerThemeCardCheckCircle

        internal fun bind(theme: ColorTheme, isActive: Boolean) {
            val background = theme.getColorPrimary()

            cardView.setCardBackgroundColor(background)
            textView.text = theme.tag

            val contentColor = contentColorFor(background)
            textView.setTextColor(contentColor)
            ImageViewCompat.setImageTintList(
                checkCircle,
                ColorStateList.valueOf(contentColor)
            )

            checkCircle.visibility = if (isActive) View.VISIBLE else View.GONE

            // The check circle is purely visual, so the state has to be exposed
            // through the item semantics to be announced by screen readers.
            ViewCompat.setStateDescription(
                itemView,
                itemView.context.getString(
                    if (isActive) R.string.multithemer_theme_active
                    else R.string.multithemer_theme_inactive
                )
            )
        }

        private fun contentColorFor(background: Int): Int =
            if (ColorUtils.calculateLuminance(background) > 0.5) Color.BLACK else Color.WHITE
    }
}
