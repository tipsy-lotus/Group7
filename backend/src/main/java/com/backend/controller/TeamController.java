package com.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.common.Result;
import com.backend.dto.AddTeamMemberRequest;
import com.backend.dto.CreateTeamRequest;
import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;
import com.backend.dto.UpdateTeamMemberRoleRequest;
import com.backend.entity.User;
import com.backend.exception.NotFoundException;
import com.backend.repository.UserRepository;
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
        private final UserRepository userRepository;

        /**
         * 创建团队
         * 
         * POST /api/teams
         * Authorization: Bearer {token}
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
         * GET /api/teams/my
         * Authorization: Bearer {token}
         */
        @GetMapping("/my")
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
         * 通过用户名精确检索添加成员（需要输入完整的用户名）
         * 示例请求体: { "username": "john_doe" }
         */
        @PostMapping("/{teamId}/members")
        public ResponseEntity<Result<Void>> addTeamMember(
                        @PathVariable Long teamId,
                        @Valid @RequestBody AddTeamMemberRequest request,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取用户ID（由JwtInterceptor设置）
                Long userId = (Long) httpRequest.getAttribute("userId");

                // 通过用户名精确检索查询用户ID
                User member = userRepository.findByUsername(request.getUsername())
                                .orElseThrow(() -> new NotFoundException("用户不存在"));

                // 调用Service添加团队成员
                teamService.addTeamMember(teamId, userId, member.getId());

                // 返回200 OK
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("添加成员成功", null));
        }

        /**
         * 修改团队成员角色
         * 
         * PUT /api/teams/{teamId}/members/{userId}/role
         * Authorization: Bearer {token}
         */
        @PutMapping("/{teamId}/members/{userId}/role")
        public ResponseEntity<Result<Void>> updateMemberRole(
                        @PathVariable Long teamId,
                        @PathVariable Long userId,
                        @Valid @RequestBody UpdateTeamMemberRoleRequest request,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取操作者用户ID（由JwtInterceptor设置）
                Long operatorId = (Long) httpRequest.getAttribute("userId");

                // 调用Service修改成员角色
                // 参数顺序：teamId, 操作者ID, 被修改的成员ID, 新角色
                teamService.updateMemberRole(teamId, operatorId, userId, request.getRole());

                // 返回200 OK
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("角色修改成功", null));
        }

        /**
         * 删除团队成员
         * 
         * DELETE /api/teams/{teamId}/members/{userId}
         * Authorization: Bearer {token}
         * 权限要求：仅 Owner
         */
        @DeleteMapping("/{teamId}/members/{userId}")
        public ResponseEntity<Result<Void>> deleteMember(
                        @PathVariable Long teamId,
                        @PathVariable Long userId,
                        HttpServletRequest httpRequest) {

                // 从请求头中获取操作者用户ID（由JwtInterceptor设置）
                Long operatorId = (Long) httpRequest.getAttribute("userId");

                // 调用Service删除成员
                // 参数顺序：teamId, 操作者ID, 被删除的成员ID
                teamService.deleteMember(teamId, operatorId, userId);

                // 返回200 OK
                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("成员删除成功", null));
        }
}
