import { useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { workApi } from '@/services/works';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';

export default function WorkSubmit() {
  const { user } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const [title, setTitle] = useState('');
  const [desc, setDesc] = useState('');
  const [author, setAuthor] = useState('');
  const [workType, setWorkType] = useState('');
  const [files, setFiles] = useState<File[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  if (!user) return <div className="wrap py-10 text-center"><p>请先登录</p></div>;

  const addFile = (newFiles: FileList | null) => { if (!newFiles) return; setFiles(prev => [...prev, ...Array.from(newFiles)]); };
  const removeFile = (i: number) => setFiles(fs => fs.filter((_, j) => j !== i));

  const handleSubmit = async () => {
    if (!title.trim() || !workType || files.length === 0) { toast('err', '请填写必填项并上传文件'); return; }
    setSubmitting(true);
    const fd = new FormData();
    fd.append('title', title.trim()); fd.append('description', desc.trim()); fd.append('author', author.trim()); fd.append('workType', workType);
    files.forEach(f => fd.append('files', f));
    try { const r = await workApi.create(fd); if (r?.data) { toast('ok', '作品已提交'); navigate(`/works/${r.data.id}`); } } catch (err: any) { toast('err', err?.message || '提交失败'); } finally { setSubmitting(false); }
  };

  return (
    <div className="page-wide">
      <h1 className="text-3xl font-bold text-primary mb-2">提交作品</h1>
      <p className="text-text-secondary mb-8">展示你的创作成果</p>
      <div className="card p-8 space-y-5">
        <div className="fld"><label>作品标题 <span className="req">*</span></label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="请输入作品标题" maxLength={100} /><span className="counter">{title.length}/100</span></div>
        <div className="fld"><label>作品描述</label><textarea value={desc} onChange={e => setDesc(e.target.value)} placeholder="描述作品亮点和创意..." rows={4} maxLength={500} /><span className="counter">{desc.length}/500</span></div>
        <div className="fld"><label>作者姓名</label><input value={author} onChange={e => setAuthor(e.target.value)} placeholder="请输入作者姓名" /></div>
        <div className="fld"><label>作品类型 <span className="req">*</span></label><div className="flex gap-2">{['VIDEO','AUDIO','DOCUMENT','IMAGE','OTHER'].map(t => (
          <button key={t} onClick={() => setWorkType(t)} className={`tag ${workType === t ? 'on' : ''}`}>{t === 'VIDEO' ? '🎬 视频' : t === 'AUDIO' ? '🎵 音频' : t === 'DOCUMENT' ? '📄 文档' : t === 'IMAGE' ? '🖼️ 图片' : '📦 其他'}</button>
        ))}</div></div>
        <div className="fld">
          <label>作品文件 <span className="req">*</span></label>
          <div onClick={() => fileRef.current?.click()} className="text-center py-8 border-2 border-dashed border-[#C4C4C4] rounded cursor-pointer hover:border-primary transition-colors"><input ref={fileRef} type="file" multiple className="hidden" onChange={e => addFile(e.target.files)} /><span className="text-3xl">📤</span><p className="text-sm">拖拽或点击上传文件</p></div>
          {files.length > 0 && <div className="mt-3 space-y-2">{files.map((f, i) => (<div key={i} className="flex items-center gap-3 p-2 bg-primary-xl rounded"><span className="text-xl">📄</span><span className="flex-1 text-sm truncate">{f.name}</span><button onClick={() => removeFile(i)} className="text-red cursor-pointer bg-transparent border-none">✕</button></div>))}</div>}
        </div>
        <div className="actions"><button onClick={() => navigate(-1)} className="btn btn-ghost">取消</button><button onClick={handleSubmit} disabled={submitting} className="btn btn-fill">{submitting ? '提交中...' : '提交审核'}</button></div>
      </div>
    </div>
  );
}
