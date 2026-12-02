package com.r2ops.tranche.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.r2ops.tranche.di.AppContainer
import com.r2ops.tranche.domain.model.MessageSource
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.domain.model.UserPreferences
import com.r2ops.tranche.system.BankNotificationListenerService
import com.r2ops.tranche.system.NotificationHelper
import com.r2ops.tranche.ui.components.MainTab
import com.r2ops.tranche.ui.components.PulseAddPlanFab
import com.r2ops.tranche.ui.components.PulseBottomNavBar
import com.r2ops.tranche.ui.components.PulseTabTopBar
import com.r2ops.tranche.ui.screens.calendar.CalendarScreen
import com.r2ops.tranche.ui.screens.calendar.CalendarViewModel
import com.r2ops.tranche.ui.screens.cards.AddEditCardScreen
import com.r2ops.tranche.ui.screens.cards.CardDetailScreen
import com.r2ops.tranche.ui.screens.cards.CardsListScreen
import com.r2ops.tranche.ui.screens.cards.CardsViewModel
import com.r2ops.tranche.ui.screens.dashboard.DashboardScreen
import com.r2ops.tranche.ui.screens.dashboard.DashboardViewModel
import com.r2ops.tranche.ui.screens.detection.ReviewQueueScreen
import com.r2ops.tranche.ui.screens.detection.TeachParserScreen
import com.r2ops.tranche.ui.screens.insights.InsightsScreen
import com.r2ops.tranche.ui.screens.insights.InsightsViewModel
import com.r2ops.tranche.ui.screens.onboarding.OnboardingScreen
import com.r2ops.tranche.ui.screens.plans.AddEditPlanScreen
import com.r2ops.tranche.ui.screens.plans.PlanDetailScreen
import com.r2ops.tranche.ui.screens.plans.PlansScreen
import com.r2ops.tranche.ui.screens.plans.PlansViewModel
import com.r2ops.tranche.ui.screens.settings.MessageDisclosureScreen
import com.r2ops.tranche.ui.screens.settings.SettingsScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class BackupPasswordMode { EXPORT, RESTORE }

@Composable
fun TrancheApp(
    container: AppContainer,
    prefs: UserPreferences,
    sharedSmsText: String?,
    onConsumeSharedText: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val currentTab: MainTab? = when {
        destination?.hasRoute<DashboardRoute>() == true -> MainTab.DASHBOARD
        destination?.hasRoute<PlansRoute>() == true -> MainTab.PLANS
        destination?.hasRoute<CalendarRoute>() == true -> MainTab.CALENDAR
        destination?.hasRoute<InsightsRoute>() == true -> MainTab.INSIGHTS
        else -> null
    }

    val pendingReviewCount by remember(container) {
        container.repository.detectedMessagesFlow
            .map { list -> list.count { it.reviewStatus == ReviewStatus.PENDING } }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(0)

    val greetingLabel = remember {
        val hour = java.time.LocalTime.now().hour
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    // Hoist the 4 tab ViewModels so bottom-nav switches reuse warm state immediately
    val dashboardVm: DashboardViewModel = viewModel(
        factory = DashboardViewModel.factory(
            container.repository,
            container.preferencesRepository
        )
    )
    val plansVm: PlansViewModel = viewModel(
        factory = PlansViewModel.factory(
            container.repository,
            container.preferencesRepository
        )
    )
    val calendarVm: CalendarViewModel = viewModel(
        factory = CalendarViewModel.factory(
            container.repository,
            container.preferencesRepository
        )
    )
    val insightsVm: InsightsViewModel = viewModel(
        factory = InsightsViewModel.factory(
            container.repository,
            container.preferencesRepository
        )
    )

    var lastTabTopPadding by remember { mutableStateOf(0.dp) }

    // Backup / Export state
    var pendingBackupPassword by remember { mutableStateOf<String?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }
    var passwordPromptMode by remember { mutableStateOf<BackupPasswordMode?>(null) }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = container.repository.exportPlansCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Plans exported to CSV")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Export failed: ${err.message}")
                }
            }
        }
    }

    val backupExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val password = pendingBackupPassword
        pendingBackupPassword = null
        if (uri != null && !password.isNullOrBlank()) {
            scope.launch {
                runCatching {
                    val json = container.repository.exportBackupJson()
                    val encrypted = withContext(Dispatchers.Default) {
                        container.passphraseProvider.encryptBackup(json, password)
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(encrypted)
                        }
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Encrypted backup saved")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Backup failed: ${err.message}")
                }
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingRestoreUri = uri
            passwordPromptMode = BackupPasswordMode.RESTORE
        }
    }

    // Handle Share-to-App text
    LaunchedEffect(sharedSmsText) {
        if (!sharedSmsText.isNullOrBlank()) {
            val result = container.repository.ingestMessage(
                source = MessageSource.SHARE,
                sender = "Shared SMS",
                body = sharedSmsText
            )
            onConsumeSharedText()
            if (result.reviewStatus == ReviewStatus.AUTO_MATCHED) {
                snackbarHostState.showSnackbar("Deducted installment matched automatically")
            } else {
                navController.navigate(ReviewQueueRoute)
            }
        }
    }

    val startDestination: AppRoute = if (prefs.onboardingCompleted) DashboardRoute else OnboardingRoute

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (currentTab != null) {
                PulseTabTopBar(
                    greetingLabel = greetingLabel,
                    userName = prefs.userName,
                    pendingReviewCount = pendingReviewCount,
                    onProfileClick = { navController.navigate(SettingsRoute) },
                    onSearchClick = {
                        navController.navigate(PlansRoute) {
                            popUpTo(DashboardRoute) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onCardsClick = { navController.navigate(CardsRoute) },
                    onNotificationsClick = { navController.navigate(ReviewQueueRoute) },
                    onSettingsClick = { navController.navigate(SettingsRoute) }
                )
            }
        },
        bottomBar = {
            if (currentTab != null) {
                PulseBottomNavBar(
                    currentTab = currentTab,
                    onSelectTab = { tab ->
                        val target: AppRoute = when (tab) {
                            MainTab.DASHBOARD -> DashboardRoute
                            MainTab.PLANS -> PlansRoute
                            MainTab.CALENDAR -> CalendarRoute
                            MainTab.INSIGHTS -> InsightsRoute
                        }
                        navController.navigate(target) {
                            popUpTo(DashboardRoute) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = currentTab == MainTab.DASHBOARD || currentTab == MainTab.PLANS || currentTab == MainTab.CALENDAR,
                enter = scaleIn(tween(140)) + fadeIn(tween(140)),
                exit = scaleOut(tween(100)) + fadeOut(tween(100))
            ) {
                PulseAddPlanFab(
                    onClick = { navController.navigate(AddEditPlanRoute()) }
                )
            }
        }
    ) { innerPadding ->
        val tabTopPadding = if (currentTab != null) {
            val topPad = innerPadding.calculateTopPadding()
            if (topPad > 0.dp && topPad != lastTabTopPadding) {
                SideEffect { lastTabTopPadding = topPad }
            }
            topPad
        } else {
            lastTabTopPadding
        }

        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                enterTransition = {
                    fadeIn(tween(140)) + slideInHorizontally(tween(160)) { it / 16 }
                },
                exitTransition = {
                    fadeOut(tween(100))
                },
                popEnterTransition = {
                    fadeIn(tween(130))
                },
                popExitTransition = {
                    fadeOut(tween(110)) + slideOutHorizontally(tween(140)) { it / 14 }
                }
            ) {
                composable<OnboardingRoute> {
                    OnboardingScreen(
                        onGetStarted = {
                            scope.launch {
                                container.preferencesRepository.setOnboardingCompleted(true)
                            }
                            navController.navigate(DashboardRoute) {
                                popUpTo(OnboardingRoute) { inclusive = true }
                            }
                        },
                        onRestoreBackupClick = {
                            backupRestoreLauncher.launch(arrayOf("*/*"))
                        }
                    )
                }

                composable<DashboardRoute>(
                    enterTransition = { fadeIn(tween(90)) },
                    exitTransition = { fadeOut(tween(70)) }
                ) {
                    val uiState by dashboardVm.uiState.collectAsStateWithLifecycle()
                    DashboardScreen(
                        state = uiState,
                        onOpenReviewQueue = { navController.navigate(ReviewQueueRoute) },
                        onDismissAlerts = { dashboardVm.dismissPendingAlerts() },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        onOpenCardDetail = { cardId -> navController.navigate(CardDetailRoute(cardId)) },
                        onOpenCards = { navController.navigate(CardsRoute) },
                        onAddCard = { navController.navigate(AddEditCardRoute()) },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenPlansTab = {
                            navController.navigate(PlansRoute) {
                                popUpTo(DashboardRoute) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        modifier = Modifier.padding(top = tabTopPadding)
                    )
                }

                composable<PlansRoute>(
                    enterTransition = { fadeIn(tween(90)) },
                    exitTransition = { fadeOut(tween(70)) }
                ) {
                    val uiState by plansVm.uiState.collectAsStateWithLifecycle()
                    PlansScreen(
                        state = uiState,
                        onSearchChange = plansVm::updateSearch,
                        onSelectPrimaryFilter = plansVm::selectPrimaryFilter,
                        onSelectCard = plansVm::selectCard,
                        onSelectCategory = plansVm::selectCategory,
                        onToggleZeroApr = plansVm::toggleZeroAprOnly,
                        onCycleSort = plansVm::cycleSortMode,
                        onClearFilters = plansVm::clearAllFilters,
                        onExportCsv = { csvExportLauncher.launch("tranche_plans.csv") },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        modifier = Modifier.padding(top = tabTopPadding)
                    )
                }

                composable<CalendarRoute>(
                    enterTransition = { fadeIn(tween(90)) },
                    exitTransition = { fadeOut(tween(70)) }
                ) {
                    val uiState by calendarVm.uiState.collectAsStateWithLifecycle()
                    CalendarScreen(
                        state = uiState,
                        onPreviousMonth = calendarVm::previousMonth,
                        onNextMonth = calendarVm::nextMonth,
                        onJumpToToday = calendarVm::jumpToToday,
                        onSelectCard = calendarVm::selectCard,
                        onSelectDate = calendarVm::selectDate,
                        onExportCsv = { csvExportLauncher.launch("tranche_schedule.csv") },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        modifier = Modifier.padding(top = tabTopPadding)
                    )
                }

                composable<InsightsRoute>(
                    enterTransition = { fadeIn(tween(90)) },
                    exitTransition = { fadeOut(tween(70)) }
                ) {
                    val uiState by insightsVm.uiState.collectAsStateWithLifecycle()
                    InsightsScreen(
                        state = uiState,
                        onSelectCategoryRange = insightsVm::setCategoryRangeMode,
                        onOpenCards = { navController.navigate(CardsRoute) },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onExecuteForeclosure = { selected ->
                            insightsVm.executeForeclosure(selected) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Selected plans settled early")
                                }
                            }
                        },
                        modifier = Modifier.padding(top = tabTopPadding)
                    )
                }

                composable<CardsRoute> {
                    val vm: CardsViewModel = viewModel(
                        factory = CardsViewModel.factory(
                            container.repository,
                            container.preferencesRepository
                        )
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    CardsListScreen(
                        state = uiState,
                        onBack = { navController.popBackStack() },
                        onOpenCardDetail = { cardId -> navController.navigate(CardDetailRoute(cardId)) },
                        onAddCard = { navController.navigate(AddEditCardRoute()) }
                    )
                }

                composable<CardDetailRoute> { entry ->
                    val route = entry.toRoute<CardDetailRoute>()
                    val vm: CardsViewModel = viewModel(
                        factory = CardsViewModel.factory(
                            container.repository,
                            container.preferencesRepository
                        )
                    )
                    val uiState by vm.uiState.collectAsStateWithLifecycle()
                    val summary = (uiState.activeCards + uiState.archivedCards)
                        .firstOrNull { it.card.id == route.cardId }
                    val messagesForCard = summary?.card?.last4?.let {
                        uiState.recentMessagesByLast4[it].orEmpty()
                    } ?: emptyList()

                    CardDetailScreen(
                        summary = summary,
                        recentMessages = messagesForCard,
                        autoDetectionEnabled = prefs.autoDetectionEnabled,
                        reminderDaysBefore = prefs.reminderDaysBefore,
                        onBack = { navController.popBackStack() },
                        onEditCard = { cardId -> navController.navigate(AddEditCardRoute(cardId)) },
                        onToggleArchive = { cardId, archived ->
                            vm.archiveCard(cardId, archived)
                            scope.launch {
                                snackbarHostState.showSnackbar(if (archived) "Card archived" else "Card restored")
                            }
                        },
                        onAddPlanForCard = { cardId ->
                            navController.navigate(AddEditPlanRoute(cardId = cardId))
                        },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        isLoading = uiState.isLoading
                    )
                }

                composable<AddEditCardRoute> { entry ->
                    val route = entry.toRoute<AddEditCardRoute>()
                    val vm: CardsViewModel = viewModel(
                        factory = CardsViewModel.factory(
                            container.repository,
                            container.preferencesRepository
                        )
                    )
                    val allCards by container.repository.cardsFlow.collectAsStateWithLifecycle(emptyList())
                    val existing = allCards.firstOrNull { it.id == route.cardId }
                    AddEditCardScreen(
                        existingCard = existing,
                        defaultCurrency = prefs.defaultCurrency,
                        onBack = { navController.popBackStack() },
                        onSaveCard = { card ->
                            vm.saveCard(card) {
                                navController.popBackStack()
                            }
                        },
                        onDeleteCard = { cardId ->
                            vm.deleteCard(cardId) {
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable<PlanDetailRoute> { entry ->
                    val route = entry.toRoute<PlanDetailRoute>()
                    val allPlansWithDetails by container.repository.plansWithDetailsFlow.collectAsStateWithLifecycle(initialValue = null)
                    val pwd = allPlansWithDetails?.firstOrNull { it.plan.id == route.planId }
                    PlanDetailScreen(
                        planWithDetails = pwd,
                        defaultCurrency = prefs.defaultCurrency,
                        onBack = { navController.popBackStack() },
                        onEditPlan = { planId -> navController.navigate(AddEditPlanRoute(planId = planId)) },
                        onToggleInstallmentPaid = { instId, paid ->
                            scope.launch {
                                container.repository.setInstallmentPaid(instId, paid)
                            }
                        },
                        onForeclosePlan = { planId, settlementCents ->
                            scope.launch {
                                container.repository.foreclosePlan(planId, settlementCents)
                                snackbarHostState.showSnackbar("Plan closed early")
                            }
                        },
                        onDeletePlan = { planId ->
                            scope.launch {
                                container.repository.deletePlan(planId)
                                navController.popBackStack()
                            }
                        },
                        isLoading = allPlansWithDetails == null
                    )
                }

                composable<AddEditPlanRoute> { entry ->
                    val route = entry.toRoute<AddEditPlanRoute>()
                    val allPlansWithDetails by container.repository.plansWithDetailsFlow.collectAsStateWithLifecycle(emptyList())
                    val allCards by container.repository.cardsFlow.collectAsStateWithLifecycle(emptyList())
                    val existing = allPlansWithDetails.firstOrNull { it.plan.id == route.planId }?.plan
                    AddEditPlanScreen(
                        existingPlan = existing,
                        cards = allCards,
                        initialCardId = route.cardId,
                        prefillTitle = route.prefillTitle,
                        prefillMerchant = route.prefillMerchant,
                        prefillAmountCents = route.prefillAmountCents,
                        onBack = { navController.popBackStack() },
                        onAddCardFirst = { navController.navigate(AddEditCardRoute()) },
                        onSavePlan = { plan ->
                            scope.launch {
                                container.repository.savePlanAndGenerateSchedule(plan)
                                navController.popBackStack()
                            }
                        }
                    )
                }

                composable<ReviewQueueRoute> {
                    val allMessagesOrNull by container.repository.detectedMessagesFlow.collectAsStateWithLifecycle(initialValue = null)
                    val allMessages = allMessagesOrNull.orEmpty()
                    val allPlansWithDetails by container.repository.plansWithDetailsFlow.collectAsStateWithLifecycle(emptyList())
                    val allCards by container.repository.cardsFlow.collectAsStateWithLifecycle(emptyList())
                    val activePlans = allPlansWithDetails.filter { it.plan.status == PlanStatus.ACTIVE }
                    ReviewQueueScreen(
                        messages = allMessages,
                        activePlans = activePlans,
                        currencyCode = prefs.defaultCurrency,
                        onBack = { navController.popBackStack() },
                        onConfirmMessage = { msgId, instId ->
                            scope.launch {
                                container.repository.confirmMessage(msgId, instId)
                                snackbarHostState.showSnackbar("Message confirmed")
                            }
                        },
                        onIgnoreMessage = { msgId ->
                            scope.launch {
                                container.repository.ignoreMessage(msgId)
                            }
                        },
                        onCreatePlanFromMessage = { msg ->
                            val matchingCard = allCards.firstOrNull { it.last4 == msg.extractedLast4 }
                            navController.navigate(
                                AddEditPlanRoute(
                                    cardId = matchingCard?.id,
                                    prefillTitle = msg.extractedMerchant ?: "New Installment Plan",
                                    prefillMerchant = msg.extractedMerchant,
                                    prefillAmountCents = msg.extractedAmount
                                )
                            )
                        },
                        onTeachParser = { msgId ->
                            navController.navigate(TeachParserRoute(msgId))
                        },
                        onPasteSms = { sender, body ->
                            scope.launch {
                                val res = container.repository.ingestMessage(
                                    source = MessageSource.MANUAL,
                                    sender = sender,
                                    body = body
                                )
                                snackbarHostState.showSnackbar("Parsed as ${res.type.displayName} (${res.reviewStatus.displayName})")
                            }
                        },
                        isLoading = allMessagesOrNull == null
                    )
                }

                composable<TeachParserRoute> { entry ->
                    val route = entry.toRoute<TeachParserRoute>()
                    val allMessages by container.repository.detectedMessagesFlow.collectAsStateWithLifecycle(initialValue = null)
                    val message = allMessages?.firstOrNull { it.id == route.messageId }
                    TeachParserScreen(
                        message = message,
                        onBack = { navController.popBackStack() },
                        onSaveTemplate = { template ->
                            scope.launch {
                                container.repository.saveCustomTemplate(template)
                                container.repository.confirmMessage(route.messageId, null)
                                snackbarHostState.showSnackbar("Custom rule saved for ${template.bank}")
                                navController.popBackStack()
                            }
                        },
                        isLoading = allMessages == null
                    )
                }

                composable<SettingsRoute> {
                    val listenerGranted = rememberNotificationListenerEnabled(context)
                    SettingsScreen(
                        prefs = prefs,
                        listenerPermissionGranted = listenerGranted,
                        onBack = { navController.popBackStack() },
                        onUpdateUserName = { name ->
                            scope.launch { container.preferencesRepository.setUserName(name) }
                        },
                        onUpdateReminderDays = { days ->
                            scope.launch { container.preferencesRepository.setReminderDaysBefore(days) }
                        },
                        onToggleQuietHours = { enabled ->
                            scope.launch { container.preferencesRepository.setQuietHoursEnabled(enabled) }
                        },
                        onSendTestReminder = {
                            NotificationHelper.postNotification(
                                context = context,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 9999,
                                title = "Tranche Reminder Active",
                                body = "You will be notified ${prefs.reminderDaysBefore} days before scheduled deductions."
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("Test notification dispatched")
                            }
                        },
                        onToggleBiometricLock = { enabled ->
                            scope.launch { container.preferencesRepository.setBiometricLockEnabled(enabled) }
                        },
                        onToggleFlagSecure = { enabled ->
                            scope.launch { container.preferencesRepository.setFlagSecureEnabled(enabled) }
                        },
                        onOpenMessageDisclosure = { navController.navigate(MessageDisclosureRoute) },
                        onUpdateThemeMode = { mode ->
                            scope.launch { container.preferencesRepository.setThemeMode(mode) }
                        },
                        onUpdateCurrency = { code ->
                            scope.launch { container.preferencesRepository.setDefaultCurrency(code) }
                        },
                        onToggleDynamicColor = { enabled ->
                            scope.launch { container.preferencesRepository.setDynamicColorEnabled(enabled) }
                        },
                        onExportCsv = { csvExportLauncher.launch("tranche_plans.csv") },
                        onBackupEncrypted = { passwordPromptMode = BackupPasswordMode.EXPORT },
                        onRestoreBackup = { backupRestoreLauncher.launch(arrayOf("*/*")) },
                        onReplayOnboarding = {
                            navController.navigate(OnboardingRoute)
                        },
                        onClearAllData = {
                            scope.launch {
                                container.repository.clearAllUserData()
                                snackbarHostState.showSnackbar("All cards, plans, and messages cleared")
                            }
                        }
                    )
                }

                composable<MessageDisclosureRoute> {
                    val listenerGranted = rememberNotificationListenerEnabled(context)
                    MessageDisclosureScreen(
                        autoDetectionEnabled = prefs.autoDetectionEnabled,
                        listenerPermissionGranted = listenerGranted,
                        onToggleAutoDetection = { enabled ->
                            scope.launch { container.preferencesRepository.setAutoDetectionEnabled(enabled) }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    // Password Dialog for Encrypted Backup / Restore
    val activePasswordMode = passwordPromptMode
    if (activePasswordMode != null) {
        var passwordInput by remember(activePasswordMode) { mutableStateOf("") }
        var confirmPasswordInput by remember(activePasswordMode) { mutableStateOf("") }
        val passwordsMismatch = activePasswordMode == BackupPasswordMode.EXPORT &&
            confirmPasswordInput.isNotEmpty() &&
            passwordInput != confirmPasswordInput
        val isPasswordValid = if (activePasswordMode == BackupPasswordMode.EXPORT) {
            passwordInput.length >= 6 && passwordInput == confirmPasswordInput
        } else {
            passwordInput.length >= 4
        }

        AlertDialog(
            onDismissRequest = {
                passwordPromptMode = null
                pendingRestoreUri = null
            },
            title = {
                Text(
                    if (activePasswordMode == BackupPasswordMode.EXPORT) {
                        "Set Backup Password"
                    } else {
                        "Enter Backup Password"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (activePasswordMode == BackupPasswordMode.EXPORT) {
                            "Your backup is encrypted with AES-256-GCM (PBKDF2-HMAC-SHA256) before saving."
                        } else {
                            "Enter the password used when this backup was created."
                        }
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = {
                            Text(
                                if (activePasswordMode == BackupPasswordMode.EXPORT) {
                                    "Password (min 6 characters)"
                                } else {
                                    "Password"
                                }
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (activePasswordMode == BackupPasswordMode.EXPORT) {
                        OutlinedTextField(
                            value = confirmPasswordInput,
                            onValueChange = { confirmPasswordInput = it },
                            label = { Text("Confirm Password") },
                            isError = passwordsMismatch,
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (passwordsMismatch) {
                            Text(
                                text = "Passwords do not match",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = isPasswordValid,
                    onClick = {
                        val pwd = passwordInput
                        passwordPromptMode = null
                        if (activePasswordMode == BackupPasswordMode.EXPORT) {
                            pendingBackupPassword = pwd
                            backupExportLauncher.launch("tranche_backup.trbak")
                        } else {
                            val uri = pendingRestoreUri
                            pendingRestoreUri = null
                            if (uri != null) {
                                scope.launch {
                                    runCatching {
                                        val bytes = withContext(Dispatchers.IO) {
                                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                                ?: error("Could not read file")
                                        }
                                        val json = withContext(Dispatchers.Default) {
                                            container.passphraseProvider.decryptBackup(bytes, pwd)
                                        }
                                        container.repository.importBackupJson(json)
                                        container.preferencesRepository.setOnboardingCompleted(true)
                                    }.onSuccess {
                                        snackbarHostState.showSnackbar("Backup restored successfully")
                                        if (destination?.hasRoute<OnboardingRoute>() == true) {
                                            navController.navigate(DashboardRoute) {
                                                popUpTo(OnboardingRoute) { inclusive = true }
                                            }
                                        }
                                    }.onFailure {
                                        snackbarHostState.showSnackbar("Wrong password or invalid backup file")
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(if (activePasswordMode == BackupPasswordMode.EXPORT) "Continue" else "Restore")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        passwordPromptMode = null
                        pendingRestoreUri = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun rememberNotificationListenerEnabled(context: android.content.Context): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        enabled = withContext(Dispatchers.IO) { BankNotificationListenerService.isEnabled(context) }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                scope.launch(Dispatchers.IO) {
                    enabled = BankNotificationListenerService.isEnabled(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return enabled
}
