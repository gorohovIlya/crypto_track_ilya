package com.example.corax.cryptotrackappilya

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    val cryptoOptions = listOf("BTC", "ETH", "SOL", "BNB", "XRP", "ADA", "DOGE", "TON")
    val fiatOptions = listOf("USD", "EUR", "RUB", "GBP", "JPY", "CNY")

    val selectedCrypto = MutableLiveData(cryptoOptions.first())
    val selectedFiat = MutableLiveData(fiatOptions.first())

    private val _currentPrice = MutableLiveData<Double?>()
    val currentPrice: LiveData<Double?> = _currentPrice

    private val _history = MutableLiveData<List<QuoteRecord>>(emptyList())
    val history: LiveData<List<QuoteRecord>> = _history

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _autoRefreshEnabled = MutableLiveData(false)
    val autoRefreshEnabled: LiveData<Boolean> = _autoRefreshEnabled

    private val _intervalSeconds = MutableLiveData(30)
    val intervalSeconds: LiveData<Int> = _intervalSeconds

    private val repository = RateRepository()
    private var autoRefreshJob: Job? = null
    private var apiKey: String = ""

    fun setApiKey(key: String) {
        apiKey = key
    }

    fun refreshQuote() {
        val crypto = selectedCrypto.value ?: return
        val fiat = selectedFiat.value ?: return
        val key = apiKey
        if (key.isBlank()) {
            _error.value = "API key is missing"
            return
        }
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            try {
                val price = repository.fetchPrice(crypto, fiat, key)
                _currentPrice.value = price
                val record = QuoteRecord(crypto = crypto, fiat = fiat, price = price)
                val updated = listOf(record) + (_history.value.orEmpty())
                _history.value = updated
            } catch (e: Exception) {
                _error.value = e.message ?: "Не удалось загрузить котировку"
            } finally {
                _loading.value = false
            }
        }
    }

    fun setAutoRefresh(enabled: Boolean, intervalSec: Int) {
        _autoRefreshEnabled.value = enabled
        _intervalSeconds.value = intervalSec
        autoRefreshJob?.cancel()
        autoRefreshJob = null
        if (enabled) {
            val safeInterval = intervalSec.coerceAtLeast(1)
            autoRefreshJob = viewModelScope.launch {
                while (isActive) {
                    refreshQuote()
                    delay(safeInterval * 1000L)
                }
            }
        }
    }
}
