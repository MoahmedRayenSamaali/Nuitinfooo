package com.nuitinfo.explorer.realtime;

import com.nuitinfo.explorer.dto.AlertDtos.AlertDto;
import com.nuitinfo.explorer.dto.OperationsDtos.AssistanceMessageDto;
import com.nuitinfo.explorer.dto.OperationsDtos.EmergencyEventDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.GeoPositionDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.VigilanceScoreDto;
import java.util.UUID;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class RealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimePublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishAlert(UUID expeditionId, AlertDto alert) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/alerts", alert);
    }

    public void publishSos(UUID expeditionId, EmergencyEventDto sos) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/sos", sos);
    }

    public void publishLocation(UUID expeditionId, GeoPositionDto position) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/locations", position);
    }

    public void publishRobot(UUID expeditionId, Object robotPayload) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/robots", robotPayload);
    }

    public void publishVigilance(UUID expeditionId, VigilanceScoreDto score) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/vigilance", score);
    }

    public void publishMessage(UUID expeditionId, AssistanceMessageDto message) {
        messagingTemplate.convertAndSend("/topic/expeditions/" + expeditionId + "/messages", message);
    }
}
