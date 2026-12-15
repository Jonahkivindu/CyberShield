package com.cybershield.service.ai;

import com.cybershield.config.AiProperties;
import com.cybershield.dto.AiAnalysisResponse;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiAiProviderTest {

    @Test
    void callsGeminiEndpointWithApiKeyHeaderAndParsesStructuredJson() throws IOException {
        AtomicReference<String> capturedApiKey = new AtomicReference<>();
        AtomicReference<String> capturedPath = new AtomicReference<>();

        String geminiEnvelope = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "```json\\n{\\"executiveSummary\\": \\"High phishing exposure detected.\\", \\"riskExplanation\\": \\"Unknown sender plus password request indicates credential harvesting.\\", \\"prioritizedActions\\": [\\"Do not reply\\", \\"Reset password\\"], \\"preventiveTips\\": [\\"Enable MFA\\"]}\\n```"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            capturedApiKey.set(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            capturedPath.set(exchange.getRequestURI().getPath());
            byte[] bytes = geminiEnvelope.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();

        try {
            AiProperties properties = new AiProperties();
            properties.setEnabled(true);
            properties.setProvider("gemini");
            properties.setTimeoutSeconds(5);
            properties.getGemini().setApiKey("test-free-key");
            properties.getGemini().setModel("gemini-2.5-flash");
            properties.getGemini().setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());

            GeminiAiProvider provider = new GeminiAiProvider(properties, new ObjectMapper());
            AiAnalysisContext context = new AiAnalysisContext(
                    "PHISHING",
                    "Phishing",
                    "HIGH",
                    Map.of("unknown_sender", true, "requests_password", true),
                    List.of("PHISHING_RISK"),
                    List.of("Matched phishing rule"),
                    List.of("Verify sender")
            );

            AiAnalysisResponse response = provider.analyze(context);

            assertThat(capturedApiKey.get()).isEqualTo("test-free-key");
            assertThat(capturedPath.get()).isEqualTo("/models/gemini-2.5-flash:generateContent");
            assertThat(response.provider()).isEqualTo("GEMINI");
            assertThat(response.model()).isEqualTo("gemini-2.5-flash");
            assertThat(response.fallbackUsed()).isFalse();
            assertThat(response.executiveSummary()).isEqualTo("High phishing exposure detected.");
            assertThat(response.riskExplanation())
                    .isEqualTo("Unknown sender plus password request indicates credential harvesting.");
            assertThat(response.prioritizedActions()).containsExactly("Do not reply", "Reset password");
            assertThat(response.preventiveTips()).containsExactly("Enable MFA");
        } finally {
            server.stop(0);
        }
    }
}
