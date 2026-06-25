import { useState, useEffect, useCallback } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { resourceApi } from '@/services/resources';
import { commonApi } from '@/services/search';
import { formatCount, fileIcon } from '@/utils/format';
import type { ResourceVO, CategoryVO, TagVO } from '@/types/common';

export default function ResourceList() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [resources, setResources] = useState<ResourceVO[]>([]);
  const [categories, setCategories] = useState<CategoryVO[]>([]);
  const [tags, setTags] = useState<TagVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [totalPages, setTotalPages] = useState(0);

  const activeCat = searchParams.get('categoryId') || '';
  const activeTag = searchParams.get('tagId') || '';
  const page = Number(searchParams.get('page') || '0');

  const fetchData = useCallback(async () => {
    setLoading(true);
    try {
      const params: any = { status: 'PUBLISHED', page, size: 12 };
      if (activeCat) params.categoryId = Number(activeCat);
      if (activeTag) params.tagId = Number(activeTag);
      const r = await resourceApi.list(params);
      if (r?.data) { setResources(r.data.content || []); setTotalPages(r.data.totalPages || 0); }
    } catch { setResources([]); }
    finally { setLoading(false); }
  }, [activeCat, activeTag, page]);

  useEffect(() => { fetchData(); }, [fetchData]);

  useEffect(() => {
    commonApi.categories().then(r => { if (r?.data) setCategories(r.data); }).catch(() => {});
    commonApi.tags().then(r => { if (r?.data) setTags(r.data); }).catch(() => {});
  }, []);

  const setParam = (k: string, v: string) => {
    const p = new URLSearchParams(searchParams);
    if (v) p.set(k, v); else p.delete(k);
    p.set('page', '0'); setSearchParams(p);
  };

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5">
        <Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span> 资源中心
      </div>

      {/* Filters */}
      <div className="flex flex-wrap gap-2 mb-6">
        <button onClick={() => setParam('categoryId', '')} className={`tag ${!activeCat ? 'on' : ''}`}>全部</button>
        {categories.map(c => (
          <button key={c.id} onClick={() => setParam('categoryId', String(c.id))} className={`tag ${activeCat === String(c.id) ? 'on' : ''}`}>{c.name}</button>
        ))}
      </div>
      {tags.length > 0 && (
        <div className="flex flex-wrap gap-2 mb-6">
          {tags.map(t => (
            <button key={t.id} onClick={() => setParam('tagId', String(t.id))} className={`tag ${activeTag === String(t.id) ? 'on' : ''}`}>{t.name}</button>
          ))}
        </div>
      )}

      {/* Grid */}
      {loading ? <div className="loading" /> : resources.length === 0 ? <div className="empty-state"><div className="empty-icon">📭</div><p>暂无资源</p></div> : (
        <>
          <div className="res-grid">
            {resources.map((r, i) => (
              <Link key={r.id} to={`/resources/${r.id}`}
                className="card card-hover card-anim cursor-pointer" style={{ animationDelay: `${i * 0.03}s` }}>
                <div className="aspect-[16/10] flex items-center justify-center text-4xl" style={{ background: ['#E8F0FA','#FFF0F0','#FFF8E8','#F0F8F0'][r.id % 4] }}>
                  {r.coverUrl ? <img src={r.coverUrl} alt="" className="w-full h-full object-cover" /> : fileIcon(r.fileType)}
                </div>
                <div className="p-3.5">
                  <h4 className="text-sm font-semibold leading-snug mb-2 line-clamp-2">{r.title}</h4>
                  <div className="flex justify-between items-center text-xs text-text-light">
                    <span>{r.uploaderName}</span>
                    <span>👁 {formatCount(r.viewCount)} · ❤ {formatCount(r.likeCount)}</span>
                  </div>
                </div>
              </Link>
            ))}
          </div>

          {/* Pager */}
          {totalPages > 1 && (
            <div className="pager">
              <button disabled={page === 0} onClick={() => setParam('page', String(page - 1))}>上一页</button>
              {Array.from({ length: Math.min(totalPages, 10) }, (_, i) => (
                <button key={i} className={i === page ? 'on' : ''} onClick={() => setParam('page', String(i))}>{i + 1}</button>
              ))}
              <button disabled={page >= totalPages - 1} onClick={() => setParam('page', String(page + 1))}>下一页</button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
