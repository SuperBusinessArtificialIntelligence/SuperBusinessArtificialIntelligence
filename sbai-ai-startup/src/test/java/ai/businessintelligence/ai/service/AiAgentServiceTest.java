package ai.businessintelligence.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ai.businessintelligence.ai.dao.AiMessageDao;
import ai.businessintelligence.ai.dao.AiSessionDao;
import ai.businessintelligence.ai.entity.AiMessage;
import ai.businessintelligence.ai.entity.AiSession;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AiAgentServiceTest {

    @Mock private AiSessionDao aiSessionDao;
    @Mock private AiMessageDao aiMessageDao;
    @InjectMocks private AiAgentService aiAgentService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(aiAgentService, "aiSessionDao", aiSessionDao);
        ReflectionTestUtils.setField(aiAgentService, "aiMessageDao", aiMessageDao);
    }

    @Test
    @DisplayName("创建会话：落库并返回带默认状态的会话")
    void createSessionPersistsDefaults() {
        when(aiSessionDao.insert(any(AiSession.class))).thenReturn(1);

        AiSession session = aiAgentService.createSession(7L, "分析销售", "copilot");

        assertThat(session.getUserId()).isEqualTo(7L);
        assertThat(session.getTitle()).isEqualTo("分析销售");
        assertThat(session.getAgentType()).isEqualTo("copilot");
        assertThat(session.getStatus()).isEqualTo(1);
        assertThat(session.getCreatedBy()).isEqualTo("7");
        verify(aiSessionDao).insert(session);
    }

    @Test
    @DisplayName("发送消息：用户消息与助手回复均落库，回复带前缀")
    void sendMessagePersistsUserAndReply() {
        when(aiMessageDao.insert(any(AiMessage.class))).thenReturn(1);

        AiMessage reply = aiAgentService.sendMessage(3L, "本月销售额多少");

        assertThat(reply.getSessionId()).isEqualTo(3L);
        assertThat(reply.getRole()).isEqualTo("assistant");
        assertThat(reply.getContent()).isEqualTo("AI response to: 本月销售额多少");
        verify(aiMessageDao, times(2)).insert(any(AiMessage.class));
    }

    @Test
    @DisplayName("会话列表与消息列表透传 DAO 结果")
    void listsDelegateToDao() {
        AiSession session = new AiSession();
        session.setId(1L);
        when(aiSessionDao.findAll()).thenReturn(List.of(session));
        AiMessage message = new AiMessage();
        message.setId(2L);
        when(aiMessageDao.findBySessionId(1L)).thenReturn(List.of(message));

        assertThat(aiAgentService.listSessions(7L)).containsExactly(session);
        assertThat(aiAgentService.getMessages(1L)).containsExactly(message);
    }

    @Test
    @DisplayName("删除会话委托 DAO 软删除")
    void deleteSessionDelegates() {
        aiAgentService.deleteSession(9L);
        verify(aiSessionDao).delete(9L);
    }
}
