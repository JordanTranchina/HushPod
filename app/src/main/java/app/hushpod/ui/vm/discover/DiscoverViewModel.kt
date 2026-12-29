package app.hushpod.ui.vm.discover

import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.hushpod.R
import app.hushpod.api.apple.ApplePodcastClient
import app.hushpod.api.apple.model.Genre
import app.hushpod.api.model.PodcastPreviewModel
import app.hushpod.ui.dialog.bottomsheet.PodcastPreviewBottomSheetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

enum class Topics(
    @StringRes val label: Int,
    val genre: Genre?
) {
    ALL(R.string.topic_all, null),
    NEWS(R.string.topic_news, Genre.NEWS),
    CULTURE(R.string.topic_culture, Genre.CULTURE),
    EDUCATION(R.string.topic_education, Genre.EDUCATION),
    COMEDY(R.string.topic_comedy, Genre.COMEDY),
    TECHNOLOGY(R.string.topic_technology, Genre.TECHNOLOGY),
    SCIENCE(R.string.topic_science, Genre.SCIENCE),
    TRUE_CRIME(R.string.topic_true_crime, Genre.TRUE_CRIME),
    HEALTH_AND_FITNESS(R.string.topic_health_and_fitness, Genre.HEALTH_AND_FITNESS),
    BUSINESS(R.string.topic_business, Genre.BUSINESS),
    DOCUMENTARY(R.string.topic_documentary, Genre.DOCUMENTARY),
    HISTORY(R.string.topic_history, Genre.HISTORY),
    PLACES_AND_TRAVEL(R.string.topic_places_and_travel, Genre.PLACES_AND_TRAVEL),
    FOOD(R.string.topic_food, Genre.FOOD),
    ARTS(R.string.topic_arts, Genre.ARTS),
    MUSIC(R.string.topic_music, Genre.MUSIC),
    BOOKS(R.string.topic_books, Genre.BOOKS),
    SPORTS(R.string.topic_sports, Genre.SPORTS),
    TV_AND_FILM(R.string.topic_tv_and_film, Genre.TV_AND_FILM),
    MENTAL_HEALTH(R.string.topic_mental_health, Genre.MENTAL_HEALTH),
    SELF_IMPROVEMENT(R.string.topic_self_improvement, Genre.SELF_IMPROVEMENT),
    RELATIONSHIPS(R.string.topic_relationships, Genre.RELATIONSHIPS),
    RELIGION_AND_SPIRITUALITY(
        R.string.topic_religion_and_spirituality,
        Genre.RELIGION_AND_SPIRITUALITY
    ),
    KIDS_AND_FAMILY(R.string.topic_kids_and_family, Genre.KIDS_AND_FAMILY)
}

interface State {
    class Loading() : State
    data class Done(
        val result: List<PodcastPreviewModel>,
        val countryCode: String
    ) : State

    data class Error(val error: String) : State
}

class DiscoverViewModel : ViewModel() {

    val applePodcastClient = ApplePodcastClient()

    val previewBottomSheetState = PodcastPreviewBottomSheetState()

    val states = mutableStateMapOf<Int, State>()

    fun clickPodcastPreview(
        preview: PodcastPreviewModel
    ) {
        if(preview.fetchUrl.startsWith("itunes-lookup:")) {
            viewModelScope.launch {
                try {
                    preview.fetchUrl = applePodcastClient.lookup.getRssFeedUrl(
                        id = preview.fetchUrl.replaceFirst("itunes-lookup:", "")
                    )

                    previewBottomSheetState.show(preview)
                } catch(e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            previewBottomSheetState.show(preview)
        }
    }

    private var shownCountryCode: String? = null

    /** Loads the chart of a topic, if it isn't loaded yet for this country. */
    fun show(countryCode: String, index: Int) {
        if (countryCode != shownCountryCode) {
            shownCountryCode = countryCode
            resetStates()
        }
        updatePage(countryCode, index)
    }

    private fun resetStates() {
        Topics.entries.forEachIndexed { index, _ ->
            states[index] = State.Loading()
        }
    }

    private fun updatePage(
        countryCode: String,
        index: Int
    ) {
        val state = states[index]
        if(state is State.Done) return
        // A new try after an error shows that it loads, not the old error.
        states[index] = State.Loading()

        viewModelScope.launch {
            val topic = Topics.entries[index]

            val loaded = try {
                val elements = applePodcastClient.topPodcasts.load(
                    countryCode = countryCode,
                    genre = topic.genre
                )

                State.Done(
                    result = elements,
                    countryCode = countryCode
                )
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                e.printStackTrace()
                State.Error(e.toString())
            }
            // The region can change while a chart loads. An old chart must not replace the new one.
            if (countryCode == shownCountryCode) states[index] = loaded
        }
    }
}