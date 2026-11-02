package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;

@Service
public class ReportInsightService {
    public String generate(String title, Object data) { return "Report insight for: " + title; }
}
