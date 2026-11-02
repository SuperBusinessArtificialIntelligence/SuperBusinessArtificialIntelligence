package ai.businessintelligence.ai.service;

import org.springframework.stereotype.Service;
import java.util.HashMap;
import java.util.Map;

@Service
public class ToolExecutor {
    public Map<String,Object> execute(String toolName, Map<String,Object> args, Long userId) { Map<String,Object> r = new HashMap<>(); r.put("tool", toolName); r.put("result", "executed"); return r; }
}
