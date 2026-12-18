package kz.student.muzkatalog.ui.reviews

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.ui.components.Artwork
import kz.student.muzkatalog.ui.components.FullScreenLoading
import kz.student.muzkatalog.ui.components.StateMessage
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.TabularNumbers

/** Stateful: ViewModel-ді алып, сақталған соң экранды жабады. */
@Composable
fun ReviewEditorRoute(
    onClose: () -> Unit,
    viewModel: ReviewEditorViewModel = viewModel(factory = ReviewEditorViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    // Сақталды немесе өшірілді → альбом бетіне қайтамыз
    LaunchedEffect(finished) {
        if (finished) onClose()
    }
    ReviewEditorScreen(
        state = state,
        text = viewModel.text,
        onRatingChange = viewModel::setRating,
        onTextChange = viewModel::updateText,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onBack = onClose
    )
}

@Composable
fun ReviewEditorScreen(
    state: ReviewEditorUiState,
    /** Өрістегі мәтін бөлек келеді: ол бірден жаңаруы керек (ViewModel-дегі түсініктемені қараңыз). */
    text: String,
    onRatingChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    var askDiscard by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }

    // Сақталмаған өзгеріс болса, «Артқа» бірден жаппайды, алдымен сұрайды
    val isDirty = (state as? ReviewEditorUiState.Editing)?.isDirty == true
    val goBack = { if (isDirty) askDiscard = true else onBack() }
    BackHandler(enabled = isDirty) { askDiscard = true }

    val isNew = (state as? ReviewEditorUiState.Editing)?.isNew ?: true
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            // Пернетақта ашылса, бет оның үстіне көтеріледі
            .imePadding()
    ) {
        TopBar(
            title = stringResource(if (isNew) R.string.review_write else R.string.review_edit_title),
            onBack = goBack
        )
        when (state) {
            ReviewEditorUiState.Loading -> FullScreenLoading()
            ReviewEditorUiState.NotFound -> StateMessage(
                icon = Icons.Outlined.Album,
                title = stringResource(R.string.album_not_found_title),
                body = stringResource(R.string.review_album_missing_body)
            )
            is ReviewEditorUiState.Editing -> EditorContent(
                state = state,
                text = text,
                onRatingChange = onRatingChange,
                onTextChange = onTextChange,
                onSave = onSave,
                onDeleteClick = { askDelete = true }
            )
        }
    }

    if (askDiscard) {
        DiscardChangesDialog(onDiscard = onBack, onDismiss = { askDiscard = false })
    }
    if (askDelete) {
        DeleteReviewDialog(onConfirm = onDelete, onDismiss = { askDelete = false })
    }
}

@Composable
private fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun EditorContent(
    state: ReviewEditorUiState.Editing,
    text: String,
    onRatingChange: (Int) -> Unit,
    onTextChange: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteClick: () -> Unit
) {
    // Жоғарғы бөлік айналады (scroll), ал батырмалар әрқашан экранның төменгі жағында тұрады.
    // Пернетақта ашылғанда олар пернетақтаның үстіне көтеріледі (сыртқы Column-дағы imePadding).
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.l, vertical = Spacing.s)
        ) {
            AlbumSummary(state.album)

            Spacer(Modifier.height(Spacing.xl))
            // Баға блогы ортада (Figma: «Рецензия / …» экрандары)
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.review_your_rating),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(Spacing.xs))
                RatingInput(rating = state.rating, onRatingChange = onRatingChange)
                // Баға қойылмаса – не істеу керегін айтамыз (сақтау батырмасы неге сөнгенін түсіндіреді)
                Text(
                    text = ratingLabel(state.rating) ?: stringResource(R.string.review_rate_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = if (state.rating == 0) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            val tooLong = state.error == ReviewError.TEXT_TOO_LONG
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                label = { Text(stringResource(R.string.review_text_label)) },
                minLines = 5,
                isError = tooLong,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                supportingText = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (tooLong) stringResource(R.string.review_text_too_long, REVIEW_TEXT_MAX) else "")
                        Text(
                            text = stringResource(R.string.review_counter, state.text.trim().length, REVIEW_TEXT_MAX),
                            style = MaterialTheme.typography.bodySmall.merge(TabularNumbers)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Төменгі батырмалар
        Column(
            Modifier
                .widthIn(max = Spacing.contentMaxWidth)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.m, bottom = Spacing.s)
        ) {
            Button(
                onClick = onSave,
                enabled = state.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Spacing.iconLarge)
            ) {
                Text(stringResource(if (state.isNew) R.string.review_save else R.string.review_save_changes))
            }
            if (!state.isNew) {
                Spacer(Modifier.height(Spacing.s))
                TextButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Spacing.iconLarge)
                ) {
                    Text(stringResource(R.string.review_delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/** Қай альбомға жазып жатқанымыз: мұқаба, атауы, орындаушы. */
@Composable
private fun AlbumSummary(album: Album) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        Artwork(album.artworkUrl, Modifier.size(Spacing.artworkPlaylist))
        Column(Modifier.weight(1f)) {
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = album.artistName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true, name = "Жаңа рецензия")
@Composable
private fun ReviewEditorPreview() {
    MuzKatalogTheme {
        ReviewEditorScreen(
            state = ReviewEditorUiState.Editing(
                album = Album(1, "BASTAU Live", "Dimash Qudaibergen", null, 2018, "Pop", 14),
                rating = 4,
                text = "Тірі дауыс, керемет оркестр.",
                isNew = true,
                error = null,
                isDirty = true
            ),
            text = "Тірі дауыс, керемет оркестр.",
            onRatingChange = {}, onTextChange = {}, onSave = {}, onDelete = {}, onBack = {}
        )
    }
}
