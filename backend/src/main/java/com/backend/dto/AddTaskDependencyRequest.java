package com.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AddTaskDependencyRequest {

    @NotNull(message = "前置任务ID不能为空")
    @Min(value = 1, message = "前置任务ID必须大于0")
    private Long dependsOnTaskId;
}