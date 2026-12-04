package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.ExpeditionSummaryDto;
import com.nuitinfo.explorer.service.ExpeditionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/expedition")
public class ExpeditionController {

    private final ExpeditionService expeditionService;

    public ExpeditionController(ExpeditionService expeditionService) {
        this.expeditionService = expeditionService;
    }

    @GetMapping("/current")
    public ExpeditionSummaryDto getCurrent() {
        return expeditionService.getCurrentSummary();
    }
}
