import { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { workApi } from '@/services/works';
import { useToast } from '@/hooks/useToast';
import type { WorkVO } from '@/types/common';

export default function PptDesignerPage() {
  const { toast } = useToast();
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [works, setWorks] = useState<WorkVO[]>([]);
  const [selectedWorks, setSelectedWorks] = useState<number[]>([]);
  const [title, setTitle] = useState('');
  const [pageCount, setPageCount] = useState(10);
  const [style, setStyle] = useState('academic');
  const [generating, setGenerating] = useState(false);
  const [genStep, setGenStep] = useState(0);
  const [complete, setComplete] = useState(false);

  useEffect(() => {
    workApi.list({ status: 'PUBLISHED', page: 0, size: 20 })
      .then(r => { if (r?.data) setWorks(r.data.content || []); }).catch(() => {});
  }, []);

  const toggleWork = (id: number) => setSelectedWorks(s => s.includes(id) ? s.filter(x => x !== id) : [...s, id]);

  const generate = async () => {
    if (selectedWorks.length === 0) { toast('err', '请至少选择一个作品'); return; }
    setGenerating(true); setGenStep(0);
    const steps = ['分析作品中...', 'DeepSeek 生成内容...', '渲染 PPTX...', '完成！'];
    for (let i = 0; i < steps.length; i++) { setGenStep(i); await new Promise(r => setTimeout(r, 1200)); }
    setGenerating(false); setComplete(true);
  };

  return (
    <div className="page-wide">
      <h1 className="text-3xl font-bold text-primary mb-2">AI PPT 设计</h1>
      <p className="text-text-secondary mb-8">基于 DeepSeek 大模型，将你的作品自动转化为专业演示文稿</p>

      {/* Steps */}
      <div className="steps-row">
        {['选择作品', '设置参数', '生成PPT'].map((s, i) => {
          const num = i + 1; const isHere = step === num; const isDone = step > num;
          return <div key={i} className="flex items-center">
            <div className={`step-dot ${isHere ? 'here' : ''} ${isDone ? 'done' : ''}`}><div className="step-circle">{isDone ? '✓' : num}</div><span className="step-label">{s}</span></div>
            {i < 2 && <div className={`step-line ${isDone ? 'done' : ''}`} />}
          </div>;
        })}
      </div>

      <div className="card p-8">
        {step === 1 && (
          <div>
            <h2 className="text-lg font-bold mb-4">选择引用作品（已选择 {selectedWorks.length} 个）</h2>
            <div className="res-grid">
              {works.map(w => (
                <div key={w.id} onClick={() => toggleWork(w.id)}
                  className={`card p-4 cursor-pointer transition-all ${selectedWorks.includes(w.id) ? 'border-primary bg-primary-xl' : 'hover:border-primary'}`}>
                  <div className="flex items-center gap-2 mb-2"><input type="checkbox" checked={selectedWorks.includes(w.id)} readOnly className="w-4 h-4" /><h4 className="text-sm font-semibold line-clamp-1">{w.title}</h4></div>
                  <p className="text-xs text-text-light">{w.creatorName} · {w.workType}</p>
                </div>
              ))}
            </div>
          </div>
        )}

        {step === 2 && (
          <div>
            <h2 className="text-lg font-bold mb-4">设置 PPT 参数</h2>
            <div className="fld"><label>PPT 标题</label><input value={title} onChange={e => setTitle(e.target.value)} placeholder="输入 PPT 标题" /></div>
            <div className="fld"><label>页数</label><div className="flex gap-2">{[5,10,15,20].map(n => <button key={n} onClick={() => setPageCount(n)} className={`tag ${pageCount === n ? 'on' : ''}`}>{n} 页</button>)}</div></div>
            <div className="fld"><label>风格</label><div className="grid grid-cols-3 gap-3">
              {[{ v: 'academic', l: '学术严谨', d: '干净结构', c: '#1A56A5' },{ v: 'creative', l: '创意设计', d: '大胆视觉', c: '#C41230' },{ v: 'minimal', l: '简约现代', d: '极简透气', c: '#555' }].map(s => (
                <div key={s.v} onClick={() => setStyle(s.v)} className={`p-4 rounded border-2 text-center cursor-pointer transition-all ${style === s.v ? 'border-primary bg-primary-xl' : 'border-border hover:border-primary'}`}>
                  <div className="w-full h-12 rounded mb-2" style={{ background: s.c, opacity: 0.3 }} /><div className="text-sm font-semibold">{s.l}</div><div className="text-xs text-text-light">{s.d}</div>
                </div>
              ))}
            </div></div>
          </div>
        )}

        {step === 3 && (
          <div className="text-center py-8">
            {generating ? (
              <div>
                <div className="text-5xl mb-4 animate-pulse">🤖</div>
                <div className="text-lg font-bold mb-4">{['⏳ 分析作品中...','⟳ DeepSeek 生成内容...','🎨 渲染 PPTX...','✅ 完成！'][genStep]}</div>
                <div className="w-64 mx-auto h-2 bg-border rounded-full overflow-hidden"><div className="h-full bg-primary transition-all duration-1000" style={{ width: `${(genStep / 3) * 100}%` }} /></div>
              </div>
            ) : complete ? (
              <div>
                <div className="text-5xl mb-3">✅</div><h3 className="text-xl font-bold mb-2">PPT 生成成功！</h3>
                <p className="text-sm text-text-secondary mb-5">你的 PPT 已就绪，可以下载或保存到个人主页</p>
                <div className="flex justify-center gap-3">
                  <button className="btn btn-fill btn-lg">📥 下载 PPTX</button>
                  <button onClick={() => { toast('ok', '已保存到个人主页'); navigate('/profile'); }} className="btn btn-ghost btn-lg">保存到个人主页</button>
                </div>
              </div>
            ) : (
              <div>
                <p className="text-text-secondary mb-5">确认生成参数无误后，点击下方按钮</p>
                <button onClick={generate} className="btn btn-fill btn-lg">🚀 开始生成</button>
              </div>
            )}
          </div>
        )}
      </div>

      <div className="actions">
        {step > 1 && <button onClick={() => setStep(s => s - 1)} className="btn btn-ghost">← 上一步</button>}
        <div className="spacer" />
        {step < 3 && <button onClick={() => setStep(step + 1)} className="btn btn-fill">下一步 →</button>}
      </div>
    </div>
  );
}
