# Ostad Moradi Academy API

این Worker مستقل از سایت اصلی است و فقط دیتابیس موبایل آکادمی را استفاده می‌کند.

## پیش‌نیاز
- Node.js و Wrangler
- دسترسی Cloudflare به حسابی که دیتابیس `ostad-moradi-mobile-db` در آن ساخته شده است.
- دیتابیس D1 با جداول `admins`، `sessions` و `academy_content` که قبلاً ساخته شده‌اند.

## انتشار
از پوشه `backend` اجرا کنید:

```bash
npm install -g wrangler
wrangler login
wrangler secret put BOOTSTRAP_TOKEN
wrangler deploy
```

برای `BOOTSTRAP_TOKEN` یک مقدار تصادفی بلند و محرمانه وارد کنید. آن را در GitHub یا چت قرار ندهید. سپس آدرس Worker در خروجی deploy نمایش داده می‌شود.

## ساخت اولین مدیر
پس از انتشار، یک درخواست POST به `https://<worker-domain>/api/admin/bootstrap` بفرستید:

```json
{
  "username": "admin",
  "password": "یک-رمز-تصادفی-حداقل-۱۲-نویسه",
  "bootstrapToken": "همان-BOOTSTRAP_TOKEN"
}
```

این endpoint فقط وقتی هیچ مدیری وجود نداشته باشد کار می‌کند. بعد از ساخت مدیر، توکن راه‌اندازی را از تنظیمات Worker حذف کنید:
```bash
wrangler secret delete BOOTSTRAP_TOKEN
```

## API
- `GET /api/health` — بررسی سلامت
- `GET /api/content` — محتوای منتشرشده برای دانش‌آموز
- `POST /api/admin/login` — ورود مدیر؛ خروجی شامل session token است
- `PUT /api/admin/content` — ذخیره همه مجموعه‌های محتوا با Bearer token
- `POST /api/admin/logout` — خروج مدیر

بدنه ذخیره محتوا باید شامل آرایه‌های `terms`، `lessons`، `words`، `questions` و `materials` باشد. هر مورد برای نمایش عمومی باید `published: true` داشته باشد.

## امنیت و محدودیت‌ها
- رمز مدیر با PBKDF2-SHA256 و salt تصادفی هش می‌شود.
- نشست مدیر ۷ روز اعتبار دارد.
- رمز یا bootstrap token را داخل کد منبع ننویسید.
- این نسخه API پایه است؛ محدودسازی نرخ درخواست، مدیریت چند مدیر، بارگذاری فایل و مجوزدهی ریزدانه هنوز اضافه نشده‌اند.
- این سرویس از دیتابیس مستقل اپ استفاده می‌کند و تنظیمات سایت فعلی را تغییر نمی‌دهد.
