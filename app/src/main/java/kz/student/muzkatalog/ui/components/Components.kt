package kz.student.muzkatalog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import kz.student.muzkatalog.BuildConfig
import kz.student.muzkatalog.R
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.ui.theme.Apricot
import kz.student.muzkatalog.ui.theme.LocalExtraColors
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing
import kz.student.muzkatalog.ui.theme.placeholderColor

/**
 * Альбом мұқабасы. URL жоқ болса немесе сурет жүктелмесе, нота белгішесі көрінеді.
 * Безендіру суреті болғандықтан contentDescription = null (TalkBack оқымайды).
 */
@Composable
fun Artwork(
    url: String?,
    modifier: Modifier = Modifier,
    shape: Shape = Radius.small,
    /** Берілсе, мұқабасы жоқ туынды алтын қошқар мүйізбен көрсетіледі, фоны атауына сай таңдалады. */
    name: String? = null
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(name?.let(::placeholderColor) ?: MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (name != null) {
            HornEmblem(Apricot.copy(alpha = 0.75f), Modifier.matchParentSize())
        } else {
            Icon(
                imageVector = Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

/**
 * Бос күй, қате немесе кеңес: белгіше + тақырып + түсініктеме + (қажет болса) батырма.
 */
@Composable
fun StateMessage(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(Spacing.iconLarge)
        )
        Spacer(Modifier.height(Spacing.l))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(Spacing.s))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = Spacing.messageMaxWidth)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Ішкі беттердің жоғарғы жолы: «Артқа» батырмасы мен тақырып. */
@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit) {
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

/** Ортада айналатын шаңырақ (TalkBack «Жүктелуде» деп оқиды). */
@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.loading)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Shanyraq(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(Spacing.shanyraq)
                .semantics { contentDescription = label }
        )
    }
}

/** AppError → адамға түсінікті тақырып пен түсініктеме. */
@Composable
fun AppError.title(): String = when (this) {
    AppError.NoInternet -> stringResource(R.string.error_no_internet_title)
    AppError.Timeout -> stringResource(R.string.error_timeout_title)
    AppError.TooManyRequests -> stringResource(R.string.error_too_many_title)
    is AppError.Server -> stringResource(R.string.error_server_title)
    AppError.Unknown -> stringResource(R.string.error_unknown_title)
}

@Composable
fun AppError.body(): String = when (this) {
    AppError.NoInternet -> stringResource(R.string.error_no_internet_body)
    AppError.Timeout -> stringResource(R.string.error_timeout_body)
    AppError.TooManyRequests -> stringResource(R.string.error_too_many_body)
    is AppError.Server -> stringResource(R.string.error_server_body, code)
    AppError.Unknown -> stringResource(R.string.error_unknown_body)
}

/** «Интернет жоқ» жолағы: кэштегі дерек көрсетіліп тұрғанын айтады және қайталауға мүмкіндік береді. */
@Composable
fun OfflineBanner(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val extra = LocalExtraColors.current
    Surface(
        color = extra.warnContainer,
        contentColor = extra.onWarnContainer,
        shape = Radius.medium,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.m, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null)
            Text(
                text = stringResource(R.string.offline_banner),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.m, vertical = Spacing.m)
            )
            TextButton(
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColors(contentColor = extra.onWarnContainer)
            ) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}

/**
 * Тізімде шын ойнайтын уақыт тұруы керек. YouTube кілті болса, iTunes әні де толық ойнайды,
 * кілт жоқ болса – тек 30 секундтық үзінді.
 */
@Composable
fun Track.listDuration(): String =
    if (isFullTrack || BuildConfig.YOUTUBE_API_KEY.isNotBlank()) durationText else stringResource(R.string.track_preview)
