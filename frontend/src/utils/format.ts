export function formatDate(s: string | null | undefined): string {
  if (!s) return '';
  const d = new Date(s);
  return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')} ${String(d.getHours()).padStart(2,'0')}:${String(d.getMinutes()).padStart(2,'0')}`;
}
export function formatSize(bytes: number | null | undefined): string {
  if (!bytes) return '0 B';
  const u = ['B','KB','MB','GB']; let i = 0; let sz = bytes;
  while (sz >= 1024 && i < u.length - 1) { sz /= 1024; i++; }
  return sz.toFixed(i > 0 ? 1 : 0) + ' ' + u[i];
}
export function formatCount(n: number): string {
  if (n >= 10000) return (n / 10000).toFixed(1) + '万';
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k';
  return String(n);
}
export function statusBadge(status: string): { cls: string; text: string } {
  const m: Record<string, { cls: string; text: string }> = {
    DRAFT: { cls: 'badge-info', text: '草稿' },
    PENDING_REVIEW: { cls: 'badge-warn', text: '待审核' },
    UNDER_REVIEW: { cls: 'badge-info', text: '审核中' },
    PUBLISHED: { cls: 'badge-ok', text: '已发布' },
    REJECTED: { cls: 'badge-err', text: '已驳回' },
    APPROVED: { cls: 'badge-ok', text: '已通过' },
    DELETED: { cls: 'badge-gray', text: '已删除' },
    OPEN: { cls: 'badge-ok', text: '进行中' },
    CLOSED: { cls: 'badge-err', text: '已关闭' },
    SUBMISSION_CLOSED: { cls: 'badge-err', text: '已截止' },
    LOTTERY: { cls: 'badge-warn', text: '抽签中' },
    REVIEWING: { cls: 'badge-warn', text: '评审中' },
    COMPLETED: { cls: 'badge-info', text: '已完成' },
  };
  return m[status] || { cls: 'badge-info', text: status };
}
export const FILE_TYPE_ICONS: Record<string, string> = {
  'video/mp4': '\u{1F3AC}', 'video/avi': '\u{1F3AC}', 'video/quicktime': '\u{1F3AC}',
  'application/pdf': '\u{1F4D5}', 'application/msword': '\u{1F4D8}',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document': '\u{1F4D8}',
  'application/vnd.ms-powerpoint': '\u{1F4D9}',
  'application/vnd.openxmlformats-officedocument.presentationml.presentation': '\u{1F4D9}',
  'image/jpeg': '\u{1F5BC}', 'image/png': '\u{1F5BC}', 'image/webp': '\u{1F5BC}',
  'application/zip': '\u{1F4E6}', 'audio/mpeg': '\u{1F3B5}',
};
export function fileIcon(ft: string) { return FILE_TYPE_ICONS[ft] || '\u{1F4C4}'; }
