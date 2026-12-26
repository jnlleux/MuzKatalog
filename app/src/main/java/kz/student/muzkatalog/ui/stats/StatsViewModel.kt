package kz.student.muzkatalog.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.ListeningStats

class StatsViewModel(userMusic: UserMusicRepository) : ViewModel() {

    val stats: StateFlow<ListeningStats?> =
        userMusic.observeStats().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                StatsViewModel(app.container.userMusicRepository)
            }
        }
    }
}
