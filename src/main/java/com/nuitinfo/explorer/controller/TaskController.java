package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.CompleteTaskRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.CreateTaskRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.PlannedTaskDto;
import com.nuitinfo.explorer.service.TaskService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public List<PlannedTaskDto> listTasks(@RequestParam(required = false, defaultValue = "ALL") String filter) {
        return taskService.listTasks(filter);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public PlannedTaskDto addTask(@Valid @RequestBody CreateTaskRequest request) {
        return taskService.addTask(request);
    }

    @PatchMapping("/{id}/steps/{stepId}")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public PlannedTaskDto toggleStep(@PathVariable UUID id, @PathVariable String stepId) {
        return taskService.toggleStep(id, stepId);
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public PlannedTaskDto markCompleted(
            @PathVariable UUID id,
            @RequestBody(required = false) CompleteTaskRequest request) {
        return taskService.markCompleted(id, request != null ? request.proofNote() : null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public ResponseEntity<Void> deleteTask(@PathVariable UUID id) {
        taskService.deleteTask(id);
        return ResponseEntity.noContent().build();
    }
}
