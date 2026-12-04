package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.PlannedTaskEntity;
import com.nuitinfo.explorer.domain.entity.TaskChecklistStep;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.TaskPriority;
import com.nuitinfo.explorer.domain.enums.TaskStatus;
import com.nuitinfo.explorer.dto.OperationsDtos.CreateTaskRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.PlannedTaskDto;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.repository.PlannedTaskRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {

    private final PlannedTaskRepository taskRepository;
    private final ExpeditionService expeditionService;

    public TaskService(PlannedTaskRepository taskRepository, ExpeditionService expeditionService) {
        this.taskRepository = taskRepository;
        this.expeditionService = expeditionService;
    }

    @Transactional(readOnly = true)
    public List<PlannedTaskDto> listTasks(String filter) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        return taskRepository.findByExpeditionIdOrderByDueAtAsc(exp.getId()).stream()
                .map(task -> toDto(task, now))
                .filter(dto -> {
                    if ("OVERDUE".equalsIgnoreCase(filter)) {
                        return dto.status() == TaskStatus.EN_RETARD;
                    }
                    if ("TODAY".equalsIgnoreCase(filter)) {
                        LocalDate dueDate = dto.dueAt().atZone(ZoneOffset.UTC).toLocalDate();
                        return dueDate.equals(today);
                    }
                    return true;
                })
                .toList();
    }

    @Transactional
    public PlannedTaskDto addTask(CreateTaskRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<PlannedTaskEntity> existing = taskRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get(), Instant.now());
            }
        }

        PlannedTaskEntity entity = new PlannedTaskEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setTitle(request.title());
        entity.setCategory(request.category());
        entity.setRecurrence(request.recurrence());
        entity.setDueAt(request.dueAt());
        entity.setStatus(TaskStatus.A_FAIRE);
        entity.setPriority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM);
        entity.setSteps(request.steps() != null ? request.steps() : List.of());

        return toDto(taskRepository.save(entity), Instant.now());
    }

    @Transactional
    public PlannedTaskDto toggleStep(UUID taskId, String stepId) {
        PlannedTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche introuvable : " + taskId));

        boolean found = false;
        for (TaskChecklistStep step : task.getSteps()) {
            if (stepId.equals(step.getId())) {
                step.setDone(!step.isDone());
                found = true;
                break;
            }
        }
        if (!found) {
            throw new ResourceNotFoundException("Étape introuvable : " + stepId);
        }

        boolean allDone = !task.getSteps().isEmpty()
                && task.getSteps().stream().allMatch(TaskChecklistStep::isDone);
        if (allDone) {
            task.setStatus(TaskStatus.FAIT);
            task.setCompletedAt(Instant.now());
        } else if (task.getStatus() == TaskStatus.FAIT) {
            task.setStatus(TaskStatus.A_FAIRE);
            task.setCompletedAt(null);
        }

        return toDto(taskRepository.save(task), Instant.now());
    }

    @Transactional
    public PlannedTaskDto markCompleted(UUID taskId, String proofNote) {
        PlannedTaskEntity task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche introuvable : " + taskId));

        task.setStatus(TaskStatus.FAIT);
        task.setCompletedAt(Instant.now());
        if (proofNote != null) {
            task.setProofNote(proofNote);
        }
        return toDto(taskRepository.save(task), Instant.now());
    }

    @Transactional
    public void deleteTask(UUID taskId) {
        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Tâche introuvable : " + taskId);
        }
        taskRepository.deleteById(taskId);
    }

    @Transactional(readOnly = true)
    public long countOverdueTasks(UUID expeditionId) {
        Instant now = Instant.now();
        return taskRepository.findByExpeditionIdOrderByDueAtAsc(expeditionId).stream()
                .filter(t -> computeTaskStatus(t, now) == TaskStatus.EN_RETARD)
                .count();
    }

    public static TaskStatus computeTaskStatus(PlannedTaskEntity task, Instant now) {
        if (task.getStatus() == TaskStatus.FAIT || task.getCompletedAt() != null) {
            return TaskStatus.FAIT;
        }
        return now.isAfter(task.getDueAt()) ? TaskStatus.EN_RETARD : TaskStatus.A_FAIRE;
    }

    public PlannedTaskDto toDto(PlannedTaskEntity entity, Instant now) {
        return new PlannedTaskDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getTitle(),
                entity.getCategory(),
                entity.getRecurrence(),
                entity.getDueAt(),
                computeTaskStatus(entity, now),
                entity.getPriority(),
                entity.getSteps(),
                entity.getProofNote(),
                entity.getCompletedAt()
        );
    }
}
