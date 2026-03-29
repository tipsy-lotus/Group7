package com.backend.dto;

import lombok.*;
import com.backend.entity.Task;
import org.springframework.data.domain.Page;

import java.util.List;

// 个人任务功能：分页任务响应
@Data
public class TaskPageResponse {
    private long total;
    private int page;
    private int size;
    private int totalPages;
    private List<TaskResponse> tasks;

    public TaskPageResponse(Page<Task> page, List<TaskResponse> tasks) {
        this.total = page.getTotalElements();
        this.page = page.getNumber() + 1;
        this.size = page.getSize();
        this.totalPages = page.getTotalPages();
        this.tasks = tasks;
    }
}
