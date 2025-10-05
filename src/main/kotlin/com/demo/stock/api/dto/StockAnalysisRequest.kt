package com.demo.stock.api.dto

import kotlinx.serialization.Serializable

@Serializable
data class StockAnalysisRequest(
    val company: String,
    val months: Int
)