.bail on
.headers off
.mode list
.separator " | "
SELECT '# Қолданбаның нақты аккаунттары';
SELECT '';
SELECT 'Тіркелген аккаунт саны: **' || count(*) || '**' FROM users;
SELECT '';
SELECT '| id | Аты | Пошта | Құпия сөздің хэші | Тіркелген уақыты | Тыңдаған әні | Плейлисті | Рецензиясы |';
SELECT '|---|---|---|---|---|---|---|---|';
SELECT '| ' || u.id || ' | ' || replace(replace(u.name, '|', '/'), char(10), ' ') || ' | ' || u.email || ' | `' || u.passwordHash || '` | '
    || datetime(u.createdAt / 1000, 'unixepoch', 'localtime') || ' | '
    || (SELECT count(*) FROM listen_history h WHERE h.userId = u.id) || ' | '
    || (SELECT count(*) FROM playlists p WHERE p.userId = u.id) || ' | '
    || (SELECT count(*) FROM reviews r WHERE r.userId = u.id) || ' |'
FROM users u ORDER BY u.id;
