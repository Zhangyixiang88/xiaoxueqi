import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { adminApi } from '@/services/admin';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { formatDate, statusBadge } from '@/utils/format';

export default function ReviewQueue() {
  const { user } = useAuth();
  const { toast } = useToast();
  const [items, setItems] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [rejectReason, setRejectReason] = useState('');

  const fetch = () => {
    setLoading(true);
    adminApi.reviewQueue({ page: 0 })
      .then(r => { if (r?.data) setItems(r.data.content || []); }).catch(() => {}).finally(() => setLoading(false));
  };

  useEffect(() => { fetch(); }, []);

  const handleAction = async (id: number, action: 'approve' | 'reject') => {
    try {
      if (action === 'approve') await adminApi.approve(id);
      else { if (!rejectReason.trim()) { toast('err', '请输入驳回原因'); return; } await adminApi.reject(id, rejectReason.trim()); setRejectReason(''); }
      toast('ok', action === 'approve' ? '已通过' : '已驳回');
      fetch();
    } catch (err: any) { toast('err', err?.message || '操作失败'); }
  };

  if (!user || user.role !== 'ADMIN') return <div className="wrap py-10 text-center">🔒 无权访问</div>;

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5"><Link to="/admin/dashboard" className="text-primary hover:underline">管理后台</Link> <span className="mx-1.5">/</span> 审核队列</div>
      <h1 className="text-2xl font-bold mb-6">📋 审核队列 ({items.length})</h1>

      {loading ? <div className="loading" /> : items.length === 0 ? <div className="empty-state"><div className="empty-icon">✅</div><p>暂无待审核项目</p></div> : (
        <div className="space-y-4">
          {items.map(q => {
            const sb = statusBadge(q.status);
            return (
              <div key={q.id} className="card p-5">
                <div className="flex items-start justify-between gap-4">
                  <div className="flex-1">
                    <div className="flex items-center gap-2 mb-2"><span className={`badge ${sb.cls}`}>{sb.text}</span><h3 className="text-base font-semibold">{q.title || q.projectName}</h3></div>
                    <div className="flex gap-4 text-xs text-text-light mb-3"><span>👤 {q.uploaderName || q.creatorName}</span><span>📅 {formatDate(q.submittedAt || q.createdAt)}</span><span>📁 {q.fileType || q.workType || '-'}</span></div>
                    {q.description && <p className="text-sm text-text-secondary line-clamp-2 mb-3">{q.description}</p>}
                    <Link to={`/${q.fileType ? 'resources' : 'works'}/${q.id}`} className="text-xs text-primary hover:underline">查看详情 →</Link>
                  </div>
                  <div className="flex gap-2 flex-shrink-0">
                    <button onClick={() => handleAction(q.id, 'approve')} className="btn btn-ok btn-sm">✓ 通过</button>
                    <div className="flex gap-2 items-center">
                      <input value={rejectReason} onChange={e => setRejectReason(e.target.value)} placeholder="驳回原因" className="text-xs px-2 py-1.5 border border-border rounded w-28" />
                      <button onClick={() => handleAction(q.id, 'reject')} className="btn btn-red btn-sm">✕ 驳回</button>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
