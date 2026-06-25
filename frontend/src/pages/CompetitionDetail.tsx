import { useState, useEffect } from 'react';
import { useParams, Link, useNavigate } from 'react-router-dom';
import { competitionApi } from '@/services/competition';
import { useAuth } from '@/hooks/useAuth';
import { useToast } from '@/hooks/useToast';
import { statusBadge } from '@/utils/format';
import type { CompetitionVO } from '@/types/common';

export default function CompetitionDetail() {
  const { id } = useParams<{ id: string }>();
  const { user } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();
  const [comp, setComp] = useState<CompetitionVO | null>(null);
  const [loading, setLoading] = useState(true);
  const [lotteryNum, setLotteryNum] = useState<number | null>(null);
  const [showSubmit, setShowSubmit] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  // submit form state
  const [projectName, setProjectName] = useState('');
  const [videoUrl, setVideoUrl] = useState('');
  const [teamName, setTeamName] = useState('');
  const [description, setDescription] = useState('');
  const [members, setMembers] = useState<{ name: string; studentId: string }[]>([{ name: '', studentId: '' }]);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    competitionApi.detail(Number(id)).then(r => { if (r?.data) setComp(r.data); }).catch(() => { toast('err', '竞赛不存在'); }).finally(() => setLoading(false));
    if (user) competitionApi.myLottery(Number(id)).then(r => { if (r?.data) setLotteryNum(r.data.lotteryNumber); }).catch(() => {});
  }, [id, user]);

  const handleSubmit = async () => {
    if (!id || !projectName.trim() || !videoUrl.trim()) { toast('err', '请填写必填项'); return; }
    setSubmitting(true);
    try {
      await competitionApi.submit(Number(id), { projectName: projectName.trim(), videoUrl: videoUrl.trim(), teamName: teamName.trim(), teamMembers: members.filter(m => m.name.trim()), description: description.trim() });
      toast('ok', '参赛作品已提交！');
      setShowSubmit(false);
    } catch (err: any) { toast('err', err?.message || '提交失败'); }
    finally { setSubmitting(false); }
  };

  const handleLottery = async () => {
    if (!id) return;
    try {
      const r = await competitionApi.lottery(Number(id));
      if (r?.data) { setLotteryNum(r.data.lotteryNumber); toast('ok', `抽签结果: 序号 ${r.data.lotteryNumber}`); }
    } catch (err: any) { toast('err', err?.message || '抽签失败'); }
  };

  if (loading) return <div className="wrap py-10"><div className="loading" /></div>;
  if (!comp) return <div className="wrap py-10"><div className="empty-state"><div className="empty-icon">🏆</div><p>竞赛不存在</p></div></div>;

  const sb = statusBadge(comp.status);

  return (
    <div className="page-wide">
      <div className="text-xs text-text-light mb-5"><Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span> <Link to="/competition" className="text-primary hover:underline">竞赛活动</Link> <span className="mx-1.5">/</span> {comp.title}</div>

      <div className="card p-8 mb-6">
        <h1 className="text-2xl font-bold mb-3">🏆 {comp.title}</h1>
        <div className="flex items-center gap-3 mb-4"><span className={`badge ${sb.cls}`}>{sb.text}</span></div>
        <p className="text-sm text-text-secondary mb-4 leading-relaxed">{comp.description}</p>
        <div className="flex gap-6 text-sm text-text-secondary"><span>📅 开始: {new Date(comp.startTime).toLocaleDateString('zh-CN')}</span><span>截止: {new Date(comp.endTime).toLocaleDateString('zh-CN')}</span><span>参赛: {comp.submissionCount} 件</span></div>
      </div>

      {/* Actions */}
      <div className="flex gap-3 flex-wrap">
        {comp.status === 'OPEN' && user && lotteryNum === null && (
          <button onClick={() => setShowSubmit(true)} className="btn btn-fill btn-lg">立即参赛 →</button>
        )}
        {comp.status === 'LOTTERY' && user && lotteryNum === null && (
          <button onClick={handleLottery} className="btn btn-red btn-lg">🎲 参与抽签</button>
        )}
        {lotteryNum !== null && <button onClick={() => navigate(`/competition/${id}/results`)} className="btn btn-fill btn-lg">查看成绩排名 (序号: {lotteryNum})</button>}
        {comp.status === 'REVIEWING' && <button onClick={() => navigate(`/competition/${id}/results`)} className="btn btn-fill btn-lg">实时排名</button>}
        {comp.status === 'COMPLETED' && <button onClick={() => navigate(`/competition/${id}/results`)} className="btn btn-ghost btn-lg">查看最终结果</button>}
        {!user && <Link to="/login" className="btn btn-fill btn-lg">登录后参赛</Link>}
      </div>

      {/* Submit form modal */}
      {showSubmit && (
        <div className="card p-8 mt-6">
          <h2 className="text-xl font-bold mb-5">提交参赛作品</h2>
          <div className="fld"><label>项目名称 <span className="req">*</span></label><input value={projectName} onChange={e => setProjectName(e.target.value)} placeholder="请输入项目名称" /></div>
          <div className="fld"><label>演示视频 URL <span className="req">*</span></label><input value={videoUrl} onChange={e => setVideoUrl(e.target.value)} placeholder="请输入视频链接" /></div>
          <div className="fld"><label>团队名称</label><input value={teamName} onChange={e => setTeamName(e.target.value)} placeholder="请输入团队名称" /></div>
          <div className="fld"><label>团队成员</label>
            {members.map((m, i) => (
              <div key={i} className="flex gap-2 mb-2"><input value={m.name} onChange={e => { const nm = [...members]; nm[i] = { ...nm[i], name: e.target.value }; setMembers(nm); }} placeholder="姓名" className="flex-1" /><input value={m.studentId} onChange={e => { const nm = [...members]; nm[i] = { ...nm[i], studentId: e.target.value }; setMembers(nm); }} placeholder="学号" className="flex-1" /><button onClick={() => setMembers(members.filter((_, j) => j !== i))} className="text-red cursor-pointer bg-transparent border-none">✕</button></div>
            ))}
            {members.length < 8 && <button onClick={() => setMembers([...members, { name: '', studentId: '' }])} className="btn btn-ghost btn-sm">+ 添加成员</button>}
          </div>
          <div className="fld"><label>项目描述</label><textarea value={description} onChange={e => setDescription(e.target.value)} placeholder="描述项目亮点和创新点..." rows={4} /></div>
          <div className="actions">
            <button onClick={() => setShowSubmit(false)} className="btn btn-ghost">取消</button>
            <button onClick={handleSubmit} disabled={submitting} className="btn btn-fill">{submitting ? '提交中...' : '提交参赛'}</button>
          </div>
        </div>
      )}
    </div>
  );
}
