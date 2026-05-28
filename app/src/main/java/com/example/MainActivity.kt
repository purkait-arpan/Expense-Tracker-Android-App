package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.draw.alpha
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.data.model.Expense
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.ui.viewmodel.ParseResult
import java.text.SimpleDateFormat
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*

enum class AppScreen {
    Dashboard,
    DateWise
}

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val viewModel: ExpenseViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.Dashboard) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    if (currentScreen == AppScreen.Dashboard) "Expense Tracker" else "Date-wise Log",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    letterSpacing = 0.5.sp
                                )
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.testTag("app_bar")
                        )
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.testTag("bottom_nav"),
                            containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.Dashboard,
                                onClick = { currentScreen = AppScreen.Dashboard },
                                icon = { 
                                    Icon(
                                        imageVector = Icons.Default.Dashboard, 
                                        contentDescription = "Dashboard"
                                    ) 
                                },
                                label = { Text("Dashboard", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("nav_dashboard")
                            )
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.DateWise,
                                onClick = { currentScreen = AppScreen.DateWise },
                                icon = { 
                                    Icon(
                                        imageVector = Icons.Default.DateRange, 
                                        contentDescription = "Date-wise"
                                    ) 
                                },
                                label = { Text("Date-wise", fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("nav_date_wise")
                            )
                        }
                    }
                ) { innerPadding ->
                    when (currentScreen) {
                        AppScreen.Dashboard -> {
                            ExpenseTrackerDashboard(
                                viewModel = viewModel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                        AppScreen.DateWise -> {
                            DateWiseExpensesScreen(
                                viewModel = viewModel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Visual model for the category configuration
data class CategoryMetadata(
    val name: String,
    val color: Color,
    val icon: ImageVector,
    val emoji: String,
    val lightContainerColor: Color,
    val darkContainerColor: Color
)

// Primary category configuration matching the requested buttons list
val categoriesList = listOf(
    CategoryMetadata(
        name = "Food",
        color = Color(0xFFF97316), // Bright orange
        icon = Icons.Filled.Fastfood,
        emoji = "🍔",
        lightContainerColor = Color(0xFFFFECE0),
        darkContainerColor = Color(0xFF4A1E05)
    ),
    CategoryMetadata(
        name = "Transport",
        color = Color(0xFF0F766E), // Teal
        icon = Icons.Filled.DirectionsCar,
        emoji = "🚕",
        lightContainerColor = Color(0xFFE6F4F2),
        darkContainerColor = Color(0xFF042D2A)
    ),
    CategoryMetadata(
        name = "Shopping",
        color = Color(0xFFBE185D), // Deep rose/pink
        icon = Icons.Filled.ShoppingBag,
        emoji = "🛍️",
        lightContainerColor = Color(0xFFFCE7F3),
        darkContainerColor = Color(0xFF4C0519)
    ),
    CategoryMetadata(
        name = "Bills",
        color = Color(0xFF15803D), // Emerald green
        icon = Icons.Filled.ReceiptLong,
        emoji = "📜",
        lightContainerColor = Color(0xFFDCFCE7),
        darkContainerColor = Color(0xFF062F17)
    ),
    CategoryMetadata(
        name = "Entertainment",
        color = Color(0xFF6366F1), // Indigo
        icon = Icons.Filled.SportsEsports,
        emoji = "🎮",
        lightContainerColor = Color(0xFFEEF2FF),
        darkContainerColor = Color(0xFF1E1B4B)
    ),
    CategoryMetadata(
        name = "Others",
        color = Color(0xFF4B5563), // Slate gray
        icon = Icons.Filled.Category,
        emoji = "➕",
        lightContainerColor = Color(0xFFF3F4F6),
        darkContainerColor = Color(0xFF1F2937)
    )
)

fun getCategoryMetadata(name: String): CategoryMetadata {
    return categoriesList.firstOrNull { it.name.equals(name, ignoreCase = true) }
        ?: CategoryMetadata(
            name = "Others",
            color = Color(0xFF4B5563),
            icon = Icons.Filled.Category,
            emoji = "➕",
            lightContainerColor = Color(0xFFF3F4F6),
            darkContainerColor = Color(0xFF1F2937)
        )
}

fun getActiveCategories(
    categoryTotals: Map<String, Double>,
    totalExpense: Double
): List<Triple<CategoryMetadata, Double, Double>> {
    val results = mutableListOf<Triple<CategoryMetadata, Double, Double>>()
    for (cat in categoriesList) {
        val amount = categoryTotals[cat.name] ?: 0.0
        val percentage = if (totalExpense > 0.0) (amount / totalExpense) * 100.0 else 0.0
        results.add(Triple(cat, amount, percentage))
    }
    // Simple manual sort to completely avoid nested inline list-sort classes/comparators
    val size = results.size
    for (i in 0 until size) {
        for (j in i + 1 until size) {
            if (results[j].second > results[i].second) {
                val temp = results[i]
                results[i] = results[j]
                results[j] = temp
            }
        }
    }
    return results
}

@Composable
fun ExpenseTrackerDashboard(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val expenses by viewModel.currentMonthExpenses.collectAsState()
    val totalExpense by viewModel.monthlyTotal.collectAsState()
    val budgetLimit by viewModel.monthlyBudget.collectAsState()
    val categoryTotals by viewModel.categoryTotals.collectAsState()
    val selectedMonthYear by viewModel.selectedMonthYear.collectAsState()

    var activeQuickLogCategory by remember { mutableStateOf<CategoryMetadata?>(null) }
    var editBudgetOpen by remember { mutableStateOf(false) }

    // Status overlay for the text auto-categorizer results
    var smartParseResult by remember { mutableStateOf<ParseResult?>(null) }

    DisposableEffect(selectedMonthYear) {
        onDispose {
            smartParseResult = null
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. MONTH PICKER & TOTAL CARD
        item {
            MonthAndTotalHeaderCard(
                selectedMonthYear = selectedMonthYear,
                totalExpense = totalExpense,
                budgetLimit = budgetLimit,
                onPreviousMonth = { viewModel.previousMonth() },
                onNextMonth = { viewModel.nextMonth() },
                onEditBudget = { editBudgetOpen = true }
            )
        }

        // 2. STUNNING VISUAL CHARTS
        item {
            VisualExpenseChartsCard(
                totalExpense = totalExpense,
                categoryTotals = categoryTotals
            )
        }

        // 3. RAPID 5-SECOND EXPENSE GRID LOGGER
        item {
            RapidGridLoggerSection(
                onCategorySelected = { activeQuickLogCategory = it }
            )
        }

        // 4. SMART AUTO-CATEGORIZATION FROM TEXT SHORTCUT
        item {
            SmartTextParserBar(
                onTextSubmitted = { text ->
                    val result = viewModel.parseAndAddExpenseLocally(text)
                    smartParseResult = result
                    if (result is ParseResult.Success) {
                        Toast.makeText(
                            context,
                            "Parsed! Added ₹${String.format("%.2f", result.amount)} to ${result.category}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }

        // SMART PARSE STATUS BANNER
        item {
            AnimatedVisibility(
                visible = smartParseResult != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                smartParseResult?.let { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = when (result) {
                                is ParseResult.Success -> MaterialTheme.colorScheme.secondaryContainer
                                is ParseResult.Failure -> MaterialTheme.colorScheme.errorContainer
                            }
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (result) {
                                        is ParseResult.Success -> Icons.Default.CheckCircle
                                        is ParseResult.Failure -> Icons.Default.Error
                                    },
                                    contentDescription = null,
                                    tint = when (result) {
                                        is ParseResult.Success -> getCategoryMetadata(result.category).color
                                        is ParseResult.Failure -> MaterialTheme.colorScheme.error
                                    }
                                )
                                Column {
                                    Text(
                                        text = when (result) {
                                            is ParseResult.Success -> "Auto-Categorize Success!"
                                            is ParseResult.Failure -> "Auto-Categorization Failed"
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = when (result) {
                                            is ParseResult.Success -> MaterialTheme.colorScheme.onSecondaryContainer
                                            is ParseResult.Failure -> MaterialTheme.colorScheme.onErrorContainer
                                        }
                                    )
                                    Text(
                                        text = when (result) {
                                            is ParseResult.Success -> "${getCategoryMetadata(result.category).emoji} Saved ₹${String.format("%.2f", result.amount)} under ${result.category} (${result.note})"
                                            is ParseResult.Failure -> result.message
                                        },
                                        fontSize = 12.sp,
                                        color = when (result) {
                                            is ParseResult.Success -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                            is ParseResult.Failure -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = { smartParseResult = null }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. DATE-WISE PAST EXPENSES DASHBOARD / LIST
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Recent Log".uppercase(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${expenses.size} entries",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (expenses.isEmpty()) {
            item {
                EmptyStateView()
            }
        } else {
            // Group expenses by standard date format string (e.g. "Today", "Yesterday", "May 28, 2026")
            val groupedExpenses = groupTransactionsByDay(expenses)
            
            groupedExpenses.forEach { (dateHeader, dayExpenses) ->
                item {
                    Text(
                        text = dateHeader.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 4.dp)
                    )
                }
                items(dayExpenses, key = { it.id }) { expense ->
                    ExpenseRowCard(
                        expense = expense,
                        onDelete = { viewModel.deleteExpense(expense) }
                    )
                }
            }
        }
    }

    // A SIMPLE POPUP FIELD DIALOG FOR RAPID INPUT & CATEGORY FLOW
    if (activeQuickLogCategory != null) {
        QuickLogExpenseDialog(
            categoryMetadata = activeQuickLogCategory!!,
            onDismiss = { activeQuickLogCategory = null },
            onSave = { amount, note ->
                viewModel.addExpense(amount, activeQuickLogCategory!!.name, note)
                activeQuickLogCategory = null
                Toast.makeText(context, "Logged!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // POPUP DIALOG TO UPDATE BUDGET
    if (editBudgetOpen) {
        EditBudgetDialog(
            currentBudget = budgetLimit,
            onDismiss = { editBudgetOpen = false },
            onSave = { amount ->
                viewModel.setBudget(amount)
                editBudgetOpen = false
            }
        )
    }
}

@Composable
fun MonthAndTotalHeaderCard(
    selectedMonthYear: YearMonth,
    totalExpense: Double,
    budgetLimit: Double,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditBudget: () -> Unit
) {
    val displayMonth = selectedMonthYear.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    val isDark = isSystemInDarkTheme()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("month_total_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sleek Header Top Row (Title Summary Label + Large Total + Avatar circle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${displayMonth.uppercase()} TOTAL",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "₹${String.format("%,.2f", totalExpense)}",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("total_expense_text")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(modifier = Modifier.fillMaxWidth().alpha(0.3f))
            Spacer(modifier = Modifier.height(16.dp))

            // Sub-row month switcher and budget action button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.size(36.dp).testTag("prev_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = displayMonth.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("month_label")
                    )

                    IconButton(
                        onClick = onNextMonth,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.size(36.dp).testTag("next_month_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Month",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Add or adjust budget limits
                OutlinedButton(
                    onClick = onEditBudget,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Budget",
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Set Limit",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Progress Indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget: ₹${String.format("%.0f", budgetLimit)}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )

                val usedPercent = if (budgetLimit > 0) (totalExpense / budgetLimit) * 100 else 0.0
                Text(
                    text = "${String.format("%.1f", usedPercent)}% Used",
                    fontSize = 12.sp,
                    color = when {
                        usedPercent <= 70.0 -> Color(0xFF2E7D32)
                        usedPercent <= 100.0 -> Color(0xFFF57C00)
                        else -> Color(0xFFD32F2F)
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clean custom line indicators
            val progressFraction = if (budgetLimit > 0) (totalExpense / budgetLimit).toFloat().coerceIn(0f, 1f) else 0f
            val gaugeColor = when {
                progressFraction <= 0.7f -> Color(0xFF10B981) // Emerald Green
                progressFraction <= 1.0f -> Color(0xFFF59E0B) // Amber Orange
                else -> Color(0xFFEF4444) // Bright Red
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .testTag("budget_progress_bar"),
                color = gaugeColor,
                trackColor = if (isDark) Color(0xFF374151) else Color(0xFFE5E7EB)
            )

            if (totalExpense > budgetLimit && budgetLimit > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Over Budget",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Exceeded budget limit by ₹${String.format("%.2f", totalExpense - budgetLimit)}!",
                        color = Color(0xFFEF4444),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun VisualExpenseChartsCard(
    totalExpense: Double,
    categoryTotals: Map<String, Double>
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("visual_charts_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                "Category Insights",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // DONUT CHART CANVAS (Center-Left)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().testTag("donut_chart_canvas")) {
                        val strokeWidth = 24f
                        if (totalExpense == 0.0) {
                            // If zero expenses, draw a solid placeholder circle representing null status
                            drawArc(
                                color = Color(0xFFD1D5DB).copy(alpha = 0.5f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = strokeWidth)
                            )
                        } else {
                            var startAngle = -90f
                            categoriesList.forEach { catMeta ->
                                val catSpent = categoryTotals[catMeta.name] ?: 0.0
                                if (catSpent > 0) {
                                    val sweep = ((catSpent / totalExpense) * 360f).toFloat()
                                    drawArc(
                                        color = catMeta.color,
                                        startAngle = startAngle,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (totalExpense > 0) "Expenses" else "No Data",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (totalExpense > 0) {
                            Text(
                                text = "${categoryTotals.filter { it.value > 0 }.size} Cat",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // LEGEND GRID STATS (Right)
                Column(
                    modifier = Modifier.weight(1.5f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeCategories = getActiveCategories(categoryTotals, totalExpense)

                    activeCategories.take(3).forEach { (cat, amount, pct) ->
                        if (amount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(cat.color)
                                    )
                                    Text(
                                        text = cat.name,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${String.format("%.0f", pct)}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    color = cat.color,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }

                    if (totalExpense == 0.0) {
                        Text(
                            text = "Log an expense below to populate the live chart analytics.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else if (activeCategories.count { it.second > 0 } > 3) {
                        val otherSpentSum = activeCategories.drop(3).sumOf { it.second }
                        val otherPct = (otherSpentSum / totalExpense) * 100
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.Gray)
                                )
                                Text(
                                    text = "Other Categories",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${String.format("%.0f", otherPct)}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
            }

            // Segment progress lists below
            if (totalExpense > 0) {
                Spacer(modifier = Modifier.height(20.dp))
                HorizontalDivider(modifier = Modifier.fillMaxWidth().alpha(0.5f))
                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categoriesList.forEach { cat ->
                        val amount = categoryTotals[cat.name] ?: 0.0
                        if (amount > 0) {
                            val ratio = (amount / totalExpense).toFloat()
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(cat.emoji, fontSize = 14.sp)
                                        Text(
                                            cat.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "₹${String.format("%.2f", amount)}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = cat.color,
                                    trackColor = cat.color.copy(alpha = 0.15f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RapidGridLoggerSection(
    onCategorySelected: (CategoryMetadata) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Quick Add",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Fast tap category log",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "STEP 1: CHOOSE CATEGORY",
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // GRID GENERATOR (3 columns, 2 rows) matching HTML template
        val isDark = isSystemInDarkTheme()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (i in categoriesList.indices step 3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (j in 0 until 3) {
                        val index = i + j
                        if (index < categoriesList.size) {
                            val item = categoriesList[index]
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(86.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { onCategorySelected(item) }
                                    .testTag("category_btn_${item.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = item.emoji,
                                        fontSize = 28.sp,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                    Text(
                                        text = if (item.name == "Entertainment") "Fun" else item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmartTextParserBar(
    onTextSubmitted: (String) -> Unit
) {
    var rawInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("smart_parser_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                "Smart Offline Quick Log",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                "Type a description and value, it filters them automatically. E.g.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "\"Burger ₹150\" (Food) • \"₹350 phone recharge\" (Bills)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                placeholder = { Text("Describe spent item here (e.g. Burger ₹150)...", fontSize = 13.sp) },
                shape = RoundedCornerShape(12.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = 14.sp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Done,
                    keyboardType = KeyboardType.Text
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (rawInput.isNotBlank()) {
                            onTextSubmitted(rawInput)
                            rawInput = ""
                        }
                        focusManager.clearFocus()
                    }
                ),
                trailingIcon = {
                    IconButton(
                        onClick = {
                            if (rawInput.isNotBlank()) {
                                onTextSubmitted(rawInput)
                                rawInput = ""
                            }
                            focusManager.clearFocus()
                        },
                        enabled = rawInput.isNotBlank(),
                        modifier = Modifier.testTag("smart_parse_submit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Log Expense",
                            tint = if (rawInput.isNotBlank()) MaterialTheme.colorScheme.primary else Color.Gray
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_parse_input_field")
            )
        }
    }
}

@Composable
fun EmptyStateView() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No expenses logged this month",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap a category card or type in the smart bar above to log items in under 5 seconds!",
                textAlign = TextAlign.Center,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 260.dp)
            )
        }
    }
}

@Composable
fun ExpenseRowCard(
    expense: Expense,
    onDelete: () -> Unit
) {
    val meta = getCategoryMetadata(expense.category)
    val formattedTime = remember(expense.timestamp) {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        sdf.format(Date(expense.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Category circular graphic icon
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(meta.color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(meta.emoji, fontSize = 20.sp)
                }

                // Title + metadata
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (expense.note.isNotBlank()) expense.note else expense.category,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = expense.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = meta.color
                        )
                        Text(
                            text = "•",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Text(
                            text = formattedTime,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Amount + Delete actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "-₹${String.format("%.2f", expense.amount)}",
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("expense_amount_${expense.id}")
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_expense_btn_${expense.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// COZY FORM TO CAPTURE VALUES EXTREMELY EXPEDIENTLY Under 5s
@Composable
fun QuickLogExpenseDialog(
    categoryMetadata: CategoryMetadata,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    var amountValue by remember { mutableStateOf("") }
    var noteValue by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    // Start of the screen auto-focus mechanics
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("quick_log_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with category colors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(categoryMetadata.color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(categoryMetadata.emoji, fontSize = 20.sp)
                    }

                    Text(
                        text = "Add ${categoryMetadata.name}",
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // GIANT INSTANT INPUT DISP
                OutlinedTextField(
                    value = amountValue,
                    onValueChange = { input ->
                        // Accept only decimal values
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            amountValue = input
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("dialog_amount_field"),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        color = categoryMetadata.color
                    ),
                    placeholder = {
                        Text(
                            "0.00",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    prefix = { Text("₹", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = categoryMetadata.color) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Short Preset Shortcuts for speeds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(50.0, 100.0, 200.0, 500.0)
                    presets.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable {
                                    val current = amountValue.toDoubleOrNull() ?: 0.0
                                    val sum = current + preset
                                    amountValue = if (sum % 1.0 == 0.0) sum.toInt().toString() else String.format(Locale.US, "%.2f", sum)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "+₹${preset.toInt()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Note descriptions
                OutlinedTextField(
                    value = noteValue,
                    onValueChange = { noteValue = it },
                    placeholder = { Text("What did you buy? (Optional)") },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Done,
                        keyboardType = KeyboardType.Text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_note_field")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Confirmation flow
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel")
                    }

                    val amountDouble = amountValue.toDoubleOrNull() ?: 0.0
                    Button(
                        onClick = { onSave(amountDouble, noteValue) },
                        enabled = amountDouble > 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dialog_save_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = categoryMetadata.color,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditBudgetDialog(
    currentBudget: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var budgetValue by remember { mutableStateOf(currentBudget.toInt().toString()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("edit_budget_dialog"),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Update Monthly Budget",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = budgetValue,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.all { it.isDigit() }) {
                            budgetValue = input
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("budget_amount_field"),
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    ),
                    prefix = { Text("₹", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel")
                    }

                    val parsedBudget = budgetValue.toDoubleOrNull() ?: 0.0
                    Button(
                        onClick = { onSave(parsedBudget) },
                        enabled = parsedBudget >= 0,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("budget_save_btn"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Update", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Helpers to group transactions elegant date headings
fun groupTransactionsByDay(expenses: List<Expense>): Map<String, List<Expense>> {
    val grouped = linkedMapOf<String, MutableList<Expense>>()
    
    val todayDate = getFormattedDayString(System.currentTimeMillis())
    
    val calendar = Calendar.getInstance()
    calendar.add(Calendar.DAY_OF_YEAR, -1)
    val yesterdayDate = getFormattedDayString(calendar.timeInMillis)

    expenses.forEach { expense ->
        val itemDate = getFormattedDayString(expense.timestamp)
        val dateHeader = when (itemDate) {
            todayDate -> "Today"
            yesterdayDate -> "Yesterday"
            else -> itemDate
        }
        
        if (grouped.containsKey(dateHeader)) {
            grouped[dateHeader]?.add(expense)
        } else {
            grouped[dateHeader] = mutableListOf(expense)
        }
    }
    
    return grouped
}

private fun getFormattedDayString(timestamp: Long): String {
    val sdf = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

@Composable
fun DateWiseExpensesScreen(
    viewModel: ExpenseViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val expenses by viewModel.currentMonthExpenses.collectAsState()
    val selectedMonthYear by viewModel.selectedMonthYear.collectAsState()

    var selectedDayNum by remember { mutableStateOf(Calendar.getInstance().get(Calendar.DAY_OF_MONTH)) }
    var activeQuickLogCategory by remember { mutableStateOf<CategoryMetadata?>(null) }

    // Clamp selected Day if the month changes so it doesn't exceed month's days
    val daysInMonth = remember(selectedMonthYear) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedMonthYear.year)
            set(Calendar.MONTH, selectedMonthYear.monthValue - 1)
        }
        cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    LaunchedEffect(selectedMonthYear) {
        if (selectedDayNum > daysInMonth) {
            selectedDayNum = daysInMonth
        }
    }

    // Filter expenses for just the selected day of this selected Month/Year
    val dayExpenses = remember(expenses, selectedDayNum) {
        expenses.filter { expense ->
            val cal = Calendar.getInstance().apply { timeInMillis = expense.timestamp }
            cal.get(Calendar.DAY_OF_MONTH) == selectedDayNum
        }
    }

    val dayTotal = remember(dayExpenses) {
        dayExpenses.sumOf { it.amount }
    }

    // Format full selected date label
    val displayDateLabel = remember(selectedMonthYear, selectedDayNum) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, selectedMonthYear.year)
            set(Calendar.MONTH, selectedMonthYear.monthValue - 1)
            set(Calendar.DAY_OF_MONTH, selectedDayNum)
        }
        val sdf = SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault())
        sdf.format(cal.time)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Month Changer & Row of Days Timeline
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("date_picker_header_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Month Switcher Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { viewModel.previousMonth() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.size(36.dp).testTag("prev_month_btn_dw")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Month",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        val displayMonth = selectedMonthYear.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                        Text(
                            text = displayMonth.uppercase(),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("month_label_dw")
                        )

                        IconButton(
                            onClick = { viewModel.nextMonth() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.size(36.dp).testTag("next_month_btn_dw")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Month",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Horizontal Days Timeline Scrollable List
                    val lazyListState = rememberLazyListState()
                    LaunchedEffect(selectedDayNum) {
                        lazyListState.animateScrollToItem((selectedDayNum - 3).coerceAtLeast(0))
                    }

                    LazyRow(
                        state = lazyListState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items((1..daysInMonth).toList()) { d ->
                            val isSelected = d == selectedDayNum
                            val dayOfWeek = getDayOfWeekAbbreviation(selectedMonthYear.year, selectedMonthYear.monthValue, d)
                            
                            Card(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(76.dp)
                                    .clickable { selectedDayNum = d }
                                    .testTag("day_card_$d"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    }
                                ),
                                border = if (isSelected) {
                                    androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                } else null
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = dayOfWeek.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = d.toString(),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Day Spend Summary Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_summary_card"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayDateLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Total Spent: ₹${String.format("%,.2f", dayTotal)}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3. Section Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EXPENSES ON THIS DAY",
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.2.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${dayExpenses.size} items",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (dayExpenses.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("day_empty_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventNote,
                            contentDescription = "No Expenses",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No expenses recorded on this date",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Use the quick logger below to add one!",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(dayExpenses, key = { it.id }) { expense ->
                ExpenseRowCard(
                    expense = expense,
                    onDelete = { viewModel.deleteExpense(expense) }
                )
            }
        }

        // 4. Integrated Quick Grid Logger inside Day View
        item {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(modifier = Modifier.fillMaxWidth().alpha(0.3f))
            Spacer(modifier = Modifier.height(8.dp))
            RapidGridLoggerSection(
                onCategorySelected = { activeQuickLogCategory = it }
            )
        }
    }

    if (activeQuickLogCategory != null) {
        QuickLogExpenseDialog(
            categoryMetadata = activeQuickLogCategory!!,
            onDismiss = { activeQuickLogCategory = null },
            onSave = { amount, note ->
                val customTimestamp = getTimestampForSelectedDay(selectedMonthYear, selectedDayNum)
                viewModel.addExpense(amount, activeQuickLogCategory!!.name, note, customTimestamp)
                activeQuickLogCategory = null
                Toast.makeText(context, "Logged on selected date!", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

fun getTimestampForSelectedDay(selectedMonthYear: java.time.YearMonth, dayNum: Int): Long {
    val currentCal = Calendar.getInstance()
    return Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, selectedMonthYear.year)
        set(Calendar.MONTH, selectedMonthYear.monthValue - 1)
        set(Calendar.DAY_OF_MONTH, dayNum)
        set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
        set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
        set(Calendar.SECOND, currentCal.get(Calendar.SECOND))
    }.timeInMillis
}

fun getDayOfWeekAbbreviation(year: Int, monthValue: Int, day: Int): String {
    val cal = Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, monthValue - 1)
        set(Calendar.DAY_OF_MONTH, day)
    }
    val sdf = SimpleDateFormat("EEE", Locale.getDefault())
    return sdf.format(cal.time)
}
