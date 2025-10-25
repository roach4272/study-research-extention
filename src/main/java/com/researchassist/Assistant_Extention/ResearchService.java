package com.researchassist.Assistant_Extention;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class ResearchService {

    @Value("${gemini.api.url}")
    private String geminiApiUrl;

    @Value("${gemini.api.key}")
    private String geminiApiKey;

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ResearchService(WebClient.Builder webClientBuilder, ObjectMapper objectMapper) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
    }

    public String processContent(ResearchRequest request) {

        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[]{
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );

        String response = webClient.post()
                .uri(geminiApiUrl + geminiApiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        return extractTextFromResponse(response);
    }

    
    private String extractTextFromResponse(String response) {
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);
            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);
                if (firstCandidate.getContent() != null &&
                        firstCandidate.getContent().getParts() != null &&
                        !firstCandidate.getContent().getParts().isEmpty() &&
                        firstCandidate.getContent().getParts().get(0).getText() != null) {

                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
            return "No content found";
        } catch (Exception e) {
            return "Error parsing: " + e.getMessage();
        }
    }

    private String buildPrompt(ResearchRequest request) {
        StringBuilder prompt = new StringBuilder();
        switch (request.getOperation()) {
        case "summarize":
            prompt.append("""
                You are an academic research assistant.
                Summarize the following text **clearly and concisely**.
                - Use bullet points.
                - Highlight the **main topics, arguments, and findings**.
                - Keep it factual and objective.
                Text:
                
                """);
            break;

        case "suggest":
            prompt.append("""
                You are a research mentor helping to broaden study topics.
                Based on the following content:
                - Suggest **related research areas**, **subtopics**, and **further readings**.
                - Organize suggestions with **clear headings**.
                - Provide 1–2 sentences explaining **why each topic is relevant**.
                Text:
                
                """);
            break;

        case "analyze":
            prompt.append("""
                You are an analytical reviewer.
                Analyze the following text in terms of:
                - Tone and writing style
                - Argument clarity and logical structure
                - Strengths and weaknesses
                - Main takeaways
                Provide your analysis in a structured format.
                Text:
                
                """);
            break;

        case "explain":
            prompt.append("""
                You are an expert educator.
                Explain the following text in **simple and easy-to-understand** language.
                - Use analogies or examples where helpful.
                - Avoid jargon.
                - Keep it informative and engaging.
                Text:
                
                """);
            break;

        case "compare":
            prompt.append("""
                You are an academic analyst.
                Compare and contrast the following two topics or passages.
                - List **similarities** and **differences** under separate headings.
                - End with a short conclusion on how they relate.
                Text:
                
                """);
            break;

        case "expand":
            prompt.append("""
                You are a content expander.
                Expand the following idea or paragraph into a **detailed and well-structured explanation**.
                - Add context, examples, and relevant points.
                - Maintain coherence and logical flow.
                Text:
                
                """);
            break;

        case "keywords":
            prompt.append("""
                You are a research indexing assistant.
                Extract **important keywords, technical terms, and key concepts** from the following text.
                - Output them as a comma-separated list.
                - Prioritize terms relevant for academic search or tagging.
                Text:
                
                """);
            break;

        case "outline":
            prompt.append("""
                You are a research planning assistant.
                Create a **detailed outline** for a research paper based on the following topic or text.
                - Include sections like Introduction, Literature Review, Methodology, Results, Discussion, and Conclusion where applicable.
                - Use numbered headings and bullet points.
                Text:
                
                """);
            break;

        case "translate":
            prompt.append("""
                You are a multilingual translator.
                Translate the following text into **English** while keeping the meaning and tone intact.
                - Avoid literal translation.
                - Maintain clarity and natural flow.
                Text:
                
                """);
            break;

        case "critique":
            prompt.append("""
                You are an expert reviewer.
                Critically evaluate the following content.
                - Highlight the main argument and evidence.
                - Identify strengths, weaknesses, and logical gaps.
                - Provide constructive suggestions for improvement.
                Text:
                
                """);
            break;

        default:
            throw new IllegalArgumentException("Unknown operation: " + request.getOperation());
        }
        prompt.append(request.getContent());
        return prompt.toString();
    }
}
