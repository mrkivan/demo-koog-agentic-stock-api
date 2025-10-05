package com.demo.stock.api

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class StockAnalysisAgentApplication


fun main(args: Array<String>) {
    runApplication<StockAnalysisAgentApplication>(*args)
}
