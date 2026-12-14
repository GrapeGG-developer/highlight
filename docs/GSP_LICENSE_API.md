# GSP License API — лицензия экосистемы Grape

GSP (Grape Services Platform) — сервисный слой экосистемы. Приложения Grape
(**Highlight**, **Самса**, игры) **не работают без активного GSP**.

## Проверка лицензии

GSP экспортирует ContentProvider:

```
content://lol.purple.gsp.license/state
```

Колонки курсора: `state`, `device_id`.

| state | Значение |
|---|---|
| `active` | GSP установлен, все разрешения выданы — приложение работает |
| `waiting_permissions` | GSP установлен, но не активирован (не выданы разрешения) |
| `disabled` | Сервер держит `enabled=0` (удалённый выключатель) |
| `missing` | GSP не установлен |

## Пример для Android-приложения (Самса, игры)

```java
String state = "missing";
try {
    Cursor cur = getContentResolver().query(
            Uri.parse("content://lol.purple.gsp.license/state"), null, null, null, null);
    if (cur != null) {
        try {
            if (cur.moveToFirst()) state = cur.getString(0);
        } finally {
            cur.close();
        }
    }
} catch (Exception ignored) {}

if (!"active".equals(state)) {
    // показать экран «Нужен GSP» и НЕ запускать игру/приложение
    // кнопка «Открыть GSP»:
    Intent i = new Intent();
    i.setClassName("lol.purple.gsp", "lol.purple.gsp.GspGateActivity");
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    startActivity(i);
    return;
}
```

## Правила

- Проверка — при каждом запуске приложения (и в критичных местах: покупки, онлайн).
- `device_id` (например `GR-A1B2C3D4`) можно отправлять на свой сервер для привязки.
- GSP без иконки: пользователь попадает в экран активации через Highlight/Grape Console.
- Веб-версии игр GSP не гейтит — они не часть Android-экосистемы.
