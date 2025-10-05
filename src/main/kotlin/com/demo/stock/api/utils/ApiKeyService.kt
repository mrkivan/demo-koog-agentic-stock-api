package com.demo.stock.api.utils

internal object ApiKeyService {
    val finHubApiKey: String
        get() = System.getenv("FINNHUB_API_KEY") ?: throw IllegalArgumentException("FINNHUB_API_KEY env is not set")

    val twelveDataApiKey: String
        get() = System.getenv("TWELVEDATA_API_KEY")
            ?: throw IllegalArgumentException("TWELVEDATA_API_KEY env is not set")

    val googleApiKey: String
        get() = System.getenv("GOOGLE_API_KEY") ?: throw IllegalArgumentException("GOOGLE_API_KEY env is not set")
}
