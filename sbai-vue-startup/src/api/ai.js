import request from './request';

export function createSession(data) {
    return request.post('/ai/sessions', data);
}

export function listSessions() {
    return request.get('/ai/sessions');
}

export function getSession(id) {
    return request.get(`/ai/sessions/${id}`);
}

export function deleteSession(id) {
    return request.delete(`/ai/sessions/${id}`);
}

export function sendMessage(id, data) {
    return request.post(`/ai/sessions/${id}/messages`, data);
}

export function getMessages(id) {
    return request.get(`/ai/sessions/${id}/messages`);
}

export function query(data) {
    return request.post('/ai/query', data);
}

export function forecast(params) {
    return request.get('/ai/forecast', { params });
}

export function attribution(params) {
    return request.get('/ai/attribution', { params });
}

export function nl2sql(body) {
    return request.post('/ai/nl2sql', body);
}

export function insightExplain(body) {
    return request.post('/ai/insights/explain', body);
}

export function insightAttribute(body) {
    return request.post('/ai/insights/attribute', body);
}

export function ragAsk(body) {
    return request.post('/ai/rag/ask', body);
}

export function copilotChat(body) {
    return request.post('/ai/copilot/chat', body);
}

export function investigate(body) {
    return request.post('/ai/investigate', body || {});
}

export function streamMessage(sessionId, query, { onToken, onDone, onError }) {
    const baseUrl = request.defaults.baseURL;
    const token = localStorage.getItem('token');
    const url = `${baseUrl}/ai/sessions/${sessionId}/stream?query=${encodeURIComponent(query)}`;

    const headers = {};
    if (token) {
        headers['Authorization'] = `Bearer ${token}`;
    }

    fetch(url, { headers })
        .then((response) => {
            if (!response.ok) {
                throw new Error(`HTTP ${response.status}`);
            }
            const reader = response.body.getReader();
            const decoder = new TextDecoder();
            let buffer = '';

            function read() {
                reader
                    .read()
                    .then(({ done, value }) => {
                        if (done) {
                            onDone && onDone();
                            return;
                        }
                        buffer += decoder.decode(value, { stream: true });
                        const lines = buffer.split('\n');
                        buffer = lines.pop();
                        for (const line of lines) {
                            if (line.startsWith('data:')) {
                                const data = line.substring(5).trim();
                                try {
                                    const parsed = JSON.parse(data);
                                    if (parsed.type === 'token') {
                                        onToken && onToken(parsed.content);
                                    } else if (parsed.type === 'done') {
                                        onDone && onDone(parsed.content);
                                        return;
                                    } else if (parsed.type === 'error') {
                                        onError && onError(new Error(parsed.content));
                                        return;
                                    }
                                } catch (e) {
                                    /* 忽略：静默探测失败 */
                                }
                            }
                        }
                        read();
                    })
                    .catch((err) => {
                        onError && onError(err);
                    });
            }
            read();
        })
        .catch((err) => {
            onError && onError(err);
        });
}
