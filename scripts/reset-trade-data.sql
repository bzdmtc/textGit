-- 开发环境：重置交易演示/冒烟数据，恢复到干净的种子状态
-- 用法：mysql -h127.0.0.1 -P3306 -u<用户> -p --default-character-set=utf8mb4 smart_learning < scripts/reset-trade-data.sql
-- （脚本含中文，请使用 --default-character-set=utf8mb4 避免乱码）
-- 注意：会删除全部订单、退款、支付流水、选课关系、用户优惠券、学习数据（进度/笔记/收藏/评价），
--       并恢复优惠券库存、课程学习人数与评分。


-- 学习数据（评价引用订单与课程，必须先删）
DELETE FROM course_review;
DELETE FROM note;
DELETE FROM lesson_progress;
DELETE FROM course_favorite;

DELETE FROM refund_request;
DELETE FROM payment_record;
DELETE FROM user_course;
DELETE FROM order_item;
DELETE FROM orders;
DELETE FROM user_coupon;

-- 秒杀记录依赖活动，库存恢复为总名额；订单已在上方统一清理
DELETE FROM seckill_record;
UPDATE seckill_activity SET available_stock = total_stock;

UPDATE coupon SET remaining_quantity = total_quantity;
DELETE FROM coupon
WHERE name IN ('自动化测试券', '定时任务测试券')
  AND NOT EXISTS (SELECT 1 FROM user_coupon uc WHERE uc.coupon_id = coupon.id);

UPDATE course SET student_count = 1280 WHERE title = '考研政治强化提升班';
UPDATE course SET student_count = 960  WHERE title = '考研英语一基础精讲';
UPDATE course SET student_count = 1560 WHERE title = '考研数学一强化班';
UPDATE course SET student_count = 680  WHERE title = '计算机 408 专业课冲刺';
UPDATE course SET rating = CASE id
    WHEN 1 THEN 4.90 WHEN 2 THEN 4.80 WHEN 3 THEN 4.90 WHEN 4 THEN 4.70
    ELSE rating END
WHERE id IN (1, 2, 3, 4);

ALTER TABLE course_review AUTO_INCREMENT = 2;
ALTER TABLE note AUTO_INCREMENT = 2;
ALTER TABLE lesson_progress AUTO_INCREMENT = 2;
ALTER TABLE course_favorite AUTO_INCREMENT = 2;
ALTER TABLE refund_request AUTO_INCREMENT = 1;
ALTER TABLE payment_record AUTO_INCREMENT = 1;
ALTER TABLE user_course AUTO_INCREMENT = 1;
ALTER TABLE order_item AUTO_INCREMENT = 1;
ALTER TABLE orders AUTO_INCREMENT = 1;
ALTER TABLE user_coupon AUTO_INCREMENT = 1;
