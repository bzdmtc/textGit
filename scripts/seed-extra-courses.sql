-- 补充演示数据：讲师 + 考研课程 + 章节 + 课时 + 课程讲师关联
-- 幂等脚本，可重复执行（按名称判重）。
-- 执行：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/seed-extra-courses.sql

/* ============ 讲师 ============ */
INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '陈老师', '考研英语二主讲', '/seed/teacher-3.svg', '英语', '英语二阅读、翻译、写作全题型主讲，擅长用真题句法拆解带学生建立阅读逻辑，主张"少做题、做透题"。', 40, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '陈老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '刘老师', '考研数学二/三主讲', '/seed/teacher-2.svg', '数学', '数学二、数学三全程主讲，注重基础概念与计算规范，配套每周阶段测评和错题复盘。', 50, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '刘老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '赵老师', '管理类联考主讲', '/seed/teacher-1.svg', '管综', '管理类联考 199 综合能力主讲，逻辑与写作双模块教研负责人，总结出一套可复用的论证分析框架。', 60, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '赵老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '孙老师', '法硕专业课主讲', '/seed/teacher-1.svg', '法硕', '法硕（非法学）专业课主讲，刑法、民法教学经验丰富，擅长用案例串联法条与考点。', 70, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '孙老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '周老师', '教育学 333 主讲', '/seed/teacher-1.svg', '教育学', '教育学考研 333 教育综合主讲，主张框架记忆 + 关键词输出，带过多届学员上岸师范类院校。', 80, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '周老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '吴老师', '心理学 347 主讲', '/seed/teacher-1.svg', '心理学', '应用心理专硕 347 主讲，普通心理学、统计与测量模块讲解细致，注重实验设计与答题规范。', 90, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '吴老师');

/* ============ 课程 ============ */
INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研英语二强化提分班', '阅读真题 + 大小作文 + 翻译新题型', '英语二', '强化', '/seed/course-english.svg', '面向英语二考生的强化课程：按年份精讲阅读真题，拆解选项陷阱；小作文覆盖书信、通知等常考类型，大作文提供图表描述与观点论证模板；翻译与新题型单独成章，配套课后练习。', 699.00, 999.00, 4.80, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研英语二强化提分班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研数学二全程班', '高数 + 线代，从基础到真题', '数学二', '全程', '/seed/course-math.svg', '数学二不考概率论，课程集中火力攻克高等数学与线性代数。基础阶段讲透极限、导数、积分，强化阶段按题型归纳方法，冲刺阶段用历年真题和模拟卷训练答题速度与准确率。', 899.00, 1299.00, 4.85, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研数学二全程班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研数学三基础精讲', '微积分、概率论、线代基础打牢', '数学三', '基础', '/seed/course-math.svg', '针对经济学、管理学门类考生的数学三基础课。从函数极限到多元微积分，从随机变量到参数估计，逐章建立知识框架，配合基础题训练，为强化阶段打好底子。', 599.00, 899.00, 4.75, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研数学三基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '管理类联考综合能力冲刺', '数学、逻辑、写作三科冲刺', '管理类联考', '冲刺', '/seed/course-math.svg', '面向 MBA、MPAcc、MEM 等管理类联考考生。数学模块提炼高频模型与速解技巧，逻辑模块按题型训练形式逻辑与论证推理，写作模块提供论证有效性分析和论说文的成文框架。', 799.00, 1199.00, 4.70, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '管理类联考综合能力冲刺');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '法硕（非法学）专业课精讲', '刑法、民法、综合课系统精讲', '法硕', '强化', '/seed/course-politics.svg', '法硕（非法学）专业课系统课，覆盖刑法、民法、法理学、宪法学、中国法制史。以考试分析为纲，结合典型案例讲解法条适用，每章配套客观题与主观题答题训练。', 999.00, 1499.00, 4.90, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '法硕（非法学）专业课精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '教育学 333 教育综合全程班', '原理、中外教育史、教育心理学', '教育学', '全程', '/seed/course-politics.svg', '教育硕士 333 教育综合全程班。教育学原理建立答题框架，中外教育史按时间线与人物专题梳理，教育心理学侧重学习理论与动机理论。提供背诵提纲和主观题批改思路。', 799.00, 1199.00, 4.80, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '教育学 333 教育综合全程班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '心理学 347 应用心理专硕班', '普心、发教、统计测量', '心理学', '强化', '/seed/course-politics.svg', '应用心理专硕 347 强化课。普通心理学梳理核心概念与经典实验，发展与教育心理学按年龄阶段组织知识，心理统计与测量讲解常用公式和 SPSS 输出解读，配套实验设计专项训练。', 899.00, 1299.00, 4.85, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '心理学 347 应用心理专硕班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研政治冲刺押题班', '时政 + 主观题模板 + 选择题抢分', '政治', '冲刺', '/seed/course-politics.svg', '考前冲刺阶段的政治课程。集中梳理年度时政热点，按马原、毛中特、史纲、思修法基归纳主观题答题模板，同时用高频选择题查漏补缺，帮助考生在最后阶段稳定提分。', 399.00, 599.00, 4.90, 0, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研政治冲刺押题班');

/* ============ 课程-讲师关联 ============ */
INSERT INTO course_teacher (course_id, teacher_id, sort)
SELECT c.id, t.id, 1
FROM course c
JOIN (
    SELECT '考研英语二强化提分班' AS course_title, '陈老师' AS teacher_name
    UNION ALL SELECT '考研数学二全程班', '刘老师'
    UNION ALL SELECT '考研数学三基础精讲', '刘老师'
    UNION ALL SELECT '管理类联考综合能力冲刺', '赵老师'
    UNION ALL SELECT '法硕（非法学）专业课精讲', '孙老师'
    UNION ALL SELECT '教育学 333 教育综合全程班', '周老师'
    UNION ALL SELECT '心理学 347 应用心理专硕班', '吴老师'
    UNION ALL SELECT '考研政治冲刺押题班', '张老师'
) AS v ON c.title = v.course_title
JOIN teacher t ON t.name = v.teacher_name
WHERE NOT EXISTS (
    SELECT 1 FROM course_teacher ct WHERE ct.course_id = c.id AND ct.teacher_id = t.id
);

/* ============ 章节 ============ */
INSERT INTO course_chapter (course_id, title, sort)
SELECT c.id, v.chapter_title, v.sort
FROM course c
JOIN (
    SELECT '考研英语二强化提分班' AS course_title, '英语二阅读真题精讲' AS chapter_title, 1 AS sort
    UNION ALL SELECT '考研英语二强化提分班', '小作文与大作文模板', 2
    UNION ALL SELECT '考研英语二强化提分班', '翻译与新题型技巧', 3
    UNION ALL SELECT '考研数学二全程班', '高等数学核心题型', 1
    UNION ALL SELECT '考研数学二全程班', '线性代数基础', 2
    UNION ALL SELECT '考研数学二全程班', '真题综合训练', 3
    UNION ALL SELECT '考研数学三基础精讲', '微积分基础', 1
    UNION ALL SELECT '考研数学三基础精讲', '概率论与数理统计', 2
    UNION ALL SELECT '考研数学三基础精讲', '线性代数基础', 3
    UNION ALL SELECT '管理类联考综合能力冲刺', '数学基础与速解技巧', 1
    UNION ALL SELECT '管理类联考综合能力冲刺', '逻辑推理', 2
    UNION ALL SELECT '管理类联考综合能力冲刺', '论证有效性分析与论说文', 3
    UNION ALL SELECT '法硕（非法学）专业课精讲', '刑法', 1
    UNION ALL SELECT '法硕（非法学）专业课精讲', '民法', 2
    UNION ALL SELECT '法硕（非法学）专业课精讲', '综合课：法理、宪法、法制史', 3
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育学原理', 1
    UNION ALL SELECT '教育学 333 教育综合全程班', '中外教育史', 2
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育心理学', 3
    UNION ALL SELECT '心理学 347 应用心理专硕班', '普通心理学', 1
    UNION ALL SELECT '心理学 347 应用心理专硕班', '发展与教育心理学', 2
    UNION ALL SELECT '心理学 347 应用心理专硕班', '心理统计与测量', 3
    UNION ALL SELECT '考研政治冲刺押题班', '时政热点串讲', 1
    UNION ALL SELECT '考研政治冲刺押题班', '主观题答题模板', 2
    UNION ALL SELECT '考研政治冲刺押题班', '选择题高频考点', 3
) AS v ON c.title = v.course_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_chapter ch
    WHERE ch.course_id = c.id AND ch.title = v.chapter_title
);

/* ============ 课时 ============ */
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, v.lesson_title,
       'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4',
       v.duration_sec, v.is_trial, v.sort, 'ACTIVE'
FROM course_chapter ch
JOIN course c ON c.id = ch.course_id
JOIN (
    SELECT '考研英语二强化提分班' AS course_title, '英语二阅读真题精讲' AS chapter_title, '阅读真题方法论：定位与同义替换' AS lesson_title, 1320 AS duration_sec, 1 AS is_trial, 1 AS sort
    UNION ALL SELECT '考研英语二强化提分班', '英语二阅读真题精讲', '2018-2022 阅读真题逐篇精讲', 1980, 0, 2
    UNION ALL SELECT '考研英语二强化提分班', '小作文与大作文模板', '小作文：书信与通知的固定结构', 1080, 0, 1
    UNION ALL SELECT '考研英语二强化提分班', '小作文与大作文模板', '大作文：图表描述与观点论证', 1500, 0, 2
    UNION ALL SELECT '考研英语二强化提分班', '翻译与新题型技巧', '翻译断句与语序调整', 960, 0, 1
    UNION ALL SELECT '考研英语二强化提分班', '翻译与新题型技巧', '新题型：匹配与小标题', 840, 0, 2
    UNION ALL SELECT '考研数学二全程班', '高等数学核心题型', '极限与连续：常考模型', 1560, 1, 1
    UNION ALL SELECT '考研数学二全程班', '高等数学核心题型', '一元积分与微分方程', 1740, 0, 2
    UNION ALL SELECT '考研数学二全程班', '线性代数基础', '矩阵运算与秩', 1260, 0, 1
    UNION ALL SELECT '考研数学二全程班', '线性代数基础', '特征值与二次型', 1380, 0, 2
    UNION ALL SELECT '考研数学二全程班', '真题综合训练', '历年真题套卷限时训练', 2100, 0, 1
    UNION ALL SELECT '考研数学二全程班', '真题综合训练', '错题复盘与计算规范', 1020, 0, 2
    UNION ALL SELECT '考研数学三基础精讲', '微积分基础', '函数、极限与导数', 1440, 1, 1
    UNION ALL SELECT '考研数学三基础精讲', '微积分基础', '多元函数微分与二重积分', 1620, 0, 2
    UNION ALL SELECT '考研数学三基础精讲', '概率论与数理统计', '随机变量与常见分布', 1380, 0, 1
    UNION ALL SELECT '考研数学三基础精讲', '概率论与数理统计', '参数估计与假设检验', 1200, 0, 2
    UNION ALL SELECT '考研数学三基础精讲', '线性代数基础', '行列式与矩阵', 1140, 0, 1
    UNION ALL SELECT '考研数学三基础精讲', '线性代数基础', '线性方程组与向量组', 1260, 0, 2
    UNION ALL SELECT '管理类联考综合能力冲刺', '数学基础与速解技巧', '算术与代数高频模型', 1320, 1, 1
    UNION ALL SELECT '管理类联考综合能力冲刺', '数学基础与速解技巧', '几何与数据分析速解', 1200, 0, 2
    UNION ALL SELECT '管理类联考综合能力冲刺', '逻辑推理', '形式逻辑：命题与推理', 1440, 0, 1
    UNION ALL SELECT '管理类联考综合能力冲刺', '逻辑推理', '论证推理：削弱与加强', 1380, 0, 2
    UNION ALL SELECT '管理类联考综合能力冲刺', '论证有效性分析与论说文', '论证有效性分析成文框架', 1080, 0, 1
    UNION ALL SELECT '管理类联考综合能力冲刺', '论证有效性分析与论说文', '论说文审题与素材', 1200, 0, 2
    UNION ALL SELECT '法硕（非法学）专业课精讲', '刑法', '犯罪构成与犯罪形态', 1500, 1, 1
    UNION ALL SELECT '法硕（非法学）专业课精讲', '刑法', '刑罚论与分则高频罪名', 1620, 0, 2
    UNION ALL SELECT '法硕（非法学）专业课精讲', '民法', '民事法律行为与代理', 1440, 0, 1
    UNION ALL SELECT '法硕（非法学）专业课精讲', '民法', '物权、合同与侵权责任', 1680, 0, 2
    UNION ALL SELECT '法硕（非法学）专业课精讲', '综合课：法理、宪法、法制史', '法理学核心范畴', 1200, 0, 1
    UNION ALL SELECT '法硕（非法学）专业课精讲', '综合课：法理、宪法、法制史', '宪法制度与法制史专题', 1380, 0, 2
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育学原理', '教育与社会、教育与人的发展', 1440, 1, 1
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育学原理', '课程、教学与德育', 1500, 0, 2
    UNION ALL SELECT '教育学 333 教育综合全程班', '中外教育史', '中国教育史时间线与人物', 1560, 0, 1
    UNION ALL SELECT '教育学 333 教育综合全程班', '中外教育史', '外国教育史流派与思想家', 1500, 0, 2
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育心理学', '学习理论与动机理论', 1320, 0, 1
    UNION ALL SELECT '教育学 333 教育综合全程班', '教育心理学', '知识建构与迁移', 1140, 0, 2
    UNION ALL SELECT '心理学 347 应用心理专硕班', '普通心理学', '感知觉、记忆与思维', 1500, 1, 1
    UNION ALL SELECT '心理学 347 应用心理专硕班', '普通心理学', '情绪、动机与人格', 1380, 0, 2
    UNION ALL SELECT '心理学 347 应用心理专硕班', '发展与教育心理学', '发展阶段与关键期', 1320, 0, 1
    UNION ALL SELECT '心理学 347 应用心理专硕班', '发展与教育心理学', '学习理论与教育应用', 1200, 0, 2
    UNION ALL SELECT '心理学 347 应用心理专硕班', '心理统计与测量', '描述统计与推断统计', 1560, 0, 1
    UNION ALL SELECT '心理学 347 应用心理专硕班', '心理统计与测量', '信度、效度与常用量表', 1380, 0, 2
    UNION ALL SELECT '考研政治冲刺押题班', '时政热点串讲', '年度时政大事专题', 1440, 1, 1
    UNION ALL SELECT '考研政治冲刺押题班', '时政热点串讲', '时政与考点结合分析', 1260, 0, 2
    UNION ALL SELECT '考研政治冲刺押题班', '主观题答题模板', '马原与毛中特答题模板', 1380, 0, 1
    UNION ALL SELECT '考研政治冲刺押题班', '主观题答题模板', '史纲与思修法基模板', 1200, 0, 2
    UNION ALL SELECT '考研政治冲刺押题班', '选择题高频考点', '高频选择题考点串讲', 1500, 0, 1
    UNION ALL SELECT '考研政治冲刺押题班', '选择题高频考点', '易错易混点辨析', 1080, 0, 2
) AS v
  ON c.title = v.course_title AND ch.title = v.chapter_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_lesson l
    WHERE l.chapter_id = ch.id AND l.title = v.lesson_title
);

SELECT '课程补充数据执行完成' AS message;
