import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { workApi } from '@/services/works';
import { commentApi } from '@/services/comments';
import { likeApi } from '@/services/likes';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { formatDate, formatSize, formatCount, statusBadge } from '@/utils/format';
import type { WorkDetailVO, CommentVO } from '@/types/common';

export default function WorkDetail() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const { toast } = useToast();
  const [work, setWork] = useState<WorkDetailVO | null>(null);
  const [comments, setComments] = useState<CommentVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [newComment, setNewComment] = useState('');
  const [liked, setLiked] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    // 先加载核心作品数据（独立请求）
    workApi.detail(Number(id))
      .then((wRes) => { if (wRes?.data) setWork(wRes.data); })
      .catch(() => {})
      .finally(() => setLoading(false));

    // 评论和点赞异步加载，失败不影响主内容
    commentApi.list({ targetId: Number(id), targetType: 'work' })
      .then((cRes) => { if (cRes?.data) setComments(cRes.data.content || []); })
      .catch(() => {});

    likeApi.status(Number(id), 'work')
      .then((lRes) => { if (lRes?.data) setLiked(lRes.data.liked); })
      .catch(() => {});
  }, [id]);

  const handleLike = async () => {
    if (!id || !user) { toast('err', '请先登录'); return; }
    try { const r = await likeApi.toggle(Number(id), 'work'); if (r?.data && work) { setLiked(r.data.liked); setWork({ ...work, likeCount: r.data.count }); } } catch { toast('err', '操作失败'); }
  };

  const handleComment = async () => {
    if (!newComment.trim() || !id || !user) return;
    setSubmitting(true);
    try {
      await commentApi.create({ targetId: Number(id), targetType: 'work', content: newComment.trim() });
      toast('ok', '评论成功'); setNewComment('');
      const r = await commentApi.list({ targetId: Number(id), targetType: 'work' });
      if (r?.data) setComments(r.data.content || []);
    } catch (err: any) { toast('err', err?.message || '评论失败'); } finally { setSubmitting(false); }
  };

  if (loading) return <div className="wrap py-10"><div className="loading" /></div>;
  if (!work) return <div className="wrap py-10"><div className="empty-state"><div className="empty-icon">🖼️</div><p>作品不存在</p></div></div>;
  const sb = statusBadge(work.status);

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5"><Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span> <Link to="/works" className="text-primary hover:underline">作品展示</Link> <span className="mx-1.5">/</span> {work.title}</div>

      <div className="grid grid-cols-1 lg:grid-cols-[1fr_320px] gap-6">
        <div>
          <div className="card mb-6">
            <div className="aspect-video flex items-center justify-center bg-[#FAFBFC] text-6xl">
              {work.coverUrl ? <img src={work.coverUrl} alt="" className="w-full h-full object-cover" /> : (work.workType === 'VIDEO' ? '🎬' : work.workType === 'IMAGE' ? '🖼️' : '📄')}
            </div>
            <div className="p-5">
              <div className="flex items-center gap-3 mb-2"><span className={`badge ${sb.cls}`}>{sb.text}</span><span className="badge badge-info">{work.workType}</span><h1 className="text-xl font-bold">{work.title}</h1></div>
              <div className="flex gap-5 text-xs text-text-light"><span>👤 {work.creatorName}</span><span>📅 {formatDate(work.createdAt)}</span></div>
              <p className="mt-3 text-sm text-text-secondary leading-relaxed">{work.description}</p>
              <div className="flex gap-2 mt-5">
                <button onClick={handleLike} className="btn btn-ghost btn-sm" style={{ color: liked ? 'var(--red)' : undefined }}>{liked ? '❤' : '🤍'} {formatCount(work.likeCount)}</button>
                <button className="btn btn-ghost btn-sm">💬 {formatCount(work.commentCount)}</button>
              </div>
            </div>
          </div>

          {/* Files */}
          {work.files && work.files.length > 0 && (
            <div className="card p-5 mb-6">
              <h3 className="text-base font-bold mb-3">作品文件</h3>
              {work.files.map(f => (
                <div key={f.id} className="flex items-center gap-3 py-2 border-b border-border-light last:border-0">
                  <span className="text-xl">📄</span><div className="flex-1"><p className="text-sm font-medium">{f.fileName}</p><p className="text-xs text-text-light">{f.fileSize ? formatSize(f.fileSize) : ''}</p></div>
                  {f.fileUrl && <a href={f.fileUrl} target="_blank" className="btn btn-fill btn-sm">下载</a>}
                </div>
              ))}
            </div>
          )}

          {/* Comments */}
          <div className="card p-5">
            <h3 className="text-base font-bold mb-4">评论 ({comments.length})</h3>
            {user ? (
              <div className="mb-5"><textarea value={newComment} onChange={e => setNewComment(e.target.value)} className="w-full min-h-[80px] p-3 border border-border rounded text-sm" placeholder="写下你的评论..." /><div className="flex justify-end mt-2"><button onClick={handleComment} disabled={submitting || !newComment.trim()} className="btn btn-fill btn-sm">{submitting ? '发送中...' : '发送评论'}</button></div></div>
            ) : <p className="mb-5 text-sm text-text-light">请<Link to="/login" className="text-primary font-semibold">登录</Link>后发表评论</p>}
            {comments.map(c => (
              <div key={c.id} className="py-3 border-b border-border-light last:border-0"><div className="flex items-center gap-2 mb-1"><strong className="text-sm">{c.username}</strong><span className="text-xs text-text-light">{formatDate(c.createdAt)}</span></div><p className="text-sm text-text-secondary">{c.content}</p></div>
            ))}
          </div>
        </div>

        <div className="space-y-5">
          {work.tags && work.tags.length > 0 && (
            <div className="card"><div className="px-4 py-3.5 border-b border-border-light bg-[#FAFBFC]"><h4 className="text-[15px] font-bold">标签</h4></div><div className="p-3"><div className="flex flex-wrap gap-2">{work.tags.map(t => <span key={t.id} className="tag">{t.name}</span>)}</div></div></div>
          )}
        </div>
      </div>
    </div>
  );
}
