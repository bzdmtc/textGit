-- 2028 备考季追加演示数据：讲师 + 课程（章节/课时）+ 院校（专业/分数线/报录比）+ 题目 + 文章 + 资料
-- 幂等脚本，可重复执行（按名称 / 标题 / 题干判重）。
-- 执行：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/seed-more-2028.sql
-- 说明：分数线、报录比均为演示用参考数据，非官方公布数据。

/* ============ 讲师（+3） ============ */
INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '郑老师', '计算机 408 主讲', '/seed/teacher-4.jpg', '计算机408', '计算机 408 四门课（数据结构、组成原理、操作系统、计算机网络）全程主讲，擅长用真题串讲高频考点。', 100, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '郑老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '冯老师', '考研英语一 / 复试英语主讲', '/seed/teacher-5.jpg', '英语', '英语一阅读、写作与复试口语主讲，注重长难句拆解与面试表达训练。', 110, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '冯老师');

INSERT INTO teacher (name, title, avatar, subject, introduction, sort, status, owner_user_id)
SELECT '何老师', '金融与会计专业课主讲', '/seed/teacher-6.jpg', '专业课', '金融学综合 431 与管理类联考写作主讲，擅长框架化梳理专业课主观题。', 120, 'ACTIVE', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM teacher WHERE name = '何老师');

/* ============ 课程（+10） ============ */
INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研英语一强化提分班', '阅读理解 + 翻译 + 图画作文', '英语一', '强化', '/seed/course-english2.jpg', '面向英语一考生的强化课程。按题型拆解阅读细节题、推断题和主旨题，逐段精讲 2019-2023 年真题；翻译部分训练长难句断句与语序调整；写作覆盖应用文和图画作文两套高分框架。', 699.00, 999.00, 4.85, 860, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研英语一强化提分班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研英语一冲刺模考班', '全真模考 + 考前点睛', '英语一', '冲刺', '/seed/course-english.jpg', '考前冲刺阶段的英语一课程。三套全真模拟卷严格限时训练，逐题讲评阅读、新题型、翻译与写作；考前点睛课复盘高频词汇、长难句和作文押题。', 499.00, 699.00, 4.80, 540, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研英语一冲刺模考班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研英语二基础精讲', '词汇、长难句、阅读起步', '英语二', '基础', '/seed/course-english2.jpg', '英语二从核心词汇与长难句开始，逐步过渡到阅读、完形和新题型的题型认知，适合基础薄弱或起步较晚的考生打基础。', 499.00, 799.00, 4.75, 620, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研英语二基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研数学一基础精讲', '高数、线代、概率基础打牢', '数学一', '基础', '/seed/course-math1.jpg', '数学一基础阶段课程：高等数学从函数、极限、导数、积分逐章讲解，线性代数与概率论同步打基础，每章配套基础题训练，为强化阶段做好准备。', 599.00, 899.00, 4.85, 980, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研数学一基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研数学一全程班', '基础到冲刺一站式备考', '数学一', '全程', '/seed/course-math2.jpg', '数学一全程班：基础阶段建立知识框架，强化阶段按题型专项突破高数、线代、概率，冲刺阶段用历年真题和模拟卷训练答题速度与准确率。', 999.00, 1499.00, 4.90, 1450, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研数学一全程班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研数学二强化班', '高数 + 线代题型强化', '数学二', '强化', '/seed/course-math3.jpg', '数学二强化课程，聚焦高等数学与线性代数的高频题型：中值定理、定积分应用、微分方程、向量组与二次型，配套错题复盘方法。', 699.00, 999.00, 4.80, 760, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研数学二强化班');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '计算机 408 基础精讲', '数据结构 + 组成原理入门', '计算机408', '基础', '/seed/course-cs.jpg', '计算机 408 基础班：数据结构从线性表、树到图、查找与排序；计算机组成原理从数据表示、存储系统到指令系统逐章讲解，为强化和真题阶段打基础。', 699.00, 999.00, 4.80, 640, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '计算机 408 基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研政治基础精讲', '马原、毛中特、史纲、思修打底', '政治', '基础', '/seed/course-politics.jpg', '考研政治基础课程：马原建立唯物论与辩证法框架，毛中特与史纲按时间线梳理知识脉络，思修法基抓住核心考点，适合第一轮系统学习。', 399.00, 599.00, 4.70, 1180, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研政治基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '管理类联考基础精讲', '数学、逻辑、写作基础入门', '管理类联考', '基础', '/seed/course-management.jpg', '管理类联考 199 综合能力基础课：数学覆盖算术、代数、几何与数据分析的基础模型，逻辑从形式逻辑入门，写作介绍论证有效性分析与论说文的基本框架。', 599.00, 899.00, 4.75, 520, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '管理类联考基础精讲');

INSERT INTO course (title, subtitle, subject, stage, cover_url, description, price, original_price, rating, student_count, status, owner_user_id)
SELECT '考研复试英语口语与面试', '自我介绍 + 专业问答 + 综合面试', '英语一', '复试', '/seed/course-english.jpg', '考研复试课程：英语口语部分训练自我介绍、常见问答和专业英语表达；综合面试部分讲解复试流程、礼仪、导师沟通与科研经历陈述。', 399.00, 599.00, 4.80, 380, 'PUBLISHED', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM course WHERE title = '考研复试英语口语与面试');

/* ============ 课程-讲师关联 ============ */
INSERT INTO course_teacher (course_id, teacher_id, sort)
SELECT c.id, t.id, 1
FROM course c
JOIN (
    SELECT '考研英语一强化提分班' AS course_title, '李老师' AS teacher_name
    UNION ALL SELECT '考研英语一冲刺模考班', '冯老师'
    UNION ALL SELECT '考研英语二基础精讲', '李老师'
    UNION ALL SELECT '考研数学一基础精讲', '王老师'
    UNION ALL SELECT '考研数学一全程班', '王老师'
    UNION ALL SELECT '考研数学二强化班', '刘老师'
    UNION ALL SELECT '计算机 408 基础精讲', '郑老师'
    UNION ALL SELECT '考研政治基础精讲', '张老师'
    UNION ALL SELECT '管理类联考基础精讲', '赵老师'
    UNION ALL SELECT '考研复试英语口语与面试', '冯老师'
) AS v ON c.title = v.course_title
JOIN teacher t ON t.name = v.teacher_name
WHERE NOT EXISTS (
    SELECT 1 FROM course_teacher ct WHERE ct.course_id = c.id AND ct.teacher_id = t.id
);

/* ============ 章节（+20） ============ */
INSERT INTO course_chapter (course_id, title, sort)
SELECT c.id, v.chapter_title, v.sort
FROM course c
JOIN (
    SELECT '考研英语一强化提分班' AS course_title, '阅读理解强化' AS chapter_title, 1 AS sort
    UNION ALL SELECT '考研英语一强化提分班', '写作与翻译强化', 2
    UNION ALL SELECT '考研英语一冲刺模考班', '全真模考与讲评', 1
    UNION ALL SELECT '考研英语一冲刺模考班', '考前点睛', 2
    UNION ALL SELECT '考研英语二基础精讲', '词汇与长难句基础', 1
    UNION ALL SELECT '考研英语二基础精讲', '基础阅读与完形', 2
    UNION ALL SELECT '考研数学一基础精讲', '高等数学基础', 1
    UNION ALL SELECT '考研数学一基础精讲', '线性代数与概率论基础', 2
    UNION ALL SELECT '考研数学一全程班', '高等数学全程', 1
    UNION ALL SELECT '考研数学一全程班', '线性代数与概率论全程', 2
    UNION ALL SELECT '考研数学二强化班', '高等数学强化', 1
    UNION ALL SELECT '考研数学二强化班', '线性代数强化', 2
    UNION ALL SELECT '计算机 408 基础精讲', '数据结构基础', 1
    UNION ALL SELECT '计算机 408 基础精讲', '计算机组成原理基础', 2
    UNION ALL SELECT '考研政治基础精讲', '马克思主义基本原理基础', 1
    UNION ALL SELECT '考研政治基础精讲', '毛中特与史纲基础', 2
    UNION ALL SELECT '管理类联考基础精讲', '数学基础', 1
    UNION ALL SELECT '管理类联考基础精讲', '逻辑基础', 2
    UNION ALL SELECT '考研复试英语口语与面试', '复试英语口语', 1
    UNION ALL SELECT '考研复试英语口语与面试', '综合面试指导', 2
) AS v ON c.title = v.course_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_chapter ch WHERE ch.course_id = c.id AND ch.title = v.chapter_title
);

/* ============ 课时（+40） ============ */
INSERT INTO course_lesson (chapter_id, title, video_url, duration_sec, is_trial, sort, status)
SELECT ch.id, v.lesson_title,
       'https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4',
       v.duration_sec, v.is_trial, v.sort, 'ACTIVE'
FROM course_chapter ch
JOIN course c ON c.id = ch.course_id
JOIN (
    SELECT '考研英语一强化提分班' AS course_title, '阅读理解强化' AS chapter_title, '细节题与推断题定位技巧' AS lesson_title, 1320 AS duration_sec, 1 AS is_trial, 1 AS sort
    UNION ALL SELECT '考研英语一强化提分班', '阅读理解强化', '2019-2023 英语一阅读真题精讲', 1980, 0, 2
    UNION ALL SELECT '考研英语一强化提分班', '写作与翻译强化', '英语一应用文写作模板', 1080, 0, 1
    UNION ALL SELECT '考研英语一强化提分班', '写作与翻译强化', '图画作文与新题型技巧', 1500, 0, 2
    UNION ALL SELECT '考研英语一冲刺模考班', '全真模考与讲评', '英语一全真模拟卷（一）', 2400, 1, 1
    UNION ALL SELECT '考研英语一冲刺模考班', '全真模考与讲评', '英语一全真模拟卷（二）', 2400, 0, 2
    UNION ALL SELECT '考研英语一冲刺模考班', '考前点睛', '高频词汇与长难句复盘', 1260, 0, 1
    UNION ALL SELECT '考研英语一冲刺模考班', '考前点睛', '写作押题与卷面规范', 1140, 0, 2
    UNION ALL SELECT '考研英语二基础精讲', '词汇与长难句基础', '英语二核心词汇速记', 1440, 1, 1
    UNION ALL SELECT '考研英语二基础精讲', '词汇与长难句基础', '长难句拆分与翻译入门', 1500, 0, 2
    UNION ALL SELECT '考研英语二基础精讲', '基础阅读与完形', '阅读题型概述与定位方法', 1560, 0, 1
    UNION ALL SELECT '考研英语二基础精讲', '基础阅读与完形', '完形填空与新题型入门', 1200, 0, 2
    UNION ALL SELECT '考研数学一基础精讲', '高等数学基础', '函数、极限与连续', 1560, 1, 1
    UNION ALL SELECT '考研数学一基础精讲', '高等数学基础', '一元函数微分学基础', 1620, 0, 2
    UNION ALL SELECT '考研数学一基础精讲', '线性代数与概率论基础', '行列式与矩阵基础', 1380, 0, 1
    UNION ALL SELECT '考研数学一基础精讲', '线性代数与概率论基础', '随机事件与概率基础', 1440, 0, 2
    UNION ALL SELECT '考研数学一全程班', '高等数学全程', '多元函数微积分与级数', 1800, 1, 1
    UNION ALL SELECT '考研数学一全程班', '高等数学全程', '常微分方程与空间解析几何', 1620, 0, 2
    UNION ALL SELECT '考研数学一全程班', '线性代数与概率论全程', '特征值、二次型与线性方程组', 1560, 0, 1
    UNION ALL SELECT '考研数学一全程班', '线性代数与概率论全程', '数字特征与大数定律', 1500, 0, 2
    UNION ALL SELECT '考研数学二强化班', '高等数学强化', '中值定理与导数应用专题', 1620, 1, 1
    UNION ALL SELECT '考研数学二强化班', '高等数学强化', '定积分应用与微分方程专题', 1680, 0, 2
    UNION ALL SELECT '考研数学二强化班', '线性代数强化', '向量组与线性方程组专题', 1380, 0, 1
    UNION ALL SELECT '考研数学二强化班', '线性代数强化', '相似矩阵与二次型专题', 1440, 0, 2
    UNION ALL SELECT '计算机 408 基础精讲', '数据结构基础', '线性表、栈、队列与树', 1560, 1, 1
    UNION ALL SELECT '计算机 408 基础精讲', '数据结构基础', '图、查找与排序', 1620, 0, 2
    UNION ALL SELECT '计算机 408 基础精讲', '计算机组成原理基础', '数据的表示与运算', 1440, 0, 1
    UNION ALL SELECT '计算机 408 基础精讲', '计算机组成原理基础', '存储系统与指令系统', 1500, 0, 2
    UNION ALL SELECT '考研政治基础精讲', '马克思主义基本原理基础', '唯物论与辩证法入门', 1440, 1, 1
    UNION ALL SELECT '考研政治基础精讲', '马克思主义基本原理基础', '认识论与唯物史观', 1500, 0, 2
    UNION ALL SELECT '考研政治基础精讲', '毛中特与史纲基础', '毛泽东思想与中特理论框架', 1560, 0, 1
    UNION ALL SELECT '考研政治基础精讲', '毛中特与史纲基础', '中国近现代史纲要时间线', 1380, 0, 2
    UNION ALL SELECT '管理类联考基础精讲', '数学基础', '算术与代数基础', 1320, 1, 1
    UNION ALL SELECT '管理类联考基础精讲', '数学基础', '几何与数据分析基础', 1260, 0, 2
    UNION ALL SELECT '管理类联考基础精讲', '逻辑基础', '形式逻辑入门', 1440, 0, 1
    UNION ALL SELECT '管理类联考基础精讲', '逻辑基础', '论证推理基础', 1380, 0, 2
    UNION ALL SELECT '考研复试英语口语与面试', '复试英语口语', '自我介绍与常见问答', 1080, 1, 1
    UNION ALL SELECT '考研复试英语口语与面试', '复试英语口语', '专业英语与听力训练', 1200, 0, 2
    UNION ALL SELECT '考研复试英语口语与面试', '综合面试指导', '复试流程与礼仪', 960, 0, 1
    UNION ALL SELECT '考研复试英语口语与面试', '综合面试指导', '导师沟通与科研经历陈述', 1020, 0, 2
) AS v
  ON c.title = v.course_title AND ch.title = v.chapter_title
WHERE NOT EXISTS (
    SELECT 1 FROM course_lesson l WHERE l.chapter_id = ch.id AND l.title = v.lesson_title
);

/* ============ 院校（+12） ============ */
INSERT INTO university (name, province, city, level, type, website, introduction, featured, sort, status)
SELECT * FROM (
    SELECT '中国人民大学' AS name, '北京' AS province, '北京' AS city, '985' AS level, '综合' AS type, 'https://www.ruc.edu.cn' AS website, '中国人民大学以人文社会科学见长，法学、经济学、新闻传播学、公共管理等学科全国领先，法学硕士与金融专硕报考热度长期居高不下。' AS introduction, 1 AS featured, 210 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT '南开大学', '天津', '天津', '985', '综合', 'https://www.nankai.edu.cn', '南开大学经济、金融、化学、历史等学科底蕴深厚，学风严谨，是津门顶尖综合性大学，金融专硕与经济学学硕备受考生青睐。', 0, 220, 'ACTIVE'
    UNION ALL SELECT '天津大学', '天津', '天津', '985', '理工', 'https://www.tju.edu.cn', '天津大学是中国第一所现代大学，建筑、化工、精密仪器、电气等工科优势突出，工科专硕招生规模较大。', 0, 230, 'ACTIVE'
    UNION ALL SELECT '北京理工大学', '北京', '北京', '985', '理工', 'https://www.bit.edu.cn', '北京理工大学国防特色鲜明，兵器、车辆、计算机、电子信息等学科实力强劲，地处北京，科研与就业资源丰富。', 0, 240, 'ACTIVE'
    UNION ALL SELECT '华南理工大学', '广东', '广州', '985', '理工', 'https://www.scut.edu.cn', '华南理工大学是华南地区工科龙头，建筑、土木、轻工、计算机等学科就业口碑好，地处广州，区位优势明显。', 0, 250, 'ACTIVE'
    UNION ALL SELECT '电子科技大学', '四川', '成都', '985', '理工', 'https://www.uestc.edu.cn', '电子科技大学是电子信息领域强校，信息与通信工程、电子科学与技术、计算机等专业实力雄厚，就业前景好。', 1, 260, 'ACTIVE'
    UNION ALL SELECT '西北工业大学', '陕西', '西安', '985', '理工', 'https://www.nwpu.edu.cn', '西北工业大学以航空、航天、航海为特色，三航相关学科实力雄厚，计算机、控制、材料等专业同样值得关注。', 0, 270, 'ACTIVE'
    UNION ALL SELECT '山东大学', '山东', '济南', '985', '综合', 'https://www.sdu.edu.cn', '山东大学文史见长、理工医并重，数学、中国语言文学、临床医学等学科优势明显，招生规模大、性价比高。', 0, 280, 'ACTIVE'
    UNION ALL SELECT '中南大学', '湖南', '长沙', '985', '综合', 'https://www.csu.edu.cn', '中南大学工科与医科并重，冶金、材料、交通运输、临床医学（湘雅）等学科实力突出，计算机考研热度逐年上升。', 0, 290, 'ACTIVE'
    UNION ALL SELECT '重庆大学', '重庆', '重庆', '985', '综合', 'https://www.cqu.edu.cn', '重庆大学是西南地区综合性研究型大学，电气工程、建筑学、机械工程等学科特色鲜明，电气专硕报考热度高。', 0, 300, 'ACTIVE'
    UNION ALL SELECT '北京邮电大学', '北京', '北京', '211', '理工', 'https://www.bupt.edu.cn', '北京邮电大学被誉为信息黄埔，信息与通信工程、计算机科学与技术等专业就业质量高，是 IT 类考生的热门目标。', 0, 310, 'ACTIVE'
    UNION ALL SELECT '中央财经大学', '北京', '北京', '211', '财经', 'https://www.cufe.edu.cn', '中央财经大学是财经类名校，应用经济学、金融、会计等专业报考热度高，金融专硕与会计专硕竞争激烈。', 0, 320, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM university u WHERE u.name = v.name);

/* ============ 专业（+24） ============ */
INSERT INTO university_major (university_id, name, code, degree_type, duration, tuition, exam_subjects, sort, status)
SELECT u.id, v.name, v.code, v.degree_type, v.duration, v.tuition, v.exam_subjects, v.sort, 'ACTIVE'
FROM university u
JOIN (
    SELECT '中国人民大学' AS university_name, '法学' AS name, '030100' AS code, '学硕' AS degree_type, '3年' AS duration, 8000.00 AS tuition, '政治、英语一、法学综合一、法学综合二' AS exam_subjects, 10 AS sort
    UNION ALL SELECT '中国人民大学', '金融', '025100', '专硕', '2年', 100000.00, '政治、英语二、数学三、431 金融学综合', 20
    UNION ALL SELECT '南开大学', '金融', '025100', '专硕', '2年', 80000.00, '政治、英语二、数学三、431 金融学综合', 10
    UNION ALL SELECT '南开大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '天津大学', '建筑学', '081300', '学硕', '3年', 8000.00, '政治、英语一、344 建筑学基础、建筑设计快题', 10
    UNION ALL SELECT '天津大学', '电子信息', '085400', '专硕', '2.5年', 15000.00, '政治、英语一、数学一、901 电子技术基础', 20
    UNION ALL SELECT '北京理工大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 10
    UNION ALL SELECT '北京理工大学', '电子信息', '085400', '专硕', '2.5年', 15000.00, '政治、英语一、数学一、816 电子技术基础', 20
    UNION ALL SELECT '华南理工大学', '建筑学', '081300', '学硕', '3年', 8000.00, '政治、英语一、355 建筑学基础、建筑设计', 10
    UNION ALL SELECT '华南理工大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '电子科技大学', '信息与通信工程', '081000', '学硕', '3年', 8000.00, '政治、英语一、数学一、858 信号与系统', 10
    UNION ALL SELECT '电子科技大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '西北工业大学', '航空宇航科学与技术', '082500', '学硕', '3年', 8000.00, '政治、英语一、数学一、855 空气动力学基础', 10
    UNION ALL SELECT '西北工业大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '山东大学', '数学', '070100', '学硕', '3年', 8000.00, '政治、英语一、651 数学分析、851 高等代数', 10
    UNION ALL SELECT '山东大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '中南大学', '临床医学', '100200', '学硕', '3年', 8000.00, '政治、英语一、306 临床医学综合能力（西医）', 10
    UNION ALL SELECT '中南大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '重庆大学', '电气工程', '080800', '学硕', '3年', 8000.00, '政治、英语一、数学一、841 电路原理', 10
    UNION ALL SELECT '重庆大学', '建筑学', '081300', '学硕', '3年', 8000.00, '政治、英语一、344 建筑学基础、建筑设计快题', 20
    UNION ALL SELECT '北京邮电大学', '信息与通信工程', '081000', '学硕', '3年', 8000.00, '政治、英语一、数学一、801 通信原理', 10
    UNION ALL SELECT '北京邮电大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、803 计算机学科基础综合', 20
    UNION ALL SELECT '中央财经大学', '金融', '025100', '专硕', '2年', 100000.00, '政治、英语一、数学三、431 金融学综合', 10
    UNION ALL SELECT '中央财经大学', '会计', '125300', '专硕', '2年', 80000.00, '管理类综合能力、英语二', 20
) AS v
  ON u.name = v.university_name
WHERE NOT EXISTS (
    SELECT 1 FROM university_major m
    WHERE m.university_id = u.id AND m.name = v.name AND m.degree_type = v.degree_type
);

/* ============ 分数线 / 报录比（每个新专业 2023-2025 三年） ============ */
DROP TEMPORARY TABLE IF EXISTS tmp_2028_major_spec;
CREATE TEMPORARY TABLE tmp_2028_major_spec (
    university_name VARCHAR(100) NOT NULL,
    major_name      VARCHAR(100) NOT NULL,
    degree_type     VARCHAR(16)  NOT NULL,
    political       INT NULL,
    english         INT NULL,
    has_math        TINYINT NOT NULL DEFAULT 0,
    math            INT NULL,
    major_score     INT NULL,
    total           INT NOT NULL,
    applicants      INT NOT NULL,
    admitted        INT NOT NULL
) DEFAULT CHARSET = utf8mb4;

INSERT INTO tmp_2028_major_spec
    (university_name, major_name, degree_type, political, english, has_math, math, major_score, total, applicants, admitted)
VALUES
('中国人民大学', '法学', '学硕', 55, 55, 0, NULL, 90, 360, 640, 30),
('中国人民大学', '金融', '专硕', 55, 55, 1, 85, 85, 375, 1100, 45),
('南开大学', '金融', '专硕', 50, 50, 1, 80, 80, 360, 760, 40),
('南开大学', '计算机科学与技术', '学硕', 50, 50, 1, 80, 80, 345, 420, 35),
('天津大学', '建筑学', '学硕', 50, 50, 0, NULL, 90, 330, 280, 30),
('天津大学', '电子信息', '专硕', 50, 50, 1, 75, 75, 330, 640, 90),
('北京理工大学', '计算机科学与技术', '学硕', 55, 55, 1, 85, 85, 355, 520, 38),
('北京理工大学', '电子信息', '专硕', 50, 50, 1, 75, 75, 325, 580, 85),
('华南理工大学', '建筑学', '学硕', 50, 50, 0, NULL, 85, 320, 320, 32),
('华南理工大学', '计算机科学与技术', '学硕', 50, 50, 1, 80, 80, 340, 560, 42),
('电子科技大学', '信息与通信工程', '学硕', 50, 50, 1, 75, 75, 330, 600, 60),
('电子科技大学', '计算机科学与技术', '学硕', 50, 50, 1, 80, 80, 345, 540, 40),
('西北工业大学', '航空宇航科学与技术', '学硕', 45, 45, 1, 70, 70, 315, 260, 45),
('西北工业大学', '计算机科学与技术', '学硕', 50, 50, 1, 75, 75, 330, 380, 35),
('山东大学', '数学', '学硕', 50, 50, 1, 75, 75, 320, 300, 30),
('山东大学', '计算机科学与技术', '学硕', 50, 50, 1, 80, 80, 340, 520, 40),
('中南大学', '临床医学', '学硕', 55, 55, 0, NULL, 180, 330, 980, 110),
('中南大学', '计算机科学与技术', '学硕', 50, 50, 1, 75, 75, 335, 460, 38),
('重庆大学', '电气工程', '学硕', 50, 50, 1, 75, 75, 330, 480, 45),
('重庆大学', '建筑学', '学硕', 50, 50, 0, NULL, 85, 325, 260, 28),
('北京邮电大学', '信息与通信工程', '学硕', 50, 50, 1, 75, 75, 335, 900, 65),
('北京邮电大学', '计算机科学与技术', '学硕', 50, 50, 1, 80, 80, 345, 780, 48),
('中央财经大学', '金融', '专硕', 55, 55, 1, 85, 85, 370, 820, 40),
('中央财经大学', '会计', '专硕', NULL, 50, 0, NULL, 120, 250, 950, 60);

-- 分数线：2025 为基准值，2024 单科 +2 / 总分 +6，2023 单科 +5 / 总分 +12
INSERT INTO score_line (university_id, major_id, year, degree_type, political, english, math, major_score, total)
SELECT m.university_id, m.id, y.year, m.degree_type,
       v.political + y.dp, v.english + y.de,
       IF(v.has_math = 1, v.math + y.dm, NULL),
       v.major_score + y.dms, v.total + y.dt
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN tmp_2028_major_spec v
  ON u.name = v.university_name AND m.name = v.major_name AND m.degree_type = v.degree_type
CROSS JOIN (
    SELECT 2023 AS year, 5 AS dp, 5 AS de, 5 AS dm, 5 AS dms, 12 AS dt
    UNION ALL SELECT 2024, 2, 2, 2, 2, 6
    UNION ALL SELECT 2025, 0, 0, 0, 0, 0
) y
WHERE NOT EXISTS (SELECT 1 FROM score_line s WHERE s.major_id = m.id AND s.year = y.year);

-- 报录比：2025 为基准值，2024 报名 -20 / 最低分 +6，2023 报名 -40 / 最低分 +12
INSERT INTO admission_stat (university_id, major_id, year, applicants, admitted, ratio, min_score)
SELECT m.university_id, m.id, y.year,
       v.applicants + y.da, v.admitted, ROUND((v.applicants + y.da) / v.admitted, 2),
       v.total + y.dt
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN tmp_2028_major_spec v
  ON u.name = v.university_name AND m.name = v.major_name AND m.degree_type = v.degree_type
CROSS JOIN (
    SELECT 2023 AS year, -40 AS da, 12 AS dt
    UNION ALL SELECT 2024, -20, 6
    UNION ALL SELECT 2025, 0, 0
) y
WHERE NOT EXISTS (SELECT 1 FROM admission_stat a WHERE a.major_id = m.id AND a.year = y.year);

DROP TEMPORARY TABLE tmp_2028_major_spec;

/* ============ 题目（+12）与选项 ============ */
INSERT INTO question (subject, chapter, type, stem, analysis, difficulty, status)
SELECT v.subject, v.chapter, v.type, v.stem, v.analysis, v.difficulty, 'ACTIVE'
FROM (
    SELECT '法硕' AS subject, '刑法' AS chapter, 'SINGLE' AS type,
           '我国刑法规定，已满（ ）周岁的人犯罪，应当负刑事责任。' AS stem,
           '《刑法》第十七条规定，已满十六周岁的人犯罪，应当负刑事责任。已满十四周岁不满十六周岁的人，仅对故意杀人等八类犯罪负刑事责任。' AS analysis,
           2 AS difficulty
    UNION ALL SELECT '法硕', '民法', 'MULTIPLE',
           '下列民事法律行为中，属于无效民事法律行为的有（ ）。',
           '根据《民法典》相关规定，无民事行为能力人实施的、以虚假意思表示实施的、违背公序良俗的民事法律行为无效；显失公平属于可撤销民事法律行为。',
           3
    UNION ALL SELECT '法硕', '法理学', 'JUDGE',
           '法律原则不具有法律约束力，不能作为裁判依据。（ ）',
           '法律原则同样具有法律约束力。在缺乏具体规则或适用规则将导致明显不公时，可以适用法律原则进行裁判。',
           2
    UNION ALL SELECT '教育学', '教育学原理', 'SINGLE',
           '教育的本质属性是（ ）。',
           '教育是有目的地培养人的社会活动，这是教育区别于其他事物现象的根本特征，即教育的质的规定性。',
           1
    UNION ALL SELECT '教育学', '中外教育史', 'MULTIPLE',
           '下列属于夸美纽斯教育思想主张的有（ ）。',
           '夸美纽斯提出班级授课制、教育适应自然原则和泛智教育；要素教育是裴斯泰洛齐的主张。',
           2
    UNION ALL SELECT '教育学', '教育心理学', 'JUDGE',
           '维果茨基认为，教学应当走在发展的前面，引导学生形成最近发展区。（ ）',
           '维果茨基的最近发展区理论强调教学创造着最近发展区，教学应当走在发展的前面。',
           2
    UNION ALL SELECT '心理学', '普通心理学', 'SINGLE',
           '人的心理活动的内容和源泉是（ ）。',
           '客观现实是心理的源泉和内容，心理是对客观现实的主观能动反映。',
           1
    UNION ALL SELECT '心理学', '普通心理学', 'MULTIPLE',
           '下列属于注意品质的有（ ）。',
           '注意的品质包括注意的广度、注意的稳定性、注意的分配和注意的转移。',
           2
    UNION ALL SELECT '心理学', '心理统计与测量', 'JUDGE',
           '在假设检验中，p 值越小，说明结果越不支持虚无假设。（ ）',
           'p 值是在虚无假设成立的前提下出现当前或更极端结果的概率，p 值越小，拒绝虚无假设的依据越充分。',
           2
    UNION ALL SELECT '管理类联考', '逻辑推理', 'SINGLE',
           '所有参加复试的考生都通过了初试。如果以上断定为真，则以下哪项一定为真？（ ）',
           '由“所有参加复试的考生都通过了初试”可推出“有些参加复试的考生通过了初试”，即有些通过初试的考生参加了复试。',
           2
    UNION ALL SELECT '管理类联考', '数学基础', 'SINGLE',
           '某商品先提价 20%，再降价 20%，则现价与原价相比（ ）。',
           '设原价为 1，现价 = 1 × 1.2 × 0.8 = 0.96，比原价降低了 4%。',
           1
    UNION ALL SELECT '管理类联考', '论证有效性分析', 'MULTIPLE',
           '下列属于论证有效性分析中常见逻辑谬误的有（ ）。',
           '偷换概念、以偏概全、因果倒置都是论证有效性分析中常见的逻辑谬误；样本量充足不属于谬误。',
           2
) AS v
WHERE NOT EXISTS (SELECT 1 FROM question q WHERE q.stem = v.stem);

INSERT INTO question_option (question_id, label, content, is_correct, sort)
SELECT q.id, v.label, v.content, v.is_correct, v.sort
FROM question q
JOIN (
    SELECT '我国刑法规定，已满（ ）周岁的人犯罪，应当负刑事责任。' AS stem, 'A' AS label, '十四' AS content, 0 AS is_correct, 1 AS sort
    UNION ALL SELECT '我国刑法规定，已满（ ）周岁的人犯罪，应当负刑事责任。', 'B', '十六', 1, 2
    UNION ALL SELECT '我国刑法规定，已满（ ）周岁的人犯罪，应当负刑事责任。', 'C', '十八', 0, 3
    UNION ALL SELECT '我国刑法规定，已满（ ）周岁的人犯罪，应当负刑事责任。', 'D', '二十', 0, 4
    UNION ALL SELECT '下列民事法律行为中，属于无效民事法律行为的有（ ）。', 'A', '无民事行为能力人实施的民事法律行为', 1, 1
    UNION ALL SELECT '下列民事法律行为中，属于无效民事法律行为的有（ ）。', 'B', '行为人与相对人以虚假的意思表示实施的民事法律行为', 1, 2
    UNION ALL SELECT '下列民事法律行为中，属于无效民事法律行为的有（ ）。', 'C', '显失公平的民事法律行为', 0, 3
    UNION ALL SELECT '下列民事法律行为中，属于无效民事法律行为的有（ ）。', 'D', '违背公序良俗的民事法律行为', 1, 4
    UNION ALL SELECT '法律原则不具有法律约束力，不能作为裁判依据。（ ）', 'A', '正确', 0, 1
    UNION ALL SELECT '法律原则不具有法律约束力，不能作为裁判依据。（ ）', 'B', '错误', 1, 2
    UNION ALL SELECT '教育的本质属性是（ ）。', 'A', '社会性', 0, 1
    UNION ALL SELECT '教育的本质属性是（ ）。', 'B', '阶级性', 0, 2
    UNION ALL SELECT '教育的本质属性是（ ）。', 'C', '有目的地培养人的社会活动', 1, 3
    UNION ALL SELECT '教育的本质属性是（ ）。', 'D', '文化传承', 0, 4
    UNION ALL SELECT '下列属于夸美纽斯教育思想主张的有（ ）。', 'A', '班级授课制', 1, 1
    UNION ALL SELECT '下列属于夸美纽斯教育思想主张的有（ ）。', 'B', '教育适应自然', 1, 2
    UNION ALL SELECT '下列属于夸美纽斯教育思想主张的有（ ）。', 'C', '泛智教育', 1, 3
    UNION ALL SELECT '下列属于夸美纽斯教育思想主张的有（ ）。', 'D', '要素教育', 0, 4
    UNION ALL SELECT '维果茨基认为，教学应当走在发展的前面，引导学生形成最近发展区。（ ）', 'A', '正确', 1, 1
    UNION ALL SELECT '维果茨基认为，教学应当走在发展的前面，引导学生形成最近发展区。（ ）', 'B', '错误', 0, 2
    UNION ALL SELECT '人的心理活动的内容和源泉是（ ）。', 'A', '主观想象', 0, 1
    UNION ALL SELECT '人的心理活动的内容和源泉是（ ）。', 'B', '客观现实', 1, 2
    UNION ALL SELECT '人的心理活动的内容和源泉是（ ）。', 'C', '遗传素质', 0, 3
    UNION ALL SELECT '人的心理活动的内容和源泉是（ ）。', 'D', '生理成熟', 0, 4
    UNION ALL SELECT '下列属于注意品质的有（ ）。', 'A', '注意的广度', 1, 1
    UNION ALL SELECT '下列属于注意品质的有（ ）。', 'B', '注意的稳定性', 1, 2
    UNION ALL SELECT '下列属于注意品质的有（ ）。', 'C', '注意的分配', 1, 3
    UNION ALL SELECT '下列属于注意品质的有（ ）。', 'D', '注意的转移', 1, 4
    UNION ALL SELECT '在假设检验中，p 值越小，说明结果越不支持虚无假设。（ ）', 'A', '正确', 1, 1
    UNION ALL SELECT '在假设检验中，p 值越小，说明结果越不支持虚无假设。（ ）', 'B', '错误', 0, 2
    UNION ALL SELECT '所有参加复试的考生都通过了初试。如果以上断定为真，则以下哪项一定为真？（ ）', 'A', '通过初试的考生都参加了复试', 0, 1
    UNION ALL SELECT '所有参加复试的考生都通过了初试。如果以上断定为真，则以下哪项一定为真？（ ）', 'B', '有些通过初试的考生参加了复试', 1, 2
    UNION ALL SELECT '所有参加复试的考生都通过了初试。如果以上断定为真，则以下哪项一定为真？（ ）', 'C', '没通过初试的考生都没有参加复试', 0, 3
    UNION ALL SELECT '所有参加复试的考生都通过了初试。如果以上断定为真，则以下哪项一定为真？（ ）', 'D', '参加复试的考生都通过了复试', 0, 4
    UNION ALL SELECT '某商品先提价 20%，再降价 20%，则现价与原价相比（ ）。', 'A', '提高 4%', 0, 1
    UNION ALL SELECT '某商品先提价 20%，再降价 20%，则现价与原价相比（ ）。', 'B', '降低 4%', 1, 2
    UNION ALL SELECT '某商品先提价 20%，再降价 20%，则现价与原价相比（ ）。', 'C', '不变', 0, 3
    UNION ALL SELECT '某商品先提价 20%，再降价 20%，则现价与原价相比（ ）。', 'D', '降低 2%', 0, 4
    UNION ALL SELECT '下列属于论证有效性分析中常见逻辑谬误的有（ ）。', 'A', '偷换概念', 1, 1
    UNION ALL SELECT '下列属于论证有效性分析中常见逻辑谬误的有（ ）。', 'B', '以偏概全', 1, 2
    UNION ALL SELECT '下列属于论证有效性分析中常见逻辑谬误的有（ ）。', 'C', '因果倒置', 1, 3
    UNION ALL SELECT '下列属于论证有效性分析中常见逻辑谬误的有（ ）。', 'D', '样本量充足', 0, 4
) AS v ON q.stem = v.stem
WHERE NOT EXISTS (
    SELECT 1 FROM question_option o WHERE o.question_id = q.id AND o.label = v.label
);

/* ============ 文章（+4） ============ */
INSERT INTO article (category_id, title, summary, cover_url, content_html, author, status, published_at, view_count, owner_user_id)
SELECT c.id, v.title, v.summary, v.cover_url, v.content_html, v.author, 'PUBLISHED', UTC_TIMESTAMP(3), v.view_count, NULL
FROM article_category c
JOIN (
    SELECT '考研资讯' AS category_name, '2028 考研择校攻略：用院校库数据锁定目标院校' AS title,
           '结合近三年复试分数线、报录比与招生人数，按冲刺 / 稳妥 / 保底三档定位目标院校。' AS summary,
           '/seed/article-4.jpg' AS cover_url,
           '<h2>先看数据，再做决定</h2><p>择校时建议结合三类数据：复试分数线、报录比和招生人数。院校库已经整理了近三年的分数线与报录比，可以直观对比不同院校的热度变化。</p><h2>梯度定位</h2><ul><li>冲刺院校：分数线略高于目前模考成绩；</li><li>稳妥院校：与当前成绩基本持平；</li><li>保底院校：留出 15-20 分的安全空间。</li></ul><p>最终报名前，再结合招生简章与考试科目做一次核对。</p>' AS content_html,
           '智学考研教研组' AS author, 218 AS view_count
    UNION ALL SELECT '复习经验', '2028 考研数学全程复习节奏：基础、强化、冲刺怎么安排',
           '分阶段明确目标：基础打概念、强化练题型、冲刺做真题与模考。',
           '/seed/article-5.jpg',
           '<h2>基础阶段（3-6 月）</h2><p>以教材和基础课为主，把极限、导数、积分、线代和概率的基本概念与计算方法打牢，每学完一章做配套基础题。</p><h2>强化阶段（7-9 月）</h2><p>按题型模块专项训练，建立错题本，每周一套阶段测评，及时复盘计算失误和思路盲区。</p><h2>冲刺阶段（10-12 月）</h2><p>以历年真题和模拟卷为主，严格限时，训练答题节奏和卷面规范。</p>',
           '王老师', 176
    UNION ALL SELECT '复习经验', '2028 考研英语阅读精读法：从长难句到选项分析',
           '限时做题、逐句精读、逐项分析干扰项，三步吃透一篇真题阅读。',
           '/seed/article-6.jpg',
           '<h2>三步精读</h2><ol><li>限时做题，标记不确定的题；</li><li>逐句翻译，整理生词和长难句；</li><li>逐项分析选项，区分干扰项类型（偷换、过度推断、无中生有）。</li></ol><p>坚持每周精读 3-4 篇真题，比盲目刷题更能提升正确率。</p>',
           '李老师', 152
    UNION ALL SELECT '政策解读', '2028 考研报名时间节点与材料准备清单',
           '预报名、正式报名、网上确认、打印准考证的关键时间与材料清单。',
           '/seed/article-7.jpg',
           '<h2>关键时间节点</h2><p>9 月下旬预报名，10 月中下旬正式报名，11 月上旬网上确认，考前一周左右打印准考证。具体时间以研招网和目标院校公告为准。</p><h2>材料清单</h2><ul><li>身份证、学历（学籍）证明；</li><li>电子证件照；</li><li>往届生异地报考所需的居住证或社保证明。</li></ul>',
           '智学考研教研组', 204
) AS v ON c.name = v.category_name
WHERE NOT EXISTS (SELECT 1 FROM article a WHERE a.title = v.title);

/* ============ 资料（+4） ============ */
INSERT INTO material (title, subject, file_url, file_size, download_count, status, owner_user_id)
SELECT v.title, v.subject, '/seed/kaoyan-notes.txt', v.file_size, v.download_count, 'ACTIVE', NULL
FROM (
    SELECT '2028 考研数学一公式速查手册' AS title, '数学' AS subject, 3072 AS file_size, 260 AS download_count
    UNION ALL SELECT '计算机 408 核心考点梳理', '计算机', 2560, 190
    UNION ALL SELECT '考研英语一高频词汇表（2028 版）', '英语', 2048, 230
    UNION ALL SELECT '教育学 333 背诵提纲', '教育学', 3072, 140
) AS v
WHERE NOT EXISTS (SELECT 1 FROM material m WHERE m.title = v.title);

SELECT '2028 追加数据执行完成' AS message;
