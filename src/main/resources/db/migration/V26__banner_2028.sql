-- 首页轮播文案切换到 2028 备考季（幂等：仅替换已存在的 2027 文案）
UPDATE banner SET title = '2028 考研全程班' WHERE title = '2027 考研全程班';
