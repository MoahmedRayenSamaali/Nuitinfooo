package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.AssistanceMessageDto;
import com.nuitinfo.explorer.dto.OperationsDtos.SendMessageRequest;
import com.nuitinfo.explorer.security.UserPrincipal;
import com.nuitinfo.explorer.service.AssistanceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/assistance/messages")
public class AssistanceController {

    private final AssistanceService assistanceService;

    public AssistanceController(AssistanceService assistanceService) {
        this.assistanceService = assistanceService;
    }

    @GetMapping
    public List<AssistanceMessageDto> listMessages() {
        return assistanceService.listMessages();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssistanceMessageDto sendMessage(
            @Valid @RequestBody SendMessageRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        String senderName = principal != null ? principal.getName() : request.senderRole().name();
        return assistanceService.sendMessage(request, senderName);
    }
}
