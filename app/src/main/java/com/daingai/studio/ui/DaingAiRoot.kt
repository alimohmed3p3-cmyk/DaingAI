package com.daingai.studio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.daingai.studio.di.AppContainer
import com.daingai.studio.ui.editor.EditorScreen
import com.daingai.studio.ui.home.HomeScreen
import com.daingai.studio.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val EDITOR = "editor?projectId={projectId}&width={width}&height={height}&name={name}&prompt={prompt}"
    fun editor(projectId: String? = null, width: Int = 1080, height: Int = 1080, name: String = "Untitled", prompt: String = ""): String {
        val pid = projectId ?: ""
        return "editor?projectId=$pid&width=$width&height=$height&name=${java.net.URLEncoder.encode(name, "UTF-8")}&prompt=${java.net.URLEncoder.encode(prompt, "UTF-8")}"
    }
}

@Composable
fun DaingAiRoot(appContainer: AppContainer) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(
                container = appContainer,
                onOpenEditor = { projectId, w, h, name, prompt ->
                    nav.navigate(Routes.editor(projectId, w, h, name, prompt))
                },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(container = appContainer, onBack = { nav.popBackStack() })
        }
        composable(
            route = Routes.EDITOR,
            arguments = listOf(
                navArgument("projectId") { type = NavType.StringType; defaultValue = "" },
                navArgument("width") { type = NavType.IntType; defaultValue = 1080 },
                navArgument("height") { type = NavType.IntType; defaultValue = 1080 },
                navArgument("name") { type = NavType.StringType; defaultValue = "Untitled" },
                navArgument("prompt") { type = NavType.StringType; defaultValue = "" },
            )
        ) { backStack ->
            val pid = backStack.arguments?.getString("projectId").orEmpty().ifBlank { null }
            val w = backStack.arguments?.getInt("width") ?: 1080
            val h = backStack.arguments?.getInt("height") ?: 1080
            val name = backStack.arguments?.getString("name").orEmpty().ifBlank { "Untitled" }
            val prompt = backStack.arguments?.getString("prompt").orEmpty()
            EditorScreen(
                container = appContainer,
                projectId = pid,
                initialWidth = w,
                initialHeight = h,
                initialName = name,
                initialPrompt = prompt,
                onBack = { nav.popBackStack() }
            )
        }
    }
}
