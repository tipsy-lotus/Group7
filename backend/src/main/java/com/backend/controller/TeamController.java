package com.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.common.Result;
import com.backend.dto.AddTeamMemberRequest;
import com.backend.dto.CreateTeamRequest;
import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;
import com.backend.service.TeamService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * 团队管理Controller
 * 
 * 处理团队相关的HTTP请求
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
public class TeamController {

        private final TeamService teamService;

        /**
         * 创建团队
         * 
         * POST /api/teams
         * Authorization: Bearer {token}
         * 
         * 请求体：
         * {
         * "name": "团队名称",
         * "description": "团队描述（可选）"
         * }
         * 
         * 成功响应 (200)：
         * {
         * "code": 0,
         * "message": "创建团队成功",
         * "data": {
         * "id": 1,
         * "name": "团队名称",
         * "description": "团队描述",
         * "ownerId": 123,
         * "createdAt": "2026-05-04 10:00:00",
         * "updatedAt": "2026-05-04 10:00:00"
         * }
         * }
         */
        @PostMapping
        public ResponseEntity<Result<TeamResponse>> createTeam(
                        @Valid @RequestBody CreateTeamRequest request,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取用户ID（由JwtInterceptor设置）
                Long userId = (Long) httpRequest.getAttribute("userId");

                // 调用Service创建团队
                TeamResponse teamResponse = teamService.createTeam(
                                userId,
                                request.getName(),
                                request.getDescription());

                // 返回201 Created和响应数据
                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(Result.success("创建团队成功", teamResponse));
        }

        /**
         * 查询我加入的所有团队
         * 
         * GET /api/teams
         * Authorization: Bearer {token}
         * 
         * 成功响应 (200)：
         * {
         * "code": 0,
         * "message": "查询成功",
         * "data": [
         * {
         * "teamId": 1,
         * "teamName": "团队A",
         * "role": "OWNER"
         * },
         * {
         * "teamId": 2,
         * "teamName": "团队B",
         * "role": "MEMBER"
         * }
         * ]
         * }
         */
        @GetMapping
        public ResponseEntity<Result<List<MyTeamResponse>>> getMyTeams(HttpServletRequest httpRequest) {
                // 从请求头中获取用户ID（由JwtInterceptor设置）
                Long userId = (Long) httpRequest.getAttribute("userId");

                // 调用Service查询用户的所有团队
                List<MyTeamResponse> myTeams = teamService.getMyTeams(userId);

                // 返回200 OK和响应数据
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("查询成功", myTeams));
        }

        /**
         * 查看团队成员列表
         * 
         * GET /api/teams/{teamId}/members
         * Authorization: Bearer {token}
         * 
         * 成功响应 (200)：
         * {
         * "code": 0,
         * "message": "success",
         * "data": [
         * {
         * "userId": 1,
         * "username": "owner1",
         * "role": "OWNER"
         * },
         * {
         * "userId": 2,
         * "username": "admin1",
         * "role": "ADMIN"
         * },
         * {
         * "userId": 3,
         * "username": "member1",
         * "role": "MEMBER"
         * }
         * ]
         * }
         */
        @GetMapping("/{teamId}/members")
        public ResponseEntity<Result<List<TeamMemberResponse>>> getTeamMembers(
                        @PathVariable Long teamId,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取用户ID（由JwtInterceptor设置）
                Long userId = (Long) httpRequest.getAttribute("userId");

                // 调用Service查询团队成员列表
                List<TeamMemberResponse> members = teamService.getTeamMembers(teamId, userId);

                // 返回200 OK和响应数据
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("success", members));
        }

        /**
         * 添加团队成员
         * 
         * POST /api/teams/{teamId}/members
         * Authorization: Bearer {token}
         * 
         * 请求体：
         * {
         * "userId": 2
         * }
         * 
         * 权限要求：仅Owner可以添加成员
         * 
         * 成功响应 (200)：
         * {
         * "code": 0,
         * "message": "添加成员成功",
         * "data": null
         * }
         */
        @PostMapping("/{teamId}/members")
        public ResponseEntity<Result<Void>> addTeamMember(
                        @PathVariable Long teamId,
                        @Valid @RequestBody AddTeamMemberRequest request,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取用户ID（由JwtInterceptor设置）
                Long userId = (Long) httpRequest.getAttribute("userId");

                // 调用Service添加团队成员
                teamService.addTeamMember(teamId, userId, request.getUserId());

                // 返回200 OK
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("添加成员成功", null));
        }
}
