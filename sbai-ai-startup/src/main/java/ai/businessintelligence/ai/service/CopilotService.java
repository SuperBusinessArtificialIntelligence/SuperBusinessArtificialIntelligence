package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;

@Service
public class CopilotService {
    public String chat(String question, Long userId) { return "Copilot response to: " + question; }
}
