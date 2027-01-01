package app.hushpod.ui.vm.library

import app.hushpod.Features
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import app.hushpod.api.db.AppDatabase
import app.hushpod.api.db.model.ListModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class LibraryViewModel(
    val db: AppDatabase
) : ViewModel() {

    val showListCreateBottomSheet = mutableStateOf(false)

    val lazyGridState = LazyGridState()

    /** Favorites is the only list here. */
    val systemLists: Flow<PagingData<ListModel>> = if (!Features.FAVORITES) flowOf(PagingData.empty()) else Pager(
        PagingConfig(
            pageSize = 15
        )
    ) {
        db.lists().allSystem()
    }.flow

    val nonSystemLists = Pager(
        PagingConfig(
            pageSize = 15
        )
    ) {
        db.lists().allNonSystem()
    }.flow

}