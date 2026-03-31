export interface LoginData {
  token: string;
  userId: number;
  username: string;
}

export interface RegisterData {
  username: string;
  password: string;
}

export type LoginRequestData = RegisterData;
