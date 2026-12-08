-- 补充演示数据：讲师 + 考研课程 + 章节 + 课时 + 课程讲师关联
-- 幂等脚本，可重复执行（按名称判重）。
-- 执行：sqlcmd -S localhost -E -C -b -f 65001 -d smart_learning -i scripts/seed-extra-courses.sql
SET NOCOUNT ON;
SET XACT_ABORT ON;

/* ============ 讲师 ============ */
IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'陈老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'陈老师', N'考研英语二主讲', '/seed/teacher-3.svg', N'英语',
            N'英语二阅读、翻译、写作全题型主讲，擅长用真题句法拆解带学生建立阅读逻辑，主张"少做题、做透题"。',
            40, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'刘老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'刘老师', N'考研数学二/三主讲', '/seed/teacher-2.svg', N'数学',
            N'数学二、数学三全程主讲，注重基础概念与计算规范，配套每周阶段测评和错题复盘。',
            50, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'赵老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'赵老师', N'管理类联考主讲', '/seed/teacher-1.svg', N'管综',
            N'管理类联考 199 综合能力主讲，逻辑与写作双模块教研负责人，总结出一套可复用的论证分析框架。',
            60, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'孙老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'孙老师', N'法硕专业课主讲', '/seed/teacher-1.svg', N'法硕',
            N'法硕（非法学）专业课主讲，刑法、民法教学经验丰富，擅长用案例串联法条与考点。',
            70, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'周老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'周老师', N'教育学 333 主讲', '/seed/teacher-1.svg', N'教育学',
            N'教育学考研 333 教育综合主讲，主张框架记忆 + 关键词输出，带过多届学员上岸师范类院校。',
            80, 'ACTIVE', NULL);

IF NOT EXISTS (SELECT 1 FROM teacher WHERE name = N'吴老师')
    INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
    VALUES (N'吴老师', N'心理学 347 主讲', '/seed/teacher-1.svg', N'心理学',
            N'应用心理专硕 347 主讲，普通心理学、统计与测量模块讲解细致，注重实验设计与答题规范。',
            90, 'ACTIVE', NULL);

/* ============ 课程 ============ */
IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'考研英语二强化提分班')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'考研英语二强化提分班', N'阅读真题 + 大小作文 + 翻译新题型', N'英语二', N'强化',
            '/seed/course-english.svg',
            N'面向英语二考生的强化课程：按年份精讲阅读真题，拆解选项陷阱；小作文覆盖书信、通知等常考类型，大作文提供图表描述与观点论证模板；翻译与新题型单独成章，配套课后练习。',
            699.00, 999.00, 4.80, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'考研数学二全程班')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'考研数学二全程班', N'高数 + 线代，从基础到真题', N'数学二', N'全程',
            '/seed/course-math.svg',
            N'数学二不考概率论，课程集中火力攻克高等数学与线性代数。基础阶段讲透极限、导数、积分，强化阶段按题型归纳方法，冲刺阶段用历年真题和模拟卷训练答题速度与准确率。',
            899.00, 1299.00, 4.85, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'考研数学三基础精讲')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'考研数学三基础精讲', N'微积分、概率论、线代基础打牢', N'数学三', N'基础',
            '/seed/course-math.svg',
            N'针对经济学、管理学门类考生的数学三基础课。从函数极限到多元微积分，从随机变量到参数估计，逐章建立知识框架，配合基础题训练，为强化阶段打好底子。',
            599.00, 899.00, 4.75, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'管理类联考综合能力冲刺')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'管理类联考综合能力冲刺', N'数学、逻辑、写作三科冲刺', N'管理类联考', N'冲刺',
            '/seed/course-math.svg',
            N'面向 MBA、MPAcc、MEM 等管理类联考考生。数学模块提炼高频模型与速解技巧，逻辑模块按题型训练形式逻辑与论证推理，写作模块提供论证有效性分析和论说文的成文框架。',
            799.00, 1199.00, 4.70, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'法硕（非法学）专业课精讲')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'法硕（非法学）专业课精讲', N'刑法、民法、综合课系统精讲', N'法硕', N'强化',
            '/seed/course-politics.svg',
            N'法硕（非法学）专业课系统课，覆盖刑法、民法、法理学、宪法学、中国法制史。以考试分析为纲，结合典型案例讲解法条适用，每章配套客观题与主观题答题训练。',
            999.00, 1499.00, 4.90, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'教育学 333 教育综合全程班')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'教育学 333 教育综合全程班', N'原理、中外教育史、教育心理学', N'教育学', N'全程',
            '/seed/course-politics.svg',
            N'教育硕士 333 教育综合全程班。教育学原理建立答题框架，中外教育史按时间线与人物专题梳理，教育心理学侧重学习理论与动机理论。提供背诵提纲和主观题批改思路。',
            799.00, 1199.00, 4.80, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'心理学 347 应用心理专硕班')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'心理学 347 应用心理专硕班', N'普心、发教、统计测量', N'心理学', N'强化',
            '/seed/course-politics.svg',
            N'应用心理专硕 347 强化课。普通心理学梳理核心概念与经典实验，发展与教育心理学按年龄阶段组织知识，心理统计与测量讲解常用公式和 SPSS 输出解读，配套实验设计专项训练。',
            899.00, 1299.00, 4.85, 0, 'PUBLISHED', NULL);

IF NOT EXISTS (SELECT 1 FROM course WHERE title = N'考研政治冲刺押题班')
    INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
    VALUES (N'考研政治冲刺押题班', N'时政 + 主观题模板 + 选择题抢分', N'政治', N'冲刺',
            '/seed/course-politics.svg',
            N'考前冲刺阶段的政治课程。集中梳理年度时政热点，按马原、毛中特、史纲、思修法基归纳主观题答题模板，同时用高频选择题查漏补缺，帮助考生在最后阶段稳定提分。',
            399.00, 599.00, 4.90, 0, 'PUBLISHED', NULL);

/* ============ 课程-讲师关联 ============ */
INSERT INTO course_teacher (course_id, teacher_id, sort)
SELECT c.id, t.id, 1
FROM course c
JOIN (VALUES
    (N'考研英语二强化提分班', N'陈老师'),
    (N'考研数学二全程班',     N'刘老师'),
    (N'考研数学三基础精讲',   N'刘老师'),
    (N'管理类联考综合能力冲刺', N'赵老师'),
    (N'法硕（非法学）专业课精讲', N'孙老师'),
    (N'教育学 333 教育综合全程班', N'周老师'),
    (N'心理学 347 应用心理专硕班', N'吴老师'),
    (N'考研政治冲刺押题班',   N'张老师')
) AS v(course_title, teacher_name) ON c.title = v.course_title
JOIN teacher t ON t.name = v.teacher_name
WHERE NOT EXISTS (
    SELECT 1 FROM course_teacher ct WHERE ct.course_id = c.id AND ct.teacher_id = t.id
);

/* ============ 章节 ============ */
INSERT INTO course_chapter (course_id, title, sort)
SELECT c.id, v.chapter_title, v.sort
FROM course c
JOIN (VALUES
    (N'考研英语二强化提分班', N'英语二阅读真题精讲', 1),
    (N'考研英语二强化提分班', N'小作文与大作文模板', 2),
    (N'考研英语二强化提分班', N'翻译与新题型技巧', 3),
    (N'考研数学二全程班',     N'高等数学核心题型', 1),
    (N'考研数学二全程班',     N'线性代数基础', 2),
    (N'考研数学二全程班',     N'真题综合训练', 3),
    (N'考研数学三基础精讲',   N'微积分基础', 1),
    (N'考研数学三基础精讲',   N'概率论与数理统计', 2),
    (N'考研数学三基础精讲',   N'线性代数基础', 3),
    (N'管理类联考综合能力冲刺', N'数学基础与速解技巧', 1),
    (N'管理类联考综合能力冲刺', N'逻辑推理', 2),
    (N'管理类联考综合能力冲刺', N'论证有效性分析与论说文', 3),
    (N'法硕（非法学）专业课精讲', N'刑法', 1),
    (N'法硕（非法学）专业课精讲', N'民法', 2),
    (N'法硕（非法学）专业课精讲', N'综合课：法理、宪法、法制史', 3),
    (N'教育学 333 教育综合全程班', N'教育学原理', 1),
    (N'教育学 333 教育综合全程班', N'中外教育史', 2),
    (N'教育学 333 教育综合全程班', N'教育心理学', 3),
    (N'心理学 347 应用心理专硕班', N'普通心理学', 1),
    (N'心理学 347 应用心理专硕班', N'发展与教育心理学', 2),
    (N'心理学 347 应用心理专硕班', N'心理统计与测量', 3),
    (N'考研政治冲刺押题班',   N'时政热点串讲', 1),
    (N'考研政治冲刺押题班',   N'主观题答题模板', 2),
    (N'考研政治冲刺押题班',   N'选择题高频考点', 3)
) AS v(course_title, chapter_title, sort) ON c.title = v.course_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_chapter ch
    WHERE ch.course_id = c.id AND ch.title = v.chapter_title
);

/* ============ 课时 ============ */
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, v.lesson_title,
       N'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4',
       v.duration_sec, v.is_trial, v.sort, 'ACTIVE'
FROM course_chapter ch
JOIN course c ON c.id = ch.course_id
JOIN (VALUES
    -- 英语二
    (N'考研英语二强化提分班', N'英语二阅读真题精讲', N'阅读真题方法论：定位与同义替换', 1320, 1, 1),
    (N'考研英语二强化提分班', N'英语二阅读真题精讲', N'2018-2022 阅读真题逐篇精讲', 1980, 0, 2),
    (N'考研英语二强化提分班', N'小作文与大作文模板', N'小作文：书信与通知的固定结构', 1080, 0, 1),
    (N'考研英语二强化提分班', N'小作文与大作文模板', N'大作文：图表描述与观点论证', 1500, 0, 2),
    (N'考研英语二强化提分班', N'翻译与新题型技巧', N'翻译断句与语序调整', 960, 0, 1),
    (N'考研英语二强化提分班', N'翻译与新题型技巧', N'新题型：匹配与小标题', 840, 0, 2),
    -- 数学二
    (N'考研数学二全程班', N'高等数学核心题型', N'极限与连续：常考模型', 1560, 1, 1),
    (N'考研数学二全程班', N'高等数学核心题型', N'一元积分与微分方程', 1740, 0, 2),
    (N'考研数学二全程班', N'线性代数基础', N'矩阵运算与秩', 1260, 0, 1),
    (N'考研数学二全程班', N'线性代数基础', N'特征值与二次型', 1380, 0, 2),
    (N'考研数学二全程班', N'真题综合训练', N'历年真题套卷限时训练', 2100, 0, 1),
    (N'考研数学二全程班', N'真题综合训练', N'错题复盘与计算规范', 1020, 0, 2),
    -- 数学三
    (N'考研数学三基础精讲', N'微积分基础', N'函数、极限与导数', 1440, 1, 1),
    (N'考研数学三基础精讲', N'微积分基础', N'多元函数微分与二重积分', 1620, 0, 2),
    (N'考研数学三基础精讲', N'概率论与数理统计', N'随机变量与常见分布', 1380, 0, 1),
    (N'考研数学三基础精讲', N'概率论与数理统计', N'参数估计与假设检验', 1200, 0, 2),
    (N'考研数学三基础精讲', N'线性代数基础', N'行列式与矩阵', 1140, 0, 1),
    (N'考研数学三基础精讲', N'线性代数基础', N'线性方程组与向量组', 1260, 0, 2),
    -- 管综
    (N'管理类联考综合能力冲刺', N'数学基础与速解技巧', N'算术与代数高频模型', 1320, 1, 1),
    (N'管理类联考综合能力冲刺', N'数学基础与速解技巧', N'几何与数据分析速解', 1200, 0, 2),
    (N'管理类联考综合能力冲刺', N'逻辑推理', N'形式逻辑：命题与推理', 1440, 0, 1),
    (N'管理类联考综合能力冲刺', N'逻辑推理', N'论证推理：削弱与加强', 1380, 0, 2),
    (N'管理类联考综合能力冲刺', N'论证有效性分析与论说文', N'论证有效性分析成文框架', 1080, 0, 1),
    (N'管理类联考综合能力冲刺', N'论证有效性分析与论说文', N'论说文审题与素材', 1200, 0, 2),
    -- 法硕
    (N'法硕（非法学）专业课精讲', N'刑法', N'犯罪构成与犯罪形态', 1500, 1, 1),
    (N'法硕（非法学）专业课精讲', N'刑法', N'刑罚论与分则高频罪名', 1620, 0, 2),
    (N'法硕（非法学）专业课精讲', N'民法', N'民事法律行为与代理', 1440, 0, 1),
    (N'法硕（非法学）专业课精讲', N'民法', N'物权、合同与侵权责任', 1680, 0, 2),
    (N'法硕（非法学）专业课精讲', N'综合课：法理、宪法、法制史', N'法理学核心范畴', 1200, 0, 1),
    (N'法硕（非法学）专业课精讲', N'综合课：法理、宪法、法制史', N'宪法制度与法制史专题', 1380, 0, 2),
    -- 教育学
    (N'教育学 333 教育综合全程班', N'教育学原理', N'教育与社会、教育与人的发展', 1440, 1, 1),
    (N'教育学 333 教育综合全程班', N'教育学原理', N'课程、教学与德育', 1500, 0, 2),
    (N'教育学 333 教育综合全程班', N'中外教育史', N'中国教育史时间线与人物', 1560, 0, 1),
    (N'教育学 333 教育综合全程班', N'中外教育史', N'外国教育史流派与思想家', 1500, 0, 2),
    (N'教育学 333 教育综合全程班', N'教育心理学', N'学习理论与动机理论', 1320, 0, 1),
    (N'教育学 333 教育综合全程班', N'教育心理学', N'知识建构与迁移', 1140, 0, 2),
    -- 心理学
    (N'心理学 347 应用心理专硕班', N'普通心理学', N'感知觉、记忆与思维', 1500, 1, 1),
    (N'心理学 347 应用心理专硕班', N'普通心理学', N'情绪、动机与人格', 1380, 0, 2),
    (N'心理学 347 应用心理专硕班', N'发展与教育心理学', N'发展阶段与关键期', 1320, 0, 1),
    (N'心理学 347 应用心理专硕班', N'发展与教育心理学', N'学习理论与教育应用', 1200, 0, 2),
    (N'心理学 347 应用心理专硕班', N'心理统计与测量', N'描述统计与推断统计', 1560, 0, 1),
    (N'心理学 347 应用心理专硕班', N'心理统计与测量', N'信度、效度与常用量表', 1380, 0, 2),
    -- 政治冲刺
    (N'考研政治冲刺押题班', N'时政热点串讲', N'年度时政大事专题', 1440, 1, 1),
    (N'考研政治冲刺押题班', N'时政热点串讲', N'时政与考点结合分析', 1260, 0, 2),
    (N'考研政治冲刺押题班', N'主观题答题模板', N'马原与毛中特答题模板', 1380, 0, 1),
    (N'考研政治冲刺押题班', N'主观题答题模板', N'史纲与思修法基模板', 1200, 0, 2),
    (N'考研政治冲刺押题班', N'选择题高频考点', N'高频选择题考点串讲', 1500, 0, 1),
    (N'考研政治冲刺押题班', N'选择题高频考点', N'易错易混点辨析', 1080, 0, 2)
) AS v(course_title, chapter_title, lesson_title, duration_sec, is_trial, sort)
  ON c.title = v.course_title AND ch.title = v.chapter_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_lesson l
    WHERE l.chapter_id = ch.id AND l.title = v.lesson_title
);

PRINT '课程补充数据执行完成';
