import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { competitionApi } from '@/services/competition';
import { adminApi } from '@/services/admin';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { statusBadge } from '@/utils/format';
import type { CompetitionVO } from '@/types/common';

export default function CompetitionManage() {
  const { user } = useAuth();
  const { toast } = useToast();
  const [comps, setComps] = useState<CompetitionVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [showCreate, setShowCreate] = useState(false);
  const [form, setForm] = useState({ title: '', description: '', startTime: '', endTime: '' });

  const fetch = () => {
    setLoading(true);
    competitionApi.list({ page: 0, size: 50 })
      .then(r => { if (r?.data) setComps(r.data.content || []); }).catch(() => {}).finally(() => setLoading(false));
  };

  useEffect(() => { fetch(); }, []);

  const create = async () => {
    try { await adminApi.createCompetition(form); toast('ok', '竞赛已创建'); fetch(); setShowCreate(false); } catch (err: any) { toast('err', err?.message || '创建失败'); }
  };

  if (!user || user.role !== 'ADMIN') return <div className="wrap py-10 text-center">🔒 无权访问</div>;

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5"><Link to="/admin/dashboard" className="text-primary hover:underline">管理后台</Link> <span className="mx-1.5">/</span> 竞赛管理</div>
      <div className="flex items-center justify-between mb-6"><h1 className="text-2xl font-bold">🏆 竞赛管理</h1><button onClick={() => setShowCreate(true)} className="btn btn-fill">创建新竞赛</button></div>

      {showCreate && (
        <div className="card p-6 mb-6">
          <h2 className="text-lg font-bold mb-4">创建新竞赛</h2>
          <div className="grid grid-cols-2 gap-4">
            <div className="fld full"><label>竞赛名称</label><input value={form.title} onChange={e => setForm({ ...form, title: e.target.value })} /></div>
            <div className="fld full"><label>描述</label><textarea value={form.description} onChange={e => setForm({ ...form, description: e.target.value })} rows={3} /></div>
            <div className="fld"><label>开始时间</label><input type="datetime-local" value={form.startTime} onChange={e => setForm({ ...form, startTime: e.target.value })} /></div>
            <div className="fld"><label>截止时间</label><input type="datetime-local" value={form.endTime} onChange={e => setForm({ ...form, endTime: e.target.value })} /></div>
          </div>
          <div className="actions"><button onClick={() => setShowCreate(false)} className="btn btn-ghost">取消</button><button onClick={create} className="btn btn-fill">创建</button></div>
        </div>
      )}

      {loading ? <div className="loading" /> : comps.length === 0 ? <div className="empty-state"><div className="empty-icon">🏆</div><p>暂无竞赛</p></div> : (
        <div className="card overflow-auto"><table className="tbl"><thead><tr><th>名称</th><th>状态</th><th>参赛数</th><th>截止</th><th>操作</th></tr></thead>
          <tbody>{comps.map(c => {
            const sb = statusBadge(c.status);
            return (
              <tr key={c.id}><td className="font-medium">{c.title}</td><td><span className={`badge ${sb.cls}`}>{sb.text}</span></td><td>{c.submissionCount}</td><td className="text-xs">{new Date(c.endTime).toLocaleString('zh-CN')}</td>
                <td>
                  <div className="flex gap-1">
                    {c.status === 'DRAFT' && <button onClick={() => adminApi.publishCompetition(c.id).then(fetch)} className="btn btn-fill btn-sm">发布</button>}
                    {c.status === 'OPEN' && <button onClick={() => adminApi.closeCompetition(c.id).then(fetch)} className="btn btn-red btn-sm">关闭提交</button>}
                    {c.status === 'SUBMISSION_CLOSED' && <button onClick={() => adminApi.startLottery(c.id).then(fetch)} className="btn btn-fill btn-sm">启动抽签</button>}
                    {c.status === 'LOTTERY' && <button onClick={() => adminApi.startReview(c.id).then(fetch)} className="btn btn-fill btn-sm">启动评审</button>}
                    {c.status === 'REVIEWING' && <button onClick={() => adminApi.completeReview(c.id).then(fetch)} className="btn btn-red btn-sm">结束评审</button>}
                  </div>
                </td>
              </tr>
            );
          })}</tbody></table></div>
      )}
    </div>
  );
}
