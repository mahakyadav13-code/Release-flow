// Mirrors the Java DTOs in the ReleaseFlow backend (com.miniarm.dto.response).
// The Java package name is preserved for source stability; the user-facing brand is ReleaseFlow.

export type Role = "ADMIN" | "DEVELOPER" | "VIEWER";

export type EnvironmentType = "DEV" | "STAGING" | "PROD";
export type EnvironmentStatus = "HEALTHY" | "DEGRADED" | "DOWN";

export type DeploymentStatus =
  | "PENDING"
  | "IN_PROGRESS"
  | "SUCCESS"
  | "FAILED"
  | "ROLLED_BACK";

export type AuditAction =
  | "USER_REGISTERED"
  | "USER_LOGGED_IN"
  | "USER_CREATED"
  | "USER_UPDATED"
  | "USER_DELETED"
  | "ORGANIZATION_CREATED"
  | "ORGANIZATION_UPDATED"
  | "ENVIRONMENT_CREATED"
  | "ENVIRONMENT_UPDATED"
  | "ENVIRONMENT_DELETED"
  | "STATUS_CHANGED"
  | "DEPLOY_TRIGGERED"
  | "DEPLOY_STATUS_CHANGED"
  | "DEPLOY_SUCCEEDED"
  | "DEPLOY_FAILED"
  | "ROLLBACK_TRIGGERED";

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  userId: string;
  fullName: string;
  email: string;
  role: Role;
  organizationId: string;
  organizationSlug: string;
}

export interface UserDTO {
  id: string;
  fullName: string;
  email: string;
  role: Role;
  enabled: boolean;
  organizationId: string;
  createdAt: string;
  updatedAt: string;
}

export interface EnvironmentDTO {
  id: string;
  name: string;
  type: EnvironmentType;
  status: EnvironmentStatus;
  endpointUrl: string | null;
  organizationId: string;
  createdAt: string;
  updatedAt: string;
}

export interface DeploymentResponseDTO {
  id: string;
  serviceName: string;
  version: string;
  commitSha: string | null;
  notes: string | null;
  status: DeploymentStatus;
  startedAt: string | null;
  completedAt: string | null;
  durationMs: number | null;
  environmentId: string;
  environmentName: string | null;
  organizationId: string;
  triggeredByUserId: string | null;
  rollbackOfId: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface DeploymentStatsResponseDTO {
  total: number;
  successRate: number;
  averageDurationMs: number | null;
  countsByStatus: Partial<Record<DeploymentStatus, number>>;
  recentFailures: DeploymentResponseDTO[];
}

export interface AuditLogDTO {
  id: string;
  action: AuditAction;
  targetType: string | null;
  targetId: string | null;
  metadata: string | null;
  ipAddress: string | null;
  organizationId: string | null;
  userId: string | null;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: { field: string; rejectedValue: unknown; message: string }[];
}
