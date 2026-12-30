package com.example.handmadejewellery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

private data class Product(
    val id: Long, val name: String, val category: String, val material: String,
    val quantity: Int, val cost: Double, val price: Double
)
private data class Sale(val productName: String, val quantity: Int, val total: Double, val date: String)
private data class Expense(val title: String, val amount: Double, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { JewelleryApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JewelleryApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("jewellery_manager", android.content.Context.MODE_PRIVATE) }
    var products by remember { mutableStateOf(loadProducts(prefs)) }
    var sales by remember { mutableStateOf(loadSales(prefs)) }
    var expenses by remember { mutableStateOf(loadExpenses(prefs)) }
    var selected by remember { mutableStateOf("Dashboard") }
    var showProductDialog by remember { mutableStateOf(false) }
    var showSaleDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    val revenue = sales.sumOf { it.total }
    val spend = expenses.sumOf { it.amount }
    val profit = revenue - spend - sales.sumOf { sale ->
        val p = products.firstOrNull { it.name == sale.productName }
        (p?.cost ?: 0.0) * sale.quantity
    }

    MaterialTheme(colorScheme = lightColorScheme(
        primary = Color(0xFF8A4F67), secondary = Color(0xFFC28A9E),
        background = Color(0xFFFFF9FA), surface = Color(0xFFFFFFFF)
    )) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Handmade Jewellery", fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFFFFF1F4))
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color(0xFFFFF1F4)) {
                    listOf("Dashboard", "Products", "Sales", "Expenses").forEach { item ->
                        NavigationBarItem(
                            selected = selected == item,
                            onClick = { selected = item },
                            icon = {
                                Icon(when (item) {
                                    "Dashboard" -> Icons.Default.Dashboard
                                    "Products" -> Icons.Default.Inventory2
                                    "Sales" -> Icons.Default.PointOfSale
                                    else -> Icons.Default.ReceiptLong
                                }, contentDescription = item)
                            },
                            label = { Text(item) }
                        )
                    }
                }
            },
            floatingActionButton = {
                if (selected != "Dashboard") FloatingActionButton(
                    onClick = {
                        when (selected) {
                            "Products" -> showProductDialog = true
                            "Sales" -> showSaleDialog = true
                            "Expenses" -> showExpenseDialog = true
                        }
                    },
                    containerColor = Color(0xFF8A4F67), contentColor = Color.White
                ) { Icon(Icons.Default.Add, contentDescription = "Add") }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                when (selected) {
                    "Dashboard" -> Dashboard(products, sales, expenses, revenue, profit) { selected = it }
                    "Products" -> ProductScreen(products, onDelete = { p ->
                        products = products.filterNot { it.id == p.id }; saveProducts(prefs, products)
                    })
                    "Sales" -> SalesScreen(sales)
                    "Expenses" -> ExpenseScreen(expenses)
                }
            }
        }

        if (showProductDialog) ProductDialog(
            onDismiss = { showProductDialog = false },
            onSave = { p -> products = products + p; saveProducts(prefs, products); showProductDialog = false }
        )
        if (showSaleDialog) SaleDialog(products, onDismiss = { showSaleDialog = false }, onSave = { sale ->
            sales = sales + sale
            products = products.map { if (it.name == sale.productName) it.copy(quantity = (it.quantity - sale.quantity).coerceAtLeast(0)) else it }
            saveSales(prefs, sales); saveProducts(prefs, products); showSaleDialog = false
        })
        if (showExpenseDialog) ExpenseDialog(onDismiss = { showExpenseDialog = false }, onSave = { expense ->
            expenses = expenses + expense; saveExpenses(prefs, expenses); showExpenseDialog = false
        })
    }
}

@Composable
private fun Dashboard(products: List<Product>, sales: List<Sale>, expenses: List<Expense>,
                      revenue: Double, profit: Double, navigate: (String) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Your business at a glance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Products", products.size.toString(), Icons.Default.Inventory2, Modifier.weight(1f))
                StatCard("Units in stock", products.sumOf { it.quantity }.toString(), Icons.Default.Warehouse, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("Sales", money(revenue), Icons.Default.TrendingUp, Modifier.weight(1f))
                StatCard("Est. profit", money(profit), Icons.Default.AccountBalanceWallet, Modifier.weight(1f))
            }
        }
        item { Text("Quick actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuickAction("Products", Icons.Default.AddBox, Modifier.weight(1f)) { navigate("Products") }
                QuickAction("Record sale", Icons.Default.PointOfSale, Modifier.weight(1f)) { navigate("Sales") }
                QuickAction("Add expense", Icons.Default.Receipt, Modifier.weight(1f)) { navigate("Expenses") }
            }
        }
        item { Text("Recent sales", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (sales.isEmpty()) item { EmptyState("No sales recorded yet. Add a product sale to get started.") }
        items(sales.takeLast(5).reversed()) { sale ->
            ListItem(
                headlineContent = { Text(sale.productName, fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("${sale.quantity} item(s) • ${sale.date}") },
                trailingContent = { Text(money(sale.total), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
            )
            HorizontalDivider()
        }
        item { Text("Expenses recorded: ${expenses.size}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun StatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F4))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = Color(0xFF8A4F67))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.DarkGray)
        }
    }
}

@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, action: () -> Unit) {
    OutlinedButton(onClick = action, modifier = modifier.height(76.dp), shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(6.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null); Spacer(Modifier.height(3.dp)); Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProductScreen(products: List<Product>, onDelete: (Product) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Product inventory", Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (products.isEmpty()) EmptyState("No jewellery added yet. Tap + to add your first product.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(products, key = { it.id }) { p ->
                Card(shape = RoundedCornerShape(15.dp)) {
                    Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontWeight = FontWeight.Bold)
                            Text("${p.category} • ${p.material}", style = MaterialTheme.typography.bodySmall)
                            Text("Stock: ${p.quantity}  |  Cost: ${money(p.cost)}  |  Price: ${money(p.price)}", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { onDelete(p) }) { Icon(Icons.Default.DeleteOutline, "Delete", tint = Color(0xFFB3261E)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesScreen(sales: List<Sale>) {
    Column(Modifier.fillMaxSize()) {
        Text("Sales history", Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (sales.isEmpty()) EmptyState("No sales yet. Tap + to record a sale.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(sales.reversed()) { s ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    ListItem(headlineContent = { Text(s.productName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("${s.quantity} item(s) • ${s.date}") },
                        trailingContent = { Text(money(s.total), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold) })
                }
            }
        }
    }
}

@Composable
private fun ExpenseScreen(expenses: List<Expense>) {
    Column(Modifier.fillMaxSize()) {
        Text("Business expenses", Modifier.padding(top = 18.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (expenses.isEmpty()) EmptyState("No expenses recorded. Tap + to add materials or other costs.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(expenses.reversed()) { e ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    ListItem(headlineContent = { Text(e.title, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(e.date) },
                        trailingContent = { Text(money(e.amount), color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) })
                }
            }
        }
    }
}

@Composable
private fun EmptyState(message: String) {
    Card(Modifier.fillMaxWidth().padding(vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F4))) {
        Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF8A4F67), modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(8.dp)); Text(message, color = Color.DarkGray)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductDialog(onDismiss: () -> Unit, onSave: (Product) -> Unit) {
    var name by remember { mutableStateOf("") }; var category by remember { mutableStateOf("Earrings") }
    var material by remember { mutableStateOf("") }; var qty by remember { mutableStateOf("1") }
    var cost by remember { mutableStateOf("") }; var price by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add jewellery product") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Product name", name) { name = it }
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                OutlinedTextField(category, { }, readOnly = true, label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth())
                ExposedDropdownMenu(expanded, { expanded = false }) {
                    listOf("Earrings", "Necklace", "Bracelet", "Ring", " anklet", "Other").forEach {
                        DropdownMenuItem(text = { Text(it.trim()) }, onClick = { category = it.trim(); expanded = false })
                    }
                }
            }
            Field("Material", material) { material = it }
            Field("Quantity", qty, true) { qty = it }
            Field("Cost price (₹)", cost, true) { cost = it }
            Field("Selling price (₹)", price, true) { price = it }
        } },
        confirmButton = { TextButton(enabled = name.isNotBlank() && (qty.toIntOrNull() ?: 0) > 0,
            onClick = { onSave(Product(System.currentTimeMillis(), name.trim(), category, material.trim(),
                qty.toIntOrNull() ?: 1, cost.toDoubleOrNull() ?: 0.0, price.toDoubleOrNull() ?: 0.0)) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SaleDialog(products: List<Product>, onDismiss: () -> Unit, onSave: (Sale) -> Unit) {
    var chosen by remember { mutableStateOf(products.firstOrNull()?.name ?: "") }
    var quantity by remember { mutableStateOf("1") }
    var expanded by remember { mutableStateOf(false) }
    val product = products.firstOrNull { it.name == chosen }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Record a sale") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (products.isEmpty()) Text("Add a product before recording a sale.")
            else {
                ExposedDropdownMenuBox(expanded, { expanded = it }) {
                    OutlinedTextField(chosen, {}, readOnly = true, label = { Text("Product") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth())
                    ExposedDropdownMenu(expanded, { expanded = false }) {
                        products.forEach { p -> DropdownMenuItem(text = { Text("${p.name} (${p.quantity} in stock)") },
                            onClick = { chosen = p.name; expanded = false }) }
                    }
                }
                Field("Quantity sold", quantity, true) { quantity = it }
                Text("Available: ${product?.quantity ?: 0} • Total: ${money((product?.price ?: 0.0) * (quantity.toIntOrNull() ?: 0))}")
            }
        } },
        confirmButton = { TextButton(enabled = product != null && (quantity.toIntOrNull() ?: 0) in 1..(product?.quantity ?: 0),
            onClick = { onSave(Sale(chosen, quantity.toInt(), product!!.price * quantity.toInt(), today())) }) { Text("Save sale") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun ExpenseDialog(onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    var title by remember { mutableStateOf("") }; var amount by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add expense") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Field("Expense description", title) { title = it }
            Field("Amount (₹)", amount, true) { amount = it }
        } },
        confirmButton = { TextButton(enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0,
            onClick = { onSave(Expense(title.trim(), amount.toDouble(), today())) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun Field(label: String, value: String, numeric: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(value, onChange, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default)
}
private fun money(value: Double) = NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(value)
private fun today() = java.text.SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(java.util.Date())

private fun loadProducts(p: android.content.SharedPreferences): List<Product> = try {
    val a = JSONArray(p.getString("products", "[]"))
    (0 until a.length()).map { val o = a.getJSONObject(it); Product(o.getLong("id"), o.getString("name"),
        o.getString("category"), o.getString("material"), o.getInt("quantity"), o.getDouble("cost"), o.getDouble("price")) }
} catch (_: Exception) { emptyList() }
private fun saveProducts(p: android.content.SharedPreferences, list: List<Product>) {
    val a = JSONArray(); list.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("category", it.category)
        .put("material", it.material).put("quantity", it.quantity).put("cost", it.cost).put("price", it.price)) }
    p.edit().putString("products", a.toString()).apply()
}
private fun loadSales(p: android.content.SharedPreferences): List<Sale> = try {
    val a = JSONArray(p.getString("sales", "[]"))
    (0 until a.length()).map { val o = a.getJSONObject(it); Sale(o.getString("productName"), o.getInt("quantity"), o.getDouble("total"), o.getString("date")) }
} catch (_: Exception) { emptyList() }
private fun saveSales(p: android.content.SharedPreferences, list: List<Sale>) {
    val a = JSONArray(); list.forEach { a.put(JSONObject().put("productName", it.productName).put("quantity", it.quantity).put("total", it.total).put("date", it.date)) }
    p.edit().putString("sales", a.toString()).apply()
}
private fun loadExpenses(p: android.content.SharedPreferences): List<Expense> = try {
    val a = JSONArray(p.getString("expenses", "[]"))
    (0 until a.length()).map { val o = a.getJSONObject(it); Expense(o.getString("title"), o.getDouble("amount"), o.getString("date")) }
} catch (_: Exception) { emptyList() }
private fun saveExpenses(p: android.content.SharedPreferences, list: List<Expense>) {
    val a = JSONArray(); list.forEach { a.put(JSONObject().put("title", it.title).put("amount", it.amount).put("date", it.date)) }
    p.edit().putString("expenses", a.toString()).apply()
}
