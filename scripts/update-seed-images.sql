-- 演示数据配图切换为本地实拍图片（frontend/public/seed/*.jpg）
-- 幂等脚本，可重复执行；执行后需同步从库并重建搜索索引。
-- 执行：sqlcmd -S localhost -E -C -b -f 65001 -d smart_learning -i scripts/update-seed-images.sql
SET NOCOUNT ON;
SET XACT_ABORT ON;

/* ============ 课程封面 ============ */
UPDATE course SET cover_url = N'/seed/course-politics.jpg'        WHERE title = N'考研政治强化提升班';
UPDATE course SET cover_url = N'/seed/course-english.jpg'         WHERE title = N'考研英语一基础精讲';
UPDATE course SET cover_url = N'/seed/course-math1.jpg'           WHERE title = N'考研数学一强化班';
UPDATE course SET cover_url = N'/seed/course-cs.jpg'              WHERE title = N'计算机 408 专业课冲刺';
UPDATE course SET cover_url = N'/seed/course-english2.jpg'        WHERE title = N'考研英语二强化提分班';
UPDATE course SET cover_url = N'/seed/course-math2.jpg'           WHERE title = N'考研数学二全程班';
UPDATE course SET cover_url = N'/seed/course-math3.jpg'           WHERE title = N'考研数学三基础精讲';
UPDATE course SET cover_url = N'/seed/course-management.jpg'      WHERE title = N'管理类联考综合能力冲刺';
UPDATE course SET cover_url = N'/seed/course-law.jpg'             WHERE title = N'法硕（非法学）专业课精讲';
UPDATE course SET cover_url = N'/seed/course-education.jpg'       WHERE title = N'教育学 333 教育综合全程班';
UPDATE course SET cover_url = N'/seed/course-psychology.jpg'      WHERE title = N'心理学 347 应用心理专硕班';
UPDATE course SET cover_url = N'/seed/course-politics-sprint.jpg' WHERE title = N'考研政治冲刺押题班';

/* ============ 讲师头像 ============ */
UPDATE teacher SET avatar = N'/seed/teacher-1.jpg' WHERE name = N'张老师';
UPDATE teacher SET avatar = N'/seed/teacher-2.jpg' WHERE name = N'王老师';
UPDATE teacher SET avatar = N'/seed/teacher-3.jpg' WHERE name = N'李老师';
UPDATE teacher SET avatar = N'/seed/teacher-4.jpg' WHERE name = N'陈老师';
UPDATE teacher SET avatar = N'/seed/teacher-5.jpg' WHERE name = N'刘老师';
UPDATE teacher SET avatar = N'/seed/teacher-6.jpg' WHERE name = N'赵老师';
UPDATE teacher SET avatar = N'/seed/teacher-7.jpg' WHERE name = N'孙老师';
UPDATE teacher SET avatar = N'/seed/teacher-8.jpg' WHERE name = N'周老师';
UPDATE teacher SET avatar = N'/seed/teacher-9.jpg' WHERE name = N'吴老师';

/* ============ 资讯封面 ============ */
UPDATE article SET cover_url = N'/seed/article-1.jpg'  WHERE title = N'2027 考研全年复习时间轴';
UPDATE article SET cover_url = N'/seed/article-2.jpg'  WHERE title = N'英语阅读提分的三个关键习惯';
UPDATE article SET cover_url = N'/seed/article-3.jpg'  WHERE title = N'考研报名与现场确认注意事项';
UPDATE article SET cover_url = N'/seed/article-4.jpg'  WHERE title = N'2027 考研择校指南：从专业、城市到报录比';
UPDATE article SET cover_url = N'/seed/article-5.jpg'  WHERE title = N'2027 考研报名流程与关键时间节点';
UPDATE article SET cover_url = N'/seed/article-6.jpg'  WHERE title = N'2025 考研国家线解读：涨跌背后的信号';
UPDATE article SET cover_url = N'/seed/article-7.jpg'  WHERE title = N'英语二从 60 分到 80 分：阅读与写作提分路径';
UPDATE article SET cover_url = N'/seed/article-8.jpg'  WHERE title = N'数学三复习顺序：基础、强化、冲刺怎么安排';
UPDATE article SET cover_url = N'/seed/article-9.jpg'  WHERE title = N'管理类联考 199 三个月冲刺计划';
UPDATE article SET cover_url = N'/seed/article-10.jpg' WHERE title = N'法硕（非法学）跨考：专业课背诵与案例训练';
UPDATE article SET cover_url = N'/seed/article-11.jpg' WHERE title = N'教育学 333 背诵方法：框架 + 关键词 + 输出';
UPDATE article SET cover_url = N'/seed/article-12.jpg' WHERE title = N'复试与调剂全流程：时间节点与准备清单';
UPDATE article SET cover_url = N'/seed/article-13.jpg' WHERE title = N'考研初试成绩公布后，如何判断能否进复试';

/* ============ 首页 Banner ============ */
UPDATE banner SET image_url = N'/seed/banner-1.jpg' WHERE title = N'2028 考研全程班';
UPDATE banner SET image_url = N'/seed/banner-2.jpg' WHERE title = N'2028 名师课程限时优惠';
UPDATE banner SET image_url = N'/seed/banner-3.jpg' WHERE title = N'2028 备考季春季全程班';
UPDATE banner SET image_url = N'/seed/banner-4.jpg' WHERE title = N'2028 专业课一对一辅导';

-- 兼容尚未执行 update-banner-2028.sql 的旧标题
UPDATE banner SET image_url = N'/seed/banner-1.jpg' WHERE title = N'2027 考研全程班';
UPDATE banner SET image_url = N'/seed/banner-2.jpg' WHERE title = N'名师课程限时优惠';
UPDATE banner SET image_url = N'/seed/banner-3.jpg' WHERE title = N'2027 考研春季全程班';
UPDATE banner SET image_url = N'/seed/banner-4.jpg' WHERE title = N'专业课一对一辅导';

PRINT '课程 / 讲师 / 资讯 / Banner 配图已更新';
