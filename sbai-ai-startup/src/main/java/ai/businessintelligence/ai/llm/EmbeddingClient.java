package ai.businessintelligence.ai.llm;

import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.List;

@Component
public class EmbeddingClient {
    public List<Double> embed(String text) { return Arrays.asList(0.1, 0.2, 0.3); }
}
