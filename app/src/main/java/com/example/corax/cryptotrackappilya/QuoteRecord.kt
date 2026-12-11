package com.example.corax.cryptotrackappilya

data class QuoteRecord(
    val crypto: String,
    val fiat: String,
    val price: Double,
    val timestamp: Long = System.currentTimeMillis()
) {
    val pair: String get() = "$crypto/$fiat"
}
