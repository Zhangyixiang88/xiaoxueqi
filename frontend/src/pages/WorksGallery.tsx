import { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { workApi } from '@/services/works';
import { formatCount } from '@/utils/format';
import type { WorkVO } from '@/types/common';

export default function WorksGallery() {
  const [works, setWorks] = useState<WorkVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState('');
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);

  useEffect(() => {
    setLoading(true);
    workApi.list({ status: 'PUBLISHED', workType: filter || undefined, page, size: 12 })
      .then(r => { if (r?.data) { setWorks(r.data.content || []); setTotal(r.data.totalPages || 0); } })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [filter, page]);

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5"><Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span> 作品展示</div>

      <div className="section-title"><h3>🏆 优秀作品展示</h3></div>

      <div className="flex flex-wrap gap-2 mb-6">
        {[{ v: '', l: '全部' },{ v: 'VIDEO', l: '🎬 视频' },{ v: 'IMAGE', l: '🖼️ 图片' },{ v: 'DOCUMENT', l: '📄 文档' },{ v: 'OTHER', l: '📦 其他' }].map(f => (
          <button key={f.v} onClick={() => { setFilter(f.v); setPage(0); }}
            className={`tag ${filter === f.v ? 'on' : ''}`}>{f.l}</button>
        ))}
      </div>

      {loading ? <div className="loading" /> : works.length === 0 ? <div className="empty-state"><div className="empty-icon">🖼️</div><p>暂无作品</p></div> : (
        <>
          <div className="res-grid">
            {works.map((w, i) => (
              <Link key={w.id} to={`/works/${w.id}`} className="card card-hover card-anim cursor-pointer" style={{ animationDelay: `${i * 0.03}s` }}>
                <div className="aspect-[16/10] flex items-center justify-center text-3xl relative overflow-hidden"
                  style={{ background: ['linear-gradient(135deg,#E8F0FA,#4A90D9)','linear-gradient(135deg,#FFF0F0,#E85D75)','linear-gradient(135deg,#FFF8E8,#F0C75E)','linear-gradient(135deg,#F0F8F0,#66BB6A)'][w.id % 4] }}>
                  {w.coverUrl ? <img src={w.coverUrl} alt="" className="w-full h-full object-cover" /> : <span className="text-4xl text-white/80">{w.workType === 'VIDEO' ? '🎬' : w.workType === 'IMAGE' ? '🖼️' : '📄'}</span>}
                  <span className="absolute top-2 right-2 px-2 py-0.5 rounded text-[10px] font-semibold text-white bg-[rgba(0,0,0,0.5)]">{w.workType}</span>
                </div>
                <div className="p-3.5"><h4 className="text-sm font-semibold leading-snug mb-2 line-clamp-2">{w.title}</h4>
                  <div className="flex justify-between items-center text-xs text-text-light"><span>{w.creatorName}</span><span>👁 {formatCount(w.viewCount)} · ❤ {formatCount(w.likeCount)}</span></div>
                </div>
              </Link>
            ))}
          </div>
          {total > 1 && (
            <div className="pager">
              <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>上一页</button>
              {Array.from({ length: Math.min(total, 10) }, (_, i) => <button key={i} className={i === page ? 'on' : ''} onClick={() => setPage(i)}>{i + 1}</button>)}
              <button disabled={page >= total - 1} onClick={() => setPage(p => p + 1)}>下一页</button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
