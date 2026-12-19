-- 演示数据配图切换为本地实拍图片（frontend/public/seed/*.jpg）
-- 幂等脚本，可重复执行；执行后需同步从库并重建搜索索引。
-- 执行：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/update-seed-images.sql

/* ============ 课程封面 ============ */
UPDATE course SET cover_url = '/seed/course-politics.jpg'        WHERE title = '考研政治强化提升班';
UPDATE course SET cover_url = '/seed/course-english.jpg'         WHERE title = '考研英语一基础精讲';
UPDATE course SET cover_url = '/seed/course-math1.jpg'           WHERE title = '考研数学一强化班';
UPDATE course SET cover_url = '/seed/course-cs.jpg'              WHERE title = '计算机 408 专业课冲刺';
UPDATE course SET cover_url = '/seed/course-english2.jpg'        WHERE title = '考研英语二强化提分班';
UPDATE course SET cover_url = '/seed/course-math2.jpg'           WHERE title = '考研数学二全程班';
UPDATE course SET cover_url = '/seed/course-math3.jpg'           WHERE title = '考研数学三基础精讲';
UPDATE course SET cover_url = '/seed/course-management.jpg'      WHERE title = '管理类联考综合能力冲刺';
UPDATE course SET cover_url = '/seed/course-law.jpg'             WHERE title = '法硕（非法学）专业课精讲';
UPDATE course SET cover_url = '/seed/course-education.jpg'       WHERE title = '教育学 333 教育综合全程班';
UPDATE course SET cover_url = '/seed/course-psychology.jpg'      WHERE title = '心理学 347 应用心理专硕班';
UPDATE course SET cover_url = '/seed/course-politics-sprint.jpg' WHERE title = '考研政治冲刺押题班';

/* ============ 讲师头像 ============ */
UPDATE teacher SET avatar = '/seed/teacher-1.jpg' WHERE name = '张老师';
UPDATE teacher SET avatar = '/seed/teacher-2.jpg' WHERE name = '王老师';
UPDATE teacher SET avatar = '/seed/teacher-3.jpg' WHERE name = '李老师';
UPDATE teacher SET avatar = '/seed/teacher-4.jpg' WHERE name = '陈老师';
UPDATE teacher SET avatar = '/seed/teacher-5.jpg' WHERE name = '刘老师';
UPDATE teacher SET avatar = '/seed/teacher-6.jpg' WHERE name = '赵老师';
UPDATE teacher SET avatar = '/seed/teacher-7.jpg' WHERE name = '孙老师';
UPDATE teacher SET avatar = '/seed/teacher-8.jpg' WHERE name = '周老师';
UPDATE teacher SET avatar = '/seed/teacher-9.jpg' WHERE name = '吴老师';

/* ============ 资讯封面 ============ */
UPDATE article SET cover_url = '/seed/article-1.jpg'  WHERE title = '2027 考研全年复习时间轴';
UPDATE article SET cover_url = '/seed/article-2.jpg'  WHERE title = '英语阅读提分的三个关键习惯';
UPDATE article SET cover_url = '/seed/article-3.jpg'  WHERE title = '考研报名与现场确认注意事项';
UPDATE article SET cover_url = '/seed/article-4.jpg'  WHERE title = '2027 考研择校指南：从专业、城市到报录比';
UPDATE article SET cover_url = '/seed/article-5.jpg'  WHERE title = '2027 考研报名流程与关键时间节点';
UPDATE article SET cover_url = '/seed/article-6.jpg'  WHERE title = '2025 考研国家线解读：涨跌背后的信号';
UPDATE article SET cover_url = '/seed/article-7.jpg'  WHERE title = '英语二从 60 分到 80 分：阅读与写作提分路径';
UPDATE article SET cover_url = '/seed/article-8.jpg'  WHERE title = '数学三复习顺序：基础、强化、冲刺怎么安排';
UPDATE article SET cover_url = '/seed/article-9.jpg'  WHERE title = '管理类联考 199 三个月冲刺计划';
UPDATE article SET cover_url = '/seed/article-10.jpg' WHERE title = '法硕（非法学）跨考：专业课背诵与案例训练';
UPDATE article SET cover_url = '/seed/article-11.jpg' WHERE title = '教育学 333 背诵方法：框架 + 关键词 + 输出';
UPDATE article SET cover_url = '/seed/article-12.jpg' WHERE title = '复试与调剂全流程：时间节点与准备清单';
UPDATE article SET cover_url = '/seed/article-13.jpg' WHERE title = '考研初试成绩公布后，如何判断能否进复试';

/* ============ 首页 Banner ============ */
UPDATE banner SET image_url = '/seed/banner-1.jpg' WHERE title = '2028 考研全程班';
UPDATE banner SET image_url = '/seed/banner-2.jpg' WHERE title = '2028 名师课程限时优惠';
UPDATE banner SET image_url = '/seed/banner-3.jpg' WHERE title = '2028 备考季春季全程班';
UPDATE banner SET image_url = '/seed/banner-4.jpg' WHERE title = '2028 专业课一对一辅导';

-- 兼容尚未执行 update-banner-2028.sql 的旧标题
UPDATE banner SET image_url = '/seed/banner-1.jpg' WHERE title = '2027 考研全程班';
UPDATE banner SET image_url = '/seed/banner-2.jpg' WHERE title = '名师课程限时优惠';
UPDATE banner SET image_url = '/seed/banner-3.jpg' WHERE title = '2027 考研春季全程班';
UPDATE banner SET image_url = '/seed/banner-4.jpg' WHERE title = '专业课一对一辅导';

SELECT '课程 / 讲师 / 资讯 / Banner 配图已更新' AS message;
