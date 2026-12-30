export interface UserProfile {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  status: 'ACTIVE' | 'DISABLED' | 'LOCKED';
  roles: string[];
  permissions: string[];
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: UserProfile;
}

export interface ApiErrorPayload {
  timestamp?: string;
  status: number;
  error?: string;
  code: string;
  message: string;
  path?: string;
  correlationId?: string | null;
  fieldErrors?: Record<string, string> | null;
}

export interface LoginCredentials {
  email: string;
  password: string;
}
