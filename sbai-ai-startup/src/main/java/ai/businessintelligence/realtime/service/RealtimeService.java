package ai.businessintelligence.realtime.service;

import ai.businessintelligence.realtime.entity.RealtimeSubscription;
import ai.businessintelligence.realtime.dao.RealtimeDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RealtimeService {
    @Autowired private RealtimeDao realtimeDao;
    public RealtimeSubscription subscribe(RealtimeSubscription s) { realtimeDao.insert(s); return s; }
    public void unsubscribe(Long id) { realtimeDao.delete(id); }
    public List<RealtimeSubscription> list() { return realtimeDao.findAll(); }
    public List<RealtimeSubscription> listAllSubscriptions() { return realtimeDao.findAll(); }
    public void pause(Long id) {}
    public void resume(Long id) {}
    public void publish(String topic, Object payload) {}
    public void broadcast(Object payload) {}
}
