/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Based on ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.shahdullah.nomatune.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.shahdullah.nomatune.BuildConfig
import com.shahdullah.nomatune.LocalPlayerAwareWindowInsets
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.ui.component.IconButton
import com.shahdullah.nomatune.ui.utils.backToMain
import com.shahdullah.nomatune.utils.Updater
import com.shahdullah.nomatune.viewmodels.AboutContributorsUiState
import com.shahdullah.nomatune.viewmodels.AboutDependencyLicensesUiState
import com.shahdullah.nomatune.viewmodels.AboutDialog
import com.shahdullah.nomatune.viewmodels.AboutLinkCollection
import com.shahdullah.nomatune.viewmodels.AboutLinkUiModel
import com.shahdullah.nomatune.viewmodels.AboutScreenEffect
import com.shahdullah.nomatune.viewmodels.AboutScreenState
import com.shahdullah.nomatune.viewmodels.AboutViewModel
import com.shahdullah.nomatune.viewmodels.TeamMember
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
private fun OutlinedIconChip(
    iconRes: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier
                .padding(8.dp)
                .size(20.dp),
        )
    }
}

@Composable
private fun AboutBadge(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.secondary,
                shape = CircleShape,
            )
            .padding(
                horizontal = 6.dp,
                vertical = 2.dp,
            ),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val viewModel: AboutViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()
    val httpClient = remember { HttpClient() }
    DisposableEffect(Unit) {
        onDispose { httpClient.close() }
    }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            val uri =
                when (effect) {
                    is AboutScreenEffect.OpenUri -> effect.uri
                }
            uriHandler.openUri(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (val current = state) {
                is AboutScreenState.Success -> {
                    val model = current.model

                    Spacer(
                        Modifier
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                            .heightIn(max = 16.dp)
                    )

                    Image(
                        painter = painterResource(R.drawable.about_splash),
                        contentDescription = null,
                        modifier = Modifier
                            .size(160.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .clickable { },
                    )

                    Row(
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "NomaTune",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AboutBadge(text = model.versionName)

                        model.buildHash?.let {
                            Spacer(Modifier.width(4.dp))
                            AboutBadge(text = it)
                        }

                        Spacer(Modifier.width(4.dp))
                        AboutBadge(text = model.buildVariant)
                    }

                    Spacer(Modifier.height(8.dp))

                    Row {
                        IconButton(
                            onClick = { uriHandler.openUri("https://github.com/Shahdullah/NomaTune") },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.github),
                                contentDescription = stringResource(R.string.about_content_desc_github)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        IconButton(
                            onClick = { uriHandler.openUri("https://nomatune.vercel.app") },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.website),
                                contentDescription = stringResource(R.string.about_content_desc_website)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        IconButton(
                            onClick = { uriHandler.openUri("https://t.me/NomaTuneGC") },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.telegram),
                                contentDescription = stringResource(R.string.about_content_desc_telegram)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        IconButton(
                            onClick = { uriHandler.openUri("https://www.buymeachai.in/NomaTune") },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.coffee),
                                contentDescription = stringResource(R.string.about_content_desc_donate)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                uriHandler.openUri("https://www.buymeachai.in/NomaTune")
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.coffee),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Buy Me a Chai")
                        }

                        OutlinedButton(
                            onClick = {
                                coroutineScope.launch {
                                    isCheckingUpdate = true
                                    try {
                                        val response = httpClient.get("https://api.github.com/repos/Shahdullah/NomaTune/releases/latest") {
                                            headers { append("Accept", "application/vnd.github+json") }
                                        }
                                        val body = response.bodyAsText()
                                        val json = JSONObject(body)
                                        val tagName = json.optString("tag_name", "")
                                        val htmlUrl = json.optString("html_url", "")
                                        val latestVersion = tagName.removePrefix("v")
                                        if (latestVersion.isNotBlank() && Updater.isUpdateAvailable(latestVersion, BuildConfig.VERSION_NAME) && htmlUrl.isNotBlank()) {
                                            uriHandler.openUri(htmlUrl)
                                        } else {
                                            Toast.makeText(context, "You're up to date!", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Failed to check for updates", Toast.LENGTH_SHORT).show()
                                    } finally {
                                        isCheckingUpdate = false
                                    }
                                }
                            },
                            enabled = !isCheckingUpdate,
                        ) {
                            if (isCheckingUpdate) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text("Check for Updates")
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    AboutLinksGrid(
                        links = model.primaryLinks,
                        onOpenUri = uriHandler::openUri,
                    )

                    Spacer(Modifier.height(24.dp))

                    SectionHeader(
                        title = stringResource(R.string.about_project),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    ProjectLicenseTile(
                        onClick = viewModel::openDependencyLicenses,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    SectionHeader(
                        title = stringResource(R.string.about_lead_developer),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    LeadDeveloperCard(
                        member = model.leadDeveloper,
                        onOpenUri = uriHandler::openUri,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    SectionHeader(
                        title = stringResource(R.string.about_respecter),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Icon(
                                painter = painterResource(R.drawable.favorite),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                    )

                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(model.respecters.size) { index ->
                            RespecterCard(
                                member = model.respecters[index],
                                onOpenUri = uriHandler::openUri,
                            )
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    SectionHeader(
                        title = stringResource(R.string.about_credits),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.about_credits_archive_tune),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    Spacer(Modifier.height(24.dp))

                    SectionHeader(
                        title = stringResource(R.string.about_contributors),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(8.dp))

                    ContributorsSection(
                        state = model.contributorsState,
                        readMoreUrl = model.contributorsReadMoreUrl,
                        onOpenUri = uriHandler::openUri,
                        onRetry = viewModel::retryContributors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    if (model.activeDialog == AboutDialog.DEPENDENCY_LICENSES) {
                        DependencyLicensesDialog(
                            state = model.dependencyLicensesState,
                            onDismiss = viewModel::dismissDialog,
                            onRetry = viewModel::retryDependencyLicenses,
                        )
                    }
                }

                is AboutScreenState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(current.messageResId),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = viewModel::retryContributors) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutLinksGrid(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        var index = 0
        while (index < links.size) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { slot ->
                    val linkIndex = index + slot
                    if (linkIndex < links.size) {
                        val link = links[linkIndex]
                        AboutLinkTile(
                            link = link,
                            onClick = { onOpenUri(link.url) },
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            index += 2
        }
    }
}

@Composable
private fun AboutLinkTile(
    link: AboutLinkUiModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(link.iconResId),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(link.labelResId),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProjectLicenseTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.lock),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.about_open_source_licenses),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        trailing?.let {
            Spacer(Modifier.width(8.dp))
            it()
        }
    }
}

@Composable
private fun LeadDeveloperCard(
    member: TeamMember,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AsyncImage(
                model = member.avatarUrl,
                contentDescription = member.name,
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape
                    )
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = member.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = stringResource(member.positionResId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )

            Spacer(Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(member.links.size) { linkIndex ->
                    val link = member.links[linkIndex]
                    OutlinedIconChip(
                        iconRes = link.iconResId,
                        contentDescription = stringResource(link.labelResId),
                        onClick = { onOpenUri(link.url) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RespecterCard(
    member: TeamMember,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val profileUrl = member.profileUrl
    Card(
        onClick = { profileUrl?.let(onOpenUri) },
        enabled = !profileUrl.isNullOrBlank(),
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = member.avatarUrl,
                contentDescription = member.name,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(member.positionResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(member.links.size) { linkIndex ->
                    val link = member.links[linkIndex]
                    OutlinedIconChip(
                        iconRes = link.iconResId,
                        contentDescription = stringResource(link.labelResId),
                        onClick = { onOpenUri(link.url) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContributorsSection(
    state: AboutContributorsUiState,
    readMoreUrl: String,
    onOpenUri: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        is AboutContributorsUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp))
            }
        }

        is AboutContributorsUiState.Success -> {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(state.contributors.size) { index ->
                        val contributor = state.contributors[index]
                        AsyncImage(
                            model = contributor.avatarUrl,
                            contentDescription = contributor.login,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onOpenUri(contributor.profileUrl) },
                        )
                    }
                }

                OutlinedButton(onClick = { onOpenUri(readMoreUrl) }) {
                    Text(stringResource(R.string.about_see_all_contributors))
                }
            }
        }

        is AboutContributorsUiState.Empty -> Unit

        is AboutContributorsUiState.Error -> {
            Row(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(state.messageResId),
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.retry))
                }
            }
        }
    }
}

@Composable
private fun DependencyLicensesDialog(
    state: AboutDependencyLicensesUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.about_open_source_licenses)) },
        text = {
            when (state) {
                is AboutDependencyLicensesUiState.Loading -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                        Text(
                            text = "Loading…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                is AboutDependencyLicensesUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.licenses.size) { index ->
                            val license = state.licenses[index]
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = license.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    license.version?.let { version ->
                                        Text(
                                            text = version,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                license.licenses?.let { names ->
                                    Text(
                                        text = names,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                is AboutDependencyLicensesUiState.Empty -> {
                    Text(
                        text = "No licenses found",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                is AboutDependencyLicensesUiState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(state.messageResId),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = onRetry) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
