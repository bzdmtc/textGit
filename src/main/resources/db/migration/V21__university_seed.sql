-- 模块 7：院校库权限点、演示院校 / 专业 / 分数线 / 报录比

-- ============ 权限点 ============
INSERT INTO sys_priv (module, method, name, type, menu_path, icon, sort, status)
SELECT * FROM (
    SELECT 'university' AS module, 'browse' AS method, '院校库管理' AS name, 'VIEW' AS type, '/admin/universities' AS menu_path, 'School' AS icon, 380 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT 'university', 'create', '新增院校', 'ACTION', NULL, NULL, 381, 'ACTIVE'
    UNION ALL SELECT 'university', 'edit', '编辑院校', 'ACTION', NULL, NULL, 382, 'ACTIVE'
    UNION ALL SELECT 'university', 'delete', '停用院校', 'ACTION', NULL, NULL, 383, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM sys_priv p WHERE p.module = v.module AND p.method = v.method);

INSERT INTO sys_group_priv (group_id, priv_id)
SELECT g.id, p.id FROM sys_group g CROSS JOIN sys_priv p
WHERE g.code = 'ADMIN'
  AND p.module = 'university'
  AND NOT EXISTS (SELECT 1 FROM sys_group_priv gp WHERE gp.group_id = g.id AND gp.priv_id = p.id);

-- ============ 演示院校 ============
INSERT INTO university (name, province, city, level, type, website, introduction, featured, sort, status)
VALUES
('北京大学', '北京', '北京', '985', '综合', 'https://www.pku.edu.cn',
 '北京大学创办于 1898 年，是中国近代第一所国立综合性大学。文理医工学科齐全，研究生教育实力雄厚，多个学科长期位居全国前列。', 1, 10, 'ACTIVE'),
('清华大学', '北京', '北京', '985', '理工', 'https://www.tsinghua.edu.cn',
 '清华大学以工科见长，理学、经济管理、人文社科协调发展。拥有完善的科研平台与研究生培养体系，是众多工科考生的目标院校。', 1, 20, 'ACTIVE'),
('复旦大学', '上海', '上海', '985', '综合', 'https://www.fudan.edu.cn',
 '复旦大学位于上海，人文社科与自然科学并重，新闻传播、经济金融、临床医学等学科优势突出，复试竞争较为激烈。', 1, 30, 'ACTIVE'),
('上海交通大学', '上海', '上海', '985', '综合', 'https://www.sjtu.edu.cn',
 '上海交通大学工科实力强劲，计算机、电子信息、机械等专业报考热度高；同时拥有安泰经济与管理学院等优质商科平台。', 1, 40, 'ACTIVE'),
('浙江大学', '浙江', '杭州', '985', '综合', 'https://www.zju.edu.cn',
 '浙江大学学科覆盖面广，工科与信息技术类专业实力突出，地处杭州，产学研结合紧密，近年报考人数持续增长。', 1, 50, 'ACTIVE'),
('南京大学', '江苏', '南京', '985', '综合', 'https://www.nju.edu.cn',
 '南京大学历史底蕴深厚，文理科基础扎实，中国语言文学、物理、计算机等学科享有较高声誉。', 0, 60, 'ACTIVE'),
('武汉大学', '湖北', '武汉', '985', '综合', 'https://www.whu.edu.cn',
 '武汉大学校园环境优美，法学、新闻传播、测绘遥感等学科特色鲜明，是中部地区热门报考院校。', 0, 70, 'ACTIVE'),
('中山大学', '广东', '广州', '985', '综合', 'https://www.sysu.edu.cn',
 '中山大学地处粤港澳大湾区，医学、工商管理、计算机等专业就业前景良好，专硕项目选择丰富。', 0, 80, 'ACTIVE'),
('上海财经大学', '上海', '上海', '211', '财经', 'https://www.sufe.edu.cn',
 '上海财经大学以经济、金融、会计见长，地处上海金融中心，毕业生就业竞争力强，金融专硕报考热度长期居高。', 0, 90, 'ACTIVE'),
('华东师范大学', '上海', '上海', '985', '师范', 'https://www.ecnu.edu.cn',
 '华东师范大学教育学、心理学、中国语言文学等学科优势明显，师范类与学术型研究生培养并重。', 0, 100, 'ACTIVE');

-- ============ 演示专业 ============
INSERT INTO university_major (university_id, name, code, degree_type, duration, tuition, exam_subjects, sort, status)
SELECT u.id, v.name, v.code, v.degree_type, v.duration, v.tuition, v.exam_subjects, v.sort, 'ACTIVE'
FROM university u
JOIN (
    SELECT '北京大学' AS university_name, '计算机科学与技术' AS name, '081200' AS code, '学硕' AS degree_type, '3年' AS duration, 8000.00 AS tuition, '政治、英语一、数学一、408 计算机学科专业基础' AS exam_subjects, 10 AS sort
    UNION ALL SELECT '北京大学', '金融', '025100', '专硕', '2年', 100000.00, '政治、英语二、数学三、431 金融学综合', 20
    UNION ALL SELECT '清华大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、912 计算机专业基础综合', 10
    UNION ALL SELECT '复旦大学', '新闻传播学', '050300', '学硕', '3年', 8000.00, '政治、英语一、新闻传播学基础、新闻传播实务', 10
    UNION ALL SELECT '复旦大学', '金融', '025100', '专硕', '2年', 120000.00, '政治、英语二、数学三、431 金融学综合', 20
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 10
    UNION ALL SELECT '浙江大学', '软件工程', '083500', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 10
    UNION ALL SELECT '浙江大学', '会计', '125300', '专硕', '2年', 80000.00, '管理类综合能力、英语二', 20
    UNION ALL SELECT '南京大学', '中国语言文学', '050100', '学硕', '3年', 8000.00, '政治、英语一、615 文学、807 语言学', 10
    UNION ALL SELECT '武汉大学', '法学', '030100', '学硕', '3年', 8000.00, '政治、英语一、法学基础、法学综合', 10
    UNION ALL SELECT '中山大学', '工商管理', '125100', '专硕', '2年', 100000.00, '管理类综合能力、英语二', 10
    UNION ALL SELECT '上海财经大学', '金融', '025100', '专硕', '2年', 90000.00, '政治、英语二、数学三、431 金融学综合', 10
    UNION ALL SELECT '华东师范大学', '心理学', '040200', '学硕', '3年', 8000.00, '政治、英语一、312 心理学专业基础', 10
) AS v
  ON u.name = v.university_name;

-- ============ 历年复试分数线 ============
INSERT INTO score_line (university_id, major_id, year, degree_type, political, english, math, major_score, total)
SELECT m.university_id, m.id, y.year, m.degree_type, y.political, y.english, y.math, y.major_score, y.total
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN (
    SELECT '北京大学' AS university_name, '计算机科学与技术' AS major_name, 2023 AS year, 55 AS political, 55 AS english, 90 AS math, 90 AS major_score, 310 AS total
    UNION ALL SELECT '北京大学', '计算机科学与技术', 2024, 55, 55, 90, 92, 315
    UNION ALL SELECT '北京大学', '计算机科学与技术', 2025, 55, 55, 90, 95, 320
    UNION ALL SELECT '北京大学', '金融', 2023, 60, 60, 90, 100, 385
    UNION ALL SELECT '北京大学', '金融', 2024, 60, 60, 90, 100, 390
    UNION ALL SELECT '北京大学', '金融', 2025, 60, 60, 90, 105, 395
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2023, 55, 55, 90, 100, 315
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2024, 55, 55, 90, 100, 320
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2025, 55, 55, 90, 105, 325
    UNION ALL SELECT '复旦大学', '新闻传播学', 2023, 60, 60, NULL, 90, 360
    UNION ALL SELECT '复旦大学', '新闻传播学', 2024, 60, 60, NULL, 92, 365
    UNION ALL SELECT '复旦大学', '新闻传播学', 2025, 60, 60, NULL, 95, 370
    UNION ALL SELECT '复旦大学', '金融', 2023, 60, 60, 90, 100, 390
    UNION ALL SELECT '复旦大学', '金融', 2024, 60, 60, 90, 100, 395
    UNION ALL SELECT '复旦大学', '金融', 2025, 60, 60, 90, 105, 400
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2023, 55, 55, 90, 100, 320
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2024, 55, 55, 90, 100, 325
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2025, 55, 55, 90, 105, 330
    UNION ALL SELECT '浙江大学', '软件工程', 2023, 55, 55, 90, 90, 325
    UNION ALL SELECT '浙江大学', '软件工程', 2024, 55, 55, 90, 92, 330
    UNION ALL SELECT '浙江大学', '软件工程', 2025, 55, 55, 90, 95, 335
    UNION ALL SELECT '浙江大学', '会计', 2023, 55, 60, NULL, 120, 245
    UNION ALL SELECT '浙江大学', '会计', 2024, 55, 60, NULL, 125, 250
    UNION ALL SELECT '浙江大学', '会计', 2025, 55, 60, NULL, 130, 255
    UNION ALL SELECT '南京大学', '中国语言文学', 2023, 60, 60, NULL, 100, 365
    UNION ALL SELECT '南京大学', '中国语言文学', 2024, 60, 60, NULL, 102, 370
    UNION ALL SELECT '南京大学', '中国语言文学', 2025, 60, 60, NULL, 105, 375
    UNION ALL SELECT '武汉大学', '法学', 2023, 60, 60, NULL, 100, 350
    UNION ALL SELECT '武汉大学', '法学', 2024, 60, 60, NULL, 100, 355
    UNION ALL SELECT '武汉大学', '法学', 2025, 60, 60, NULL, 105, 360
    UNION ALL SELECT '中山大学', '工商管理', 2023, 55, 60, NULL, 120, 240
    UNION ALL SELECT '中山大学', '工商管理', 2024, 55, 60, NULL, 125, 245
    UNION ALL SELECT '中山大学', '工商管理', 2025, 55, 60, NULL, 130, 250
    UNION ALL SELECT '上海财经大学', '金融', 2023, 60, 60, 90, 100, 380
    UNION ALL SELECT '上海财经大学', '金融', 2024, 60, 60, 90, 100, 385
    UNION ALL SELECT '上海财经大学', '金融', 2025, 60, 60, 90, 105, 390
    UNION ALL SELECT '华东师范大学', '心理学', 2023, 60, 60, NULL, 245, 355
    UNION ALL SELECT '华东师范大学', '心理学', 2024, 60, 60, NULL, 250, 360
    UNION ALL SELECT '华东师范大学', '心理学', 2025, 60, 60, NULL, 255, 365
) AS y
  ON u.name = y.university_name AND m.name = y.major_name;

-- ============ 报录比 ============
INSERT INTO admission_stat (university_id, major_id, year, applicants, admitted, ratio, min_score)
SELECT m.university_id, m.id, y.year, y.applicants, y.admitted,
       CAST(y.applicants AS DECIMAL(6,2)) / NULLIF(y.admitted, 0), y.min_score
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN (
    SELECT '北京大学' AS university_name, '计算机科学与技术' AS major_name, 2023 AS year, 1500 AS applicants, 90 AS admitted, 315 AS min_score
    UNION ALL SELECT '北京大学', '计算机科学与技术', 2024, 1600, 95, 320
    UNION ALL SELECT '北京大学', '计算机科学与技术', 2025, 1700, 100, 325
    UNION ALL SELECT '北京大学', '金融', 2023, 1200, 60, 385
    UNION ALL SELECT '北京大学', '金融', 2024, 1300, 65, 390
    UNION ALL SELECT '北京大学', '金融', 2025, 1400, 70, 395
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2023, 1800, 80, 315
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2024, 1900, 85, 320
    UNION ALL SELECT '清华大学', '计算机科学与技术', 2025, 2000, 90, 325
    UNION ALL SELECT '复旦大学', '新闻传播学', 2023, 800, 40, 360
    UNION ALL SELECT '复旦大学', '新闻传播学', 2024, 850, 42, 365
    UNION ALL SELECT '复旦大学', '新闻传播学', 2025, 900, 45, 370
    UNION ALL SELECT '复旦大学', '金融', 2023, 1500, 70, 390
    UNION ALL SELECT '复旦大学', '金融', 2024, 1600, 75, 395
    UNION ALL SELECT '复旦大学', '金融', 2025, 1700, 80, 400
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2023, 1400, 85, 320
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2024, 1500, 90, 325
    UNION ALL SELECT '上海交通大学', '计算机科学与技术', 2025, 1600, 95, 330
    UNION ALL SELECT '浙江大学', '软件工程', 2023, 1300, 90, 325
    UNION ALL SELECT '浙江大学', '软件工程', 2024, 1400, 95, 330
    UNION ALL SELECT '浙江大学', '软件工程', 2025, 1500, 100, 335
    UNION ALL SELECT '浙江大学', '会计', 2023, 900, 50, 245
    UNION ALL SELECT '浙江大学', '会计', 2024, 950, 52, 250
    UNION ALL SELECT '浙江大学', '会计', 2025, 1000, 55, 255
    UNION ALL SELECT '南京大学', '中国语言文学', 2023, 700, 35, 365
    UNION ALL SELECT '南京大学', '中国语言文学', 2024, 750, 38, 370
    UNION ALL SELECT '南京大学', '中国语言文学', 2025, 800, 40, 375
    UNION ALL SELECT '武汉大学', '法学', 2023, 1000, 45, 350
    UNION ALL SELECT '武汉大学', '法学', 2024, 1050, 48, 355
    UNION ALL SELECT '武汉大学', '法学', 2025, 1100, 50, 360
    UNION ALL SELECT '中山大学', '工商管理', 2023, 1100, 80, 240
    UNION ALL SELECT '中山大学', '工商管理', 2024, 1150, 85, 245
    UNION ALL SELECT '中山大学', '工商管理', 2025, 1200, 90, 250
    UNION ALL SELECT '上海财经大学', '金融', 2023, 1600, 75, 380
    UNION ALL SELECT '上海财经大学', '金融', 2024, 1700, 80, 385
    UNION ALL SELECT '上海财经大学', '金融', 2025, 1800, 85, 390
    UNION ALL SELECT '华东师范大学', '心理学', 2023, 1200, 40, 355
    UNION ALL SELECT '华东师范大学', '心理学', 2024, 1250, 42, 360
    UNION ALL SELECT '华东师范大学', '心理学', 2025, 1300, 45, 365
) AS y
  ON u.name = y.university_name AND m.name = y.major_name;
