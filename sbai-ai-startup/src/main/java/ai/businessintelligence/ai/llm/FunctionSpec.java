package ai.businessintelligence.ai.llm;

import lombok.Data;
import java.util.Map;

@Data
public class FunctionSpec {
    private String name;
    private String description;
    private Map<String,Object> parameters;
}
