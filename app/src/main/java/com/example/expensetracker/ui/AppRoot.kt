package com.example.expensetracker.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.expensetracker.ui.screens.AccountScreen
import com.example.expensetracker.ui.screens.ActivityScreen
import com.example.expensetracker.ui.screens.AskScreen
import com.example.expensetracker.ui.screens.BudgetsScreen
import com.example.expensetracker.ui.screens.CashflowScreen
import com.example.expensetracker.ui.screens.EntryScreen
import com.example.expensetracker.ui.screens.GoalNewScreen
import com.example.expensetracker.ui.screens.GoalsScreen
import com.example.expensetracker.ui.screens.HomeScreen
import com.example.expensetracker.ui.screens.InsightsScreen
import com.example.expensetracker.ui.screens.NewTagScreen
import com.example.expensetracker.ui.screens.OnboardingScreen
import com.example.expensetracker.ui.screens.RecurringNewScreen
import com.example.expensetracker.ui.screens.RecurringScreen
import com.example.expensetracker.ui.screens.SettingsScreen
import com.example.expensetracker.ui.screens.SiteScreen
import com.example.expensetracker.ui.screens.TenantsScreen
import com.example.expensetracker.ui.screens.SignInScreen
import com.example.expensetracker.ui.screens.TripsScreen
import com.example.expensetracker.ui.screens.WorkspacesScreen

@Composable
fun AppRoot(vm: AppVm, activity: Activity) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val st = s
    val dark = when (st?.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }

    AppTheme(dark) {
        Backdrop {
            if (st == null) return@Backdrop   // settings are still loading
            val nav = rememberNavController()
            val entry by nav.currentBackStackEntryAsState()
            val route = entry?.destination?.route?.substringBefore('?')
            val showBar = route in Tab.entries.map { it.route }

            fun go(r: String) { nav.navigate(r) }
            fun tab(t: Tab) {
                nav.navigate(t.route) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }

            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = { if (showBar) GlassBar(route, ::tab) { go("entry") } },
            ) { pad ->
                NavHost(nav, startDestination = if (st.onboarded) "home" else "onboarding", modifier = Modifier.padding(bottom = pad.calculateBottomPadding())) {
                    composable("onboarding") {
                        OnboardingScreen(
                            start = { vm.finishOnboarding(); nav.navigate("signin") { popUpTo("onboarding") { inclusive = true } } },
                            haveAccount = { vm.finishOnboarding(); nav.navigate("signin") { popUpTo("onboarding") { inclusive = true } } },
                        )
                    }
                    composable("signin") {
                        SignInScreen(vm, activity) {
                            nav.navigate("home") { popUpTo("signin") { inclusive = true } }
                        }
                    }
                    composable("home") { HomeScreen(vm, ::go) }
                    composable(
                        "activity?cat={cat}",
                        arguments = listOf(navArgument("cat") { type = NavType.StringType; nullable = true; defaultValue = null }),
                    ) { ActivityScreen(vm, it.arguments?.getString("cat"), ::go) }
                    composable(
                        "entry?id={id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true; defaultValue = null }),
                    ) { EntryScreen(vm, it.arguments?.getString("id")) { nav.popBackStack() } }
                    composable("insights") { InsightsScreen(vm, ::go) }
                    composable("account") { AccountScreen(vm, ::go) }
                    composable("cashflow") { CashflowScreen(vm) { nav.popBackStack() } }
                    composable("goals") { GoalsScreen(vm, { nav.popBackStack() }, ::go) }
                    composable("goalnew") { GoalNewScreen(vm) { nav.popBackStack() } }
                    composable("trips") { TripsScreen(vm, { nav.popBackStack() }, ::go) }
                    composable("newtag") { NewTagScreen(vm) { nav.popBackStack() } }
                    composable("ask") { AskScreen(vm) { nav.popBackStack() } }
                    composable("settings") { SettingsScreen(vm, { nav.popBackStack() }, ::go) }
                    composable("recurring") { RecurringScreen(vm, { nav.popBackStack() }, ::go) }
                    composable("recurringnew") { RecurringNewScreen(vm) { nav.popBackStack() } }
                    composable("workspaces") { WorkspacesScreen(vm) { nav.popBackStack() } }
                    composable("tenants") { TenantsScreen(vm) { nav.popBackStack() } }
                    composable("site") { SiteScreen(vm) { nav.popBackStack() } }
                    composable("budgets") { BudgetsScreen(vm) { nav.popBackStack() } }
                }
            }
        }
    }
}
