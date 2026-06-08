package com.backend.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.backend.config.JwtInterceptor;
import com.backend.dto.AddTeamMemberRequest;
import com.backend.dto.CreateTeamRequest;
import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;
import com.backend.dto.UpdateTeamMemberRoleRequest;
import com.backend.entity.TeamMember.Role;
import com.backend.entity.User;
import com.backend.exception.ForbiddenException;
import com.backend.repository.UserRepository;
import com.backend.service.TeamService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@WebMvcTest(TeamController.class)
class TeamControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeamService teamService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtInterceptor jwtInterceptor;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final Long operatorId = 1L;

    @BeforeEach
    void setUp() throws Exception {
        when(jwtInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    @Test
    @DisplayName("Lab2 regression - create team successfully")
    void createTeam_ShouldReturnCreatedTeam() throws Exception {
        CreateTeamRequest request = new CreateTeamRequest();
        request.setName("Lab4 Team");
        request.setDescription("Regression test team");

        TeamResponse response = new TeamResponse(
                10L,
                "Lab4 Team",
                "Regression test team",
                operatorId,
                LocalDateTime.now(),
                LocalDateTime.now());

        when(teamService.createTeam(operatorId, "Lab4 Team", "Regression test team"))
                .thenReturn(response);

        mockMvc.perform(post("/api/teams")
                        .requestAttr("userId", operatorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(10L))
                .andExpect(jsonPath("$.data.name").value("Lab4 Team"))
                .andExpect(jsonPath("$.data.ownerId").value(operatorId));

        verify(teamService, times(1)).createTeam(operatorId, "Lab4 Team", "Regression test team");
    }

    @Test
    @DisplayName("Lab2 regression - list my teams successfully")
    void getMyTeams_ShouldReturnJoinedTeams() throws Exception {
        List<MyTeamResponse> teams = List.of(
                new MyTeamResponse(10L, "Owner Team", Role.OWNER),
                new MyTeamResponse(11L, "Member Team", Role.MEMBER));

        when(teamService.getMyTeams(operatorId)).thenReturn(teams);

        mockMvc.perform(get("/api/teams/my")
                        .requestAttr("userId", operatorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].teamId").value(10L))
                .andExpect(jsonPath("$.data[0].teamName").value("Owner Team"))
                .andExpect(jsonPath("$.data[0].role").value("OWNER"))
                .andExpect(jsonPath("$.data[1].teamId").value(11L))
                .andExpect(jsonPath("$.data[1].role").value("MEMBER"));

        verify(teamService, times(1)).getMyTeams(operatorId);
    }

    @Test
    @DisplayName("Lab2 regression - list team members successfully")
    void getTeamMembers_ShouldReturnMembers() throws Exception {
        Long teamId = 10L;
        List<TeamMemberResponse> members = List.of(
                new TeamMemberResponse(1L, "owner_user", Role.OWNER),
                new TeamMemberResponse(2L, "member_user", Role.MEMBER));

        when(teamService.getTeamMembers(teamId, operatorId)).thenReturn(members);

        mockMvc.perform(get("/api/teams/{teamId}/members", teamId)
                        .requestAttr("userId", operatorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].userId").value(1L))
                .andExpect(jsonPath("$.data[0].username").value("owner_user"))
                .andExpect(jsonPath("$.data[0].role").value("OWNER"))
                .andExpect(jsonPath("$.data[1].userId").value(2L))
                .andExpect(jsonPath("$.data[1].role").value("MEMBER"));

        verify(teamService, times(1)).getTeamMembers(teamId, operatorId);
    }

    @Test
    @DisplayName("Lab2 regression - owner adds team member successfully")
    void addTeamMember_ShouldReturnSuccess() throws Exception {
        Long teamId = 10L;
        User targetUser = new User("new_member", "encoded-password");
        targetUser.setId(2L);

        AddTeamMemberRequest request = new AddTeamMemberRequest();
        request.setUsername("new_member");

        when(userRepository.findByUsername("new_member")).thenReturn(Optional.of(targetUser));
        doNothing().when(teamService).addTeamMember(teamId, operatorId, 2L);

        mockMvc.perform(post("/api/teams/{teamId}/members", teamId)
                        .requestAttr("userId", operatorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(userRepository, times(1)).findByUsername("new_member");
        verify(teamService, times(1)).addTeamMember(teamId, operatorId, 2L);
    }

    @Test
    @DisplayName("Lab2 regression - owner updates member role successfully")
    void updateMemberRole_ShouldReturnSuccess() throws Exception {
        Long teamId = 10L;
        Long memberId = 2L;
        UpdateTeamMemberRoleRequest request = new UpdateTeamMemberRoleRequest();
        request.setRole(Role.ADMIN);

        doNothing().when(teamService).updateMemberRole(teamId, operatorId, memberId, Role.ADMIN);

        mockMvc.perform(put("/api/teams/{teamId}/members/{userId}/role", teamId, memberId)
                        .requestAttr("userId", operatorId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(teamService, times(1)).updateMemberRole(teamId, operatorId, memberId, Role.ADMIN);
    }

    @Test
    @DisplayName("Lab2 regression - non-owner cannot remove member")
    void deleteMember_WithoutPermission_ShouldReturn403() throws Exception {
        Long teamId = 10L;
        Long memberId = 2L;

        doThrow(new ForbiddenException("No permission to operate team member"))
                .when(teamService).deleteMember(teamId, operatorId, memberId);

        mockMvc.perform(delete("/api/teams/{teamId}/members/{userId}", teamId, memberId)
                        .requestAttr("userId", operatorId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("No permission to operate team member"));

        verify(teamService, times(1)).deleteMember(teamId, operatorId, memberId);
    }
}
