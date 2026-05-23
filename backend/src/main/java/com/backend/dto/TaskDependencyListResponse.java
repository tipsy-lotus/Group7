package com.backend.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDependencyListResponse {
    private List<TaskDependencyResponse> predecessors;
    private List<TaskDependencyResponse> successors;
}