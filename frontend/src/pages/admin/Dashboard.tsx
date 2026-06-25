import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { adminApi } from '@/services/admin';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { formatDate, statusBadge } from '@/utils/format';
import type { AuditLogVO } from '@/types/common';

export default function AdminDashboard() {
  const { user } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const [queue, setQueue] = useState<any[]>([]);
  const [logs, setLogs] = useState<AuditLogVO[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user || user.role !== 'ADMIN') return;
    Promise.all([
      adminApi.reviewQueue({ page: 0 }),
      adminApi.auditLogs({ page: 0 }),
    ]).then(([qRes, lRes]) => {
      if (qRes?.data) setQueue(qRes.data.content || []);
      if (lRes?.data) setLogs(lRes.data.content || []);
    }).catch(() => {}).finally(() => setLoading(false));
  }, [user]);

  if (!user || user.role !== 'ADMIN') return (
    <div className="wrap py-10"><div className="no-access text-center py-24"><div className="text-7xl mb-5">🔒</div><h2 className="text-2xl font-bold mb-2">无权访问</h2><p className="text-sm text-text-light mb-6">此页面仅限管理员访问</p><Link to="/" className="btn btn-fill">返回首页</Link></div></div>
  );

  return (
    <div className="wrap py-8">
      <h1 className="text-3xl font-bold text-primary mb-6">管理后台</h1>

      {/* Stats row */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-7">
        {[{ icon: '📋', n: queue.length, l: '待审核', c: 's1' },{ icon: '🏆', n: 0, l: '活跃竞赛', c: 's2' },{ icon: '✅', n: logs.length, l: '今日操作', c: 's3' },{ icon: '📈', n: 1250, l: '注册用户', c: 's4' }].map((s, i) => (
          <div key={i} className="card p-6 flex items-center gap-4 card-hover">
            <div className={`w-[52px] h-[52px] rounded-xl flex items-center justify-center text-2xl flex-shrink-0 ${s.c}`}
              style={{ background: ['var(--primary-l)','var(--gold-l)','rgba(60,157,78,0.1)','var(--red-l)'][i], color: ['var(--primary)','var(--gold)','var(--ok)','var(--red)'][i] }}>{s.icon}</div>
            <div><div className="text-[28px] font-bold">{s.n}</div><div className="text-xs text-text-light">{s.l}</div></div>
          </div>
        ))}
      </div>

      {/* Quick actions */}
      <div className="flex flex-wrap gap-3 mb-7">
        {[{ to: '/admin/review', icon: '📋', label: '审核队列', hint: '审核待处理的资源' },{ to: '/admin/competition', icon: '🏆', label: '竞赛管理', hint: '创建和管理竞赛' },{ to: '/admin/audit', icon: '📝', label: '审计日志', hint: '查看操作记录' },{ to: '/admin/roles', icon: '👥', label: '角色管理', hint: '管理用户角色' }].map(a => (
          <Link key={a.to} to={a.to} className="card p-5 flex flex-col items-center gap-2 text-center flex-1 min-w-[120px] card-hover">
            <span className="text-3xl">{a.icon}</span><span className="text-sm font-semibold">{a.label}</span><span className="text-[11px] text-text-light">{a.hint}</span>
          </Link>
        ))}
      </div>

      {/* Review queue */}
      <div className="card mb-6">
        <div className="px-5 py-4 border-b border-border-light bg-[#FAFBFC] flex items-center justify-between"><h4 className="text-[15px] font-semibold">待审核队列</h4><Link to="/admin/review" className="text-xs text-text-light hover:text-primary">查看全部 →</Link></div>
        <div className="overflow-auto">
          {loading ? <div className="loading p-10" /> : queue.length === 0 ? <div className="p-10 text-center text-sm text-text-light">暂无待审核项目</div> : (
            <table className="tbl">
              <thead><tr><th>标题</th><th>状态</th><th>提交者</th><th>时间</th></tr></thead>
              <tbody>{queue.slice(0, 5).map((q, i) => { const sb = statusBadge(q.status); return (
                <tr key={i}><td className="text-sm font-medium cursor-pointer hover:text-primary" onClick={() => navigate(`/resources/${q.id}`)}>{q.title || q.projectName}</td><td><span className={`badge ${sb.cls}`}>{sb.text}</span></td><td>{q.uploaderName || q.creatorName}</td><td className="text-xs text-text-light">{formatDate(q.submittedAt || q.createdAt)}</td></tr>
              );})}</tbody>
            </table>
          )}
        </div>
      </div>

      {/* Recent activity */}
      <div className="card">
        <div className="px-5 py-4 border-b border-border-light bg-[#FAFBFC] flex items-center justify-between"><h4 className="text-[15px] font-semibold">最近操作</h4><Link to="/admin/audit" className="text-xs text-text-light hover:text-primary">全部日志 →</Link></div>
        <div className="overflow-auto">
          {logs.length === 0 ? <div className="p-10 text-center text-sm text-text-light">暂无操作记录</div> : (
            <table className="tbl"><thead><tr><th>用户</th><th>操作</th><th>目标</th><th>时间</th></tr></thead><tbody>{logs.slice(0, 8).map((l, i) => (
              <tr key={i}><td>{l.username}</td><td><span className="badge badge-info">{l.action}</span></td><td>{l.targetType}</td><td className="text-xs text-text-light">{formatDate(l.createdAt)}</td></tr>
            ))}</tbody></table>
          )}
        </div>
      </div>
    </div>
  );
}
