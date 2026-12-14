package com.maloy.muzza.ui.wrap

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Holds the current recap.
 *
 * Three ways in, and they differ on purpose:
 *  - No edition (the developer row): preview mode. Live numbers, no launch state written.
 *  - An edition (a notification tap or an archived recap): the frozen copy if one exists.
 *
 * The preview therefore always shows fresh numbers, and a finished year is never recalculated.
 */
@HiltViewModel
class HaloWrapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: HaloWrapRepository,
) : ViewModel() {

    private val _stats = MutableStateFlow<WrapStats?>(null)
    val stats = _stats.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading = _loading.asStateFlow()

    /** True while the sample numbers are shown on purpose, not because the year was empty. */
    private val _demoRequested = MutableStateFlow(false)
    val demoRequested = _demoRequested.asStateFlow()

    /** True when this is the developer preview and nothing about the launch is written. */
    private val _preview = MutableStateFlow(true)
    val preview = _preview.asStateFlow()

    /** True when the numbers come from a frozen copy. */
    private val _archived = MutableStateFlow(false)
    val archived = _archived.asStateFlow()

    private var edition = PREVIEW_EDITION

    /**
     * Opens the recap. A null [edition] means the developer preview: it stays on the current
     * edition, reads live numbers and never touches the real launch keys.
     */
    fun open(edition: Int?) {
        if (edition != null && edition > 0) {
            this.edition = edition
            _preview.value = false
        }
        load(useDemo = false)
    }

    fun load(useDemo: Boolean) {
        val target = edition
        val useFrozen = !_preview.value && !useDemo

        _loading.value = true
        _demoRequested.value = useDemo
        viewModelScope.launch {
            // A broken database or a damaged snapshot file must not close the app. The screen
            // then says the recap could not be built, which is true and does not crash.
            val loaded = runCatching {
                val frozen = if (useFrozen) HaloWrapSnapshots.load(context, target) else null
                frozen to (frozen ?: repository.load(target, useDemo))
            }.getOrNull()

            _archived.value = loaded?.first != null
            _stats.value = loaded?.second
            _loading.value = false
        }
    }

    /** "Reset preview" clears the sample flag and returns to live numbers. */
    fun resetPreview() {
        _demoRequested.value = false
        _preview.value = true
        edition = PREVIEW_EDITION
        load(useDemo = false)
    }

    companion object {
        const val PREVIEW_EDITION = 2026
    }
}
