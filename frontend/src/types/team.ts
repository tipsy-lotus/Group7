export type TeamRole = 'OWNER' | 'ADMIN' | 'MEMBER';

export interface Team {
  id: number;
  name: string;
  description?: string;
  ownerId: number;
  createdAt: string;
  updatedAt: string;
}

export interface MyTeam {
  teamId: number;
  teamName: string;
  role: TeamRole;
}

export interface TeamMember {
  userId: number;
  username: string;
  role: TeamRole;
}

export interface CreateTeamData {
  name: string;
  description?: string;
}

export interface AddTeamMemberData {
  username: string;
}

export interface UpdateTeamMemberRoleData {
  role: Extract<TeamRole, 'ADMIN' | 'MEMBER'>;
}
