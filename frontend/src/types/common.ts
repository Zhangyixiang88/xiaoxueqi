export interface ApiResponse<T> { code: number; message: string; data: T; timestamp: number; }

export interface PageResponse<T> {
  content: T[]; totalElements: number; totalPages: number;
  number: number; size: number; first: boolean; last: boolean;
}

export type UserRole = 'ADMIN' | 'TEACHER' | 'STUDENT' | 'JUDGE';
export type ResourceStatus = 'DRAFT' | 'PENDING_REVIEW' | 'UNDER_REVIEW' | 'APPROVED' | 'PUBLISHED' | 'REJECTED' | 'DELETED';
export type CompetitionStatus = 'DRAFT' | 'OPEN' | 'SUBMISSION_CLOSED' | 'LOTTERY' | 'REVIEWING' | 'COMPLETED';

export interface UserVO {
  id: number; username: string; nickname: string; email: string;
  role: UserRole; avatar: string | null; enabled: boolean; createdAt: string;
}

export interface LoginVO { token: string; user: UserVO; }

export interface ResourceVO {
  id: number; title: string; description: string; filePath: string; fileSize: number;
  fileType: string; coverUrl: string | null; categoryId: number; categoryName: string;
  uploaderId: number; uploaderName: string; uploaderAvatar: string | null;
  status: ResourceStatus; rejectReason: string | null;
  viewCount: number; likeCount: number; commentCount: number; downloadCount: number;
  version: number; createdAt: string; publishedAt: string | null; liked?: boolean;
}

export interface ResourceDetailVO extends ResourceVO {
  tags: { id: number; name: string }[];
}

export interface WorkVO {
  id: number; title: string; description: string; workType: string; authorName?: string;
  coverUrl: string | null; categoryId: number; categoryName: string;
  creatorId: number; creatorName: string; status: string;
  viewCount: number; likeCount: number; commentCount: number;
  createdAt: string; updatedAt: string;
}

export interface WorkDetailVO extends WorkVO {
  tags: { id: number; name: string }[];
  files: { id: number; fileName: string; fileUrl: string; fileSize: number }[];
}

export interface CategoryVO { id: number; name: string; parentId: number | null; }
export interface TagVO { id: number; name: string; categoryId?: number; }

export interface CommentVO {
  id: number; targetId: number; targetType: string; content: string;
  userId: number; username: string; userAvatar: string | null;
  parentId: number | null; replies: CommentVO[]; replyCount: number;
  likeCount: number; isDeleted: boolean; createdAt: string;
}

export interface CompetitionVO {
  id: number; title: string; description: string; coverUrl: string | null;
  status: CompetitionStatus; startTime: string; endTime: string;
  submissionCount: number; judgeCount: number;
}

export interface AuditLogVO {
  id: number; userId: number; username: string; action: string; targetType: string;
  targetId: number; ipAddress: string; detail: string; createdAt: string;
}
