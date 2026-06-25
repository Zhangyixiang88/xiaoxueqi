import { useState, useRef, useCallback, type DragEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { resourceApi } from '@/services/resources';
import { commonApi } from '@/services/search';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { formatSize } from '@/utils/format';
import { useEffect } from 'react';
import type { CategoryVO, TagVO } from '@/types/common';

export default function UploadPage() {
  const { user } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [categories, setCategories] = useState<CategoryVO[]>([]);
  const [tags, setTags] = useState<TagVO[]>([]);
  const [catId, setCatId] = useState('');
  const [tagIds, setTagIds] = useState<number[]>([]);
  const [title, setTitle] = useState('');
  const [desc, setDesc] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [dragOver, setDragOver] = useState(false);
  const [progress, setProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const fileRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    commonApi.categories().then(r => { if (r?.data) setCategories(r.data); }).catch(() => {});
  }, []);

  useEffect(() => {
    if (catId) commonApi.tags(Number(catId)).then(r => { if (r?.data) setTags(r.data); }).catch(() => {});
  }, [catId]);

  const handleDrop = useCallback((e: DragEvent) => { e.preventDefault(); setDragOver(false); const f = e.dataTransfer.files?.[0]; if (f) setFile(f); }, []);
  const canNext = step === 1 ? !!catId : step === 2 ? !!title.trim() : !!file;

  const doUpload = async () => {
    if (!file || !catId || !title.trim()) return;
    setUploading(true); setProgress(0);
    const fd = new FormData();
    fd.append('file', file); fd.append('title', title.trim()); fd.append('description', desc.trim());
    fd.append('categoryId', catId);
    tagIds.forEach(t => fd.append('tagIds', String(t)));
    try {
      await resourceApi.upload(fd, setProgress);
      toast('ok', '上传成功！');
      navigate('/resources');
    } catch (err: any) { toast('err', err?.message || '上传失败'); }
    finally { setUploading(false); }
  };

  if (!user) return <div className="wrap py-10"><div className="empty-state"><div className="empty-icon">🔒</div><p>请先登录后再上传资源</p></div></div>;

  return (
    <div className="page-wide">
      {/* Steps */}
      <div className="steps-row">
        {['选择分类', '填写信息', '上传文件'].map((s, i) => {
          const num = i + 1; const isHere = step === num; const isDone = step > num;
          return (
            <div key={i} className="flex items-center">
              <div className={`step-dot ${isHere ? 'here' : ''} ${isDone ? 'done' : ''}`}>
                <div className="step-circle">{isDone ? '✓' : num}</div>
                <span className="step-label">{s}</span>
              </div>
              {i < 2 && <div className={`step-line ${isDone ? 'done' : ''}`} />}
            </div>
          );
        })}
      </div>

      {/* Step content */}
      <div className="card p-8">
        {step === 1 && (
          <div>
            <h2 className="text-lg font-bold mb-5">选择资源分类</h2>
            <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
              {categories.map(c => (
                <button key={c.id} onClick={() => setCatId(String(c.id))}
                  className={`p-4 rounded border-2 text-center cursor-pointer transition-all ${catId === String(c.id) ? 'border-primary bg-primary-xl' : 'border-border hover:border-primary'}`}>
                  <div className="text-2xl mb-2">{['📚','🎓','🎨','💻'][c.id % 4]}</div>
                  <div className="text-sm font-semibold">{c.name}</div>
                </button>
              ))}
            </div>
          </div>
        )}

        {step === 2 && (
          <div>
            <h2 className="text-lg font-bold mb-5">填写资源信息</h2>
            <div className="fld"><label>资源标题 <span className="req">*</span></label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="请输入资源标题" maxLength={100} /><span className="counter">{title.length}/100</span></div>
            <div className="fld"><label>资源描述</label><textarea value={desc} onChange={e => setDesc(e.target.value)} placeholder="描述资源内容和使用场景..." rows={4} maxLength={500} /><span className="counter">{desc.length}/500</span></div>
            {tags.length > 0 && (
              <div className="fld"><label>标签</label><div className="flex flex-wrap gap-2">{tags.map(t => (
                <button key={t.id} onClick={() => setTagIds(tagIds.includes(t.id) ? tagIds.filter(x => x !== t.id) : [...tagIds, t.id])}
                  className={`tag ${tagIds.includes(t.id) ? 'on' : ''}`}>{t.name}</button>
              ))}</div></div>
            )}
          </div>
        )}

        {step === 3 && (
          <div onDragOver={e => { e.preventDefault(); setDragOver(true); }} onDragLeave={() => setDragOver(false)} onDrop={handleDrop}>
            <h2 className="text-lg font-bold mb-5">上传文件</h2>
            {uploading ? (
              <div className="text-center py-10">
                <div className="text-lg font-bold mb-2">上传中 {progress}%</div>
                <div className="w-full h-2 bg-border rounded-full overflow-hidden"><div className="h-full bg-primary transition-all" style={{ width: `${progress}%` }} /></div>
              </div>
            ) : file ? (
              <div className="flex items-center gap-4 p-4 bg-primary-xl rounded">
                <span className="text-3xl">📄</span><div className="flex-1"><p className="font-semibold">{file.name}</p><p className="text-xs text-text-light">{formatSize(file.size)}</p></div>
                <span className="text-ok font-bold">✓</span><button onClick={() => setFile(null)} className="text-red text-sm cursor-pointer bg-transparent border-none">删除</button>
              </div>
            ) : (
              <div onClick={() => fileRef.current?.click()} className={`text-center py-12 border-2 border-dashed rounded-lg cursor-pointer transition-all ${dragOver ? 'border-primary bg-primary-xl' : 'border-[#C4C4C4] hover:border-primary'}`}>
                <input ref={fileRef} type="file" className="hidden" onChange={e => { const f = e.target.files?.[0]; if (f) setFile(f); }} />
                <div className="text-4xl mb-3">📤</div><p className="text-sm font-medium">拖拽文件到此处，或点击上传</p>
                <p className="text-xs text-text-light mt-1">支持 PDF/Word/PPT/视频/图片，单文件 ≤500MB</p>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Nav */}
      <div className="actions">
        {step > 1 && <button onClick={() => setStep(s => s - 1)} className="btn btn-ghost">← 上一步</button>}
        <div className="spacer" />
        {step < 3 ? (
          <button onClick={() => setStep(s => s + 1)} disabled={!canNext} className="btn btn-fill">下一步 →</button>
        ) : (
          <div className="flex gap-2">
            <button onClick={() => navigate('/profile')} className="btn btn-ghost">保存草稿</button>
            <button onClick={doUpload} disabled={!canNext || uploading} className="btn btn-fill">{uploading ? `上传中 ${progress}%` : '提交审核'}</button>
          </div>
        )}
      </div>
    </div>
  );
}
