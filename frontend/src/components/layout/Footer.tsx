export default function Footer() {
  return (
    <>
      <div className="bg-[#2C3E50] py-9 px-4 md:px-10 text-xs text-white/70">
        <div className="max-w-[1320px] mx-auto grid grid-cols-2 md:grid-cols-4 gap-8">
          {[
            { title: '资源浏览', links: ['资源中心', '作品展示', '竞赛活动', 'AI PPT设计'] },
            { title: '用户服务', links: ['上传资源', '提交作品', '个人主页', '我的PPT'] },
            { title: '管理功能', links: ['审核队列', '竞赛管理', '审计日志', '角色管理'] },
            { title: '关于平台', links: ['平台简介', '使用帮助', '联系我们', '© 2026 EduResource'] },
          ].map((col, i) => (
            <div key={i}>
              <h5 className="text-sm text-white mb-3.5">{col.title}</h5>
              {col.links.map((l, j) => <a key={j} href="#" className="block leading-[2.2] text-white/60 hover:text-white transition-colors">{l}</a>)}
            </div>
          ))}
        </div>
      </div>
      <div className="bg-[#1A2B3C] text-center py-4 px-4 md:px-10 text-xs text-white/50">教学资源管理与智能推荐系统 © 2026</div>
    </>
  );
}
