package kz.student.muzkatalog.ui.reviews

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import kz.student.muzkatalog.R
import kz.student.muzkatalog.ui.theme.Spacing

/**
 * Баға қою: бес жұлдыз. Әрқайсысы – радио-батырма (бір ғана таңдалады),
 * экран оқығыш «4 жұлдыз, таңдалған» деп айтады. Басу аймағы 48 dp.
 */
@Composable
fun RatingInput(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.selectableGroup()) {
        for (value in 1..RATING_MAX) {
            val label = stringResource(R.string.rating_star, value)
            Box(
                modifier = Modifier
                    .size(Spacing.iconLarge)
                    .clip(CircleShape)
                    .selectable(
                        selected = value == rating,
                        onClick = { onRatingChange(value) },
                        role = Role.RadioButton
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center
            ) {
                StarIcon(filled = value <= rating, size = Spacing.starInput)
            }
        }
    }
}

/** Тек көрсету үшін: «★★★★☆». Экран оқығышқа бір сөйлем ретінде беріледі. */
@Composable
fun RatingStars(
    rating: Int,
    modifier: Modifier = Modifier,
    size: Dp = Spacing.starSmall
) {
    val label = stringResource(R.string.rating_of_five, rating)
    Row(modifier.clearAndSetSemantics { contentDescription = label }) {
        for (value in 1..RATING_MAX) {
            StarIcon(filled = value <= rating, size = size)
        }
    }
}

@Composable
private fun StarIcon(filled: Boolean, size: Dp) {
    Icon(
        imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
        contentDescription = null,
        // Толған жұлдыз – негізгі қара түс, бос жұлдыз – сұр (контраст ≥ 3:1)
        tint = if (filled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(size)
    )
}

/** Бағаның сөзбен мағынасы: 4 → «Жақсы». Баға қойылмаса – null. */
@Composable
fun ratingLabel(rating: Int): String? = when (rating) {
    1 -> stringResource(R.string.rating_1)
    2 -> stringResource(R.string.rating_2)
    3 -> stringResource(R.string.rating_3)
    4 -> stringResource(R.string.rating_4)
    5 -> stringResource(R.string.rating_5)
    else -> null
}

/** Рецензияны өшіру алдында сұрау. */
@Composable
fun DeleteReviewDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.review_delete_title)) },
        text = { Text(stringResource(R.string.review_delete_body)) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** Сақталмаған өзгерістермен шыққысы келсе, бір рет сұраймыз. */
@Composable
fun DiscardChangesDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.review_discard_title)) },
        text = { Text(stringResource(R.string.review_discard_body)) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onDiscard()
            }) {
                Text(stringResource(R.string.review_discard_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.review_discard_keep)) }
        }
    )
}
