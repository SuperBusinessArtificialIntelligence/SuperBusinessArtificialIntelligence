package ai.businessintelligence.ai.service;

import ai.businessintelligence.ai.entity.AiSession;
import ai.businessintelligence.ai.entity.AiMessage;
import ai.businessintelligence.ai.dao.AiSessionDao;
import ai.businessintelligence.ai.dao.AiMessageDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AiAgentService {
    @Autowired private AiSessionDao aiSessionDao;
    @Autowired private AiMessageDao aiMessageDao;
    public AiSession createSession(Long userId, String title, String agentType) { AiSession s = new AiSession(); s.setUserId(userId); s.setTitle(title); s.setAgentType(agentType); s.setStatus(1); s.setCreatedBy(String.valueOf(userId)); aiSessionDao.insert(s); return s; }
    public List<AiSession> listSessions(Long userId) { return aiSessionDao.findAll(); }
    public AiSession getSession(Long id) { return aiSessionDao.findById(id); }
    public void deleteSession(Long id) { aiSessionDao.delete(id); }
    public AiMessage sendMessage(Long sessionId, String content) { AiMessage msg = new AiMessage(); msg.setSessionId(sessionId); msg.setRole("user"); msg.setMessageType("text"); msg.setContent(content); aiMessageDao.insert(msg); AiMessage reply = new AiMessage(); reply.setSessionId(sessionId); reply.setRole("assistant"); reply.setMessageType("text"); reply.setContent("AI response to: " + content); aiMessageDao.insert(reply); return reply; }
    public List<AiMessage> getMessages(Long sessionId) { return aiMessageDao.findBySessionId(sessionId); }
}
