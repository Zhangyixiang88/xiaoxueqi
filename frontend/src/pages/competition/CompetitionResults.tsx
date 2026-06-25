import { useState, useEffect } from 'react';
import { useParams, Link } from 'react-router-dom';
import { competitionApi } from '@/services/competition';

export default function CompetitionResults() {
  const { id } = useParams<{ id: string }>();
  const [results, setResults] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [compTitle, setCompTitle] = useState('');

  useEffect(() => {
    if (!id) return;
    competitionApi.detail(Number(id)).then(r => { if (r?.data) setCompTitle(r.data.title); }).catch(() => {});
    competitionApi.results(Number(id))
      .then(r => { if (r?.data) setResults(r.data); })
      .catch(() => setResults([]))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div className="page-wide">
      <div className="text-xs text-text-light mb-5"><Link to="/" className="text-primary hover:underline">首页</Link> <span className="mx-1.5">/</span> <Link to="/competition" className="text-primary hover:underline">竞赛活动</Link> <span className="mx-1.5">/</span> 成绩排名</div>

      <div className="card p-6 mb-6 bg-gradient-to-r from-primary-xl to-gold-light">
        <h1 className="text-2xl font-bold">🏆 {compTitle}</h1>
        <p className="text-sm text-text-secondary mt-1">评审进行中 | 实时排名更新</p>
      </div>

      {loading ? <div className="loading" /> : results.length === 0 ? <div className="empty-state"><div className="empty-icon">🏆</div><p>暂无排名数据</p></div> : (
        <div className="card overflow-hidden">
          <table className="tbl">
            <thead><tr><th>#</th><th>序号</th><th>项目名称</th><th>平均分</th><th>最高/最低</th><th>评委数</th></tr></thead>
            <tbody>
              {results.map((item, i) => (
                <tr key={i}>
                  <td>{i < 3 ? ['🥇','🥈','🥉'][i] : i + 1}</td>
                  <td><span className="inline-flex items-center justify-center w-6 h-6 rounded-full bg-primary-xl text-primary text-xs font-bold">{item.lotteryNumber || item.序号 || i + 1}</span></td>
                  <td><span className="font-medium">{item.projectName || item.项目名称 || item.title}</span></td>
                  <td className="font-bold text-xl text-primary">{typeof item.平均分 === 'number' ? item.平均分.toFixed(2) : typeof item.averageScore === 'number' ? item.averageScore.toFixed(2) : '0.00'}</td>
                  <td className="text-xs text-text-light">{item.最高分 || item.maxScore || '-'} / {item.最低分 || item.minScore || '-'}</td>
                  <td className="text-sm">{item.judgeCount || item.评委数 || 0}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      <p className="text-xs text-text-light mt-3">计分规则: 去掉最高分和最低分后取平均分（不足3个评分时直接平均）</p>
    </div>
  );
}
