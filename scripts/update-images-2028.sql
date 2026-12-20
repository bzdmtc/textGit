-- 2028 图片完善脚本（幂等，可重复执行）
-- 1) 轮播图：现有 4 条从 SVG 占位图换成实拍 JPG；新增 4 条考研科目主题轮播
-- 2) 课程封面：把早期用 SVG 占位图的 12 门课程换成实拍 JPG 封面
-- 说明：banner-5 ~ banner-8 取自新东方考研频道公开页面（kaoyan.xdf.cn）的栏目图，
--       已下载到 frontend/public/seed/ 并裁切为 1600x480、左侧加暗色渐变（仅为课程设计演示，不作商用）。
-- 执行：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/update-images-2028.sql

/* ============ 轮播图：现有 4 条换实拍图 ============ */
UPDATE banner SET image_url = '/seed/banner-1.jpg' WHERE title = '2028 考研全程班';
UPDATE banner SET image_url = '/seed/banner-2.jpg' WHERE title = '名师课程限时优惠';
UPDATE banner SET image_url = '/seed/banner-3.jpg' WHERE title = '2028 考研春季全程班';
UPDATE banner SET image_url = '/seed/banner-4.jpg' WHERE title = '专业课一对一辅导';

/* ============ 轮播图：新增 4 条（新东方考研主题图） ============ */
-- 图片右侧自带“考研政治/数学/英语 复习指导汇总”字样，首页左侧标题用互补文案避免左右重复
UPDATE banner SET title = '考研政治 · 高效复习路线' WHERE title = '考研政治复习指导汇总';
UPDATE banner SET title = '考研数学 · 题型突破攻略' WHERE title = '考研数学复习指导汇总';
UPDATE banner SET title = '考研英语 · 阅读写作提分' WHERE title = '考研英语复习指导汇总';

INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
SELECT '考研辅导方案 · 交互学习', '/seed/banner-5.jpg', '/courses', 50, 'ACTIVE', NULL, NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '考研辅导方案 · 交互学习');

INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
SELECT '考研政治 · 高效复习路线', '/seed/banner-6.jpg', '/courses?subject=政治', 60, 'ACTIVE', NULL, NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '考研政治 · 高效复习路线');

INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
SELECT '考研数学 · 题型突破攻略', '/seed/banner-7.jpg', '/courses?subject=数学一', 70, 'ACTIVE', NULL, NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '考研数学 · 题型突破攻略');

INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at)
SELECT '考研英语 · 阅读写作提分', '/seed/banner-8.jpg', '/courses?subject=英语一', 80, 'ACTIVE', NULL, NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '考研英语 · 阅读写作提分');

/* ============ 课程封面：SVG 占位图 → JPG 实拍图 ============ */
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

SELECT '图片数据更新完成' AS message;
