import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { resourceApi } from '@/services/resources';
import { commentApi } from '@/services/comments';
import { likeApi } from '@/services/likes';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { formatDate, formatSize, formatCount, statusBadge } from '@/utils/format';
import type { ResourceDetailVO, CommentVO } from '@/types/common';

export default function ResourceDetailPage() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const { toast } = useToast();
  const [res, setRes] = useState<ResourceDetailVO | null>(null);
  const [comments, setComments] = useState<CommentVO[]>([]);
  const [loading, setLoading] = useState(true);
  const [newComment, setNewComment] = useState('');
  const [replyTo, setReplyTo] = useState<{ id: number; name: string } | null>(null);
  const [liked, setLiked] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    // 先加载核心资源数据（独立请求，不因评论/点赞失败而阻断）
    resourceApi.detail(Number(id))
      .then((rRes) => { if (rRes?.data) setRes(rRes.data); })
      .catch(() => {})
      .finally(() => setLoading(false));

    // 评论和点赞异步加载，失败不影响主内容
    commentApi.list({ targetId: Number(id), targetType: 'resource' })
      .then((cRes) => { if (cRes?.data) setComments(cRes.data.content || []); })
      .catch(() => {});

    likeApi.status(Number(id), 'resource')
      .then((lRes) => { if (lRes?.data) setLiked(lRes.data.liked); })
      .catch(() => {});
  }, [id]);

  const handleLike = async () => {
    if (!id || !user) { toast('err', '请先登录'); return; }
    try {
      const r = await likeApi.toggle(Number(id), 'resource');
      if (r?.data) { setLiked(r.data.liked); if (res) setRes({ ...res, likeCount: r.data.count }); }
    } catch { toast('err', '操作失败'); }
  };

  const handleComment = async () => {
    if (!newComment.trim() || !id || !user) return;
    setSubmitting(true);
    try {
      await commentApi.create({ targetId: Number(id), targetType: 'resource', content: newComment.trim(), parentId: replyTo?.id });
      toast('ok', '评论成功');
      setNewComment(''); setReplyTo(null);
      const r = await commentApi.list({ targetId: Number(id), targetType: 'resource' });
      if (r?.data) setComments(r.data.content || []);
    } catch (err: any) { toast('err', err?.message || '评论失败'); }
    finally { setSubmitting(false); }
  };

  if (loading) return <div className="wrap py-10"><div className="loading" /></div>;
  if (!res) return <div className="wrap py-10"><div className="empty-state"><div className="empty-icon">📭</div><p>资源不存在</p></div></div>;

  const sb = statusBadge(res.status);

  return (
    <div className="wrap py-8">
      <div className="text-xs text-text-light mb-5">
        <Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span>
        <Link to="/resources" className="text-primary hover:underline">资源中心</Link> <span className="mx-1.5">/</span>
        {res.title}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-[1fr_320px] gap-6">
        {/* Main content */}
        <div>
          {/* Preview */}
          <div className="card mb-6">
            <div className="aspect-video flex items-center justify-center bg-[#FAFBFC] relative">
              {res.coverUrl ? <img src={res.coverUrl} alt="" className="w-full h-full object-cover" /> : (
                <div className="text-center"><div className="text-6xl mb-3">📄</div><p className="text-sm text-text-light">文件预览区域</p></div>
              )}
              <span className="absolute bottom-3 left-3 px-2 py-1 rounded text-xs font-medium text-white bg-black/55">{res.fileType?.toUpperCase()}</span>
            </div>
            <div className="p-5">
              <div className="flex items-center gap-3 mb-3"><span className={`badge ${sb.cls}`}>{sb.text}</span><h1 className="text-xl font-bold">{res.title}</h1></div>
              <div className="flex items-center gap-5 text-xs text-text-light">
                <span>👤 {res.uploaderName}</span><span>📅 {formatDate(res.publishedAt)}</span>
                <span>👁 {formatCount(res.viewCount)}</span><span>📥 {formatCount(res.downloadCount)}</span>
              </div>
              <p className="mt-4 text-sm text-text-secondary leading-relaxed">{res.description}</p>
              <div className="flex gap-2 mt-5">
                <button onClick={handleLike} className="btn btn-ghost btn-sm gap-1.5" style={{ color: liked ? 'var(--red)' : undefined }}>
                  {liked ? '❤' : '🤍'} {formatCount(res.likeCount)}
                </button>
                <button className="btn btn-ghost btn-sm">💬 {formatCount(res.commentCount)}</button>
                <button className="btn btn-fill btn-sm ml-auto" onClick={() => resourceApi.download(Number(id)).then(r => { if (r?.data) window.open(`/api/resources/${id}/download`, '_blank'); })}>📥 下载 ({formatSize(res.fileSize)})</button>
              </div>
            </div>
          </div>

          {/* Comments */}
          <div className="card p-5">
            <h3 className="text-base font-bold mb-4">评论 ({comments.length})</h3>
            {user ? (
              <div className="mb-5">
                {replyTo && <div className="flex items-center justify-between mb-2 px-3 py-2 bg-primary-xl rounded text-sm"><span>回复 <strong>{replyTo.name}</strong></span><button onClick={() => setReplyTo(null)} className="text-text-light cursor-pointer">取消</button></div>}
                <textarea value={newComment} onChange={e => setNewComment(e.target.value)} className="fld w-full min-h-[80px] p-3 border border-border rounded text-sm" placeholder="写下你的评论..." rows={3} />
                <div className="flex justify-end mt-2"><button onClick={handleComment} disabled={submitting || !newComment.trim()} className="btn btn-fill btn-sm">{submitting ? '发送中...' : '发送评论'}</button></div>
              </div>
            ) : <p className="mb-5 text-sm text-text-light">请<Link to="/login" className="text-primary font-semibold">登录</Link>后发表评论</p>}
            {comments.length === 0 ? <div className="empty-state py-8"><p className="text-sm">暂无评论</p></div> : comments.map(c => (
              <div key={c.id} className="py-3 border-b border-border-light last:border-0">
                <div className="flex items-center gap-2 mb-1"><strong className="text-sm">{c.username}</strong><span className="text-xs text-text-light">{formatDate(c.createdAt)}</span></div>
                <p className="text-sm text-text-secondary">{c.content}</p>
                <button onClick={() => { if (user) setReplyTo({ id: c.id, name: c.username }); }} className="text-xs text-text-light mt-1 cursor-pointer bg-transparent border-none">回复</button>
                {c.replies?.map(r => (
                  <div key={r.id} className="ml-10 mt-2 pl-3 border-l border-border-light py-1">
                    <div className="flex items-center gap-2 mb-0.5"><strong className="text-sm">{r.username}</strong><span className="text-xs text-text-light">{formatDate(r.createdAt)}</span></div>
                    <p className="text-sm text-text-secondary">{r.content}</p>
                  </div>
                ))}
              </div>
            ))}
          </div>
        </div>

        {/* Sidebar */}
        <div className="space-y-5">
          {res.tags && res.tags.length > 0 && (
            <div className="card">
              <div className="px-4 py-3.5 border-b border-border-light bg-[#FAFBFC]"><h4 className="text-[15px] font-bold">标签</h4></div>
              <div className="p-3"><div className="flex flex-wrap gap-2">{res.tags.map(t => <span key={t.id} className="tag">{t.name}</span>)}</div></div>
            </div>
          )}
          <div className="card">
            <div className="px-4 py-3.5 border-b border-border-light bg-[#FAFBFC]"><h4 className="text-[15px] font-bold">文件信息</h4></div>
            <div className="p-4 space-y-2 text-sm text-text-secondary">
              <p>类型: {res.fileType}</p><p>大小: {formatSize(res.fileSize)}</p>
              <p>上传者: {res.uploaderName}</p><p>分类: {res.categoryName}</p>
              <p>版本: v{res.version}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
