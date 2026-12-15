package com.freeform.unbounded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogDefaults
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Next
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private val LocalOs4Backdrop = staticCompositionLocalOf<Backdrop?> { null }
internal val Os4PreferenceItemMargin = PaddingValues(horizontal = 18.dp, vertical = 14.dp)

@Composable
internal fun Os4Surface(backdrop: Backdrop?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalOs4Backdrop provides backdrop, content = content)
}

@Composable
internal fun Os4IconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    GlassIconButton(onClick = onClick, content = content)
}

@Composable
internal fun Os4Dialog(
    show: Boolean,
    title: String,
    summary: String? = null,
    onDismissRequest: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    maxWidth: Dp = 520.dp,
    content: @Composable () -> Unit,
) {
    var hidingNavigation by remember { mutableStateOf(false) }
    LaunchedEffect(show) { if (show) hidingNavigation = true }
    HideMainNavigation(show || hidingNavigation)
    val backdrop = LocalOs4Backdrop.current.takeIf { isRuntimeShaderSupported() }
    GlassDialog(
        show = show,
        backdrop = backdrop,
        renderInRootScaffold = false,
        title = title,
        summary = summary,
        containerColor = GlassDialogDefaults.containerColor(),
        material = GlassDialogDefaults.material(),
        stroke = if (backdrop != null) GlassDialogDefaults.stroke() else null,
        maxWidth = maxWidth,
        onDismissRequest = onDismissRequest,
        onDismissFinished = {
            hidingNavigation = false
            onDismissFinished?.invoke()
        },
        content = content,
    )
}

// Based on 1812z/OppoPods AppearanceComponents.kt, whose component credits HyperIsland (MIT).
@Composable
internal fun Os4SegmentedTabs(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val surface = MiuixTheme.colorScheme.surface
    val backdrop = LocalOs4Backdrop.current?.takeIf { isRuntimeShaderSupported() }
    val fallbackBackdrop = rememberLayerBackdrop { drawRect(surface) }
    val track = Modifier.padding(horizontal = 16.dp).glassPanel(
        backdrop = backdrop,
        shape = GlassSegmentedTabRowDefaults.shape(),
        material = os4GlassMaterial(GlassSegmentedTabRowDefaults.material(), 30.dp, 0.95f),
        stroke = GlassSegmentedTabRowDefaults.stroke().takeIf { backdrop != null },
        shadow = GlassShadows.Float,
        shading = false,
    )
    GlassSegmentedTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        backdrop = fallbackBackdrop,
        surfaceAlpha = 0f,
        shadow = null,
        trackColor = if (backdrop != null) Color.Transparent else GlassSegmentedTabRowDefaults.restingTrackColor(),
        modifier = track,
    )
}

internal fun os4GlassMaterial(base: GlassMaterial, radius: Dp, strength: Float): GlassMaterial = base.copy(
    blurRadius = radius,
    first = base.first.copy(color = base.first.color.copy(alpha = base.first.color.alpha * strength)),
    second = base.second?.let { it.copy(color = it.color.copy(alpha = it.color.alpha * strength)) },
    third = base.third?.let { it.copy(color = it.color.copy(alpha = it.color.alpha * strength)) },
)

@Composable
internal fun Os4SwitchPreference(
    title: String,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    SwitchPreference(
        title = title,
        summary = summary,
        startAction = startAction,
        insideMargin = Os4PreferenceItemMargin,
        enabled = enabled,
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
internal fun Os4DropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = Os4PreferenceItemMargin,
    enabled: Boolean = true,
) {
    var popupOpen by remember { mutableStateOf(false) }
    HideMainNavigation(popupOpen)
    val backdrop = LocalOs4Backdrop.current?.takeIf { isRuntimeShaderSupported() }
    GlassDropdownPreference(
        title = title,
        summary = summary,
        items = items,
        selectedIndex = selectedIndex,
        backdrop = backdrop,
        visuals = os4PopupVisuals(backdrop),
        renderInRootScaffold = false,
        enabled = enabled,
        startAction = startAction,
        insideMargin = insideMargin,
        onExpandedChange = { popupOpen = it },
        onSelectedIndexChange = onSelectedIndexChange,
    )
}

// Matches the popup visuals used by 1812z/OppoPods AppearanceComponents.kt.
@Composable
private fun os4PopupVisuals(backdrop: Backdrop?) = GlassPopupDefaults.visuals(
    material = os4GlassMaterial(GlassPopupDefaults.material(), 30.dp, 0.95f),
    stroke = GlassPopupDefaults.stroke().takeIf { backdrop != null },
)

@Composable
internal fun Os4ArrowPreference(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
    insideMargin: PaddingValues = Os4PreferenceItemMargin,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    BasicComponent(
        title = title,
        summary = summary,
        startAction = startAction,
        endActions = {
            Os4PreferenceArrowIcon(
                tint = if (enabled) colors.onSurfaceVariantActions else colors.disabledOnSurface,
            )
        },
        insideMargin = insideMargin,
        enabled = enabled,
        onClick = onClick,
    )
}

@Composable
internal fun Os4PreferenceArrowIcon(tint: Color = LocalContentColor.current) {
    Icon(
        painter = rememberSymbolPainter(
            MiuixIcons.Symbol.Next,
            weight = SymbolWeights.Light,
            defaultSize = 16.dp,
        ),
        contentDescription = null,
        modifier = Modifier.size(width = 10.dp, height = 16.dp),
        tint = tint,
    )
}

@Composable
internal fun TopAppBar(
    color: Color = Color.Transparent,
    title: String,
    largeTitle: String = title,
    scrollBehavior: ScrollBehavior? = null,
    backdrop: Backdrop? = LocalOs4Backdrop.current,
    expandable: Boolean = true,
    titleAlpha: () -> Float = { 1f },
    backgroundAlpha: () -> Float = { 1f },
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    Os4TopAppBar(
        color = color,
        title = title,
        largeTitle = largeTitle,
        scrollBehavior = scrollBehavior,
        backdrop = backdrop,
        expandable = expandable,
        titleAlpha = titleAlpha,
        backgroundAlpha = backgroundAlpha,
        navigationIcon = navigationIcon,
        actions = actions,
        bottomContent = bottomContent,
    )
}

@Composable
internal fun Os4TopAppBar(
    color: Color = MiuixTheme.colorScheme.surface,
    title: String,
    largeTitle: String = title,
    scrollBehavior: ScrollBehavior? = null,
    backdrop: Backdrop? = LocalOs4Backdrop.current,
    expandable: Boolean = true,
    titleAlpha: () -> Float = { 1f },
    backgroundAlpha: () -> Float = { 1f },
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    bottomContent: @Composable () -> Unit = {},
) {
    val backdrop = backdrop.takeIf { isRuntimeShaderSupported() }
    val scrolled = remember(scrollBehavior) {
        derivedStateOf {
            val state = scrollBehavior?.state ?: return@derivedStateOf false
            if (state.heightOffsetLimit != 0f && state.collapsedFraction <= 0.001f) {
                false
            } else {
                state.contentOffset < -1f
            }
        }
    }
    GlassTopAppBar(
        title = title,
        largeTitle = largeTitle,
        expandable = expandable,
        isContentScrolled = scrolled.value,
        modifier = if (backdrop == null) Modifier.background(GlassTopAppBarDefaults.bandBrush(color)) else Modifier,
        progressiveBlur = backdrop != null,
        backdrop = backdrop,
        bandBrush = SolidColor(Color.Transparent),
        bandOverhang = 0.dp,
        titleAlpha = titleAlpha,
        backgroundAlpha = backgroundAlpha,
        scrollBehavior = scrollBehavior,
        navigationIcon = navigationIcon,
        actions = actions,
        bottomContent = bottomContent,
    )
}

@Composable
internal fun Os4SectionHeader(text: String) {
    SmallTitle(
        text = text,
        modifier = Modifier.padding(top = 4.dp),
        insideMargin = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.defaultColors(),
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    onClick: (() -> Unit)? = null,
    showIndication: Boolean = false,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    content: @Composable ColumnScope.() -> Unit,
) {
    MiuixCard(
        modifier = modifier,
        colors = colors,
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
        onClick = onClick,
        showIndication = showIndication,
        pressFeedbackType = pressFeedbackType,
        content = content,
    )
}
