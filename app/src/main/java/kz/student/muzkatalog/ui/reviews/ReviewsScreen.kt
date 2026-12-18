package kz.student.muzkatalog.ui.reviews

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.mapper.toDateText
import kz.student.muzkatalog.domain.model.Review
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

@Composable
fun ReviewsRoute(
    onAlbumClick: (Long) -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReviewsViewModel = viewModel(factory = ReviewsViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ReviewsScreen(state, onAlbumClick, onGoToSearch, modifier)
}

@Composable
fun ReviewsScreen(
    state: ReviewsUiState,
    onAlbumClick: (Long) -> Unit,
    onGoToSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxSize()
        ) {
            Header(count = (state as? ReviewsUiState.Content)?.reviews?.size)
            when (state) {
                ReviewsUiState.Loading -> FullScreenLoading()
                // Бос күй келесі қадамды атайды: альбомды тауып, баға қою
                ReviewsUiState.Empty -> StateMessage(
                    icon = Icons.Outlined.RateReview,
                    title = stringResource(R.string.reviews_empty_title),
                    body = stringResource(R.string.reviews_empty_body),
                    actionLabel = stringResource(R.string.go_to_search),
                    onAction = onGoToSearch
                )
                is ReviewsUiState.Content -> LazyColumn(
                    contentPadding = PaddingValues(bottom = Spacing.xl)
                ) {
                    items(state.reviews, key = { it.albumId }) { review ->
                        ReviewRow(review, onClick = { onAlbumClick(review.albumId) })
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(count: Int?) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = Spacing.s)
            .heightIn(min = Spacing.iconLarge),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.nav_reviews),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() }
        )
        if (count != null) {
            Text(
                text = stringResource(R.string.reviews_count, count),
                style = MaterialTheme.typography.bodyMedium.merge(TabularNumbers),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Бір рецензия: мұқаба, альбом, жұлдыздар мен күні, пікірдің басы (3 жол). */
@Composable
private fun ReviewRow(review: Review, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Artwork(review.artworkUrl, Modifier.size(Spacing.artworkPlaylist))
        Column(Modifier.weight(1f)) {
            Text(
                text = review.albumName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = review.artistName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(Spacing.xs))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s)
            ) {
                RatingStars(review.rating)
                Text(
                    text = review.updatedAt.toDateText(),
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumbers),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (review.text.isNotBlank()) {
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = review.text,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Рецензиялар")
@Composable
private fun ReviewsPreview() {
    MuzKatalogTheme {
        ReviewsScreen(
            state = ReviewsUiState.Content(
                listOf(
                    Review(1, "BASTAU Live", "Dimash Qudaibergen", null, 5, "Тірі дауыс, керемет оркестр.", 1_766_000_000_000),
                    Review(2, "HIT ME HARD AND SOFT", "Billie Eilish", null, 4, "", 1_765_000_000_000)
                )
            ),
            onAlbumClick = {}, onGoToSearch = {}
        )
    }
}
