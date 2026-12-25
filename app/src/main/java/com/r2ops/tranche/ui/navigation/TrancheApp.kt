package com.r2ops.tranche.ui.navigation

import android.content.Intent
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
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
import com.r2ops.tranche.R
import com.r2ops.tranche.di.AppContainer
import com.r2ops.tranche.domain.export.IcsCalendarExporter
import com.r2ops.tranche.domain.export.PdfSummaryExporter
import com.r2ops.tranche.domain.model.MessageSource
import com.r2ops.tranche.domain.model.PlanStatus
import com.r2ops.tranche.domain.model.ReviewStatus
import com.r2ops.tranche.domain.model.UserPreferences
import com.r2ops.tranche.system.AutoBackupWorker
import com.r2ops.tranche.system.BankNotificationListenerService
import java.util.Locale
import com.r2ops.tranche.system.NotificationHelper
import com.r2ops.tranche.ui.components.MainTab
import com.r2ops.tranche.ui.components.PulseAddPlanFab
import com.r2ops.tranche.ui.components.PulseBottomNavBar
import com.r2ops.tranche.ui.components.PulseTabTopBar
import com.r2ops.tranche.ui.screens.calendar.CalendarScreen
import com.r2ops.tranche.ui.screens.calendar.CalendarViewModel
import com.r2ops.tranche.ui.util.labelRes
import com.r2ops.tranche.ui.screens.cards.AddEditCardScreen
import com.r2ops.tranche.ui.screens.cards.CardDetailScreen
import com.r2ops.tranche.ui.screens.cards.CardsListScreen
import com.r2ops.tranche.ui.screens.cards.CardsViewModel
import com.r2ops.tranche.ui.screens.dashboard.DashboardScreen
import com.r2ops.tranche.ui.screens.dashboard.DashboardViewModel
import com.r2ops.tranche.ui.screens.detection.ParserTemplateManagerScreen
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
import com.r2ops.tranche.ui.screens.simulator.AffordabilitySimulatorScreen
import com.r2ops.tranche.ui.screens.simulator.AffordabilitySimulatorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class BackupPasswordMode { EXPORT, RESTORE, AUTO_BACKUP_SETUP }

@Composable
fun TrancheApp(
    container: AppContainer,
    prefs: UserPreferences,
    sharedSmsText: String?,
    onConsumeSharedText: () -> Unit,
    pendingDeepLink: AppDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val resources = LocalResources.current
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

    val greetingLabel = when (remember { java.time.LocalTime.now().hour }) {
        in 0..11 -> stringResource(R.string.greeting_morning)
        in 12..16 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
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
    var pendingAutoBackupTreeUri by remember { mutableStateOf<Uri?>(null) }
    var pendingReceiptPlanId by remember { mutableStateOf<Long?>(null) }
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
                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_csv_exported))
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.snackbar_export_failed, err.message.orEmpty())
                    )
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
                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_backup_saved))
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.snackbar_backup_failed, err.message.orEmpty())
                    )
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

    val icsExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (_, plans) = container.repository.getAllAllPlansAndCardsForWorker()
                    val ics = withContext(Dispatchers.Default) {
                        IcsCalendarExporter.generateIcs(plans, prefs.defaultCurrency)
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(ics.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_ics_exported))
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.snackbar_export_failed, err.message.orEmpty())
                    )
                }
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val (cards, plans) = container.repository.getAllAllPlansAndCardsForWorker()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            PdfSummaryExporter.writeMonthlySummaryPdf(
                                outputStream = out,
                                cards = cards,
                                plansWithDetails = plans,
                                defaultCurrency = prefs.defaultCurrency
                            )
                        } ?: error("Unable to open output file")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_pdf_exported))
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.snackbar_export_failed, err.message.orEmpty())
                    )
                }
            }
        }
    }

    val autoBackupTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            if (container.passphraseProvider.hasAutoBackupPassword()) {
                val label = AutoBackupWorker.resolveFolderLabel(uri)
                scope.launch {
                    container.preferencesRepository.setAutoBackupConfig(
                        enabled = true,
                        treeUri = uri.toString(),
                        folderLabel = label
                    )
                    AutoBackupWorker.scheduleWeekly(context)
                    val res = AutoBackupWorker.performBackup(context, container)
                    res.onSuccess { name ->
                        snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_auto_backup_done, name))
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.snackbar_auto_backup_failed, err.message.orEmpty())
                        )
                    }
                }
            } else {
                pendingAutoBackupTreeUri = uri
                passwordPromptMode = BackupPasswordMode.AUTO_BACKUP_SETUP
            }
        }
    }

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val planId = pendingReceiptPlanId
        pendingReceiptPlanId = null
        if (uri != null && planId != null) {
            scope.launch {
                runCatching {
                    val meta = container.receiptStorageManager.saveEncryptedReceipt(uri, planId)
                    container.repository.updatePlanReceipt(
                        planId = planId,
                        fileName = meta.fileName,
                        mimeType = meta.mimeType,
                        displayName = meta.displayName
                    )
                }.onSuccess {
                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_receipt_saved))
                }.onFailure { err ->
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.snackbar_receipt_error, err.message.orEmpty())
                    )
                }
            }
        }
    }

    // Handle Share-to-App text
    LaunchedEffect(sharedSmsText) {
        if (!sharedSmsText.isNullOrBlank()) {
            val result = container.repository.ingestMessage(
                source = MessageSource.SHARE,
                sender = resources.getString(R.string.message_source_share),
                body = sharedSmsText
            )
            onConsumeSharedText()
            if (result.reviewStatus == ReviewStatus.AUTO_MATCHED) {
                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_auto_matched_sms))
            } else {
                navController.navigate(ReviewQueueRoute)
            }
        }
    }

    // Handle Deep Links (notifications, widget buttons, launcher shortcuts)
    LaunchedEffect(pendingDeepLink, prefs.onboardingCompleted) {
        if (pendingDeepLink != null && prefs.onboardingCompleted) {
            when (pendingDeepLink) {
                is AppDeepLink.PlanDetail -> navController.navigate(PlanDetailRoute(pendingDeepLink.planId))
                is AppDeepLink.CardDetail -> navController.navigate(CardDetailRoute(pendingDeepLink.cardId))
                AppDeepLink.AddPlan -> navController.navigate(AddEditPlanRoute())
                AppDeepLink.Simulator -> navController.navigate(AffordabilitySimulatorRoute)
                AppDeepLink.Calendar -> navController.navigate(CalendarRoute) {
                    popUpTo(DashboardRoute) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                AppDeepLink.ReviewQueue -> navController.navigate(ReviewQueueRoute)
            }
            onConsumeDeepLink()
        }
    }

    val markInstallmentPaidWithUndo: (Long, String) -> Unit = { instId, planTitle ->
        scope.launch {
            container.repository.setInstallmentPaid(instId, true)
            val result = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.snackbar_marked_paid_title, planTitle),
                actionLabel = resources.getString(R.string.action_undo),
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                container.repository.setInstallmentPaid(instId, false)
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
                        onSelectCurrency = dashboardVm::selectCurrency,
                        onMarkInstallmentPaid = markInstallmentPaidWithUndo,
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        onOpenCardDetail = { cardId -> navController.navigate(CardDetailRoute(cardId)) },
                        onOpenCards = { navController.navigate(CardsRoute) },
                        onAddCard = { navController.navigate(AddEditCardRoute()) },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenAffordabilitySimulator = { navController.navigate(AffordabilitySimulatorRoute) },
                        onOpenSettings = { navController.navigate(SettingsRoute) },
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
                        onExportCsv = {
                            csvExportLauncher.launch(resources.getString(R.string.export_csv_plans_filename))
                        },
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
                        onExportCsv = {
                            csvExportLauncher.launch(resources.getString(R.string.export_csv_schedule_filename))
                        },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        onMarkInstallmentPaid = markInstallmentPaidWithUndo,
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
                        onSelectCurrency = insightsVm::selectCurrency,
                        onExtraCashChange = insightsVm::updateExtraCash,
                        onForeclosureFeePctChange = insightsVm::updateForeclosureFeePct,
                        onSelectPayoffStrategy = insightsVm::selectPayoffStrategy,
                        onOpenCards = { navController.navigate(CardsRoute) },
                        onAddPlan = { navController.navigate(AddEditPlanRoute()) },
                        onOpenAffordabilitySimulator = { navController.navigate(AffordabilitySimulatorRoute) },
                        onExecuteForeclosure = { selected ->
                            insightsVm.executeForeclosure(selected) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_selected_plans_settled))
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
                                snackbarHostState.showSnackbar(
                                    resources.getString(
                                        if (archived) R.string.snackbar_card_archived else R.string.snackbar_card_restored
                                    )
                                )
                            }
                        },
                        onAddPlanForCard = { cardId ->
                            navController.navigate(AddEditPlanRoute(cardId = cardId))
                        },
                        onOpenPlanDetail = { planId -> navController.navigate(PlanDetailRoute(planId)) },
                        onToggleInstallmentPaid = vm::toggleInstallmentPaid,
                        onMarkStatementPaid = { instIds ->
                            vm.markStatementPaid(instIds) { count ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        resources.getString(
                                            R.string.snackbar_statement_marked_paid,
                                            count,
                                            summary?.card?.nickname.orEmpty()
                                        )
                                    )
                                }
                            }
                        },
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
                        onDuplicatePlan = { plan ->
                            navController.navigate(
                                AddEditPlanRoute(
                                    cardId = plan.cardId,
                                    prefillTitle = resources.getString(R.string.plan_duplicate_title_format, plan.title),
                                    prefillMerchant = plan.merchant,
                                    prefillCategory = plan.category,
                                    prefillNotes = plan.notes,
                                    prefillAmountCents = plan.principal,
                                    prefillTenureMonths = plan.tenureMonths,
                                    prefillInterestRateText = String.format(Locale.US, "%.2f", plan.interestRate),
                                    prefillProcessingFeeCents = plan.processingFee,
                                    prefillIncludeFeeInInstallments = plan.includeFeeInInstallments,
                                    prefillInterestType = plan.interestType.name,
                                    prefillFrequency = plan.frequency.name
                                )
                            )
                        },
                        onToggleInstallmentPaid = { instId, paid ->
                            scope.launch {
                                container.repository.setInstallmentPaid(instId, paid)
                            }
                        },
                        onUpdateInstallment = { instId, amountCents, dueDate, status, paidDate ->
                            scope.launch {
                                container.repository.updateInstallmentOverride(
                                    installmentId = instId,
                                    amountCents = amountCents,
                                    dueDate = dueDate,
                                    status = status,
                                    paidDate = paidDate
                                )
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_installment_updated))
                            }
                        },
                        onForeclosePlan = { planId, settlementCents ->
                            scope.launch {
                                container.repository.foreclosePlan(planId, settlementCents)
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_plan_closed_early))
                            }
                        },
                        onDeletePlan = { planId ->
                            scope.launch {
                                container.repository.deletePlan(planId)
                                navController.popBackStack()
                            }
                        },
                        onAttachReceipt = {
                            pendingReceiptPlanId = route.planId
                            receiptPickerLauncher.launch(arrayOf("image/*", "application/pdf"))
                        },
                        onViewReceipt = {
                            val fileName = pwd?.plan?.receiptFileName
                            if (!fileName.isNullOrBlank()) {
                                scope.launch {
                                    runCatching {
                                        val shareUri = container.receiptStorageManager.decryptReceiptToShareableUri(
                                            fileName = fileName,
                                            displayName = pwd.plan.receiptDisplayName
                                        )
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(shareUri, pwd.plan.receiptMimeType ?: "*/*")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(viewIntent)
                                    }.onFailure { err ->
                                        val msg = if (err is android.content.ActivityNotFoundException) {
                                            resources.getString(R.string.snackbar_receipt_no_viewer)
                                        } else {
                                            resources.getString(R.string.snackbar_receipt_error, err.message.orEmpty())
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            }
                        },
                        onRemoveReceipt = {
                            scope.launch {
                                container.repository.updatePlanReceipt(
                                    planId = route.planId,
                                    fileName = null,
                                    mimeType = null,
                                    displayName = null
                                )
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_receipt_removed))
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
                        prefillTenureMonths = route.prefillTenureMonths,
                        prefillInterestRateText = route.prefillInterestRateText,
                        prefillProcessingFeeCents = route.prefillProcessingFeeCents,
                        prefillIncludeFeeInInstallments = route.prefillIncludeFeeInInstallments,
                        prefillInterestType = route.prefillInterestType,
                        prefillFrequency = route.prefillFrequency,
                        prefillCategory = route.prefillCategory,
                        prefillNotes = route.prefillNotes,
                        existingPlans = allPlansWithDetails,
                        overallMonthlyCapCents = prefs.monthlyBudgetCapCents,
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

                composable<AffordabilitySimulatorRoute> {
                    val simVm: AffordabilitySimulatorViewModel = viewModel(
                        factory = AffordabilitySimulatorViewModel.factory(
                            container.repository,
                            container.preferencesRepository
                        )
                    )
                    val simState by simVm.uiState.collectAsStateWithLifecycle()
                    AffordabilitySimulatorScreen(
                        state = simState,
                        onBack = { navController.popBackStack() },
                        onPriceChange = simVm::updatePrice,
                        onSelectCard = simVm::selectCard,
                        onSelectTenure = simVm::selectTenure,
                        onAprChange = simVm::updateApr,
                        onFeeChange = simVm::updateFee,
                        onIncludeFeeInInstallmentsChange = simVm::setIncludeFeeInInstallments,
                        onSelectInterestType = simVm::selectInterestType,
                        onSelectFrequency = simVm::selectFrequency,
                        onReset = simVm::reset,
                        onAddCardFirst = { navController.navigate(AddEditCardRoute()) },
                        onCreatePlanFromSimulation = { cardId, priceCents, tenureMonths, aprText, feeCents, includeFee, interestType, frequency ->
                            navController.navigate(
                                AddEditPlanRoute(
                                    cardId = cardId,
                                    prefillAmountCents = priceCents,
                                    prefillTenureMonths = tenureMonths,
                                    prefillInterestRateText = aprText,
                                    prefillProcessingFeeCents = feeCents,
                                    prefillIncludeFeeInInstallments = includeFee,
                                    prefillInterestType = interestType.name,
                                    prefillFrequency = frequency.name
                                )
                            )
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
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_message_confirmed))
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
                                    prefillTitle = msg.extractedMerchant
                                        ?: resources.getString(R.string.label_new_installment_plan_fallback),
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
                                snackbarHostState.showSnackbar(
                                    resources.getString(
                                        R.string.snackbar_parsed_as,
                                        resources.getString(res.type.labelRes()),
                                        resources.getString(res.reviewStatus.labelRes())
                                    )
                                )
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
                                snackbarHostState.showSnackbar(
                                    resources.getString(R.string.snackbar_custom_rule_saved, template.bank)
                                )
                                navController.popBackStack()
                            }
                        },
                        isLoading = allMessages == null
                    )
                }

                composable<ParserTemplatesRoute> {
                    val templates by container.repository.parserTemplatesFlow.collectAsStateWithLifecycle(emptyList())
                    val cards by container.repository.cardsFlow.collectAsStateWithLifecycle(emptyList())
                    val plansWithDetails by container.repository.plansWithDetailsFlow.collectAsStateWithLifecycle(emptyList())
                    ParserTemplateManagerScreen(
                        templates = templates,
                        cards = cards,
                        plansWithDetails = plansWithDetails,
                        defaultCurrency = prefs.defaultCurrency,
                        onBack = { navController.popBackStack() },
                        onSaveTemplate = { template ->
                            scope.launch {
                                container.repository.upsertCustomTemplate(template)
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_parser_rule_saved))
                            }
                        },
                        onDeleteTemplate = { templateId ->
                            scope.launch {
                                container.repository.deleteCustomTemplate(templateId)
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_parser_rule_deleted))
                            }
                        }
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
                        onUpdateQuietHoursRange = { startHour, endHour ->
                            scope.launch { container.preferencesRepository.setQuietHoursRange(startHour, endHour) }
                        },
                        onSendTestReminder = {
                            NotificationHelper.postNotification(
                                context = context,
                                channelId = NotificationHelper.CHANNEL_REMINDERS,
                                notificationId = 9999,
                                title = resources.getString(R.string.notification_test_title),
                                body = resources.getString(R.string.notification_test_body, prefs.reminderDaysBefore)
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_test_reminder_sent))
                            }
                        },
                        onToggleBiometricLock = { enabled ->
                            scope.launch { container.preferencesRepository.setBiometricLockEnabled(enabled) }
                        },
                        onToggleFlagSecure = { enabled ->
                            scope.launch { container.preferencesRepository.setFlagSecureEnabled(enabled) }
                        },
                        onOpenMessageDisclosure = { navController.navigate(MessageDisclosureRoute) },
                        onOpenParserTemplates = { navController.navigate(ParserTemplatesRoute) },
                        onUpdateThemeMode = { mode ->
                            scope.launch { container.preferencesRepository.setThemeMode(mode) }
                        },
                        onUpdateAppAccent = { argb ->
                            scope.launch { container.preferencesRepository.setAppAccentArgb(argb) }
                        },
                        onUpdateMonthlyBudgetCap = { capCents ->
                            scope.launch { container.preferencesRepository.setMonthlyBudgetCapCents(capCents) }
                        },
                        onUpdateCurrency = { code ->
                            scope.launch { container.preferencesRepository.setDefaultCurrency(code) }
                        },
                        onToggleDynamicColor = { enabled ->
                            scope.launch { container.preferencesRepository.setDynamicColorEnabled(enabled) }
                        },
                        onExportCsv = {
                            csvExportLauncher.launch(resources.getString(R.string.export_csv_plans_filename))
                        },
                        onExportIcs = {
                            icsExportLauncher.launch(resources.getString(R.string.export_ics_filename))
                        },
                        onExportPdf = {
                            pdfExportLauncher.launch(resources.getString(R.string.export_pdf_filename))
                        },
                        onBackupEncrypted = { passwordPromptMode = BackupPasswordMode.EXPORT },
                        onRestoreBackup = { backupRestoreLauncher.launch(arrayOf("*/*")) },
                        onPickAutoBackupFolder = { autoBackupTreeLauncher.launch(null) },
                        onToggleAutoBackup = { enabled ->
                            scope.launch {
                                container.preferencesRepository.setAutoBackupEnabled(enabled)
                                if (enabled) {
                                    AutoBackupWorker.scheduleWeekly(context)
                                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_auto_backup_enabled))
                                } else {
                                    AutoBackupWorker.cancelScheduled(context)
                                }
                            }
                        },
                        onRunAutoBackupNow = {
                            scope.launch {
                                val res = AutoBackupWorker.performBackup(context, container)
                                res.onSuccess { name ->
                                    snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_auto_backup_done, name))
                                }.onFailure { err ->
                                    snackbarHostState.showSnackbar(
                                        resources.getString(R.string.snackbar_auto_backup_failed, err.message.orEmpty())
                                    )
                                }
                            }
                        },
                        onReplayOnboarding = {
                            navController.navigate(OnboardingRoute)
                        },
                        onClearAllData = {
                            scope.launch {
                                container.repository.clearAllUserData()
                                snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_all_data_cleared))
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
        val isSettingPassword = activePasswordMode == BackupPasswordMode.EXPORT ||
            activePasswordMode == BackupPasswordMode.AUTO_BACKUP_SETUP
        val passwordsMismatch = isSettingPassword &&
            confirmPasswordInput.isNotEmpty() &&
            passwordInput != confirmPasswordInput
        val isPasswordValid = if (isSettingPassword) {
            passwordInput.length >= 6 && passwordInput == confirmPasswordInput
        } else {
            passwordInput.length >= 4
        }

        AlertDialog(
            onDismissRequest = {
                passwordPromptMode = null
                pendingRestoreUri = null
                pendingAutoBackupTreeUri = null
            },
            title = {
                Text(
                    stringResource(
                        when (activePasswordMode) {
                            BackupPasswordMode.EXPORT -> R.string.backup_dialog_set_password
                            BackupPasswordMode.AUTO_BACKUP_SETUP -> R.string.backup_dialog_auto_setup_title
                            BackupPasswordMode.RESTORE -> R.string.backup_dialog_enter_password
                        }
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            when (activePasswordMode) {
                                BackupPasswordMode.EXPORT -> R.string.backup_dialog_export_desc
                                BackupPasswordMode.AUTO_BACKUP_SETUP -> R.string.backup_dialog_auto_setup_desc
                                BackupPasswordMode.RESTORE -> R.string.backup_dialog_restore_desc
                            }
                        )
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = {
                            Text(
                                stringResource(
                                    if (isSettingPassword) {
                                        R.string.backup_password_min_label
                                    } else {
                                        R.string.backup_password_label
                                    }
                                )
                            )
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isSettingPassword) {
                        OutlinedTextField(
                            value = confirmPasswordInput,
                            onValueChange = { confirmPasswordInput = it },
                            label = { Text(stringResource(R.string.backup_confirm_password_label)) },
                            isError = passwordsMismatch,
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (passwordsMismatch) {
                            Text(
                                text = stringResource(R.string.backup_password_mismatch),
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
                        when (activePasswordMode) {
                            BackupPasswordMode.EXPORT -> {
                                pendingBackupPassword = pwd
                                backupExportLauncher.launch(resources.getString(R.string.export_backup_filename))
                            }
                            BackupPasswordMode.AUTO_BACKUP_SETUP -> {
                                val treeUri = pendingAutoBackupTreeUri
                                pendingAutoBackupTreeUri = null
                                if (treeUri != null) {
                                    scope.launch {
                                        container.passphraseProvider.saveAutoBackupPassword(pwd)
                                        val label = AutoBackupWorker.resolveFolderLabel(treeUri)
                                        container.preferencesRepository.setAutoBackupConfig(
                                            enabled = true,
                                            treeUri = treeUri.toString(),
                                            folderLabel = label
                                        )
                                        AutoBackupWorker.scheduleWeekly(context)
                                        val res = AutoBackupWorker.performBackup(context, container)
                                        res.onSuccess { name ->
                                            snackbarHostState.showSnackbar(
                                                resources.getString(R.string.snackbar_auto_backup_done, name)
                                            )
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                resources.getString(R.string.snackbar_auto_backup_failed, err.message.orEmpty())
                                            )
                                        }
                                    }
                                }
                            }
                            BackupPasswordMode.RESTORE -> {
                                val uri = pendingRestoreUri
                                pendingRestoreUri = null
                                if (uri != null) {
                                    scope.launch {
                                        runCatching {
                                            val bytes = withContext(Dispatchers.IO) {
                                                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                                    ?: error(resources.getString(R.string.backup_error_unreadable))
                                            }
                                            val json = withContext(Dispatchers.Default) {
                                                container.passphraseProvider.decryptBackup(bytes, pwd)
                                            }
                                            container.repository.importBackupJson(json)
                                            container.preferencesRepository.setOnboardingCompleted(true)
                                        }.onSuccess {
                                            snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_backup_restored))
                                            if (destination?.hasRoute<OnboardingRoute>() == true) {
                                                navController.navigate(DashboardRoute) {
                                                    popUpTo(OnboardingRoute) { inclusive = true }
                                                }
                                            }
                                        }.onFailure {
                                            snackbarHostState.showSnackbar(resources.getString(R.string.snackbar_backup_invalid))
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Text(
                        stringResource(
                            if (isSettingPassword) {
                                R.string.action_continue
                            } else {
                                R.string.action_restore
                            }
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        passwordPromptMode = null
                        pendingRestoreUri = null
                        pendingAutoBackupTreeUri = null
                    }
                ) {
                    Text(stringResource(R.string.action_cancel))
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
