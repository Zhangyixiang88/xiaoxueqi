import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { competitionApi } from '@/services/competition';
import { statusBadge } from '@/utils/format';
import type { CompetitionVO } from '@/types/common';

export default function CompetitionList() {
  const [comps, setComps] = useState<CompetitionVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState('');

  useEffect(() => {
    setLoading(true);
    competitionApi.list({ status: filter || undefined, page: 0, size: 20 })
      .then(r => { if (r?.data) setComps(r.data.content || []); })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [filter]);

  return (
    <div className="wrap py-8">
      <h1 className="text-3xl font-bold text-primary mb-2">竞赛活动</h1>
      <p className="text-text-secondary mb-6">发现精彩竞赛，展示你的才华</p>

      <div className="flex flex-wrap gap-2 mb-6">
        {[{ v: '', l: '全部' },{ v: 'OPEN', l: '开放中' },{ v: 'REVIEWING', l: '评审中' },{ v: 'COMPLETED', l: '已完成' }].map(f => (
          <button key={f.v} onClick={() => setFilter(f.v)} className={`tag ${filter === f.v ? 'on' : ''}`}>{f.l}</button>
        ))}
      </div>

      {loading ? <div className="loading" /> : comps.length === 0 ? <div className="empty-state"><div className="empty-icon">🏆</div><p>暂无竞赛活动</p></div> : (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
          {comps.map((c, i) => {
            const sb = statusBadge(c.status);
            return (
              <Link key={c.id} to={`/competition/${c.id}`} className="card card-hover card-anim p-5 cursor-pointer" style={{ animationDelay: `${i * 0.06}s` }}>
                {c.coverUrl && <div className="w-full h-36 rounded-lg overflow-hidden mb-4"><img src={c.coverUrl} alt="" className="w-full h-full object-cover" /></div>}
                <div className="flex items-center gap-2 mb-2"><span className={`badge ${sb.cls}`}>{sb.text}</span></div>
                <h3 className="text-lg font-semibold leading-snug mb-2 line-clamp-2">{c.title}</h3>
                {c.description && <p className="text-sm text-text-secondary line-clamp-2 mb-3">{c.description}</p>}
                <div className="flex justify-between text-xs text-text-light pt-3 border-t border-border-light">
                  <span>📅 {c.startTime ? new Date(c.startTime).toLocaleDateString('zh-CN') : ''} - {c.endTime ? new Date(c.endTime).toLocaleDateString('zh-CN') : ''}</span>
                  <span>参赛: {c.submissionCount} 件</span>
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </div>
  );
}
