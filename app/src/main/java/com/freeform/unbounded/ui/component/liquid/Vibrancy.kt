// Adapted from 1812z/OppoPods liquid component at 374bec43bdf386e891098591ae83fb0b63fa59ff. Source credits HyperIsland (MIT) and compose-miuix-ui (Apache-2.0).
// Adapted from the compose-miuix-ui IosLiquidGlassNavigationBar example (Apache-2.0).
package com.freeform.unbounded.ui.component.liquid

import top.yukonga.miuix.kmp.blur.BackdropEffectScope
import top.yukonga.miuix.kmp.blur.colorControls

internal fun BackdropEffectScope.vibrancy() {
    colorControls(brightness = 0f, contrast = 1f, saturation = 1.5f)
}
