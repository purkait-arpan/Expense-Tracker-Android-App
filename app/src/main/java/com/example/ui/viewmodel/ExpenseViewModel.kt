package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ExpenseDatabase
import com.example.data.model.Expense
import com.example.data.repository.ExpenseRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.util.Calendar
import java.util.regex.Pattern

class ExpenseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: ExpenseRepository

    val selectedMonthYear = MutableStateFlow<YearMonth>(YearMonth.now())
    val monthlyBudget = MutableStateFlow<Double>(15000.0)

    // Full database expense list
    private val _dbExpenses = MutableStateFlow<List<Expense>>(emptyList())
    val dbExpenses: StateFlow<List<Expense>> = _dbExpenses.asStateFlow()

    init {
        val database = ExpenseDatabase.getDatabase(application)
        repository = ExpenseRepository(database.expenseDao())

        // Reactively watch for expense updates
        viewModelScope.launch {
            repository.allExpenses.collect {
                _dbExpenses.value = it
            }
        }
    }

    // Dynamic filtering for current selected month's expenses
    val currentMonthExpenses: StateFlow<List<Expense>> = combine(_dbExpenses, selectedMonthYear) { expenses, monthYear ->
        expenses.filter { expense ->
            val cal = Calendar.getInstance().apply { timeInMillis = expense.timestamp }
            val expYear = cal.get(Calendar.YEAR)
            // Calendar.MONTH is 0-indexed, so 0 is Jan, 4 is May, etc.
            val expMonth = cal.get(Calendar.MONTH) + 1
            expYear == monthYear.year && expMonth == monthYear.monthValue
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Month's total expense
    val monthlyTotal: StateFlow<Double> = currentMonthExpenses.map { expenses ->
        expenses.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Aggregate category values for the month
    val categoryTotals: StateFlow<Map<String, Double>> = currentMonthExpenses.map { expenses ->
        val totals = mutableMapOf(
            "Food" to 0.0,
            "Transport" to 0.0,
            "Shopping" to 0.0,
            "Bills" to 0.0,
            "Entertainment" to 0.0,
            "Others" to 0.0
        )
        expenses.forEach { expense ->
            val cat = expense.category
            if (totals.containsKey(cat)) {
                totals[cat] = totals.getOrDefault(cat, 0.0) + expense.amount
            } else {
                totals["Others"] = totals.getOrDefault("Others", 0.0) + expense.amount
            }
        }
        totals
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Let user navigate months
    fun nextMonth() {
        selectedMonthYear.update { it.plusMonths(1) }
    }

    fun previousMonth() {
        selectedMonthYear.update { it.minusMonths(1) }
    }

    fun setBudget(amount: Double) {
        monthlyBudget.value = amount
    }

    fun addExpense(amount: Double, category: String, note: String = "", timestamp: Long? = null) {
        val finalTimestamp = timestamp ?: run {
            val now = YearMonth.now()
            val selected = selectedMonthYear.value
            if (selected == now) {
                System.currentTimeMillis()
            } else {
                val currentCal = Calendar.getInstance()
                Calendar.getInstance().apply {
                    clear()
                    set(Calendar.YEAR, selected.year)
                    set(Calendar.MONTH, selected.monthValue - 1)
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    val currentDay = currentCal.get(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, currentDay.coerceAtMost(maxDay))
                    set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
                    set(Calendar.SECOND, currentCal.get(Calendar.SECOND))
                }.timeInMillis
            }
        }
        viewModelScope.launch {
            repository.insertExpense(
                Expense(
                    amount = amount,
                    category = category,
                    note = note,
                    timestamp = finalTimestamp
                )
            )
        }
    }

    fun updateExpense(expense: Expense) {
        viewModelScope.launch {
            repository.updateExpense(expense)
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun deleteExpenseById(id: Int) {
        viewModelScope.launch {
            repository.deleteExpenseById(id)
        }
    }

    /**
     * Parse text inputs locally using an efficient regex-based and keyword heuristic model.
     * This ensures 100% offline support, high speed, and immediate feedback (under 1ms).
     *
     * Example inputs:
     * - "Spent 15 on burger" -> Amount: 15.0, Category: Food, Note: burger
     * - "₹55 for electricity bill" -> Amount: 55.0, Category: Bills, Note: electricity bill
     * - "uber ride ₹122.50" -> Amount: 122.50, Category: Transport, Note: uber ride
     */
    fun parseAndAddExpenseLocally(text: String): ParseResult {
        if (text.isBlank()) {
            return ParseResult.Failure("Empty expense description")
        }

        // Try to find a decimal or integer number representing the amount
        // Matching formats like ₹15, rs. 15.50, 1500 rupees, -$20, 20$, etc.
        val numberPattern = Pattern.compile("(?:[₹$]|rs\\.?|rupees)?\\s*([0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:[₹$]|rs\\.?|rupees)?", Pattern.CASE_INSENSITIVE)
        val matcher = numberPattern.matcher(text)
        
        var amount: Double? = null
        var amountString: String? = null
        
        // Find the amount in the string
        while (matcher.find()) {
            val matchedGroup = matcher.group(1)
            if (matchedGroup != null) {
                val parsed = matchedGroup.toDoubleOrNull()
                if (parsed != null && parsed > 0) {
                    amount = parsed
                    amountString = matcher.group(0) // Full match including optional symbol/prefix
                    break
                }
            }
        }

        if (amount == null) {
            return ParseResult.Failure("Could not find a valid expense amount. Specify a number (e.g., '15' or '₹24.50').")
        }

        // Clean note by removing the parsed amount string
        var note = text.replace(amountString ?: "", "").trim()
        // Strip out prepositions and verbs typically found in logging sentences
        note = note.replace(Regex("(?i)\\b(spent|on|for|bought|paid|dollar|dollars|rupee|rupees|rs|cash|card|of)\\b"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        if (note.isEmpty()) {
            note = "Quick spent"
        }

        // Keyword categorizer
        val normalizedText = text.lowercase()
        val category = when {
            normalizedText.containsAny("food", "lunch", "dinner", "breakfast", "burger", "coffee", "cafe", "restaurant", "eat", "grocery", "groceries", "pizza", "starbucks", "mcdonald", "burger", "subway", "snack", "bakery", "sweets") -> "Food"
            normalizedText.containsAny("uber", "cab", "taxi", "bus", "transport", "metro", "subway", "train", "fuel", "gas", "petrol", "ride", "flight", "ticket", "commute", "car", "bike") -> "Transport"
            normalizedText.containsAny("clothes", "shirt", "shoes", "shopping", "amazon", "mall", "gift", "dress", "watch", "bag", "groceries", "tshirt", "jeans") -> "Shopping"
            normalizedText.containsAny("bill", "electricity", "rent", "water", "internet", "phone", "recharge", "subscription", "wifi", "insurance", "mobile", "gas_bill", "utility") -> "Bills"
            normalizedText.containsAny("movie", "netflix", "game", "party", "pub", "bar", "concert", "theatre", "entertainment", "club", "cinema", "spotify", "show", "gaming") -> "Entertainment"
            else -> "Others"
        }

        addExpense(amount, category, note.capitalizeWords())
        return ParseResult.Success(amount, category, note.capitalizeWords())
    }

    private fun String.containsAny(vararg keywords: String): Boolean {
        for (keyword in keywords) {
            if (this.contains(keyword)) return true
        }
        return false
    }

    private fun String.capitalizeWords(): String {
        return this.split(" ").joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}

sealed class ParseResult {
    data class Success(val amount: Double, val category: String, val note: String) : ParseResult()
    data class Failure(val message: String) : ParseResult()
}
