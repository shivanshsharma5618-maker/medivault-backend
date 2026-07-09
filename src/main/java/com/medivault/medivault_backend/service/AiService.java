package com.medivault.medivault_backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

@Service
public class AiService {

    @Value("${groq.api.key}")
    private String apiKey;

    private static final String GROQ_URL = "https://api.groq.com/openai/v1/chat/completions";
    private static final String MODEL = "llama-3.1-8b-instant";

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String explainMedicine(String medicineName, String dosage) throws Exception {
        String prompt = String.format(
                "Medicine: %s | Dosage: %s\n" +
                        "Reply in exactly 4 lines, no bullet points, no headers, no markdown:\n" +
                        "1. What it treats\n" +
                        "2. How it works (one sentence)\n" +
                        "3. Two main side effects\n" +
                        "4. One key warning\n" +
                        "Be concise. Max 60 words total.",
                medicineName, dosage != null ? dosage : "not specified"
        );

        return callGroq(prompt,
                "You are a medical assistant. Give ultra-brief, plain-text medicine summaries. " +
                        "No markdown, no bullet points, no headers. Always end with: Consult your doctor.");
    }

    public String answerMedicineQuestion(String question) throws Exception {
        return callGroq(question,
                "You are a helpful medical information assistant for the MediVault app. " +
                        "Answer questions about medicines, drug interactions, side effects, and general medication guidance. " +
                        "Always remind users to consult their doctor or pharmacist for personalized advice. " +
                        "If a question is not related to medicine or health, politely redirect the conversation. " +
                        "Keep answers concise and easy to understand.");
    }

    private String callGroq(String userMessage, String systemPrompt) throws Exception {
        // Build request body safely using Jackson
        ObjectNode requestBody = objectMapper.createObjectNode();
        requestBody.put("model", MODEL);
        requestBody.put("max_tokens", 500);

        ArrayNode messages = requestBody.putArray("messages");

        ObjectNode systemMsg = messages.addObject();
        systemMsg.put("role", "system");
        systemMsg.put("content", systemPrompt);

        ObjectNode userMsg = messages.addObject();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        String jsonBody = objectMapper.writeValueAsString(requestBody);

        // Make the HTTP request
        URL url = new URL(GROQ_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Authorization", "Bearer " + apiKey);

        try (OutputStream os = connection.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
        }

        int statusCode = connection.getResponseCode();
        BufferedReader reader;
        if (statusCode >= 200 && statusCode < 300) {
            reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
        } else {
            reader = new BufferedReader(new InputStreamReader(connection.getErrorStream(), StandardCharsets.UTF_8));
        }

        StringBuilder response = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            response.append(line);
        }
        reader.close();

        if (statusCode < 200 || statusCode >= 300) {
            throw new RuntimeException("Groq API error " + statusCode + ": " + response);
        }

        // Parse response safely using Jackson
        JsonNode root = objectMapper.readTree(response.toString());
        JsonNode content = root.path("choices").get(0).path("message").path("content");

        if (content.isMissingNode()) {
            return "Unable to generate explanation.";
        }

        return content.asText();
    }
}
