package com.demo.stock.api.controller

import com.demo.stock.api.agent.StockAnalysisAgent
import com.demo.stock.api.dto.StockAnalysisRequest
import com.demo.stock.api.dto.StockAnalysisResponse
import org.springframework.scheduling.annotation.EnableAsync
import org.springframework.web.bind.annotation.*

@RestController
@EnableAsync
class StockAnalysisController(val agentService: StockAnalysisAgent) {


    /**
     * POST endpoint to get financial summary
     * Expects JSON body: { "company": "ACN", "months": 6 }
     * Header: x-api-key
     */
    @RequestMapping("/api/stock-analysis")
    @PostMapping
    suspend fun getFinancialSummary(
        @RequestBody request: StockAnalysisRequest,
        @RequestHeader("x-api-key") apiKey: String
    ): StockAnalysisResponse {
        // Simple API key validation
        if (apiKey != "secret") {
            throw RuntimeException("Invalid API Key")
        }
        val promptText = """
        Company: ${request.company}
        Months: ${request.months}
        """.trimIndent()
        val result = agentService.createAndRunAgent(promptText)
        // Run the Koog agent and get structured response
        return StockAnalysisResponse(
            company = request.company,
            months = request.months,
            message = result
        )
    }
}
