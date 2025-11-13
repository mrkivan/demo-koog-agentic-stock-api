package com.demo.stock.api.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.agent.singleRunStrategy
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.ext.tool.AskUser
import ai.koog.agents.ext.tool.SayToUser
import ai.koog.agents.features.eventHandler.feature.handleEvents
import ai.koog.agents.mcp.McpToolRegistryProvider
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.llms.all.simpleOllamaAIExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.OllamaModels
import ai.koog.prompt.params.LLMParams
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
class StockAnalysisAgent() {

    suspend fun createAndRunAgent(userPrompt: String): String {
        val agentConfig = AIAgentConfig(
            prompt = prompt("financial-data-fetch", LLMParams(temperature = 0.0)) {
                system(
                    """
                You are a financial AI agent. Input is "Company: SYMBOL\nMonths: N".
                Call ONE tool at a time: First fetch_finnhub_quote(SYMBOL), then in next iteration fetch_twelve_data_history(SYMBOL, N).
                Here's an example format. Use the same structure:
                Apple Inc (AAPL)
                Current Price: $175.30 (Open: $172.10, High: $178.00, Low: $170.50)
                Summary (Last 3 Months):
                The stock has increased or decreased from $150.00 to $175.30 over the last 3 months. It peaked at $178.00 and dipped as low as $145.00.
                Now use this exact format to fill in the following data:
                [Company Name] ([Stock Symbol])
                Current Price: $[Price] (Open: $[Open], High: $[High], Low: $[Low])
                Summary (Last [X] Months):
                [Summary Info]
                Always follow this format. If any value is not available, write "N/A" for that value. Do not write anything else beyond this structure.
                Use tool results exactly—no hallucination.
                """.trimIndent()
                )
            },
            model = OllamaModels.Meta.LLAMA_3_2_3B,
            //model = GoogleModels.Gemini2_5Flash, -> use this for Google Gemini API
            maxAgentIterations = 20  // 2 tools + 2 LLM turns
        )

        val executor: PromptExecutor = simpleOllamaAIExecutor()
        // simpleGoogleAIExecutor(ApiKeyService.googleApiKey) -> use this for Google Gemini API

        // MCP tools via SSE
        val transport = McpToolRegistryProvider.defaultSseTransport("http://127.0.0.1:8000/mcp")
        val mcpRegistry = McpToolRegistryProvider.fromTransport(
            transport = transport,
            name = "mcp-stock-client",
            version = "1.0.0"
        )

        // Combine both registries manually
        val combinedRegistry = ToolRegistry {
            // re-register tools from local registry
            tool(AskUser)
            tool(SayToUser)

            // re-register tools from mcp registry
            mcpRegistry.tools.forEach {
                logger.info { "Discovered MCP Tools: ${it.name}" }  // fetch_finnhub_quote, etc.
                tool(it)
            }
        }

        val agent = AIAgent(
            id = "financial-assistant",
            promptExecutor = executor,
            strategy = singleRunStrategy(),
            agentConfig = agentConfig,
            toolRegistry = combinedRegistry
        )
        {
            handleEvents {
                onToolCallStarting { e ->
                    logger.info { "Tool called: ${e.tool.name}, args=${e.toolArgs}" }
                }
                onAgentExecutionFailed { e ->
                    logger.info { "Agent error: ${e.throwable.message}" }
                }
                onAgentCompleted { e ->
                    logger.info { "Final result: ${e.result}" }
                }
            }
        }

        val result = agent.run(userPrompt)

        logger.info { "Agent finished with result: $result" }

        return result
    }
}