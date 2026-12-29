# نصب هاست PHP 7.4+

1. PHP 7.4+ و افزونه PDO MySQL را فعال کنید.
2. محتویات پوشه `server/` را در مسیر هاست مربوط به `/v1/ltenetwork/` بارگذاری کنید.
3. دیتابیس MySQL بسازید و `database/schema.sql` را import کنید.
4. `config.example.php` را به `config.php` کپی کنید و مشخصات دیتابیس و یک API token تصادفی طولانی را وارد کنید.
5. برای ساخت هش رمز مدیر اجرا کنید: `php -r "echo password_hash('YOUR_LONG_PASSWORD', PASSWORD_DEFAULT), PHP_EOL;" `
6. هش را وارد کنید: `INSERT INTO admins(username,password_hash) VALUES('admin','PASTE_HASH');`
7. پنل: `https://hajirobot.ir/v1/ltenetwork/admin/login.php`
8. API token باید در header با نام `X-API-Token` ارسال شود.

## API
- `GET /api/v1/app-config.php`
- `GET /api/v1/notices.php`
- `GET /api/v1/ads.php`
- `GET /api/v1/version.php`

## Security
- هرگز `config.php` را commit نکنید.
- از HTTPS استفاده کنید و رمز مدیر قوی انتخاب کنید.
- لینک‌های تبلیغاتی باید HTTPS باشند.
- فایل config باید خارج از web root یا با قوانین سرور مسدود باشد.
