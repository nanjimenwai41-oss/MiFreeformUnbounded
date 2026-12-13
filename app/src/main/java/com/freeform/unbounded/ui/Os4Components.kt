package com.freeform.unbounded.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

private val LocalOs4Backdrop = staticCompositionLocalOf<Backdrop?> { null }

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
    GlassDialog(
        show = show,
        backdrop = LocalOs4Backdrop.current.takeIf { isRuntimeShaderSupported() },
        renderInRootScaffold = false,
        title = title,
        summary = summary,
        maxWidth = maxWidth,
        onDismissRequest = onDismissRequest,
        onDismissFinished = onDismissFinished,
        content = content,
    )
}

@Composable
internal fun Os4SegmentedTabs(tabs: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val surface = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop { drawRect(surface) }
    GlassSegmentedTabRow(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        backdrop = backdrop,
        surfaceAlpha = 0f,
        shadow = null,
        trackColor = Color.Transparent,
        modifier = Modifier.padding(horizontal = 16.dp),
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
    )
}

@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.defaultColors(),
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    showIndication: Boolean = false,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.None,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalOs4Backdrop.current.takeIf { isRuntimeShaderSupported() }
        ?: return MiuixCard(
        modifier = modifier,
        colors = colors,
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
        onClick = onClick,
        showIndication = showIndication,
        pressFeedbackType = pressFeedbackType,
        content = content,
    )

    val dark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val shape = remember(cornerRadius) { GlassShape(cornerRadius) }
    val defaultColor = CardDefaults.defaultColors().color
    val tintStrength = if (colors.color == defaultColor) 0.3f else 0.68f
    val tint = colors.color.copy(alpha = colors.color.alpha * tintStrength)
    val panel = Modifier.glassPanel(
        backdrop = backdrop,
        shape = shape,
        material = GlassMaterials.puredThinGlass(dark),
        stroke = GlassEdgeStrokes.forTheme(dark),
        shadow = null,
        shading = false,
    )
    Box(modifier = modifier, propagateMinConstraints = true) {
        Box(Modifier.fillMaxSize().then(panel).background(tint))
        MiuixCard(
            colors = colors.copy(color = Color.Transparent),
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            onClick = onClick,
            showIndication = showIndication,
            pressFeedbackType = pressFeedbackType,
            content = content,
        )
    }
}
