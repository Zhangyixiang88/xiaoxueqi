package com.eduresource.component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class RankingWebSocketHandler {

    private final SimpMessagingTemplate messagingTemplate;

    public void broadcastRankingUpdate(Long competitionId, List<?> rankings) {
        String destination = "/topic/ranking/" + competitionId;
        messagingTemplate.convertAndSend(destination, rankings);
        log.info("Ranking broadcast sent to {} with {} entries", destination, rankings.size());
    }

    public void broadcastScoreUpdate(Long competitionId, Map<String, Object> scoreUpdate) {
        String destination = "/topic/ranking/" + competitionId + "/score";
        messagingTemplate.convertAndSend(destination, scoreUpdate);
    }
}
