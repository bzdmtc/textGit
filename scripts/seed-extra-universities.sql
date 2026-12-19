-- 补充演示数据：院校 + 专业 + 历年分数线 + 报录比
-- 幂等脚本，可重复执行（按院校名 / 专业名+学位类型 / 年份判重）。
-- 执行：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/seed-extra-universities.sql

/* ============ 院校 ============ */
INSERT INTO university (name, province, city, level, type, website, introduction, featured, sort, status)
SELECT * FROM (
    SELECT '同济大学' AS name, '上海' AS province, '上海' AS city, '985' AS level, '理工' AS type, 'https://www.tongji.edu.cn' AS website, '同济大学以土木、建筑、环境、交通等学科见长，工科实力位居全国前列。地处上海，与城市建设、智能制造产业联系紧密，工科专硕报考热度持续走高。' AS introduction, 1 AS featured, 110 AS sort, 'ACTIVE' AS status
    UNION ALL SELECT '北京航空航天大学', '北京', '北京', '985', '理工', 'https://www.buaa.edu.cn', '北京航空航天大学是航空航天领域的顶尖高校，计算机、软件、电子信息、自动化等专业实力强劲，科研项目充足，是工科考生的热门目标。', 1, 120, 'ACTIVE'
    UNION ALL SELECT '哈尔滨工业大学', '黑龙江', '哈尔滨', '985', '理工', 'https://www.hit.edu.cn', '哈尔滨工业大学以航天、机械、控制、计算机等学科著称，工程实践氛围浓厚。校本部与深圳、威海校区形成一校三区格局，考生可按方向选择校区。', 0, 130, 'ACTIVE'
    UNION ALL SELECT '西安交通大学', '陕西', '西安', '985', '综合', 'https://www.xjtu.edu.cn', '西安交通大学是西部高校领头羊，电气工程、能源动力、机械、管理科学与工程等学科优势突出，电气专业长期位居全国第一梯队。', 1, 140, 'ACTIVE'
    UNION ALL SELECT '华中科技大学', '湖北', '武汉', '985', '综合', 'https://www.hust.edu.cn', '华中科技大学工科与医科并重，机械、光电、计算机、临床医学等学科实力雄厚。地处武汉，产学研资源丰富，专硕培养规模较大。', 0, 150, 'ACTIVE'
    UNION ALL SELECT '四川大学', '四川', '成都', '985', '综合', 'https://www.scu.edu.cn', '四川大学是西南地区综合性研究型大学，口腔医学、中国语言文学、材料、临床医学等学科特色鲜明，报考人数常年位居全国前列。', 0, 160, 'ACTIVE'
    UNION ALL SELECT '厦门大学', '福建', '厦门', '985', '综合', 'https://www.xmu.edu.cn', '厦门大学校园环境优美，经济、管理、会计、金融等学科声誉突出，会计专硕与金融专硕是热门报考方向，复试竞争较为激烈。', 0, 170, 'ACTIVE'
    UNION ALL SELECT '东南大学', '江苏', '南京', '985', '综合', 'https://www.seu.edu.cn', '东南大学建筑、土木、电子、信息等学科实力强劲，建筑学与电子科学与技术为传统优势学科，地处南京，区位与就业优势明显。', 0, 180, 'ACTIVE'
    UNION ALL SELECT '北京师范大学', '北京', '北京', '985', '师范', 'https://www.bnu.edu.cn', '北京师范大学是师范类顶尖高校，教育学、心理学、中国语言文学等学科全国领先。教育硕士与心理学专硕报考热度高，复试注重专业基础与研究潜力。', 1, 190, 'ACTIVE'
    UNION ALL SELECT '中国政法大学', '北京', '北京', '211', '政法', 'https://www.cupl.edu.cn', '中国政法大学是法学教育重镇，法学、政治学等学科优势明显。法硕（非法学）招生规模大、报考人数多，复试分数线常年处于高位。', 0, 200, 'ACTIVE'
) AS v
WHERE NOT EXISTS (SELECT 1 FROM university u WHERE u.name = v.name);

/* ============ 专业 ============ */
INSERT INTO university_major (university_id, name, code, degree_type, duration, tuition, exam_subjects, sort, status)
SELECT u.id, v.name, v.code, v.degree_type, v.duration, v.tuition, v.exam_subjects, v.sort, 'ACTIVE'
FROM university u
JOIN (
    SELECT '同济大学' AS university_name, '土木工程' AS name, '081400' AS code, '学硕' AS degree_type, '3年' AS duration, 8000.00 AS tuition, '政治、英语一、数学一、831 材料力学' AS exam_subjects, 10 AS sort
    UNION ALL SELECT '同济大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 20
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、961 计算机专业综合', 10
    UNION ALL SELECT '北京航空航天大学', '电子信息', '085400', '专硕', '2.5年', 15000.00, '政治、英语一、数学一、991 数据结构与 C 语言', 20
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '081100', '学硕', '3年', 8000.00, '政治、英语一、数学一、801 控制原理', 10
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、854 计算机基础', 20
    UNION ALL SELECT '西安交通大学', '电气工程', '080800', '学硕', '3年', 8000.00, '政治、英语一、数学一、907 电气工程基础', 10
    UNION ALL SELECT '西安交通大学', '能源动力', '085800', '专硕', '2.5年', 13200.00, '政治、英语二、数学二、907 工程基础', 20
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '081200', '学硕', '3年', 8000.00, '政治、英语一、数学一、408 计算机学科专业基础', 10
    UNION ALL SELECT '华中科技大学', '临床医学', '100200', '学硕', '3年', 8000.00, '政治、英语一、306 临床医学综合能力（西医）', 20
    UNION ALL SELECT '四川大学', '中国语言文学', '050100', '学硕', '3年', 8000.00, '政治、英语一、635 文学评论写作、819 古代汉语', 10
    UNION ALL SELECT '四川大学', '口腔医学', '100300', '学硕', '3年', 8000.00, '政治、英语一、352 口腔医学综合', 20
    UNION ALL SELECT '厦门大学', '会计', '125300', '专硕', '2年', 80000.00, '管理类综合能力、英语二', 10
    UNION ALL SELECT '厦门大学', '金融', '025100', '专硕', '2年', 100000.00, '政治、英语二、数学三、431 金融学综合', 20
    UNION ALL SELECT '东南大学', '建筑学', '081300', '学硕', '3年', 8000.00, '政治、英语一、344 建筑学基础、911 建筑设计快题', 10
    UNION ALL SELECT '东南大学', '电子科学与技术', '080900', '学硕', '3年', 8000.00, '政治、英语一、数学一、959 电子技术基础', 20
    UNION ALL SELECT '北京师范大学', '教育学原理', '040101', '学硕', '3年', 8000.00, '政治、英语一、311 教育学专业基础', 10
    UNION ALL SELECT '北京师范大学', '心理学', '040200', '学硕', '3年', 8000.00, '政治、英语一、312 心理学专业基础', 20
    UNION ALL SELECT '中国政法大学', '法学', '030100', '学硕', '3年', 8000.00, '政治、英语一、701 法学综合一、801 法学综合二', 10
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '035101', '专硕', '3年', 15000.00, '政治、英语一、398 法硕联考专业基础、498 法硕联考综合', 20
) AS v
  ON u.name = v.university_name
WHERE NOT EXISTS (
    SELECT 1 FROM university_major m
    WHERE m.university_id = u.id AND m.name = v.name AND m.degree_type = v.degree_type
);

/* ============ 历年分数线 ============ */
INSERT INTO score_line (university_id, major_id, year, degree_type, political, english, math, major_score, total)
SELECT m.university_id, m.id, v.year, m.degree_type, v.political, v.english, v.math, v.major_score, v.total
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN (
    SELECT '同济大学' AS university_name, '土木工程' AS major_name, '学硕' AS degree_type, 2023 AS year, 50 AS political, 50 AS english, 75 AS math, 75 AS major_score, 320 AS total
    UNION ALL SELECT '同济大学', '土木工程', '学硕', 2024, 50, 50, 75, 75, 315
    UNION ALL SELECT '同济大学', '土木工程', '学硕', 2025, 45, 45, 70, 70, 310
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2023, 55, 55, 85, 85, 350
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2024, 55, 55, 85, 85, 355
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2025, 50, 50, 80, 80, 345
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2023, 55, 55, 85, 85, 355
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2024, 55, 55, 85, 85, 360
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2025, 50, 50, 80, 80, 350
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2023, 50, 50, 75, 75, 330
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2024, 50, 50, 75, 75, 335
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2025, 45, 45, 70, 70, 325
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2023, 50, 50, 75, 75, 330
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2024, 50, 50, 75, 75, 335
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2025, 45, 45, 70, 70, 320
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2023, 55, 55, 85, 85, 350
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2024, 55, 55, 85, 85, 355
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2025, 50, 50, 80, 80, 340
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2023, 55, 55, 85, 85, 340
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2024, 55, 55, 85, 85, 345
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2025, 50, 50, 80, 80, 335
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2023, 50, 50, 75, 75, 320
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2024, 50, 50, 75, 75, 325
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2025, 45, 45, 70, 70, 315
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2023, 55, 55, 85, 85, 350
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2024, 55, 55, 85, 85, 360
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2025, 50, 50, 80, 80, 345
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2023, 55, 55, NULL, 180, 330
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2024, 55, 55, NULL, 190, 340
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2025, 50, 50, NULL, 180, 325
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2023, 60, 60, NULL, 90, 360
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2024, 60, 60, NULL, 90, 365
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2025, 55, 55, NULL, 85, 355
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2023, 55, 55, NULL, 190, 340
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2024, 55, 55, NULL, 195, 350
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2025, 50, 50, NULL, 185, 335
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2023, NULL, 55, NULL, 110, 245
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2024, NULL, 55, NULL, 115, 250
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2025, NULL, 50, NULL, 110, 240
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2023, 55, 55, 85, 85, 360
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2024, 55, 55, 85, 85, 370
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2025, 50, 50, 80, 80, 350
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2023, 50, 50, NULL, 90, 330
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2024, 50, 50, NULL, 90, 335
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2025, 45, 45, NULL, 85, 320
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2023, 50, 50, 75, 75, 335
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2024, 50, 50, 75, 75, 340
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2025, 45, 45, 70, 70, 330
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2023, 55, 55, NULL, 190, 355
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2024, 55, 55, NULL, 195, 360
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2025, 50, 50, NULL, 190, 350
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2023, 60, 60, NULL, 195, 360
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2024, 60, 60, NULL, 200, 365
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2025, 55, 55, NULL, 195, 355
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2023, 55, 55, NULL, 90, 340
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2024, 55, 55, NULL, 90, 345
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2025, 50, 50, NULL, 85, 335
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2023, 55, 55, NULL, 90, 355
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2024, 55, 55, NULL, 90, 360
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2025, 50, 50, NULL, 85, 350
) AS v
  ON u.name = v.university_name AND m.name = v.major_name AND m.degree_type = v.degree_type
WHERE NOT EXISTS (
    SELECT 1 FROM score_line s WHERE s.major_id = m.id AND s.year = v.year
);

/* ============ 报录比 ============ */
INSERT INTO admission_stat (university_id, major_id, year, applicants, admitted, ratio, min_score)
SELECT m.university_id, m.id, v.year, v.applicants, v.admitted, v.ratio, v.min_score
FROM university_major m
JOIN university u ON u.id = m.university_id
JOIN (
    SELECT '同济大学' AS university_name, '土木工程' AS major_name, '学硕' AS degree_type, 2023 AS year, 320 AS applicants, 55 AS admitted, 5.82 AS ratio, 320 AS min_score
    UNION ALL SELECT '同济大学', '土木工程', '学硕', 2024, 350, 58, 6.03, 315
    UNION ALL SELECT '同济大学', '土木工程', '学硕', 2025, 330, 52, 6.35, 310
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2023, 480, 35, 13.71, 350
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2024, 520, 38, 13.68, 355
    UNION ALL SELECT '同济大学', '计算机科学与技术', '学硕', 2025, 500, 36, 13.89, 345
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2023, 650, 45, 14.44, 355
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2024, 700, 48, 14.58, 360
    UNION ALL SELECT '北京航空航天大学', '计算机科学与技术', '学硕', 2025, 680, 45, 15.11, 350
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2023, 900, 120, 7.50, 330
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2024, 950, 125, 7.60, 335
    UNION ALL SELECT '北京航空航天大学', '电子信息', '专硕', 2025, 920, 120, 7.67, 325
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2023, 280, 40, 7.00, 330
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2024, 300, 42, 7.14, 335
    UNION ALL SELECT '哈尔滨工业大学', '控制科学与工程', '学硕', 2025, 290, 40, 7.25, 320
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2023, 420, 45, 9.33, 350
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2024, 450, 48, 9.38, 355
    UNION ALL SELECT '哈尔滨工业大学', '计算机科学与技术', '学硕', 2025, 430, 45, 9.56, 340
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2023, 560, 50, 11.20, 340
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2024, 600, 52, 11.54, 345
    UNION ALL SELECT '西安交通大学', '电气工程', '学硕', 2025, 580, 50, 11.60, 335
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2023, 400, 80, 5.00, 320
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2024, 420, 85, 4.94, 325
    UNION ALL SELECT '西安交通大学', '能源动力', '专硕', 2025, 410, 80, 5.13, 315
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2023, 700, 50, 14.00, 350
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2024, 750, 52, 14.42, 360
    UNION ALL SELECT '华中科技大学', '计算机科学与技术', '学硕', 2025, 720, 50, 14.40, 345
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2023, 1100, 120, 9.17, 330
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2024, 1200, 130, 9.23, 340
    UNION ALL SELECT '华中科技大学', '临床医学', '学硕', 2025, 1150, 125, 9.20, 325
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2023, 360, 30, 12.00, 360
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2024, 380, 32, 11.88, 365
    UNION ALL SELECT '四川大学', '中国语言文学', '学硕', 2025, 370, 30, 12.33, 355
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2023, 500, 40, 12.50, 340
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2024, 540, 42, 12.86, 350
    UNION ALL SELECT '四川大学', '口腔医学', '学硕', 2025, 520, 40, 13.00, 335
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2023, 900, 60, 15.00, 245
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2024, 950, 65, 14.62, 250
    UNION ALL SELECT '厦门大学', '会计', '专硕', 2025, 920, 60, 15.33, 240
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2023, 700, 50, 14.00, 360
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2024, 750, 52, 14.42, 370
    UNION ALL SELECT '厦门大学', '金融', '专硕', 2025, 720, 50, 14.40, 350
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2023, 300, 35, 8.57, 330
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2024, 320, 38, 8.42, 335
    UNION ALL SELECT '东南大学', '建筑学', '学硕', 2025, 310, 35, 8.86, 320
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2023, 450, 50, 9.00, 335
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2024, 480, 52, 9.23, 340
    UNION ALL SELECT '东南大学', '电子科学与技术', '学硕', 2025, 460, 50, 9.20, 330
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2023, 400, 25, 16.00, 355
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2024, 420, 26, 16.15, 360
    UNION ALL SELECT '北京师范大学', '教育学原理', '学硕', 2025, 410, 25, 16.40, 350
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2023, 600, 30, 20.00, 360
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2024, 650, 32, 20.31, 365
    UNION ALL SELECT '北京师范大学', '心理学', '学硕', 2025, 620, 30, 20.67, 355
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2023, 800, 100, 8.00, 340
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2024, 850, 105, 8.10, 345
    UNION ALL SELECT '中国政法大学', '法学', '学硕', 2025, 820, 100, 8.20, 335
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2023, 1500, 150, 10.00, 355
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2024, 1600, 160, 10.00, 360
    UNION ALL SELECT '中国政法大学', '法律（非法学）', '专硕', 2025, 1550, 150, 10.33, 350
) AS v
  ON u.name = v.university_name AND m.name = v.major_name AND m.degree_type = v.degree_type
WHERE NOT EXISTS (
    SELECT 1 FROM admission_stat a WHERE a.major_id = m.id AND a.year = v.year
);

SELECT '院校补充数据执行完成' AS message;
