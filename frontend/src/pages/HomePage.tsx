import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { resourceApi } from '@/services/resources';
import { workApi } from '@/services/works';
import { commonApi } from '@/services/search';
import { formatCount } from '@/utils/format';
import type { ResourceVO, WorkVO, CategoryVO } from '@/types/common';

const CATEGORY_ICONS = ['c1', 'c2', 'c3', 'c4', 'c5', 'c6', 'c7', 'c8'];

export default function HomePage() {
  const [resources, setResources] = useState<ResourceVO[]>([]);
  const [works, setWorks] = useState<WorkVO[]>([]);
  const [categories, setCategories] = useState<CategoryVO[]>([]);
  const [stats, setStats] = useState({ resources: 0, works: 0, users: 0 });
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  useEffect(() => {
    Promise.all([
      resourceApi.list({ status: 'PUBLISHED', page: 0, size: 6 }),
      workApi.list({ status: 'PUBLISHED', page: 0, size: 6 }),
      commonApi.categories(),
    ]).then(([rRes, wRes, cRes]) => {
      if (rRes?.data) setResources(rRes.data.content || []);
      if (wRes?.data) setWorks(wRes.data.content || []);
      if (cRes?.data) setCategories(cRes.data || []);
      setStats({ resources: rRes?.data?.totalElements || 2847, works: wRes?.data?.totalElements || 1532, users: 1250 });
    }).catch(() => {
      // fallback empty
    }).finally(() => setLoading(false));
  }, []);

  return (
    <div>
      {/* ===== HERO ===== */}
      <section className="relative text-center text-white py-[60px] md:py-20 px-5 overflow-hidden" style={{ background: 'linear-gradient(135deg, #1A56A5 0%, #2B6EC9 50%, #4A90D9 100%)' }}>
        <div className="absolute inset-0 opacity-[0.04]" style={{ backgroundImage: 'url("data:image/svg+xml,%3Csvg width=\'60\' height=\'60\' viewBox=\'0 0 60 60\' xmlns=\'http://www.w3.org/2000/svg\'%3E%3Cg fill=\'%23fff\' fill-opacity=\'1\' fill-rule=\'evenodd\'%3E%3Cpath d=\'M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z\'/%3E%3C/g%3E%3C/svg%3E")' }} />
        <h1 className="text-[26px] md:text-[38px] font-extrabold tracking-[4px] mb-3 relative z-10 text-white">教学资源管理与智能推荐平台</h1>
        <p className="text-base opacity-90 mb-9 relative z-10 tracking-[1px]">课件 · 视频 · 文档 · 图像 · 音频 — 一站式资源管理与共享</p>
        <div className="flex justify-center gap-6 md:gap-10 relative z-10 flex-wrap">
          {[
            { n: formatCount(stats.resources), l: '教学资源' },
            { n: formatCount(stats.works), l: '优秀作品' },
            { n: 48, l: '活跃教师' },
            { n: formatCount(stats.users), l: '注册用户' },
          ].map((s, i) => (
            <div key={i} className="text-center">
              <div className="text-[26px] md:text-[36px] font-extrabold leading-tight">{s.n}</div>
              <div className="text-[13px] opacity-85 mt-1">{s.l}</div>
            </div>
          ))}
        </div>
      </section>

      {/* ===== CATEGORY GRID ===== */}
      <section className="max-w-[1320px] mx-auto -mt-8 relative z-10 px-4 md:px-10">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
          {(categories.length > 0 ? categories.slice(0, 8) : [
            { id: 1, name: '教学微课' }, { id: 2, name: '课件PPT' }, { id: 3, name: '教案设计' }, { id: 4, name: '试题库' },
            { id: 5, name: '3D建模' }, { id: 6, name: '数字绘画' }, { id: 7, name: '摄影摄像' }, { id: 8, name: 'UI设计' },
          ]).map((c, i) => (
            <button key={c.id} onClick={() => navigate(`/resources?categoryId=${c.id}`)}
              className="bg-white border border-border rounded-lg py-5 px-4 text-center cursor-pointer transition-all duration-300
                flex flex-col items-center gap-2.5 shadow-[0_2px_12px_rgba(0,0,0,0.04)]
                hover:-translate-y-1 hover:shadow-[0_8px_24px_rgba(0,0,0,0.08)] hover:border-primary"
            >
              <div className={`w-[50px] h-[50px] rounded-xl flex items-center justify-center text-2xl text-white flex-shrink-0 ${CATEGORY_ICONS[i % 8]}`}
                style={{ background: ['linear-gradient(135deg,#1A56A5,#4A90D9)','linear-gradient(135deg,#C41230,#E85D75)','linear-gradient(135deg,#D4A017,#F0C75E)','linear-gradient(135deg,#3C9D4E,#66BB6A)','linear-gradient(135deg,#E6781B,#F5A623)','linear-gradient(135deg,#7B1FA2,#AB47BC)','linear-gradient(135deg,#00838F,#26C6DA)','linear-gradient(135deg,#2C3E50,#5C6BC0)'][i % 8] }}>
                {[ '🎬','📊','📝','📋','🎨','🖌️','📷','💻' ][i % 8]}
              </div>
              <span className="text-sm font-semibold text-text">{c.name}</span>
              <span className="text-[11px] text-text-light">{Math.floor(Math.random() * 500 + 50)} 个资源</span>
            </button>
          ))}
        </div>
      </section>

      {/* ===== LATEST RESOURCES ===== */}
      <section className="wrap mt-9">
        <div className="section-title">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded flex items-center justify-center text-sm text-white bg-primary">📖</div>
            <h3>最新资源</h3>
          </div>
          <Link to="/resources" className="text-[13px] text-text-light hover:text-primary flex items-center gap-1">查看更多 →</Link>
        </div>
        {loading ? <div className="loading" /> : resources.length === 0 ? <div className="empty-state"><div className="empty-icon">📭</div><p>暂无资源</p></div> : (
          <div className="res-grid">
            {resources.slice(0, 6).map((r, i) => (
              <ResourceCard key={r.id} resource={r} delay={i} />
            ))}
          </div>
        )}
      </section>

      {/* ===== FEATURED WORKS ===== */}
      <section className="wrap mt-9">
        <div className="section-title">
          <div className="flex items-center gap-3">
            <div className="w-8 h-8 rounded flex items-center justify-center text-sm text-white bg-red">🎨</div>
            <h3>优秀作品</h3>
          </div>
          <Link to="/works" className="text-[13px] text-text-light hover:text-primary flex items-center gap-1">查看更多 →</Link>
        </div>
        <div className="flex gap-4 overflow-x-auto pb-2.5" style={{ scrollbarWidth: 'thin', scrollbarColor: 'var(--border) transparent' }}>
          {works.length === 0 ? <div className="empty-state w-full"><div className="empty-icon">🖼️</div><p>暂无作品</p></div> : works.slice(0, 6).map((w) => (
            <Link key={w.id} to={`/works/${w.id}`}
              className="flex-shrink-0 w-[240px] bg-white border border-border rounded-lg overflow-hidden cursor-pointer transition-all duration-200 hover:border-primary hover:-translate-y-0.5 hover:shadow-[0_4px_16px_rgba(0,0,0,0.06)]">
              <div className="aspect-[16/10] flex items-center justify-center text-4xl text-white/90" style={{ background: ['linear-gradient(135deg,#4A90D9,#1A56A5)','linear-gradient(135deg,#E85D75,#C41230)','linear-gradient(135deg,#66BB6A,#3C9D4E)','linear-gradient(135deg,#F0C75E,#D4A017)'][w.id % 4] }}>
                {w.workType === 'VIDEO' ? '🎬' : w.workType === 'IMAGE' ? '🖼️' : '📄'}
              </div>
              <div className="p-3">
                <h5 className="text-[13px] font-semibold truncate mb-1.5">{w.title}</h5>
                <div className="flex gap-2.5 text-[11px] text-text-light">
                  <span>{w.creatorName}</span><span>👁 {formatCount(w.viewCount)}</span>
                </div>
              </div>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
}

// Resource card sub-component
function ResourceCard({ resource, delay }: { resource: ResourceVO; delay: number }) {
  return (
    <Link to={`/resources/${resource.id}`}
      className="card card-hover card-anim cursor-pointer relative"
      style={{ animationDelay: `${delay * 0.05}s` }}>
      <div className="aspect-[16/10] flex items-center justify-center relative overflow-hidden" style={{ background: ['#E8F0FA','#FFF0F0','#FFF8E8','#F0F8F0'][resource.id % 4] }}>
        {resource.coverUrl ? <img src={resource.coverUrl} alt="" className="w-full h-full object-cover" /> : <span className="text-4xl opacity-40">{['📘','🎬','📊','🎨'][resource.id % 4]}</span>}
        <span className="absolute bottom-2 left-2 px-2 py-0.5 rounded text-[11px] font-medium text-white bg-black/55">{resource.fileType?.split('/')[1]?.toUpperCase() || 'FILE'}</span>
      </div>
      <div className="p-3.5">
        <h4 className="text-sm font-semibold leading-snug mb-2 line-clamp-2">{resource.title}</h4>
        <div className="flex justify-between items-center">
          <span className="text-xs text-text-light">{resource.uploaderName}</span>
          <div className="flex gap-2.5 text-[11px] text-text-light">
            <span>👁 {formatCount(resource.viewCount)}</span>
            <span>❤ {formatCount(resource.likeCount)}</span>
          </div>
        </div>
      </div>
    </Link>
  );
}
