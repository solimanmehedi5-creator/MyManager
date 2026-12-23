package com.mymanager.app

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DeadlineNotifications.createChannel(this)
        if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        val dao = AppDatabase.get(this).taskDao()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = androidx.compose.ui.graphics.Color(0xFF2457D6))) {
                val tasks by dao.observeTasks().collectAsState(initial = emptyList())
                var showAdd by remember { mutableStateOf(false) }
                var filter by remember { mutableStateOf("All") }
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                }.timeInMillis
                val openTasks = tasks.filter { it.status != "Done" }
                val shown = tasks.filter { filter == "All" || it.category == filter }
                Scaffold(
                    floatingActionButton = {
                        FloatingActionButton(onClick = { showAdd = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add task")
                        }
                    }
                ) { padding ->
                    Column(
                        Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("MY MANAGER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text("তোমার কাজ, তোমার নিয়ন্ত্রণে", style = MaterialTheme.typography.headlineSmall)
                        Text("আজকের কাজের অবস্থা", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryCard("মোট কাজ", tasks.size.toString(), Modifier.weight(1f))
                            SummaryCard("অসমাপ্ত", openTasks.size.toString(), Modifier.weight(1f))
                            SummaryCard("সম্পন্ন", tasks.count { it.status == "Done" }.toString(), Modifier.weight(1f))
                        }
                        Text("কাজের বিভাগ", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("All", "Client", "Luminous", "Personal").forEach {
                                FilterChip(selected = filter == it, onClick = { filter = it }, label = { Text(it) })
                            }
                        }
                        Text("কাজের তালিকা", style = MaterialTheme.typography.titleMedium)
                        if (shown.isEmpty()) {
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                    Text("এখনো কোনো কাজ যোগ করা হয়নি")
                                    Text("নিচের + বাটনে চাপ দিয়ে প্রথম কাজটি যোগ করো", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else {
                            shown.forEach { task ->
                                TaskCard(
                                    task = task,
                                    onStatus = { status ->
                                        lifecycleScope.launch {
                                            val updated = task.copy(status = status)
                                            dao.update(updated)
                                            if (status == "Done") DeadlineNotifications.cancel(this@MainActivity, task.id)
                                            else DeadlineNotifications.schedule(this@MainActivity, updated)
                                        }
                                    },
                                    onDelete = {
                                        lifecycleScope.launch {
                                            DeadlineNotifications.cancel(this@MainActivity, task.id)
                                            dao.delete(task)
                                        }
                                    }
                                )
                            }
                        }
                        Spacer(Modifier.height(70.dp))
                    }
                }
                if (showAdd) {
                    AddTaskDialog(
                        onDismiss = { showAdd = false },
                        onSave = { title, category, priority, deadline, notes ->
                            lifecycleScope.launch {
                                val id = dao.insert(Task(
                                    title = title, category = category, priority = priority,
                                    deadlineMillis = deadline, notes = notes
                                )).toInt()
                                val saved = dao.getTask(id)
                                if (saved != null) DeadlineNotifications.schedule(this@MainActivity, saved)
                                showAdd = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun TaskCard(task: Task, onStatus: (String) -> Unit, onDelete: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val date = task.deadlineMillis?.let {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(it))
    } ?: "ডেডলাইন নেই"
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                    Text("${task.category} · ${task.priority}", style = MaterialTheme.typography.labelMedium)
                }
                if (task.status == "Done") Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(date, style = MaterialTheme.typography.bodySmall)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                var menu by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { menu = true }) { Text(task.status) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf("To Do", "Doing", "Waiting", "Done").forEach {
                            DropdownMenuItem(text = { Text(it) }, onClick = { onStatus(it); menu = false })
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDelete) { Text("Delete") }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long?, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Client") }
    var priority by remember { mutableStateOf("Normal") }
    var notes by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf<Long?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("নতুন কাজ যোগ করো") },
        text = {
            Column(
                Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("কাজের নাম") }, singleLine = true)
                Text("বিভাগ")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Client", "Luminous", "Personal").forEach {
                        FilterChip(selected = category == it, onClick = { category = it }, label = { Text(it) })
                    }
                }
                Text("অগ্রাধিকার")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Low", "Normal", "Urgent").forEach {
                        FilterChip(selected = priority == it, onClick = { priority = it }, label = { Text(it) })
                    }
                }
                OutlinedButton(onClick = {
                    val cal = Calendar.getInstance()
                    DatePickerDialog(context, { _, year, month, day ->
                        cal.set(year, month, day)
                        TimePickerDialog(context, { _, hour, minute ->
                            cal.set(Calendar.HOUR_OF_DAY, hour)
                            cal.set(Calendar.MINUTE, minute)
                            cal.set(Calendar.SECOND, 0)
                            deadline = cal.timeInMillis
                        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                }) { Text(deadline?.let { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(it)) } ?: "ডেডলাইন নির্বাচন") }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট (ঐচ্ছিক)") })
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = { onSave(title.trim(), category, priority, deadline, notes.trim()) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
