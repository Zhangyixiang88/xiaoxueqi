import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { adminApi } from '@/services/admin';
import { useAuth } from '@/hooks/useAuth';
import { formatDate } from '@/utils/format';
import type { AuditLogVO } from '@/types/common';

export default function AuditLogPage() {
  const { user } = useAuth();
  const [logs, setLogs] = useState<AuditLogVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [actionFilter, setActionFilter] = useState('');
  const [page, setPage] = useState(0);

  useEffect(() => {
    setLoading(true);
    adminApi.auditLogs({ action: actionFilter || undefined, page })
      .then(r => { if (r?.data) setLogs(r.data.content || []); }).catch(() => {}).finally(() => setLoading(false));
  }, [actionFilter, page]);

  if (!user || user.role !== 'ADMIN') return <div className="wrap py-10 text-center">🔒 无权访问</div>;

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5"><Link to="/admin/dashboard" className="text-primary hover:underline">管理后台</Link> <span className="mx-1.5">/</span> 审计日志</div>
      <h1 className="text-2xl font-bold mb-6">📝 审计日志</h1>

      <div className="flex gap-2 mb-6 flex-wrap">
        {['','CREATE','SUBMIT','APPROVE','REJECT','PUBLISH','DELETE','LOGIN','COMMENT','LIKE'].map(a => (
          <button key={a} onClick={() => { setActionFilter(a); setPage(0); }} className={`tag ${actionFilter === a ? 'on' : ''}`}>{a || '全部'}</button>
        ))}
      </div>

      <div className="card overflow-auto">
        {loading ? <div className="loading p-10" /> : logs.length === 0 ? <div className="p-10 text-center text-sm text-text-light">无匹配记录</div> : (
          <table className="tbl"><thead><tr><th>时间</th><th>用户</th><th>操作</th><th>目标类型</th><th>目标ID</th><th>详情</th></tr></thead><tbody>
            {logs.map(l => (
              <tr key={l.id}><td className="text-xs text-text-light">{formatDate(l.createdAt)}</td><td>{l.username}</td><td><span className="badge badge-info">{l.action}</span></td><td>{l.targetType}</td><td>{l.targetId}</td><td className="text-xs text-text-light max-w-[200px] truncate">{l.detail || '-'}</td></tr>
            ))}
          </tbody></table>
        )}
      </div>
      <div className="pager mt-4"><button disabled={page === 0} onClick={() => setPage(p => p - 1)}>上一页</button><button onClick={() => setPage(p => p + 1)}>下一页</button></div>
    </div>
  );
}
