package com.example.corax.cryptotrackappilya

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.switchmaterial.SwitchMaterial
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: MainViewModel
    private lateinit var historyAdapter: QuoteHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewModel = ViewModelProvider(this)[MainViewModel::class.java]
        viewModel.setApiKey(getString(R.string.api_key))

        initView()
        observeViewModel()
    }

    private fun initView() {
        val spinnerCrypto = findViewById<Spinner>(R.id.spinnerCrypto)
        val spinnerFiat = findViewById<Spinner>(R.id.spinnerFiat)
        val refreshButton = findViewById<Button>(R.id.refreshButton)
        val autoRefreshSwitch = findViewById<SwitchMaterial>(R.id.autoRefreshSwitch)
        val intervalInput = findViewById<EditText>(R.id.intervalInput)
        val historyRecyclerView = findViewById<RecyclerView>(R.id.historyRecyclerView)

        setupSpinner(spinnerCrypto, viewModel.cryptoOptions) { selected ->
            viewModel.selectedCrypto.value = selected
        }
        setupSpinner(spinnerFiat, viewModel.fiatOptions) { selected ->
            viewModel.selectedFiat.value = selected
        }

        // Restore selections (e.g. after rotation)
        spinnerCrypto.setSelection(
            viewModel.cryptoOptions.indexOf(viewModel.selectedCrypto.value).coerceAtLeast(0)
        )
        spinnerFiat.setSelection(
            viewModel.fiatOptions.indexOf(viewModel.selectedFiat.value).coerceAtLeast(0)
        )

        historyAdapter = QuoteHistoryAdapter()
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyRecyclerView.adapter = historyAdapter

        refreshButton.setOnClickListener {
            viewModel.refreshQuote()
        }

        autoRefreshSwitch.isChecked = viewModel.autoRefreshEnabled.value == true
        intervalInput.setText((viewModel.intervalSeconds.value ?: 30).toString())

        autoRefreshSwitch.setOnCheckedChangeListener { _, isChecked ->
            val interval = parseInterval(intervalInput.text?.toString())
            if (isChecked && interval == null) {
                autoRefreshSwitch.isChecked = false
                intervalInput.error = "Введите интервал (сек.)"
                return@setOnCheckedChangeListener
            }
            intervalInput.error = null
            viewModel.setAutoRefresh(isChecked, interval ?: 30)
        }

        intervalInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus && autoRefreshSwitch.isChecked) {
                val interval = parseInterval(intervalInput.text?.toString())
                if (interval == null) {
                    intervalInput.error = "Введите интервал (сек.)"
                } else {
                    intervalInput.error = null
                    viewModel.setAutoRefresh(true, interval)
                }
            }
        }
    }

    private fun observeViewModel() {
        val statusText = findViewById<TextView>(R.id.statusText)
        val refreshButton = findViewById<Button>(R.id.refreshButton)

        viewModel.history.observe(this) { items ->
            historyAdapter.submitList(items)
            updatePriceLabel(items.firstOrNull())
        }

        viewModel.loading.observe(this) { isLoading ->
            refreshButton.isEnabled = !isLoading
        }

        viewModel.error.observe(this) { message ->
            if (message.isNullOrBlank()) {
                statusText.visibility = View.GONE
                statusText.text = ""
            } else {
                statusText.visibility = View.VISIBLE
                statusText.text = getString(R.string.error_prefix, message)
            }
        }
    }

    private fun updatePriceLabel(latest: QuoteRecord? = viewModel.history.value?.firstOrNull()) {
        val priceText = findViewById<TextView>(R.id.priceText)
        if (latest == null) {
            priceText.text = getString(R.string.price_placeholder)
            return
        }
        priceText.text = getString(
            R.string.price_format,
            latest.crypto,
            latest.fiat,
            formatPrice(latest.price)
        )
    }

    private fun setupSpinner(
        spinner: Spinner,
        options: List<String>,
        onSelected: (String) -> Unit
    ) {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinner.adapter = adapter
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                onSelected(options[position])
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun parseInterval(raw: String?): Int? {
        val value = raw?.trim()?.toIntOrNull() ?: return null
        return if (value > 0) value else null
    }

    private fun formatPrice(price: Double): String {
        return if (price >= 1) {
            String.format(Locale.US, "%,.2f", price)
        } else {
            String.format(Locale.US, "%,.6f", price)
        }
    }
}
