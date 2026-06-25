import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { resourceApi } from '@/services/resources';
import { workApi } from '@/services/works';
import { formatCount, formatDate } from '@/utils/format';
import type { ResourceVO, WorkVO } from '@/types/common';

export default function ProfilePage() {
  const { user, logout } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const [tab, setTab] = useState<'resources' | 'works' | 'likes' | 'ppt'>('resources');
  const [resources, setResources] = useState<ResourceVO[]>([]);
  const [works, setWorks] = useState<WorkVO[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user) { navigate('/login'); return; }
    setLoading(true);
    Promise.all([resourceApi.myList(0), workApi.myList(0)])
      .then(([rRes, wRes]) => { if (rRes?.data) setResources(rRes.data.content || []); if (wRes?.data) setWorks(wRes.data.content || []); })
      .catch(() => {}).finally(() => setLoading(false));
  }, [user]);

  if (!user) return null;

  const tabs = [
    { k: 'resources' as const, l: '我的资源', n: resources.length },
    { k: 'works' as const, l: '我的作品', n: works.length },
    { k: 'likes' as const, l: '我点赞的', n: 0 },
    { k: 'ppt' as const, l: '我的PPT', n: 0 },
  ];

  return (
    <div className="wrap py-8">
      {/* Profile header */}
      <div className="card p-8 mb-6 flex flex-col items-center text-center" style={{ background: 'linear-gradient(135deg, var(--primary-l), var(--primary-xl))' }}>
        <div className="w-24 h-24 rounded-full bg-primary flex items-center justify-center text-white text-3xl font-bold mb-3 shadow-lg">{user.nickname?.charAt(0) || user.username?.charAt(0) || 'U'}</div>
        <h1 className="text-2xl font-bold">{user.nickname || user.username}</h1>
        <p className="text-sm text-text-secondary mt-1">{user.email}</p>
        <span className="badge badge-info mt-2">{user.role === 'ADMIN' ? '管理员' : user.role === 'TEACHER' ? '教师' : user.role === 'JUDGE' ? '评委' : '学生'}</span>
        <div className="flex gap-6 mt-6">
          {[{ n: resources.length, l: '资源' },{ n: works.length, l: '作品' },{ n: 0, l: '已发布' }].map((s, i) => (
            <div key={i} className="text-center"><div className="text-2xl font-bold text-primary">{s.n}</div><div className="text-xs text-text-light">{s.l}</div></div>
          ))}
        </div>
        {user.role === 'ADMIN' && <Link to="/admin/dashboard" className="btn btn-fill mt-4">进入管理后台</Link>}
      </div>

      {/* Tabs */}
      <div className="flex gap-0 mb-6 border-b border-border">
        {tabs.map(t => (
          <button key={t.k} onClick={() => setTab(t.k)}
            className={`px-6 py-3 text-sm font-semibold transition-all border-b-2 ${tab === t.k ? 'border-primary text-primary' : 'border-transparent text-text-light hover:text-primary'}`}>
            {t.l} ({t.n})
          </button>
        ))}
      </div>

      {/* Tab content */}
      {loading ? <div className="loading" /> : tab === 'resources' ? (
        resources.length === 0 ? <div className="empty-state"><div className="empty-icon">📭</div><p>还没有上传资源</p><Link to="/upload" className="btn btn-fill mt-3">上传第一个资源</Link></div> :
          <div className="res-grid">{resources.map(r => (
            <Link key={r.id} to={`/resources/${r.id}`} className="card card-hover p-4">
              <h4 className="text-sm font-semibold line-clamp-2 mb-2">{r.title}</h4>
              <div className="flex justify-between text-xs text-text-light"><span className={`badge ${r.status === 'PUBLISHED' ? 'badge-ok' : r.status === 'PENDING_REVIEW' ? 'badge-warn' : 'badge-info'}`}>{r.status === 'PUBLISHED' ? '已发布' : r.status === 'PENDING_REVIEW' ? '待审核' : r.status === 'DRAFT' ? '草稿' : r.status}</span><span>{formatDate(r.createdAt)}</span></div>
            </Link>
          ))}</div>
      ) : tab === 'works' ? (
        works.length === 0 ? <div className="empty-state"><div className="empty-icon">🖼️</div><p>还没有提交作品</p><Link to="/upload/work" className="btn btn-fill mt-3">提交第一个作品</Link></div> :
          <div className="res-grid">{works.map(w => (
            <Link key={w.id} to={`/works/${w.id}`} className="card card-hover p-4">
              <h4 className="text-sm font-semibold line-clamp-2 mb-2">{w.title}</h4>
              <div className="flex justify-between text-xs text-text-light"><span className="badge badge-info">{w.workType}</span><span>{formatDate(w.createdAt)}</span></div>
            </Link>
          ))}</div>
      ) : tab === 'ppt' ? (
        <div className="empty-state"><div className="empty-icon">📊</div><p>还没有生成PPT</p><Link to="/ppt-designer" className="btn btn-fill mt-3">创建第一个PPT</Link></div>
      ) : (
        <div className="empty-state"><div className="empty-icon">❤</div><p>还没有点赞</p></div>
      )}
    </div>
  );
}
