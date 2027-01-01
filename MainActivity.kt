package com.milkrecord.app

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var dao: MilkDao
    private lateinit var dateButton: Button
    private lateinit var litresInput: EditText
    private lateinit var totalText: TextView
    private lateinit var monthText: TextView
    private lateinit var list: LinearLayout
    private var selectedDate = today()
    private var currentMonth = selectedDate.substring(0, 7)
    private var entries: List<MilkEntry> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dao = MilkDatabase.get(this).milkDao()
        buildScreen()
        lifecycleScope.launch {
            dao.observeAll().collectLatest {
                entries = it
                render()
            }
        }
    }

    private fun buildScreen() {
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 24)
            setBackgroundColor(0xFFF6F8F6.toInt())
        }
        scroll.addView(page)
        setContentView(scroll)

        page.addView(TextView(this).apply {
            text = "🥛  Milk Record"
            textSize = 27f
            setTextColor(0xFF205B3B.toInt())
            setPadding(0, 0, 0, 8)
        })
        page.addView(TextView(this).apply {
            text = "Daily milk register"
            textSize = 14f
            setTextColor(0xFF647067.toInt())
        })

        val form = panel(page)
        form.addView(label("Add daily milk"))
        dateButton = Button(this).apply { text = selectedDate; setOnClickListener { chooseDate() } }
        form.addView(dateButton, matchWrap())
        litresInput = EditText(this).apply {
            hint = "Milk quantity in litres (e.g. 12.5)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        form.addView(litresInput, matchWrap())
        form.addView(Button(this).apply {
            text = "Save milk record"
            setOnClickListener { saveEntry() }
        }, matchWrap())

        val summary = panel(page)
        summary.addView(label("Monthly total"))
        monthText = TextView(this).apply { textSize = 16f; setTextColor(0xFF53645A.toInt()) }
        summary.addView(monthText)
        totalText = TextView(this).apply {
            textSize = 32f; setTextColor(0xFF205B3B.toInt())
        }
        summary.addView(totalText)

        val history = panel(page)
        history.addView(label("Daily records"))
        val monthRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        monthRow.addView(Button(this).apply {
            text = "Previous month"
            setOnClickListener { shiftMonth(-1) }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        monthRow.addView(Button(this).apply {
            text = "Next month"
            setOnClickListener { shiftMonth(1) }
        }, LinearLayout.LayoutParams(0, -2, 1f))
        history.addView(monthRow)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        history.addView(list)
        history.addView(TextView(this).apply {
            text = "Tip: tap a record to edit it, or long-press to delete it."
            textSize = 12f
            setTextColor(0xFF647067.toInt())
            setPadding(0, 12, 0, 0)
        })
    }

    private fun panel(parent: LinearLayout): LinearLayout {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        val lp = LinearLayout.LayoutParams(-1, -2)
        lp.topMargin = 18
        parent.addView(box, lp)
        return box
    }

    private fun label(value: String) = TextView(this).apply {
        text = value; textSize = 18f; setTextColor(0xFF263B2D.toInt())
        setPadding(0, 0, 0, 8)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)

    private fun chooseDate() {
        val parts = selectedDate.split("-").map { it.toInt() }
        DatePickerDialog(this, { _, y, m, d ->
            selectedDate = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
            currentMonth = selectedDate.substring(0, 7)
            dateButton.text = selectedDate
            render()
        }, parts[0], parts[1] - 1, parts[2]).show()
    }

    private fun saveEntry() {
        val qty = litresInput.text.toString().trim().toDoubleOrNull()
        if (qty == null || qty <= 0) {
            litresInput.error = "Enter litres greater than zero"
            return
        }
        lifecycleScope.launch {
            dao.insert(MilkEntry(date = selectedDate, litres = qty))
            litresInput.text.clear()
            currentMonth = selectedDate.substring(0, 7)
            Toast.makeText(this@MainActivity, "Milk record saved", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shiftMonth(delta: Int) {
        val c = Calendar.getInstance()
        val p = currentMonth.split("-").map { it.toInt() }
        c.set(p[0], p[1] - 1, 1)
        c.add(Calendar.MONTH, delta)
        currentMonth = String.format(Locale.US, "%04d-%02d", c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1)
        render()
    }

    private fun render() {
        if (!::list.isInitialized) return
        val filtered = entries.filter { it.date.startsWith(currentMonth) }
        val total = filtered.sumOf { it.litres }
        val p = currentMonth.split("-").map { it.toInt() }
        val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(
            Calendar.getInstance().apply { set(p[0], p[1] - 1, 1) }.time
        )
        monthText.text = monthName
        totalText.text = String.format(Locale.getDefault(), "%.2f litres", total)
        list.removeAllViews()
        if (filtered.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "No records for this month yet."
                setPadding(0, 16, 0, 12)
                setTextColor(0xFF647067.toInt())
            })
        } else {
            filtered.forEach { entry ->
                val row = TextView(this).apply {
                    text = "${entry.date}      ${String.format(Locale.getDefault(), "%.2f L", entry.litres)}"
                    textSize = 16f
                    setTextColor(0xFF263B2D.toInt())
                    setPadding(8, 15, 8, 15)
                    setBackgroundColor(0xFFF0F5F1.toInt())
                    setOnClickListener { editEntry(entry) }
                    setOnLongClickListener {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("Delete record?")
                            .setMessage("${entry.date} — ${entry.litres} litres")
                            .setNegativeButton("Cancel", null)
                            .setPositiveButton("Delete") { _, _ ->
                                lifecycleScope.launch { dao.delete(entry) }
                            }.show()
                        true
                    }
                }
                val lp = LinearLayout.LayoutParams(-1, -2)
                lp.topMargin = 5
                list.addView(row, lp)
            }
        }
    }

    private fun editEntry(entry: MilkEntry) {
        val input = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(entry.litres.toString())
            hint = "Litres"
        }
        AlertDialog.Builder(this)
            .setTitle("Edit ${entry.date}")
            .setView(input)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val value = input.text.toString().toDoubleOrNull()
                if (value != null && value > 0) {
                    lifecycleScope.launch { dao.update(entry.copy(litres = value)) }
                } else Toast.makeText(this, "Enter a valid quantity", Toast.LENGTH_SHORT).show()
            }.show()
    }

    companion object {
        private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time)
    }
}
