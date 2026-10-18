package com.dantweet.loungeflightcontrol.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dantweet.loungeflightcontrol.data.repository.AutocompleteRepository
import com.dantweet.loungeflightcontrol.domain.model.AutocompleteCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Thin, stateless wrapper around [AutocompleteRepository] for use from
 * `AutocompleteTextField`. Holds no per-field state itself — when the same
 * screen has multiple autocomplete fields, Hilt hands them the same instance
 * (scoped to the screen's nav entry), so each [AutocompleteTextField] keeps
 * its own suggestion list locally and only uses this for the actual query.
 */
@HiltViewModel
class AutocompleteViewModel @Inject constructor(
    private val repository: AutocompleteRepository
) : ViewModel() {

    suspend fun search(category: AutocompleteCategory, query: String): List<String> =
        repository.search(category, query)

    fun record(category: AutocompleteCategory, value: String) {
        viewModelScope.launch { repository.record(category, value) }
    }
}
