package com.freeform.unbounded

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoDepthPolicyTest {
    @After
    fun clearSessionState() {
        VideoDepthPolicy.invalidateSession(null)
    }

    @Test
    fun detectsSuperWallpaperTargetsOnlyWhenEnabled() {
        assertTrue(VideoDepthPolicy.shouldUseVideoDepth(SuperWallpaperTargetFixture(), true))
        assertFalse(VideoDepthPolicy.shouldUseVideoDepth(SuperWallpaperTargetFixture(), false))
        assertFalse(VideoDepthPolicy.shouldUseVideoDepth(PlainClockTarget(), true))
    }

    @Test
    fun detectsSuperWallpaperThroughWallpaperInfoAfterControllerRebind() {
        assertTrue(VideoDepthPolicy.shouldUseVideoDepth(RebindingController(), true))
    }

    @Test
    fun ordinaryWallpaperInvalidatesSuperSessionBeforeReturningToSuper() {
        val target = SwitchableWallpaperTarget()
        val first = VideoDepthPolicy.establishSession(target, true)!!

        target.mKeyguardWallpaperType = "image"
        assertFalse(VideoDepthPolicy.isSuperWallpaperTarget(target))
        assertNull(VideoDepthPolicy.sessionSnapshot(target))

        target.mKeyguardWallpaperType = "video"
        assertFalse(VideoDepthPolicy.isSuperWallpaperTarget(target))
        assertNull(VideoDepthPolicy.sessionSnapshot(target))

        target.mKeyguardWallpaperType = "super_wallpaper"
        val restored = VideoDepthPolicy.establishSession(target, true)!!
        assertTrue(restored.generation > first.generation)
        assertEquals(WallpaperKind.SUPER, restored.originalKind)
    }

    @Test
    fun superWallpaperRejectsInheritedStockDepthReadiness() {
        assertFalse(VideoDepthPolicy.shouldEnableDepthEffect(ReadySuperWallpaperTarget(), false))
        assertFalse(VideoDepthPolicy.shouldEnableDepthEffect(ReadySuperWallpaperTarget(), true))
    }

    @Test
    fun nestedOrdinaryWallpaperClearsSuperIdentity() {
        val target = NestedSwitchableTarget()
        assertTrue(VideoDepthPolicy.isSuperWallpaperTarget(target))

        target.mWallpaperData = WallpaperInfoFixture("image", 20000)
        assertFalse(VideoDepthPolicy.isSuperWallpaperTarget(target))
        assertFalse(VideoDepthPolicy.shouldEnableDepthEffect(target, false))

        target.mWallpaperData = WallpaperInfoFixture("super_wallpaper", 0)
        assertTrue(VideoDepthPolicy.isSuperWallpaperTarget(target))
    }

    @Test
    fun ordinaryWallpaperKeepsItsStockDepthSetting() {
        assertFalse(VideoDepthPolicy.shouldEnableDepthEffect(PlainClockTarget(), false))
        assertTrue(VideoDepthPolicy.shouldEnableDepthEffect(PlainClockTarget(), true))
    }

    @Test
    fun verifiedForegroundRequiresDepthBackedFrameOnVisibleKeyguard() {
        assertTrue(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = true,
                superWallpaper = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = false,
                superWallpaper = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = true,
                superWallpaper = false,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = true,
                superWallpaper = true,
                keyguardShowing = false,
                deviceInteractive = true,
                wallpaperIsShow = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = true,
                superWallpaper = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = false,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldShowVerifiedForeground(
                foregroundFrameAvailable = true,
                superWallpaper = true,
                keyguardShowing = true,
                deviceInteractive = false,
                wallpaperIsShow = true,
            ),
        )
    }

    @Test
    fun panelForegroundVisibilityIsReappliedOnlyForVisibleStockKeyguard() {
        assertTrue(
            KeyguardForegroundPolicy.shouldReapplyKeyguardForegroundVisibility(
                statusBarState = 1,
                defaultTheme = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
                foregroundFrameAvailable = true,
                superWallpaper = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldReapplyKeyguardForegroundVisibility(
                statusBarState = 0,
                defaultTheme = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
                foregroundFrameAvailable = true,
                superWallpaper = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldReapplyKeyguardForegroundVisibility(
                statusBarState = 1,
                defaultTheme = false,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
                foregroundFrameAvailable = true,
                superWallpaper = true,
            ),
        )
        assertFalse(
            KeyguardForegroundPolicy.shouldReapplyKeyguardForegroundVisibility(
                statusBarState = 1,
                defaultTheme = true,
                keyguardShowing = true,
                deviceInteractive = true,
                wallpaperIsShow = true,
                foregroundFrameAvailable = false,
                superWallpaper = true,
            ),
        )
    }

    @Test
    fun videoToSuperClearsPendingParseAndStockSurface() {
        val target = StockDepthPanelFixture()
        val interactor = target.keyguardDepthInteractor
        val parse = interactor.depthParseJob!!
        assertFalse(VideoDepthPolicy.clearStockDepthLayers(target))
        assertFalse(parse.cancelled)
        assertTrue(target.depthEffectEnable)
        assertEquals(0, interactor.removals)

        target.mKeyguardWallpaperType = "super_wallpaper"
        assertTrue(VideoDepthPolicy.clearStockDepthLayers(target))
        assertTrue(parse.cancelled)
        assertNull(interactor.depthParseJob)
        assertFalse(interactor.isDepthFileParsing)
        assertFalse(interactor.depthEffectEnableInner)
        assertFalse(interactor.depthVideoEnable)
        assertFalse(target.depthEffectEnable)
        assertNull(interactor.videoDepthSurfaceHolder)
        assertEquals(1, interactor.removals)
    }

    @Test
    fun repeatedSuperCleanupDoesNotReenterSurfaceRemovalOrTouchNextVideo() {
        val target = StockDepthPanelFixture().apply { mKeyguardWallpaperType = "super_wallpaper" }
        val interactor = target.keyguardDepthInteractor
        interactor.onRemove = { assertFalse(VideoDepthPolicy.clearStockDepthLayers(target)) }
        assertTrue(VideoDepthPolicy.clearStockDepthLayers(target))
        assertTrue(VideoDepthPolicy.clearStockDepthLayers(target))
        assertEquals(1, interactor.removals)

        target.mKeyguardWallpaperType = "video"
        val newParse = ParseJobFixture()
        val newSurface = Any()
        interactor.depthParseJob = newParse
        interactor.videoDepthSurfaceHolder = newSurface
        interactor.depthVideoEnable = true
        assertFalse(VideoDepthPolicy.clearStockDepthLayers(target))
        assertFalse(newParse.cancelled)
        assertTrue(interactor.depthVideoEnable)
        assertEquals(newSurface, interactor.videoDepthSurfaceHolder)
        assertEquals(1, interactor.removals)
    }

    @Test
    fun normalizesEvaluatorDpBoundsAndKeepsRatioCompatibility() {
        assertEquals(0.375f, VideoDepthPolicy.normalizeBound(300f, 2400, 3f)!!, 0f)
        assertEquals(0.5f, VideoDepthPolicy.normalizeBound(0.5f, 2400, 3f)!!, 0f)
        assertEquals(1f, VideoDepthPolicy.normalizeBound(2400f, 2400, 3f)!!, 0f)
        assertNull(VideoDepthPolicy.normalizeBound(Float.NaN, 2400, 3f))
        assertNull(VideoDepthPolicy.normalizeBound(300f, 0, 3f))
    }

    private class SuperWallpaperTargetFixture {
        val mKeyguardWallpaperType = "super_wallpaper"
    }

    private class PlainClockTarget

    private class RebindingController {
        val mWallpaperInfo = SuperWallpaperTargetFixture()
    }

    private class SwitchableWallpaperTarget {
        var mKeyguardWallpaperType = "super_wallpaper"
    }

    private class ReadySuperWallpaperTarget {
        val mKeyguardWallpaperType = "super_wallpaper"
        val mDepthVideoReady = true
    }

    private class StockDepthPanelFixture {
        var mKeyguardWallpaperType = "video"
        var depthEffectEnable = true
        val keyguardDepthInteractor = StockDepthInteractorFixture()
    }

    private class StockDepthInteractorFixture {
        var depthEffectEnableInner = true
        var depthVideoEnable = true
        var isDepthFileParsing = true
        var depthParseJob: ParseJobFixture? = ParseJobFixture()
        var videoDepthSurfaceHolder: Any? = Any()
        var removals = 0
        var onRemove: (() -> Unit)? = null

        fun removeVideoDepthSurface() {
            removals++
            onRemove?.invoke()
            videoDepthSurfaceHolder = null
        }
    }

    private class ParseJobFixture {
        var cancelled = false
        fun cancel() { cancelled = true }
    }

    private class NestedSwitchableTarget {
        var mWallpaperData = WallpaperInfoFixture("super_wallpaper", 0)
    }

    private data class WallpaperInfoFixture(
        val resourceType: String,
        val magicType: Int,
    )
}
