package me.weishu.kernelsu.ui.navigation3

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import kotlin.reflect.KClass

interface NavKey

typealias NavBackStack = SnapshotStateList<NavKey>

@Composable
fun <T : NavKey> rememberNavBackStack(initial: T): NavBackStack = remember {
    mutableStateListOf(initial)
}

val LocalNavTransitionRunning = compositionLocalOf { false }

class NavDisplayScope {
    @PublishedApi
    internal val entries = mutableMapOf<KClass<out NavKey>, @Composable (NavKey) -> Unit>()

    inline fun <reified T : NavKey> entry(
        noinline content: @Composable (T) -> Unit,
    ) {
        entries[T::class] = { key -> content(key as T) }
    }
}

@Composable
fun NavDisplay(
    backStack: NavBackStack,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
    builder: NavDisplayScope.() -> Unit,
) {
    val scope = NavDisplayScope().apply(builder)
    val stateHolder = rememberSaveableStateHolder()
    val current = backStack.lastOrNull() ?: return

    BackHandler(enabled = backStack.size > 1, onBack = onBack)

    var previousSize = remember { backStack.size }
    val isPop = backStack.size < previousSize
    previousSize = backStack.size

    AnimatedContent(
        targetState = current,
        modifier = modifier,
        transitionSpec = {
            if (isPop) {
                (slideInHorizontally(tween(220)) { -it / 4 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(220)) { it / 3 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
            }
        },
        label = "NavDisplay",
    ) { target ->
        CompositionLocalProvider(LocalNavTransitionRunning provides transition.isRunning) {
            stateHolder.SaveableStateProvider(target) {
                scope.entries[target::class]?.invoke(target)
            }
        }
    }
}
