package kz.student.muzkatalog.ui.profile

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MusicVideo
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kz.student.muzkatalog.R
import kz.student.muzkatalog.domain.model.AppTheme
import kz.student.muzkatalog.domain.model.User
import kz.student.muzkatalog.ui.components.ScreenTopBar
import kz.student.muzkatalog.ui.components.glass
import kz.student.muzkatalog.ui.theme.MuzKatalogTheme
import kz.student.muzkatalog.ui.theme.Radius
import kz.student.muzkatalog.ui.theme.Spacing

/** Профильде ашық тұрған диалог (бір уақытта біреу ғана). */
enum class ProfileDialog { NONE, RENAME, THEME, CLEAR_CACHE, LOGOUT, DELETE }

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onPlaylists: () -> Unit,
    onReviews: () -> Unit,
    onStats: () -> Unit,
    onChangePassword: () -> Unit,
    onAbout: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory)
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf(ProfileDialog.NONE) }
    val context = LocalContext.current
    val cacheCleared = stringResource(R.string.profile_cache_cleared)
    val close = { dialog = ProfileDialog.NONE }

    ProfileScreen(
        state = state,
        onBack = onBack,
        onPlaylists = onPlaylists,
        onReviews = onReviews,
        onStats = onStats,
        onChangePassword = onChangePassword,
        onAbout = onAbout,
        onToggleYoutube = viewModel::toggleYoutube,
        onOpenDialog = { dialog = it }
    )

    when (dialog) {
        ProfileDialog.NONE -> Unit
        ProfileDialog.RENAME -> RenameDialog(
            currentName = state.user?.name.orEmpty(),
            onConfirm = viewModel::rename,
            onDismiss = close
        )
        ProfileDialog.THEME -> ThemeDialog(state.theme, onSelect = viewModel::setTheme, onDismiss = close)
        ProfileDialog.CLEAR_CACHE -> ConfirmDialog(
            title = R.string.profile_clear_cache_title,
            body = R.string.profile_clear_cache_body,
            confirm = R.string.profile_clear_cache_confirm,
            onConfirm = {
                viewModel.clearCache { Toast.makeText(context, cacheCleared, Toast.LENGTH_SHORT).show() }
            },
            onDismiss = close
        )
        ProfileDialog.LOGOUT -> ConfirmDialog(
            title = R.string.profile_logout_title,
            body = R.string.profile_logout_body,
            confirm = R.string.profile_logout_confirm,
            onConfirm = viewModel::logout,
            onDismiss = close
        )
        ProfileDialog.DELETE -> DeleteAccountDialog(
            error = viewModel.deleteError,
            isDeleting = viewModel.isDeleting,
            onPasswordChange = viewModel::clearDeleteError,
            onConfirm = viewModel::deleteAccount,
            onDismiss = {
                viewModel.clearDeleteError()
                close()
            }
        )
    }
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onPlaylists: () -> Unit,
    onReviews: () -> Unit,
    onStats: () -> Unit,
    onChangePassword: () -> Unit,
    onAbout: () -> Unit,
    onToggleYoutube: () -> Unit,
    onOpenDialog: (ProfileDialog) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        ScreenTopBar(title = stringResource(R.string.profile_title), onBack = onBack)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = Spacing.contentMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = Spacing.xl)
            ) {
                UserHeader(state.user)
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.s),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m)
                ) {
                    StatCard(state.playlistCount, R.string.profile_stat_playlists, onPlaylists, Modifier.weight(1f))
                    StatCard(state.reviewCount, R.string.profile_stat_reviews, onReviews, Modifier.weight(1f))
                }

                ProfileRow(Icons.Outlined.BarChart, R.string.stats_title, stringResource(R.string.stats_hint), onClick = onStats)

                GroupTitle(R.string.profile_group_account)
                ProfileRow(Icons.Outlined.Edit, R.string.profile_rename, state.user?.name) {
                    onOpenDialog(ProfileDialog.RENAME)
                }
                ProfileRow(Icons.Outlined.Lock, R.string.profile_change_password, onClick = onChangePassword)

                GroupTitle(R.string.profile_group_app)
                ProfileRow(Icons.Outlined.DarkMode, R.string.profile_theme, stringResource(state.theme.label())) {
                    onOpenDialog(ProfileDialog.THEME)
                }
                ProfileRow(
                    icon = Icons.Outlined.MusicVideo,
                    title = R.string.profile_youtube,
                    subtitle = stringResource(if (state.usesYoutube) R.string.profile_youtube_on else R.string.profile_youtube_off),
                    onClick = onToggleYoutube
                )
                ProfileRow(
                    icon = Icons.Outlined.CleaningServices,
                    title = R.string.profile_clear_cache,
                    subtitle = stringResource(R.string.profile_clear_cache_hint)
                ) { onOpenDialog(ProfileDialog.CLEAR_CACHE) }
                ProfileRow(Icons.Outlined.Info, R.string.profile_about, onClick = onAbout)

                Spacer(Modifier.height(Spacing.xl))
                FilledTonalButton(
                    onClick = { onOpenDialog(ProfileDialog.LOGOUT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.l)
                        .height(Spacing.iconLarge)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Spacer(Modifier.width(Spacing.s))
                    Text(stringResource(R.string.profile_logout))
                }
                Spacer(Modifier.height(Spacing.s))
                ProfileRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = R.string.profile_delete_account,
                    subtitle = stringResource(R.string.profile_delete_account_hint),
                    color = MaterialTheme.colorScheme.error
                ) { onOpenDialog(ProfileDialog.DELETE) }
            }
        }
    }
}

@StringRes
fun AppTheme.label(): Int = when (this) {
    AppTheme.SYSTEM -> R.string.profile_theme_system
    AppTheme.LIGHT -> R.string.profile_theme_light
    AppTheme.DARK -> R.string.profile_theme_dark
}

@Composable
private fun UserHeader(user: User?) {
    Row(
        modifier = Modifier.padding(Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier.size(Spacing.avatar)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = user?.name?.take(1)?.uppercase().orEmpty(),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = user?.name.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = user?.email.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatCard(count: Int, @StringRes label: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = Radius.medium,
        color = glass(),
        modifier = modifier
    ) {
        Column(Modifier.padding(Spacing.l)) {
            Text(count.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GroupTitle(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(start = Spacing.l, top = Spacing.xl, bottom = Spacing.xs)
            .semantics { heading() }
    )
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    @StringRes title: Int,
    subtitle: String? = null,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Spacing.rowMinHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l)
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = color)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true, name = "Профиль")
@Composable
private fun ProfilePreview() {
    MuzKatalogTheme {
        ProfileScreen(
            state = ProfileUiState(User(1, "Айгерім", "aigerim@example.com"), playlistCount = 3, reviewCount = 5),
            onBack = {}, onPlaylists = {}, onReviews = {}, onStats = {}, onChangePassword = {}, onAbout = {}, onToggleYoutube = {},
            onOpenDialog = {}
        )
    }
}
