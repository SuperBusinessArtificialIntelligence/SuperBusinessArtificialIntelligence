package ai.businessintelligence.notification.entity;

import lombok.Data;

@Data
public class WebSocketMessage {
    private String type;
    private Object payload;
    private Long timestamp;
    public WebSocketMessage() { this.timestamp = System.currentTimeMillis(); }

    public WebSocketMessage(String type, Object payload) { this.type = type; this.payload = payload; this.timestamp = System.currentTimeMillis(); }

}
