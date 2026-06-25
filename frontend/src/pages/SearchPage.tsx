import { useState, useEffect } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { commonApi } from '@/services/search';
import { formatDate, fileIcon } from '@/utils/format';

export default function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [keyword, setKeyword] = useState(searchParams.get('q') || '');
  const [results, setResults] = useState<any[]>([]);
  const [loading, setLoading] = useState(false);
  const [searched, setSearched] = useState(false);

  const doSearch = (q: string) => {
    if (!q.trim()) return;
    setSearchParams({ q: q.trim() }); setSearched(true); setLoading(true);
    commonApi.search({ keyword: q.trim(), page: 0, size: 20 })
      .then(r => { if (r?.data) setResults(r.data.content || []); })
      .catch(() => setResults([]))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    const q = searchParams.get('q');
    if (q) { setKeyword(q); doSearch(q); }
  }, []);

  return (
    <div className="wrap py-8">
      <div className="max-w-2xl mb-8">
        <div className="flex border-2 border-primary rounded overflow-hidden">
          <input type="text" value={keyword} onChange={e => setKeyword(e.target.value)}
            placeholder="搜索课程、课件、视频、文档…" className="flex-1 h-12 px-4 border-none outline-none text-base"
            onKeyDown={e => { if (e.key === 'Enter') doSearch(keyword); }} />
          <button onClick={() => doSearch(keyword)} className="w-[100px] bg-primary text-white border-none text-base font-semibold cursor-pointer hover:bg-primary-dark">🔍 搜索</button>
        </div>
      </div>

      {searched && (
        <>
          <p className="text-sm text-text-secondary mb-6">找到约 {results.length} 个结果</p>
          {loading ? <div className="loading" /> : results.length === 0 ? (
            <div className="empty-state"><div className="empty-icon">🔍</div><p>未找到与 "{keyword}" 相关的结果</p><p className="text-sm text-text-light">试试使用不同的关键词</p></div>
          ) : (
            <div className="space-y-3">
              {results.map((r, i) => (
                <Link key={i} to={`/${r.type === 'resource' ? 'resources' : 'works'}/${r.id}`} className="card p-5 block hover:border-primary transition-all">
                  <div className="flex items-start gap-4">
                    <span className="text-2xl">{r.fileType ? fileIcon(r.fileType) : '📄'}</span>
                    <div className="flex-1 min-w-0">
                      <h3 className="text-base font-semibold mb-1">{r.title}</h3>
                      {r.description && <p className="text-sm text-text-secondary line-clamp-2 mb-2">{r.description}</p>}
                      <div className="flex gap-3 text-xs text-text-light"><span className={`badge ${r.status === 'PUBLISHED' ? 'badge-ok' : 'badge-info'}`}>{r.type === 'resource' ? '资源' : '作品'}</span><span>{r.uploaderName}</span><span>{r.createdAt ? formatDate(r.createdAt) : ''}</span></div>
                    </div>
                    <span className="text-text-light">→</span>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </>
      )}
    </div>
  );
}
