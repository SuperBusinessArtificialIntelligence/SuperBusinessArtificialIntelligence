package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.entity.Nl2SqlResult;
import org.springframework.stereotype.Service;

@Service
public class Nl2SqlService {
    public Nl2SqlResult execute(Long dataSourceId, String question) { Nl2SqlResult r = new Nl2SqlResult(); r.setSql("SELECT * FROM sample_table"); r.setExplanation("Generated SQL for: " + question); return r; }
}
