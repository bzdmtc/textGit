-- 模块 2：课程与内容权限 + 演示数据

INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT * FROM (
    SELECT 'course' AS module, 'browse' AS method, '课程管理' AS name, 'VIEW' AS type, '/admin/courses' AS menu_path, 'Reading' AS icon, 210 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT 'course', 'create', '新增课程', 'ACTION', NULL, NULL, 211, 'ACTIVE'
    UNION ALL SELECT 'course', 'edit', '编辑课程/章节课时', 'ACTION', NULL, NULL, 212, 'ACTIVE'
    UNION ALL SELECT 'course', 'delete', '删除课程', 'ACTION', NULL, NULL, 213, 'ACTIVE'
    UNION ALL SELECT 'course', 'publish', '上下架课程', 'ACTION', NULL, NULL, 214, 'ACTIVE'
    UNION ALL SELECT 'teacher', 'browse', '讲师管理', 'VIEW', '/admin/teachers', 'User', 220, 'ACTIVE'
    UNION ALL SELECT 'teacher', 'create', '新增讲师', 'ACTION', NULL, NULL, 221, 'ACTIVE'
    UNION ALL SELECT 'teacher', 'edit', '编辑讲师', 'ACTION', NULL, NULL, 222, 'ACTIVE'
    UNION ALL SELECT 'teacher', 'delete', '删除讲师', 'ACTION', NULL, NULL, 223, 'ACTIVE'
    UNION ALL SELECT 'article', 'browse', '文章管理', 'VIEW', '/admin/articles', 'Document', 230, 'ACTIVE'
    UNION ALL SELECT 'article', 'create', '新增文章', 'ACTION', NULL, NULL, 231, 'ACTIVE'
    UNION ALL SELECT 'article', 'edit', '编辑文章', 'ACTION', NULL, NULL, 232, 'ACTIVE'
    UNION ALL SELECT 'article', 'delete', '删除文章', 'ACTION', NULL, NULL, 233, 'ACTIVE'
    UNION ALL SELECT 'article', 'publish', '发布文章', 'ACTION', NULL, NULL, 234, 'ACTIVE'
    UNION ALL SELECT 'material', 'browse', '资料管理', 'VIEW', '/admin/materials', 'Folder', 240, 'ACTIVE'
    UNION ALL SELECT 'material', 'create', '新增资料', 'ACTION', NULL, NULL, 241, 'ACTIVE'
    UNION ALL SELECT 'material', 'edit', '编辑资料', 'ACTION', NULL, NULL, 242, 'ACTIVE'
    UNION ALL SELECT 'material', 'delete', '删除资料', 'ACTION', NULL, NULL, 243, 'ACTIVE'
    UNION ALL SELECT 'banner', 'browse', 'Banner 管理', 'VIEW', '/admin/banners', 'Picture', 250, 'ACTIVE'
    UNION ALL SELECT 'banner', 'create', '新增 Banner', 'ACTION', NULL, NULL, 251, 'ACTIVE'
    UNION ALL SELECT 'banner', 'edit', '编辑 Banner', 'ACTION', NULL, NULL, 252, 'ACTIVE'
    UNION ALL SELECT 'banner', 'delete', '删除 Banner', 'ACTION', NULL, NULL, 253, 'ACTIVE'
    UNION ALL SELECT 'file', 'upload', '上传文件', 'ACTION', NULL, NULL, 260, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM sys_priv p WHERE p.module = v.module AND p.method = v.method);

-- 管理员自动补齐新权限
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id);

-- 讲师：课程/文章/资料自有内容 + 上传
INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'TEACHER'
  AND (
        (p.module IN ('course','article','material') AND p.method IN ('browse','create','edit','delete','publish'))
     OR (p.module = 'file' AND p.method = 'upload')
     OR (p.module = 'teacher' AND p.method = 'browse')
  )
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id);

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id) VALUES
('张老师', '考研政治主讲', '/seed/teacher-1.svg', '政治', '深耕考研政治教学 10 年，擅长框架式教学与主观题答题模板。', 10, 'ACTIVE', 2),
('王老师', '考研数学主讲', '/seed/teacher-2.svg', '数学', '考研数学一/二/三全覆盖，注重基础题型与计算能力训练。', 20, 'ACTIVE', 4),
('李老师', '考研英语主讲', '/seed/teacher-3.svg', '英语', '英语一/英语二阅读与写作主讲，长难句拆解方法清晰。', 30, 'ACTIVE', NULL);

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id) VALUES
('考研政治强化提升班', '框架梳理 + 主观题模板', '政治', '强化', '/seed/course-politics.svg', '覆盖马原、毛中特、史纲、思修法基，配套章节练习与主观题批改思路。', 599.00, 899.00, 4.90, 1280, 'PUBLISHED', 2),
('考研英语一基础精讲', '词汇、长难句、阅读起步', '英语一', '基础', '/seed/course-english.svg', '从核心词汇与语法长难句开始，建立阅读和写作的基础能力。', 499.00, 799.00, 4.80, 960, 'PUBLISHED', 2),
('考研数学一强化班', '高数、线代、概率强化', '数学一', '强化', '/seed/course-math.svg', '按题型模块拆解，配合阶段测评和错题复盘。', 699.00, 999.00, 4.90, 1560, 'PUBLISHED', 4),
('计算机 408 专业课冲刺', '数据结构、组成原理、操作系统、网络', '计算机408', '冲刺', '/seed/course-cs.svg', '408 高频考点串讲、真题精讲与模拟套卷训练。', 899.00, 1299.00, 4.70, 680, 'PUBLISHED', 4);

INSERT INTO course_teacher (course_id, teacher_id, sort)
SELECT c.id, t.id, 1 FROM course c JOIN teacher t ON
    (c.title = '考研政治强化提升班' AND t.name = '张老师')
 OR (c.title = '考研英语一基础精讲' AND t.name = '李老师')
 OR (c.title = '考研数学一强化班' AND t.name = '王老师')
 OR (c.title = '计算机 408 专业课冲刺' AND t.name = '王老师');

INSERT INTO course_chapter (course_id, title, sort)
SELECT id, '马克思主义基本原理', 1 FROM course WHERE title = '考研政治强化提升班';
INSERT INTO course_chapter (course_id, title, sort)
SELECT id, '毛泽东思想和中国特色社会主义理论体系', 2 FROM course WHERE title = '考研政治强化提升班';
INSERT INTO course_chapter (course_id, title, sort)
SELECT id, '核心词汇与长难句', 1 FROM course WHERE title = '考研英语一基础精讲';
INSERT INTO course_chapter (course_id, title, sort)
SELECT id, '高等数学强化', 1 FROM course WHERE title = '考研数学一强化班';
INSERT INTO course_chapter (course_id, title, sort)
SELECT id, '408 高频考点串讲', 1 FROM course WHERE title = '计算机 408 专业课冲刺';

INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '导学：马原框架与复习方法', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 720, 1, 1, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研政治强化提升班' AND ch.title = '马克思主义基本原理';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '唯物论核心考点', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 1800, 0, 2, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研政治强化提升班' AND ch.title = '马克思主义基本原理';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '辩证法高频题型', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 2100, 0, 3, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研政治强化提升班' AND ch.title = '马克思主义基本原理';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '核心词汇速记方法', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 1500, 1, 1, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研英语一基础精讲' AND ch.title = '核心词汇与长难句';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '长难句拆解示例', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 1800, 0, 2, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研英语一基础精讲' AND ch.title = '核心词汇与长难句';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '极限与连续题型精讲', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 2400, 1, 1, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '考研数学一强化班' AND ch.title = '高等数学强化';
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, '数据结构高频考点', 'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4', 2700, 1, 1, 'ACTIVE'
FROM course_chapter ch JOIN course c ON c.id = ch.course_id
WHERE c.title = '计算机 408 专业课冲刺' AND ch.title = '408 高频考点串讲';

INSERT INTO article_category (name, sort) VALUES
('考研资讯', 10),
('复习经验', 20),
('政策解读', 30);

INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
SELECT c.id, '2027 考研全年复习时间轴', '从基础到冲刺的阶段目标与复习重点。', '/seed/article-1.svg',
       '<p>基础阶段以理解概念和建立框架为主，强化阶段开始专题训练，冲刺阶段以真题和模拟卷为主。</p><p>建议每周固定复盘一次，把错题和模糊知识点集中整理。</p>',
       '张老师', 'PUBLISHED', UTC_TIMESTAMP(3), 128, 2
FROM article_category c WHERE c.name = '考研资讯';
INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
SELECT c.id, '英语阅读提分的三个关键习惯', '精读、错题归因、长难句拆解。', '/seed/article-2.svg',
       '<p>阅读提分不是单纯刷题，而是每篇错题都要归因：是词汇、语法、逻辑还是选项陷阱。</p>',
       '李老师', 'PUBLISHED', UTC_TIMESTAMP(3), 86, 2
FROM article_category c WHERE c.name = '复习经验';
INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
SELECT c.id, '考研报名与现场确认注意事项', '报名材料、时间节点与常见问题。', '/seed/article-3.svg',
       '<p>请提前准备身份证、学历证明和电子照片，关注目标院校研招网通知。</p>',
       '张老师', 'PUBLISHED', UTC_TIMESTAMP(3), 64, 2
FROM article_category c WHERE c.name = '政策解读';

INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id) VALUES
('考研数学公式速查手册', '数学', '/seed/kaoyan-notes.txt', 2048, 320, 'ACTIVE', 2),
('考研英语高频词汇表', '英语', '/seed/kaoyan-notes.txt', 1536, 210, 'ACTIVE', 2);

INSERT INTO banner (title, image_url, link_url, sort, status, start_at, end_at) VALUES
('2027 考研全程班', '/seed/banner-1.svg', '/courses', 10, 'ACTIVE', NULL, NULL),
('名师课程限时优惠', '/seed/banner-2.svg', '/courses', 20, 'ACTIVE', NULL, NULL);
