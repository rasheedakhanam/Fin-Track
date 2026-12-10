package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.components.AccountEditorDialog
import com.example.ui.components.BillEditorDialog
import com.example.ui.components.BudgetEditorDialog
import com.example.ui.components.ContributeGoalDialog
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.ProfileAndAccountsSheet
import com.example.ui.components.SavingsGoalEditorDialog
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.FinTrackTheme
import com.example.ui.viewmodel.AuthState
import com.example.ui.viewmodel.FinTrackViewModel

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_TRANSACTIONS = "transactions"
const val ROUTE_PLANNING = "planning"
const val ROUTE_ANALYTICS = "analytics"

private data class NavDestinationItem(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val NAV_ITEMS =
  listOf(
    NavDestinationItem(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavDestinationItem(ROUTE_TRANSACTIONS, R.string.nav_transactions, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    NavDestinationItem(ROUTE_PLANNING, R.string.nav_planning, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDestinationItem(ROUTE_ANALYTICS, R.string.nav_analytics, Icons.Rounded.Analytics, Icons.Outlined.Analytics),
  )

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      FinTrackTheme {
        FinTrackRoot()
      }
    }
  }
}

@Composable
fun FinTrackRoot(viewModel: FinTrackViewModel = viewModel()) {
  val authState by viewModel.authState.collectAsStateWithLifecycle()
  val isAuthBusy by viewModel.isAuthBusy.collectAsStateWithLifecycle()
  val authError by viewModel.authError.collectAsStateWithLifecycle()
  val authNotice by viewModel.authNotice.collectAsStateWithLifecycle()

  when (val state = authState) {
    AuthState.Checking -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    AuthState.Unauthenticated -> {
      AuthScreen(
        isBusy = isAuthBusy,
        errorMessage = authError,
        noticeMessage = authNotice,
        onClearMessages = viewModel::clearAuthMessages,
        onLogin = viewModel::login,
        onRegister = viewModel::register,
        onResetPassword = viewModel::resetPassword,
        onTrySamplePortfolio = viewModel::signInSamplePortfolio,
      )
    }
    is AuthState.Authenticated -> {
      FinTrackAppShell(viewModel = viewModel)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinTrackAppShell(viewModel: FinTrackViewModel) {
  val uiData by viewModel.uiData.collectAsStateWithLifecycle()
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.toastEvents.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Modal States
  var showTransactionSheet by remember { mutableStateOf(false) }
  var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
  var initialTxType by remember { mutableStateOf(TransactionType.EXPENSE) }

  var showBudgetDialog by remember { mutableStateOf(false) }
  var editingBudget by remember { mutableStateOf<BudgetEntity?>(null) }

  var showGoalDialog by remember { mutableStateOf(false) }
  var editingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }
  var contributingGoal by remember { mutableStateOf<SavingsGoalEntity?>(null) }

  var showBillDialog by remember { mutableStateOf(false) }
  var editingBill by remember { mutableStateOf<BillEntity?>(null) }

  var showAccountDialog by remember { mutableStateOf(false) }
  var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }

  var showNotificationsSheet by remember { mutableStateOf(false) }
  var showProfileSheet by remember { mutableStateOf(false) }

  val pdfCreateLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
      if (uri != null) viewModel.exportPdfStatement(uri)
    }
  val csvCreateLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) viewModel.exportCsvTransactions(uri)
    }

  val navigateToRoute: (String) -> Unit = { route ->
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Row(modifier = Modifier.fillMaxSize()) {
      if (useNavRail) {
        NavigationRail(
          containerColor = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxHeight(),
        ) {
          Spacer(Modifier.padding(top = 12.dp))
          NAV_ITEMS.forEach { item ->
            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
            val label = stringResource(item.labelRes)
            NavigationRailItem(
              selected = selected,
              onClick = { navigateToRoute(item.route) },
              icon = {
                Icon(
                  imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                  contentDescription = label,
                )
              },
              label = { Text(label) },
              modifier = Modifier.testTag("nav_${item.route}"),
            )
          }
        }
      }

      Scaffold(
        modifier = Modifier.weight(1f).fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
          TopAppBar(
            colors =
              TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
              ),
            title = {
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  style = MaterialTheme.typography.titleLarge,
                )
                uiData.user?.let { u ->
                  Text(
                    text = "Welcome, ${u.fullName.substringBefore(" ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            },
            actions = {
              IconButton(
                onClick = { showNotificationsSheet = true },
                modifier = Modifier.testTag("notifications_button"),
              ) {
                BadgedBox(
                  badge = {
                    if (uiData.unreadNotificationCount > 0) {
                      Badge { Text(uiData.unreadNotificationCount.coerceAtMost(99).toString()) }
                    }
                  }
                ) {
                  Icon(
                    Icons.Rounded.Notifications,
                    contentDescription = stringResource(R.string.action_notifications),
                  )
                }
              }
              Spacer(Modifier.width(4.dp))
              IconButton(
                onClick = { showProfileSheet = true },
                modifier = Modifier.testTag("profile_button"),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      Icons.Rounded.Person,
                      contentDescription = stringResource(R.string.action_profile),
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
              Spacer(Modifier.width(8.dp))
            },
          )
        },
        floatingActionButton = {
          FloatingActionButton(
            onClick = {
              editingTransaction = null
              initialTxType = TransactionType.EXPENSE
              showTransactionSheet = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("fab_add_transaction"),
          ) {
            Icon(
              Icons.Rounded.Add,
              contentDescription = stringResource(R.string.action_add_transaction),
            )
          }
        },
        bottomBar = {
          if (!useNavRail) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              windowInsets = WindowInsets.navigationBars,
            ) {
              NAV_ITEMS.forEach { item ->
                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                val label = stringResource(item.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToRoute(item.route) },
                  icon = {
                    Icon(
                      imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                      contentDescription = label,
                    )
                  },
                  label = { Text(label) },
                  modifier = Modifier.testTag("nav_${item.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = ROUTE_DASHBOARD,
          modifier = Modifier.padding(innerPadding).fillMaxSize(),
        ) {
          composable(ROUTE_DASHBOARD) {
            DashboardScreen(
              data = uiData,
              onAddIncome = {
                editingTransaction = null
                initialTxType = TransactionType.INCOME
                showTransactionSheet = true
              },
              onAddExpense = {
                editingTransaction = null
                initialTxType = TransactionType.EXPENSE
                showTransactionSheet = true
              },
              onOpenAccounts = { showProfileSheet = true },
              onOpenReports = { navigateToRoute(ROUTE_ANALYTICS) },
              onViewAllTransactions = { navigateToRoute(ROUTE_TRANSACTIONS) },
              onViewPlanning = { navigateToRoute(ROUTE_PLANNING) },
              onEditTransaction = { tx ->
                editingTransaction = tx
                showTransactionSheet = true
              },
            )
          }
          composable(ROUTE_TRANSACTIONS) {
            TransactionsScreen(
              data = uiData,
              onEditTransaction = { tx ->
                editingTransaction = tx
                showTransactionSheet = true
              },
              onDeleteTransaction = viewModel::deleteTransaction,
            )
          }
          composable(ROUTE_PLANNING) {
            PlanningScreen(
              data = uiData,
              onAddBudget = {
                editingBudget = null
                showBudgetDialog = true
              },
              onEditBudget = { b ->
                editingBudget = b
                showBudgetDialog = true
              },
              onDeleteBudget = viewModel::deleteBudget,
              onAddGoal = {
                editingGoal = null
                showGoalDialog = true
              },
              onEditGoal = { g ->
                editingGoal = g
                showGoalDialog = true
              },
              onContributeGoal = { g -> contributingGoal = g },
              onDeleteGoal = viewModel::deleteGoal,
              onAddBill = {
                editingBill = null
                showBillDialog = true
              },
              onMarkBillPaid = viewModel::markBillPaid,
              onDeleteBill = viewModel::deleteBill,
            )
          }
          composable(ROUTE_ANALYTICS) {
            AnalyticsScreen(
              data = uiData,
              onPrevMonth = { viewModel.shiftSelectedMonth(-1) },
              onNextMonth = { viewModel.shiftSelectedMonth(1) },
              onExportPdf = {
                pdfCreateLauncher.launch("FinTrack_Statement_${uiData.selectedMonthKey}.pdf")
              },
              onExportCsv = {
                csvCreateLauncher.launch("FinTrack_Transactions_${uiData.selectedMonthKey}.csv")
              },
            )
          }
        }
      }
    }
  }

  // Sheets & Dialogs
  if (showTransactionSheet) {
    TransactionEditorSheet(
      existing = editingTransaction,
      initialType = initialTxType,
      categories = uiData.categories,
      accounts = uiData.accounts,
      currencyCode = uiData.user?.currencyCode ?: "USD",
      onDismiss = { showTransactionSheet = false },
      onAddCategory = viewModel::addCustomCategory,
      onSave = { accountId, category, type, amount, title, merchant, notes, source, ts ->
        viewModel.saveTransaction(
          existing = editingTransaction,
          accountId = accountId,
          category = category,
          type = type,
          amount = amount,
          title = title,
          merchant = merchant,
          notes = notes,
          incomeSource = source,
          timestampEpochMs = ts,
        )
        showTransactionSheet = false
      },
    )
  }

  if (showBudgetDialog) {
    BudgetEditorDialog(
      existing = editingBudget,
      expenseCategories = uiData.categories.filter { it.type == TransactionType.EXPENSE.name },
      onDismiss = { showBudgetDialog = false },
      onSave = { cat, limit, threshold ->
        viewModel.saveBudget(editingBudget, cat, limit, threshold)
        showBudgetDialog = false
      },
    )
  }

  if (showGoalDialog) {
    SavingsGoalEditorDialog(
      existing = editingGoal,
      onDismiss = { showGoalDialog = false },
      onSave = { title, target, saved, targetDate ->
        viewModel.saveSavingsGoal(editingGoal, title, target, saved, targetDate)
        showGoalDialog = false
      },
    )
  }

  contributingGoal?.let { goal ->
    ContributeGoalDialog(
      goal = goal,
      accounts = uiData.accounts,
      onDismiss = { contributingGoal = null },
      onContribute = { amount, accId ->
        viewModel.contributeToGoal(goal.id, amount, accId)
        contributingGoal = null
      },
    )
  }

  if (showBillDialog) {
    BillEditorDialog(
      existing = editingBill,
      categories = uiData.categories,
      accounts = uiData.accounts,
      onDismiss = { showBillDialog = false },
      onSave = { title, amt, due, cat, accId, rec ->
        viewModel.saveBill(editingBill, title, amt, due, cat, accId, rec)
        showBillDialog = false
      },
    )
  }

  if (showAccountDialog) {
    AccountEditorDialog(
      existing = editingAccount,
      onDismiss = { showAccountDialog = false },
      onSave = { name, type, balance, inst, last4 ->
        viewModel.saveAccount(editingAccount, name, type, balance, inst, last4)
        showAccountDialog = false
      },
    )
  }

  if (showNotificationsSheet) {
    NotificationsSheet(
      notifications = uiData.notifications,
      onDismiss = { showNotificationsSheet = false },
      onMarkRead = viewModel::markNotificationRead,
      onMarkAllRead = viewModel::markAllNotificationsRead,
      onDelete = viewModel::deleteNotification,
    )
  }

  if (showProfileSheet) {
    uiData.user?.let { user ->
      ProfileAndAccountsSheet(
        user = user,
        accounts = uiData.accounts,
        onDismiss = { showProfileSheet = false },
        onSaveProfile = viewModel::updateProfile,
        onChangePassword = viewModel::changePassword,
        onAddAccount = {
          editingAccount = null
          showAccountDialog = true
        },
        onEditAccount = { acc ->
          editingAccount = acc
          showAccountDialog = true
        },
        onDeleteAccount = viewModel::deleteAccount,
        onLogout = {
          showProfileSheet = false
          viewModel.logout()
        },
      )
    }
  }
}
