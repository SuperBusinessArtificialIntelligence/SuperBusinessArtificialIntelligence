package ai.businessintelligence.ai.llm;

import lombok.Data;
import java.util.Map;

@Data
public class ToolCallResult {
    private String name;
    private Map<String,Object> arguments;
    private String result;
}
