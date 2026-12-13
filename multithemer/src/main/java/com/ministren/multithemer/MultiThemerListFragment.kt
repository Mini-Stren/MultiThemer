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

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.ministren.multithemer.databinding.MultithemerListFragmentBinding

/**
 * Fragment presenting all themes returned by [MultiThemer.getThemesList]
 * as a list the user can pick a theme from.
 *
 * Requires [MultiThemer] to be initialized, otherwise it throws
 * [IllegalStateException] when the list is created.
 *
 * Created by Mini-Stren on 28.08.2017.
 */
public class MultiThemerListFragment : Fragment() {

    private var fragmentBinding: MultithemerListFragmentBinding? = null

    private var themesAdapter: ListFragmentAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val binding = MultithemerListFragmentBinding.inflate(inflater, container, false)
        fragmentBinding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val binding = checkNotNull(fragmentBinding) { "onViewCreated called without a binding" }
        val adapter = ListFragmentAdapter()
        themesAdapter = adapter

        // The item count never changes, so the list does not have to re-measure
        // its children on every update.
        binding.root.setHasFixedSize(true)
        binding.root.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        // A theme may have changed while this fragment was stopped, and the host
        // activity is not required to recreate itself.
        themesAdapter?.refreshSelection()
    }

    override fun onDestroyView() {
        fragmentBinding?.root?.adapter = null
        fragmentBinding = null
        themesAdapter = null
        super.onDestroyView()
    }
}
