package com.medivault.medivault_backend.ocr;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

@Service
public class OcrService {

    @Value("${ocr.space.api-key}")
    private String apiKey;

    public String extractTextFromImage(MultipartFile file) throws IOException {
        String boundary = "Boundary-" + System.currentTimeMillis();
        URL url = new URL("https://api.ocr.space/parse/image");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();

        connection.setRequestMethod("POST");
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        connection.setRequestProperty("apikey", apiKey);

        try (OutputStream output = connection.getOutputStream();
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8), true)) {

            // Add API key field
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"apikey\"").append("\r\n");
            writer.append("\r\n").append(apiKey).append("\r\n");

            // Add language field
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"language\"").append("\r\n");
            writer.append("\r\n").append("eng").append("\r\n");

            // Add file
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"file\"; filename=\"")
                    .append(file.getOriginalFilename()).append("\"").append("\r\n");
            writer.append("Content-Type: ").append(file.getContentType()).append("\r\n");
            writer.append("\r\n");
            writer.flush();

            output.write(file.getBytes());
            output.flush();

            writer.append("\r\n");
            writer.append("--").append(boundary).append("--").append("\r\n");
            writer.flush();
        }

        // Read response
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
        }

        // Parse text from JSON response
        String jsonResponse = response.toString();
        int textIndex = jsonResponse.indexOf("\"ParsedText\":\"");
        if (textIndex == -1) return "";

        int start = textIndex + 14;
        int end = jsonResponse.indexOf("\"", start);
        if (end == -1) return "";

        return jsonResponse.substring(start, end)
                .replace("\\r\\n", "\n")
                .replace("\\n", "\n")
                .replace("\\t", " ");
    }
}