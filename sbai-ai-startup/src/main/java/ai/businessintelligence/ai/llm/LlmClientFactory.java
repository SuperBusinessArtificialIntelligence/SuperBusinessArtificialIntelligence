package ai.businessintelligence.ai.llm;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class LlmClientFactory {
    @Autowired private List<LlmClient> clients;
    public LlmClient getClient(String type) { return clients.stream().filter(c -> c.getClass().getSimpleName().toLowerCase().contains(type.toLowerCase())).findFirst().orElse(clients.isEmpty() ? null : clients.get(0)); }
}
