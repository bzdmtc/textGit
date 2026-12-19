-- 首页轮播文案切换到 2028 备考季
-- 幂等脚本，可重复执行。

UPDATE banner SET title = '2028 考研全程班'
WHERE title = '2027 考研全程班';

UPDATE banner SET title = '2028 名师课程限时优惠'
WHERE title = '名师课程限时优惠';

UPDATE banner SET title = '2028 备考季春季全程班'
WHERE title = '2027 考研春季全程班';

UPDATE banner SET title = '2028 专业课一对一辅导'
WHERE title = '专业课一对一辅导';

SELECT 'Banner 已切换为 2028 备考季' AS message;
