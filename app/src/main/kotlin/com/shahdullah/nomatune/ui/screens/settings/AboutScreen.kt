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

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package com.shahdullah.nomatune.ui.screens.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import com.shahdullah.nomatune.utils.openSupportAd
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.shahdullah.nomatune.LocalPlayerAwareWindowInsets
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.ui.component.IconButton
import com.shahdullah.nomatune.ui.player.EditorialMorphShape
import com.shahdullah.nomatune.ui.utils.backToMain
import com.shahdullah.nomatune.viewmodels.AboutContributorUiCollection
import com.shahdullah.nomatune.viewmodels.AboutContributorsUiState
import com.shahdullah.nomatune.viewmodels.AboutDependencyLicenseUiCollection
import com.shahdullah.nomatune.viewmodels.AboutDependencyLicensesUiState
import com.shahdullah.nomatune.viewmodels.AboutDialog
import com.shahdullah.nomatune.viewmodels.AboutLinkCollection
import com.shahdullah.nomatune.viewmodels.AboutLinkEmphasis
import com.shahdullah.nomatune.viewmodels.AboutLinkUiModel
import com.shahdullah.nomatune.viewmodels.AboutScreenEffect
import com.shahdullah.nomatune.viewmodels.AboutScreenState
import com.shahdullah.nomatune.viewmodels.AboutTranslationContributorUiCollection
import com.shahdullah.nomatune.viewmodels.AboutTranslationContributorsUiState
import com.shahdullah.nomatune.viewmodels.AboutUiModel
import com.shahdullah.nomatune.viewmodels.AboutViewModel
import com.shahdullah.nomatune.viewmodels.TeamMember
import com.shahdullah.nomatune.viewmodels.TeamMemberCollection
import kotlin.math.floor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val uriHandler = LocalUriHandler.current
    val viewModel: AboutViewModel = hiltViewModel()
    val state by viewModel.state.collectAsState()

    var showDonateSheet by remember { mutableStateOf(false) }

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
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .nestedScroll(scrollBehavior.nestedScrollConnection)
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                        )
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AboutSpacing.lg),
            ) {
                when (val current = state) {
                    is AboutScreenState.Success -> {
                        val model = current.model

                        AboutContentContainer {
                            AboutHero(model = model)
                        }

                        AboutContentContainer {
                            AboutLinksSection(
                                links = model.primaryLinks,
                                onOpenUri = { uri ->
                                    if (uri == "https://www.buymeachai.in/NomaTune") {
                                        showDonateSheet = true
                                    } else {
                                        uriHandler.openUri(uri)
                                    }
                                },
                            )
                        }

                        AboutContentContainer {
                            AboutProjectSection(
                                onOpenTranslationContributors = viewModel::openTranslationContributors,
                                onOpenDependencyLicenses = viewModel::openDependencyLicenses,
                            )
                        }

                        AboutContentContainer {
                            LeadDeveloperSpotlight(
                                member = model.leadDeveloper,
                                onOpenUri = uriHandler::openUri,
                            )
                        }

                        AboutContentContainer {
                            RespecterSection(
                                members = model.respecters,
                                onOpenUri = uriHandler::openUri,
                            )
                        }

                        AboutContentContainer {
                            ContributorsSection(
                                state = model.contributorsState,
                                readMoreUrl = model.contributorsReadMoreUrl,
                                onOpenProfile = uriHandler::openUri,
                                onRetry = viewModel::retryContributors,
                            )
                        }

                        Spacer(Modifier.height(AboutSpacing.lg))
                    }

                    is AboutScreenState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ContributorStatusContent(
                                message = stringResource(current.messageResId),
                                onRetry = viewModel::retryContributors,
                            )
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 240.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            ContainedLoadingIndicator()
                        }
                    }
                }
            }

            val model = (state as? AboutScreenState.Success)?.model
            if (model != null) {
                AboutFullScreenDialogs(
                    model = model,
                    onDismiss = viewModel::dismissDialog,
                    onRetryTranslationContributors = viewModel::retryTranslationContributors,
                    onRetryDependencyLicenses = viewModel::retryDependencyLicenses,
                )
            }

            if (showDonateSheet) {
                DonateSheet(onDismiss = { showDonateSheet = false })
            }
        }
    }
}

@Composable
private fun AboutContentContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .widthIn(max = AboutDimensions.ScreenContentMaxWidth)
                    .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun AboutHero(
    model: AboutUiModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = AboutSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
    ) {
        Spacer(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .heightIn(max = 16.dp)
        )

        AboutHeroEmblem()
        Text(
            text = stringResource(model.appNameResId),
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        AboutBuildMetadata(
            versionName = model.versionName,
            buildHash = model.buildHash,
            buildVariant = model.buildVariant,
        )
    }
}

@Composable
private fun AboutHeroEmblem(modifier: Modifier = Modifier) {
    val motion = MaterialTheme.motionScheme
    val morphs =
        remember {
            List(EmblemPolygons.size) { index ->
                Morph(EmblemPolygons[index], EmblemPolygons[(index + 1) % EmblemPolygons.size])
            }
        }
    val backdropShape = MaterialShapes.SoftBurst.toShape()
    var shapeStep by remember { mutableIntStateOf(0) }
    val morphProgress = remember { androidx.compose.animation.core.Animatable(shapeStep.toFloat()) }
    var pressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) AboutMotion.EmblemPressedScale else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "aboutEmblemPress",
    )
    val rotationTransition = rememberInfiniteTransition(label = "aboutEmblemRotation")
    val rotation by rotationTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = AboutMotion.EmblemRotationMillis, easing = LinearEasing),
            ),
        label = "aboutEmblemRotationValue",
    )
    val morphSpec = motion.slowSpatialSpec<Float>()

    LaunchedEffect(shapeStep) {
        morphProgress.animateTo(shapeStep.toFloat(), morphSpec)
    }

    val backdropColor = MaterialTheme.colorScheme.tertiaryContainer
    val emblemColor = MaterialTheme.colorScheme.primary
    val iconTint = MaterialTheme.colorScheme.onPrimary
    val iconColorFilter = remember(iconTint) { ColorFilter.tint(iconTint) }

    Box(
        modifier =
            modifier
                .size(AboutDimensions.EmblemBackdropSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }.pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                        onTap = { shapeStep += 1 },
                    )
                },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = -rotation
                        shape = backdropShape
                        clip = true
                    }.background(backdropColor),
        )
        Box(
            modifier =
                Modifier
                    .size(AboutDimensions.EmblemSize)
                    .graphicsLayer {
                        val value = morphProgress.value
                        val segment = floor(value).toInt()
                        rotationZ = rotation
                        shape = EditorialMorphShape(morphs[segment.mod(morphs.size)], value - segment)
                        clip = true
                    }.background(emblemColor),
        )
        Image(
            painter = painterResource(R.drawable.about_symbol),
            contentDescription = null,
            colorFilter = iconColorFilter,
            modifier = Modifier.size(AboutDimensions.EmblemIconSize),
        )
    }
}

@Composable
private fun AboutBuildMetadata(
    versionName: String,
    buildHash: String?,
    buildVariant: String,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
    ) {
        AboutMetadataPill(
            text = versionName,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            emphasized = true,
        )
        buildHash?.let { hash ->
            AboutMetadataPill(
                text = hash,
                shape = MaterialTheme.shapes.medium,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AboutMetadataPill(
            text = buildVariant,
            shape = MaterialTheme.shapes.medium,
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun AboutMetadataPill(
    text: String,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    Surface(
        modifier = modifier.heightIn(min = AboutDimensions.MetadataPillHeight),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style =
                    if (emphasized) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun AboutSectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = AboutSpacing.xxs)
                .heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .weight(1f)
                    .semantics { heading() },
        )
        trailing?.invoke()
    }
}

@Composable
private fun AboutLinksSection(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(title = stringResource(R.string.about_section_links))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= AboutDimensions.WideLayoutBreakpoint) links.size.coerceAtLeast(1) else 3
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = columns,
                horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
            ) {
                repeat(links.size) { index ->
                    AboutLinkTile(
                        link = links[index],
                        onOpenUri = onOpenUri,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutLinkTile(
    link: AboutLinkUiModel,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) AboutDimensions.TilePressedCorner else AboutDimensions.TileCorner,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "aboutLinkTileCorner",
    )
    val (containerColor, contentColor) =
        when (link.emphasis) {
            AboutLinkEmphasis.PRIMARY -> {
                MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.onPrimary
            }

            AboutLinkEmphasis.ACCENT -> {
                MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
            }

            AboutLinkEmphasis.STANDARD -> {
                MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
            }
        }

    Surface(
        onClick = { onOpenUri(link.url) },
        modifier = modifier.heightIn(min = AboutDimensions.LinkTileMinHeight),
        shape = RoundedCornerShape(corner),
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AboutSpacing.xs, vertical = AboutSpacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs, Alignment.CenterVertically),
        ) {
            Icon(
                painter = painterResource(link.iconResId),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = stringResource(link.labelResId),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutProjectSection(
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val translationBadge = MaterialShapes.Cookie6Sided.toShape()
    val licenseBadge = MaterialShapes.Cookie4Sided.toShape()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(title = stringResource(R.string.about_project))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
        ) {
            AboutProjectTile(
                title = stringResource(R.string.about_translations),
                summary = stringResource(R.string.about_translations_summary),
                iconResId = R.drawable.translate,
                badgeShape = translationBadge,
                badgeColor = MaterialTheme.colorScheme.secondaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenTranslationContributors,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            AboutProjectTile(
                title = stringResource(R.string.about_open_source_licenses),
                summary = stringResource(R.string.about_open_source_licenses_summary),
                iconResId = R.drawable.info,
                badgeShape = licenseBadge,
                badgeColor = MaterialTheme.colorScheme.primaryContainer,
                badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenDependencyLicenses,
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun AboutProjectTile(
    title: String,
    summary: String,
    iconResId: Int,
    badgeShape: Shape,
    badgeColor: Color,
    badgeContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val motion = MaterialTheme.motionScheme
    val corner by animateDpAsState(
        targetValue = if (pressed) AboutDimensions.TilePressedCorner else AboutDimensions.ProjectTileCorner,
        animationSpec = motion.fastSpatialSpec(),
        label = "aboutProjectTileCorner",
    )
    val badgeRotation by animateFloatAsState(
        targetValue = if (pressed) AboutMotion.BadgePressedRotation else 0f,
        animationSpec = motion.defaultSpatialSpec(),
        label = "aboutProjectBadgeRotation",
    )

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = AboutDimensions.ProjectTileMinHeight),
        shape = RoundedCornerShape(corner),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(AboutSpacing.sm + AboutSpacing.xxs),
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.xxs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(AboutDimensions.ProjectBadgeSize),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = badgeRotation
                                    shape = badgeShape
                                    clip = true
                                }.background(badgeColor),
                    )
                    Icon(
                        painter = painterResource(iconResId),
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    painter = painterResource(R.drawable.arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.height(AboutSpacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LeadDeveloperSpotlight(
    member: TeamMember,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val profileUrl = member.profileUrl

    Surface(
        onClick = { profileUrl?.let(onOpenUri) },
        enabled = !profileUrl.isNullOrBlank(),
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.padding(AboutSpacing.md - AboutSpacing.xxs),
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AboutSpacing.sm + AboutSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AboutMorphAvatar(
                    avatarUrl = member.avatarUrl,
                    pressed = pressed,
                    restPolygon = MaterialShapes.Cookie12Sided,
                    pressedPolygon = MaterialShapes.Circle,
                    size = AboutDimensions.SpotlightAvatarSize,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(AboutSpacing.xxs / 2),
                ) {
                    Text(
                        text = stringResource(R.string.about_lead_developer),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(member.positionResId),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (member.links.size > 0) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
                ) {
                    repeat(member.links.size) { index ->
                        val link = member.links[index]
                        FilledIconButton(
                            onClick = { onOpenUri(link.url) },
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.size(IconButtonDefaults.mediumContainerSize()),
                        ) {
                            Icon(
                                painter = painterResource(link.iconResId),
                                contentDescription = stringResource(link.labelResId),
                                modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RespecterSection(
    members: TeamMemberCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(
            title = stringResource(R.string.about_respecter),
            trailing = {
                Icon(
                    painter = painterResource(R.drawable.favorite),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(24.dp),
                )
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs)) {
            repeat(members.size) { index ->
                RespecterCard(
                    member = members[index],
                    onOpenUri = onOpenUri,
                )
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
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val profileUrl = member.profileUrl

    Surface(
        onClick = { profileUrl?.let(onOpenUri) },
        enabled = !profileUrl.isNullOrBlank(),
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier.padding(AboutSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AboutMorphAvatar(
                avatarUrl = member.avatarUrl,
                pressed = pressed,
                restPolygon = MaterialShapes.Circle,
                pressedPolygon = MaterialShapes.Cookie9Sided,
                size = AboutDimensions.RespecterAvatarSize,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(AboutSpacing.xxs / 2),
            ) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(member.positionResId),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MemberLinkButtons(
                links = member.links,
                onOpenUri = onOpenUri,
                horizontalArrangement = Arrangement.spacedBy(AboutSpacing.xxs, Alignment.End),
                modifier = Modifier.widthIn(max = AboutDimensions.MemberLinksMaxWidth),
            )
        }
    }
}

@Composable
private fun MemberLinkButtons(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
) {
    if (links.size == 0) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.xxs),
    ) {
        repeat(links.size) { index ->
            val link = links[index]
            FilledTonalIconButton(
                onClick = { onOpenUri(link.url) },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.smallContainerSize()),
            ) {
                Icon(
                    painter = painterResource(link.iconResId),
                    contentDescription = stringResource(link.labelResId),
                    modifier = Modifier.size(IconButtonDefaults.smallIconSize),
                )
            }
        }
    }
}

@Composable
private fun AboutMorphAvatar(
    avatarUrl: String,
    pressed: Boolean,
    restPolygon: RoundedPolygon,
    pressedPolygon: RoundedPolygon,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val morph = remember(restPolygon, pressedPolygon) { Morph(restPolygon, pressedPolygon) }
    val progress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "aboutAvatarMorph",
    )

    AsyncImage(
        model = avatarUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            modifier
                .size(size)
                .graphicsLayer {
                    shape = EditorialMorphShape(morph, progress.coerceIn(0f, 1f))
                    clip = true
                }.background(MaterialTheme.colorScheme.surfaceContainerHighest),
    )
}

@Composable
private fun AboutCountBadge(
    count: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.heightIn(min = AboutDimensions.CountBadgeSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Box(
            modifier = Modifier.widthIn(min = AboutDimensions.CountBadgeSize),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLargeEmphasized,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun ContributorsSection(
    state: AboutContributorsUiState,
    readMoreUrl: String,
    onOpenProfile: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm - AboutSpacing.xxs),
    ) {
        AboutSectionHeading(
            title = stringResource(R.string.about_contributors),
            trailing =
                (state as? AboutContributorsUiState.Success)?.let { success ->
                    { AboutCountBadge(count = success.contributors.size) }
                },
        )
        when (state) {
            AboutContributorsUiState.Loading -> {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = AboutDimensions.ContributorStatusMinHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    ContainedLoadingIndicator()
                }
            }

            AboutContributorsUiState.Empty -> {
                ContributorStatusContent(
                    message = stringResource(R.string.no_results_found),
                    onRetry = onRetry,
                )
            }

            is AboutContributorsUiState.Error -> {
                ContributorStatusContent(
                    message = stringResource(state.messageResId),
                    onRetry = onRetry,
                )
            }

            is AboutContributorsUiState.Success -> {
                ContributorGrid(
                    contributors = state.contributors,
                    readMoreUrl = readMoreUrl,
                    onOpenProfile = onOpenProfile,
                )
            }
        }
    }
}

@Composable
private fun ContributorStatusContent(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = AboutDimensions.ContributorStatusMinHeight)
                    .padding(AboutSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm, Alignment.CenterVertically),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onRetry,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun ContributorGrid(
    contributors: AboutContributorUiCollection,
    readMoreUrl: String,
    onOpenProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(AboutSpacing.xs),
            ) {
                val spacing = AboutSpacing.xxs
                val columns = (maxWidth / AboutDimensions.ContributorCellMinWidth).toInt().coerceAtLeast(3)
                val rowCount = (contributors.size + columns - 1) / columns

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(spacing),
                ) {
                    repeat(rowCount) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                        ) {
                            repeat(columns) { column ->
                                val index = row * columns + column
                                if (index < contributors.size) {
                                    val contributor = contributors[index]
                                    ContributorCell(
                                        login = contributor.login,
                                        avatarUrl = contributor.avatarUrl,
                                        onClick = { onOpenProfile(contributor.profileUrl) },
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        OutlinedButton(
            onClick = { onOpenProfile(readMoreUrl) },
            shapes = ButtonDefaults.shapes(),
            modifier =
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = ButtonDefaults.MinHeight),
        ) {
            Text(text = stringResource(R.string.about_see_all_contributors))
            Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = null,
                modifier = Modifier.size(ButtonDefaults.IconSize),
            )
        }
    }
}

@Composable
private fun ContributorCell(
    login: String,
    avatarUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    onClick = onClick,
                ).padding(vertical = AboutSpacing.xs, horizontal = AboutSpacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AboutSpacing.xs),
    ) {
        AboutMorphAvatar(
            avatarUrl = avatarUrl,
            pressed = pressed,
            restPolygon = MaterialShapes.Circle,
            pressedPolygon = MaterialShapes.Cookie9Sided,
            size = AboutDimensions.ContributorAvatarSize,
        )
        Text(
            text = login,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AboutFullScreenDialogs(
    model: AboutUiModel,
    onDismiss: () -> Unit,
    onRetryTranslationContributors: () -> Unit,
    onRetryDependencyLicenses: () -> Unit,
) {
    when (model.activeDialog) {
        AboutDialog.NONE -> {
            Unit
        }

        AboutDialog.TRANSLATION_CONTRIBUTORS -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.about_contributor_translation),
                onDismiss = onDismiss,
            ) { modifier ->
                TranslationContributorsDialogContent(
                    state = model.translationContributorsState,
                    onRetry = onRetryTranslationContributors,
                    modifier = modifier,
                )
            }
        }

        AboutDialog.DEPENDENCY_LICENSES -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.about_license),
                onDismiss = onDismiss,
            ) { modifier ->
                DependencyLicensesDialogContent(
                    state = model.dependencyLicensesState,
                    onRetry = onRetryDependencyLicenses,
                    modifier = modifier,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutFullScreenDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        androidx.compose.material3.IconButton(onClick = onDismiss) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close_dialog),
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                )
            },
        ) { innerPadding ->
            content(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun TranslationContributorsDialogContent(
    state: AboutTranslationContributorsUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutTranslationContributorsUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutTranslationContributorsUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Success -> {
            TranslationContributorList(
                contributors = state.contributors,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DependencyLicensesDialogContent(
    state: AboutDependencyLicensesUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutDependencyLicensesUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutDependencyLicensesUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Success -> {
            DependencyLicenseList(
                licenses = state.licenses,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DialogStatusContent(
    message: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(AboutSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!showRetry) {
            LoadingIndicator(modifier = Modifier.size(40.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = AboutSpacing.sm),
        )
        if (showRetry) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.padding(top = AboutSpacing.sm),
            ) {
                Text(text = stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun TranslationContributorList(
    contributors: AboutTranslationContributorUiCollection,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = AboutDimensions.DialogContentMaxWidth)
                    .fillMaxWidth(),
            contentPadding = AboutDimensions.DialogListPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            items(
                count = contributors.size,
                key = { index -> contributors[index].language },
                contentType = { "translation_contributor" },
            ) { index ->
                val contributor = contributors[index]
                TranslationContributorListItem(
                    language = contributor.language,
                    contributors = contributor.contributors,
                    index = index,
                    itemCount = contributors.size,
                )
            }
        }
    }
}

@Composable
private fun TranslationContributorListItem(
    language: String,
    contributors: String?,
    index: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = NoOpAction,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = itemCount),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = if (contributors == null) 64.dp else 76.dp),
        colors = AboutListItemDefaults.colors(),
        leadingContent = {
            AboutLeadingIcon(iconResId = R.drawable.language)
        },
        supportingContent =
            contributors?.let { contributorNames ->
                {
                    Text(
                        text = contributorNames,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        content = {
            Text(
                text = language,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun DependencyLicenseList(
    licenses: AboutDependencyLicenseUiCollection,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .widthIn(max = AboutDimensions.DialogContentMaxWidth)
                    .fillMaxWidth(),
            contentPadding = AboutDimensions.DialogListPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            items(
                count = licenses.size,
                key = { index -> "${licenses[index].name}:${licenses[index].version.orEmpty()}:$index" },
                contentType = { "dependency_license" },
            ) { index ->
                val dependency = licenses[index]
                DependencyLicenseListItem(
                    name = dependency.name,
                    version = dependency.version,
                    licenses = dependency.licenses,
                    index = index,
                    itemCount = licenses.size,
                )
            }
        }
    }
}

@Composable
private fun DependencyLicenseListItem(
    name: String,
    version: String?,
    licenses: String?,
    index: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = NoOpAction,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = itemCount),
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp),
        colors = AboutListItemDefaults.colors(),
        leadingContent = {
            AboutLeadingIcon(iconResId = R.drawable.info)
        },
        overlineContent =
            version?.let { versionName ->
                {
                    Text(
                        text = versionName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
        supportingContent = {
            Text(
                text = licenses ?: stringResource(R.string.about_license_unknown),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        content = {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun AboutLeadingIcon(
    iconResId: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Icon(
            painter = painterResource(iconResId),
            contentDescription = null,
            modifier =
                Modifier
                    .padding(AboutSpacing.sm)
                    .size(20.dp),
        )
    }
}

private val EmblemPolygons =
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Cookie12Sided,
    )

private object AboutDimensions {
    val ScreenContentMaxWidth = 840.dp
    val DialogContentMaxWidth = 920.dp
    val WideLayoutBreakpoint = 600.dp
    val DialogListPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    val EmblemBackdropSize = 184.dp
    val EmblemSize = 136.dp
    val EmblemIconSize = 72.dp
    val MetadataPillHeight = 32.dp
    val TileCorner = 28.dp
    val ProjectTileCorner = 32.dp
    val TilePressedCorner = 14.dp
    val LinkTileMinHeight = 88.dp
    val ProjectTileMinHeight = 156.dp
    val ProjectBadgeSize = 52.dp
    val SpotlightAvatarSize = 96.dp
    val RespecterAvatarSize = 56.dp
    val MemberLinksMaxWidth = 96.dp
    val CountBadgeSize = 32.dp
    val ContributorStatusMinHeight = 160.dp
    val ContributorCellMinWidth = 84.dp
    val ContributorAvatarSize = 52.dp
}

private object AboutSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 16.dp
    val md = 24.dp
    val lg = 32.dp
}

private object AboutMotion {
    const val EmblemRotationMillis = 24_000
    const val EmblemPressedScale = 0.92f
    const val BadgePressedRotation = 45f
}

private object AboutListItemDefaults {
    @Composable
    fun colors() =
        ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        )
}

private val NoOpAction: () -> Unit = {}


@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DonateSheet(onDismiss: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            // Hero header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.favorite),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.support_development_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.donate_sheet_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Free option first: watch ads
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(AboutSpacing.sm),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(AboutDimensions.RespecterAvatarSize)
                                .clip(MaterialShapes.Cookie6Sided.toShape())
                                .background(MaterialTheme.colorScheme.primary),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.play),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.donate_ads),
                                style = MaterialTheme.typography.titleMediumEmphasized,
                            )
                            Text(
                                text = stringResource(R.string.donate_ads_desc),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Button(
                        onClick = { openSupportAd(context) },
                        modifier = Modifier.fillMaxWidth(),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(R.string.support_development_watch_ads))
                    }
                }
            }

            // Donations: one grouped card with connected rows
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    DonateOptionRow(R.drawable.donate_chai, R.string.donate_chai, "https://www.buymeachai.in/NomaTune")
                    HorizontalDivider(modifier = Modifier.padding(horizontal = AboutSpacing.sm))
                    DonateOptionRow(R.drawable.donate_tea, R.string.donate_tea, "https://buymeatea.in/idkdon")
                    HorizontalDivider(modifier = Modifier.padding(horizontal = AboutSpacing.sm))
                    DonateOptionRow(R.drawable.donate_coffee, R.string.donate_coffee, "https://buymeacoffee.com/idkdon")
                }
            }

            Text(
                text = stringResource(R.string.donate_footer),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { uriHandler.openUri("https://github.com/Shahdullah/NomaTune") },
                    modifier = Modifier.weight(1f),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.star),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(R.string.donate_star_repo))
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.later))
                }
            }
        }
    }
}

@Composable
private fun DonateOptionRow(
    iconRes: Int,
    titleRes: Int,
    url: String,
) {
    val uriHandler = LocalUriHandler.current

    Surface(
        onClick = { uriHandler.openUri(url) },
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(AboutSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(AboutSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier
                    .size(AboutDimensions.RespecterAvatarSize)
                    .clip(RoundedCornerShape(16.dp)),
            )
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.navigate_next),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
