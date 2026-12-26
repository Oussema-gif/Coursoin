import { apiClient, refreshSession } from "../../api/client";
import {
  setCurrentUser,
  setSession,
} from "./session";
import type {
  LoginResponse,
  UserSummary,
} from "./types";

export async function login(
  usernameOrEmail: string,
  password: string,
): Promise<LoginResponse> {
  const response = await apiClient.post<LoginResponse>(
    "/auth/login",
    {
      usernameOrEmail,
      password,
    },
  );

  setSession(
    response.data.tokens.accessToken,
    response.data.tokens.refreshToken,
    response.data.user,
  );

  return response.data;
}

export { refreshSession };

export async function getAuthenticatedUser(): Promise<UserSummary> {
  const response = await apiClient.get<UserSummary>("/users/me");

  setCurrentUser(response.data);

  return response.data;
}