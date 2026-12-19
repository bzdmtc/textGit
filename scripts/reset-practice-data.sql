-- 模块 6：重置练习/考试数据，并清理冒烟脚本创建的题目与试卷
-- 用法：
--   mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/reset-practice-data.sql

DELETE FROM exam_answer;
DELETE FROM exam_record;
DELETE FROM wrong_question;

-- 冒烟试卷引用的题目关系
DELETE pq FROM paper_question pq
JOIN paper p ON p.id = pq.paper_id
WHERE p.title LIKE 'SMOKE %' OR p.title LIKE 'UI测试-%';

-- 冒烟题目被其他试卷引用时先解除引用
DELETE pq FROM paper_question pq
JOIN question q ON q.id = pq.question_id
WHERE q.stem LIKE 'SMOKE %' OR q.subject LIKE '自动化测试-%' OR q.subject LIKE 'UI测试-%';

DELETE FROM paper WHERE title LIKE 'SMOKE %' OR title LIKE 'UI测试-%';

DELETE qo FROM question_option qo
JOIN question q ON q.id = qo.question_id
WHERE q.stem LIKE 'SMOKE %' OR q.subject LIKE '自动化测试-%' OR q.subject LIKE 'UI测试-%';

DELETE FROM question
WHERE stem LIKE 'SMOKE %' OR subject LIKE '自动化测试-%' OR subject LIKE 'UI测试-%';

SELECT 'practice data reset' AS message;
