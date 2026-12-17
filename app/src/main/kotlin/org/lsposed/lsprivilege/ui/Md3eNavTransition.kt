package org.lsposed.lsprivilege.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.nav.core.NavCornerClipMode
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavSettlePhase
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeEdge
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.NavTransitionScope
import top.yukonga.miuix.kmp.nav.transition.navDirectionalTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition

private const val Md3eBackDurationMillis = 300
private val Md3eDecelerateEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val Md3eEmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Enter-screen motion from the Material 3 motion scheme: emphasized decelerate, 400 ms. */
private val Md3ePushMotion = NavMotion(
    commit = NavSettleSpec.Tween(
        durationMillis = 400,
        easing = Md3eEmphasizedDecelerateEasing,
    ),
    cancel = NavSettleSpec.Spring(stiffness = 1500f),
    programmatic = NavSettleSpec.Tween(
        durationMillis = 400,
        easing = Md3eEmphasizedDecelerateEasing,
    ),
)

private val Md3eNavMotion = NavMotion(
    commit = NavSettleSpec.Tween(
        durationMillis = Md3eBackDurationMillis,
        easing = Md3eDecelerateEasing,
    ),
    cancel = NavSettleSpec.Spring(stiffness = 1500f),
    programmatic = NavSettleSpec.Tween(
        durationMillis = Md3eBackDurationMillis,
        easing = Md3eDecelerateEasing,
    ),
)

/**
 * Forward navigation is owned by MD3E instead of the Miuix default visual:
 * the new page slides in across the full width while the covered page shifts
 * back by a quarter width and dims slightly.
 */
private val Md3ePushTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = Md3ePushMotion,
    scrim = { 0f },
) { scope ->
    val widthPx = scope.layoutSize.width.toFloat()
    val horizontal = if (scope.layoutDirection == LayoutDirection.Rtl) -1f else 1f
    val depth = scope.relativeDepth
    if (depth <= 0f) {
        val enter = (1f + depth).coerceIn(0f, 1f)
        translationX = horizontal * (1f - enter) * widthPx
        alpha = 1f
    } else {
        val covered = depth.coerceIn(0f, 1f)
        translationX = -horizontal * covered * widthPx * 0.25f
        alpha = 1f - 0.1f * covered
    }
}

/**
 * Back navigation and predictive back share one depth-driven transform so the
 * gesture, commit settle, and cancellation all continue from the same state.
 * The covered entry stays full-screen underneath; NavDisplayEffects supplies
 * the corner clip, Material backdrop, and the dim scrim over that entry.
 */
private val Md3ePopTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    motion = Md3eNavMotion,
    scrim = { scope -> md3eBackScrim(scope) },
) { scope ->
    if (scope.relativeDepth > 0f) {
        return@navGraphicsTransition
    }
    val widthPx = scope.layoutSize.width.toFloat()
    val heightPx = scope.layoutSize.height.toFloat()
    val remaining = (1f + scope.relativeDepth).coerceIn(0f, 1f)
    val gesture = scope.gesture
    val committing = gesture != null && scope.settle?.phase == NavSettlePhase.Commit
    val drag: Float
    val exitShift: Float
    if (committing) {
        val releaseDrag = gesture.progress.coerceIn(0f, 1f)
        val releaseRemaining = (1f - releaseDrag).coerceAtLeast(0.01f)
        val post = (1f - remaining / releaseRemaining).coerceIn(0f, 1f)
        drag = releaseDrag + (1f - releaseDrag) * post
        exitShift = post
    } else {
        drag = 1f - remaining
        exitShift = if (gesture == null) drag else 0f
    }

    val easedDrag = LinearOutSlowInEasing.transform(drag.coerceIn(0f, 1f))
    val scale = 1f - 0.15f * easedDrag
    scaleX = scale
    scaleY = scale
    alpha = 1f

    val edge = gesture?.swipeEdge
    val fromRight = edge == NavSwipeEdge.Right ||
        (edge != NavSwipeEdge.Left && scope.layoutDirection == LayoutDirection.Rtl)
    val direction = if (fromRight) -1f else 1f
    translationX = direction * widthPx * exitShift
    val pivotX = if (fromRight) 0.2f else 0.8f
    val pivotY = if (gesture != null && heightPx > 0f) {
        (gesture.touchY / heightPx).coerceIn(0.1f, 0.9f)
    } else {
        0.5f
    }
    transformOrigin = TransformOrigin(pivotX, pivotY)
}

private fun md3eBackScrim(scope: NavTransitionScope): Float {
    val settle = scope.settle
    return when {
        settle != null && settle.phase == NavSettlePhase.Commit ->
            (1f - settle.elapsedMillis / Md3eBackDurationMillis.toFloat()).coerceIn(0f, 1f)

        scope.gesture != null -> 1f
        else -> scope.relativeDepth.coerceIn(0f, 1f)
    }
}

/** Shared navigation transition used by MD3E pages. */
internal val Md3eNavTransition: NavTransition = navDirectionalTransition(
    push = Md3ePushTransition,
    pop = Md3ePopTransition,
    predictivePop = Md3ePopTransition,
)

/** Shared display effects for MD3E navigation. */
internal fun md3eNavEffects(backdropColor: Color): NavDisplayEffects = NavDisplayEffects(
    enableCornerClip = true,
    cornerClipRadius = 28.dp,
    cornerClipMode = NavCornerClipMode.All,
    dimAmount = 0.36f,
    backdropColor = backdropColor,
    blockInputDuringTransition = false,
)
