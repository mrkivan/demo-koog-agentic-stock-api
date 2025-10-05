package com.demo.stock.api.dto

import kotlinx.serialization.Serializable

@Serializable
data class StockAnalysisResponse(
    val company: String,
    val months: Int,
    val message: String
)
