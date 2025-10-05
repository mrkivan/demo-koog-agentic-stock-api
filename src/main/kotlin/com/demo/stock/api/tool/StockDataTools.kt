package com.demo.stock.api.tool

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import com.demo.stock.api.utils.ApiKeyService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.*
import org.springframework.web.client.RestTemplate
import org.springframework.web.util.UriComponentsBuilder
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Tools for fetching stock data from Finnhub and TwelveData APIs.
 */
class StockDataTools : ToolSet {
    private val logger = KotlinLogging.logger {}


    private val restTemplate = RestTemplate()
    private val finnhubUrl = "https://finnhub.io/api/v1/quote"
    private val twelveDataUrl = "https://api.twelvedata.com/time_series"
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    @Tool
    @LLMDescription(
        """
            Fetches the real-time stock quote for a given symbol (e.g., 'AAPL', 'ACN'), 
            Returns current price, change, high/low, timestamp, etc., as JSON.
            Use this for up-to-date market data like current price or daily change.
        """
    )
    fun fetchFinnhubQuote(
        @LLMDescription("The stock symbol to fetch quote for (e.g., 'AAPL' for Apple).")
        symbol: String
    ): String {
        logger.info { "=== fetchFinnhubQuote STARTED: symbol=$symbol ===" }
        logger.info { "*** TOOL EXEC: fetchFinnhubQuote($symbol) - Thread: ${Thread.currentThread().name}" }


        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
        val uri = UriComponentsBuilder.fromUriString(finnhubUrl)
            .queryParam("symbol", symbol)
            .queryParam("token", ApiKeyService.finHubApiKey)
            .build()
            .toUri()

        logger.info { "Finnhub URI: $uri" }

        val entity = HttpEntity<Void>(headers)
        val response: ResponseEntity<String> = restTemplate.exchange(uri, HttpMethod.GET, entity, String::class.java)

        val result = if (response.statusCode.is2xxSuccessful) {
            val body = response.body ?: "{}"
            logger.info { "Finnhub SUCCESS for $symbol: Response=${body.take(50)}... (length=${body.length})" }
            logger.info { "*** Finnhub RESULT: $body" }  // Force print response
            body
        } else {
            val errorMsg =
                "{\"error\": \"Finnhub API error: ${response.statusCode.value()} - ${response.body?.take(100) ?: "No body"}\"}"
            logger.error { "Finnhub ERROR for $symbol: ${response.statusCode.value()} - ${response.body}" }
            println("*** Finnhub ERROR: $errorMsg")
            errorMsg
        }

        logger.info { "=== fetchFinnhubQuote FINISHED for $symbol ===" } // Exit log
        logger.info { "*** TOOL END: fetchFinnhubQuote($symbol) ***" }
        return result
    }

    @Tool
    @LLMDescription(
        """
            Fetches historical daily stock data (OHLCV: Open, High, Low, Close, Volume) for a symbol over the last N months (default 3).
            Returns time series data as JSON array of daily records.
            Use this for trend analysis, like revenue growth or volatility over months.
        """
    )
    fun fetchTwelveDataHistory(
        @LLMDescription("The stock symbol to fetch history for (e.g., 'AAPL' for Apple).")
        symbol: String,

        @LLMDescription("Number of months back to fetch data (default 3; max 12 for free tier).")
        months: Int = 3
    ): String {
        logger.info { "=== fetchTwelveDataHistory STARTED: symbol=$symbol, months=$months ===" }
        logger.info { "*** TOOL EXEC: fetchTwelveDataHistory($symbol, $months) - Thread: ${Thread.currentThread().name}" }

        val endDate = LocalDate.now()
        val startDate = endDate.minusMonths(months.toLong())
        logger.info { "Date range: $startDate to $endDate" }

        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
        val uri = UriComponentsBuilder.fromUriString(twelveDataUrl)
            .queryParam("symbol", symbol)
            .queryParam("interval", "1day")
            .queryParam("start_date", startDate.format(dateFormatter))
            .queryParam("end_date", endDate.format(dateFormatter))
            .queryParam("apikey", ApiKeyService.twelveDataApiKey)
            .queryParam("format", "JSON")
            .build()
            .toUri()

        logger.info { "TwelveData URI: $uri" }

        val entity = HttpEntity<Void>(headers)
        val response: ResponseEntity<String> = restTemplate.exchange(uri, HttpMethod.GET, entity, String::class.java)

        val result = if (response.statusCode.is2xxSuccessful) {
            val body = response.body ?: "[]"
            val recordCount = body.count { it == '{' }
            logger.info { "TwelveData SUCCESS for $symbol ($months months): $recordCount records" }
            println("*** TwelveData RESULT: $body")  // Force print
            body
        } else {
            val errorMsg =
                "{\"error\": \"TwelveData API error: ${response.statusCode.value()} - ${response.body?.take(100) ?: "No body"}\"}"
            logger.error { "TwelveData ERROR for $symbol: ${response.statusCode.value()} - ${response.body}" }
            println("*** TwelveData ERROR: $errorMsg")
            errorMsg
        }

        logger.info { "=== fetchTwelveDataHistory FINISHED for $symbol ($months months) ===" }
        logger.info { "*** TOOL END: fetchTwelveDataHistory($symbol, $months) ***" }
        return result
    }
}