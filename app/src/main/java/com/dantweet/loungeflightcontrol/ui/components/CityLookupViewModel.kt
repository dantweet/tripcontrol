package com.dantweet.loungeflightcontrol.ui.components

import androidx.lifecycle.ViewModel
import com.dantweet.loungeflightcontrol.data.local.entity.CityEntity
import com.dantweet.loungeflightcontrol.data.repository.CityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Thin, stateless wrapper around [CityRepository] for use from [CitySelector] —
 * same shape as `AutocompleteViewModel`: holds no per-field state, so multiple
 * `CitySelector` instances on one screen safely share the Hilt-provided instance.
 */
@HiltViewModel
class CityLookupViewModel @Inject constructor(
    private val repository: CityRepository
) : ViewModel() {
    suspend fun search(query: String): List<CityEntity> = repository.search(query)
}
