package com.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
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
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 团队管理 Controller
 */
@RestController
@RequestMapping("/api/teams")
@RequiredArgsConstructor
@Validated
public class TeamController {

        private final TeamService teamService;
        private final UserRepository userRepository;

        /**
         * 创建团队
         */
        @PostMapping
        public ResponseEntity<Result<TeamResponse>> createTeam(
                        @Valid @RequestBody CreateTeamRequest request,
                        HttpServletRequest httpRequest) {

                Long userId = (Long) httpRequest.getAttribute("userId");

                TeamResponse teamResponse = teamService.createTeam(
                                userId,
                                request.getName(),
                                request.getDescription());

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(Result.success("创建团队成功", teamResponse));
        }

        /**
         * 查看我加入的所有团队
         */
        @GetMapping("/my")
        public ResponseEntity<Result<List<MyTeamResponse>>> getMyTeams(HttpServletRequest httpRequest) {
                Long userId = (Long) httpRequest.getAttribute("userId");

                List<MyTeamResponse> myTeams = teamService.getMyTeams(userId);

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("查询成功", myTeams));
        }

        /**
         * 查看团队成员列表
         */
        @GetMapping("/{teamId}/members")
        public ResponseEntity<Result<List<TeamMemberResponse>>> getTeamMembers(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        HttpServletRequest httpRequest) {

                Long userId = (Long) httpRequest.getAttribute("userId");

                List<TeamMemberResponse> members = teamService.getTeamMembers(teamId, userId);

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("success", members));
        }

        /**
         * 添加团队成员
         */
        @PostMapping("/{teamId}/members")
        public ResponseEntity<Result<Void>> addTeamMember(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        @Valid @RequestBody AddTeamMemberRequest request,
                        HttpServletRequest httpRequest) {

                Long userId = (Long) httpRequest.getAttribute("userId");

                User member = userRepository.findByUsername(request.getUsername())
                                .orElseThrow(() -> new NotFoundException("用户不存在"));

                teamService.addTeamMember(teamId, userId, member.getId());

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("添加成员成功", null));
        }

        /**
         * 修改团队成员角色
         */
        @PutMapping("/{teamId}/members/{userId}/role")
        public ResponseEntity<Result<Void>> updateMemberRole(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        @PathVariable @Min(value = 1, message = "用户ID必须大于0") Long userId,
                        @Valid @RequestBody UpdateTeamMemberRoleRequest request,
                        HttpServletRequest httpRequest) {

                Long operatorId = (Long) httpRequest.getAttribute("userId");

                teamService.updateMemberRole(teamId, operatorId, userId, request.getRole());

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("角色修改成功", null));
        }

        /**
         * 删除团队成员
         */
        @DeleteMapping("/{teamId}/members/{userId}")
        public ResponseEntity<Result<Void>> deleteMember(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        @PathVariable @Min(value = 1, message = "用户ID必须大于0") Long userId,
                        HttpServletRequest httpRequest) {

                Long operatorId = (Long) httpRequest.getAttribute("userId");

                teamService.deleteMember(teamId, operatorId, userId);

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("成员删除成功", null));
        }

        /**
         * 成员主动离开团队
         */
        @PostMapping("/{teamId}/leave")
        public ResponseEntity<Result<Void>> leaveTeam(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        HttpServletRequest httpRequest) {

                Long userId = (Long) httpRequest.getAttribute("userId");

                teamService.leaveTeam(teamId, userId);

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("已成功离开团队", null));
        }

        /**
         * Owner 解散团队
         */
        @PostMapping("/{teamId}/dissolve")
        public ResponseEntity<Result<Void>> dissolveTeam(
                        @PathVariable @Min(value = 1, message = "团队ID必须大于0") Long teamId,
                        HttpServletRequest httpRequest) {

                Long userId = (Long) httpRequest.getAttribute("userId");

                teamService.dissolveTeam(teamId, userId);

                return ResponseEntity
                                .status(HttpStatus.OK)
                                .body(Result.success("团队已解散", null));
        }
}
