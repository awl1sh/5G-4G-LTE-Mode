<?php
require_once __DIR__ . '/../bootstrap.php';
require_admin();
$pdo=db(); $msg='';
if (empty($_SESSION['csrf'])) $_SESSION['csrf']=bin2hex(random_bytes(32));
if ($_SERVER['REQUEST_METHOD']==='POST') {
  if (!hash_equals($_SESSION['csrf'], $_POST['csrf'] ?? '')) { http_response_code(400); exit('درخواست نامعتبر'); }
  $type=$_POST['type'] ?? '';
  if ($type==='notice') {
    $s=$pdo->prepare('INSERT INTO notices(title,body,active) VALUES(?,?,1)');
    $s->execute([trim($_POST['title'] ?? ''),trim($_POST['body'] ?? '')]); $msg='اعلان ثبت شد.';
  } elseif ($type==='ad') {
    $s=$pdo->prepare('INSERT INTO ads(title,body,image_url,target_url,active,starts_at,ends_at) VALUES(?,?,?,?,1,?,?)');
    $start=trim($_POST['starts_at'] ?? ''); $end=trim($_POST['ends_at'] ?? '');
    $s->execute([trim($_POST['title'] ?? ''),trim($_POST['body'] ?? ''),trim($_POST['image_url'] ?? ''),trim($_POST['target_url'] ?? ''),$start!==''?str_replace('T',' ',$start).':00':null,$end!==''?str_replace('T',' ',$end).':00':null]); $msg='تبلیغ ثبت شد.';
  } elseif ($type==='version') {
    $s=$pdo->prepare('UPDATE app_settings SET latest_version=?,minimum_version=?,force_update=?,update_url=?,update_message=? WHERE id=1');
    $s->execute([trim($_POST['latest_version']),trim($_POST['minimum_version']),isset($_POST['force_update'])?1:0,trim($_POST['update_url']),trim($_POST['update_message'])]); $msg='تنظیمات نسخه ذخیره شد.';
  } elseif ($type==='toggle_notice' || $type==='toggle_ad') {
    $table=$type==='toggle_notice'?'notices':'ads'; $id=(int)($_POST['id'] ?? 0);
    $pdo->prepare("UPDATE $table SET active=1-active WHERE id=?")->execute([$id]); $msg='وضعیت تغییر کرد.';
  } elseif ($type==='delete_notice' || $type==='delete_ad') {
    $table=$type==='delete_notice'?'notices':'ads'; $id=(int)($_POST['id'] ?? 0);
    $pdo->prepare("DELETE FROM $table WHERE id=?")->execute([$id]); $msg='مورد حذف شد.';
  }
  $_SESSION['csrf']=bin2hex(random_bytes(32));
}
$settings=$pdo->query('SELECT * FROM app_settings WHERE id=1')->fetch();
$stats=[
 'notices'=>(int)$pdo->query('SELECT COUNT(*) FROM notices')->fetchColumn(),
 'ads'=>(int)$pdo->query('SELECT COUNT(*) FROM ads')->fetchColumn(),
 'active_ads'=>(int)$pdo->query('SELECT COUNT(*) FROM ads WHERE active=1')->fetchColumn()
];
$notices=$pdo->query('SELECT id,title,active,created_at FROM notices ORDER BY id DESC LIMIT 10')->fetchAll();
$ads=$pdo->query('SELECT id,title,active,created_at FROM ads ORDER BY id DESC LIMIT 10')->fetchAll();
?><!doctype html><html lang="fa" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>مدیریت LTE</title>
<style>body{font-family:Tahoma;background:#f3f4f8;margin:0;color:#222}.top{background:#5b5ce2;color:white;padding:20px}.wrap{max-width:980px;margin:20px auto;padding:0 14px}.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:12px}.card{background:white;padding:20px;margin:14px 0;border-radius:15px;box-shadow:0 3px 12px #0001}.stat{font-size:26px;font-weight:bold;color:#5b5ce2}input,textarea{width:100%;box-sizing:border-box;padding:11px;margin:7px 0;border:1px solid #ddd;border-radius:8px}button{background:#5b5ce2;color:white;border:0;padding:10px 16px;border-radius:8px;cursor:pointer}.danger{background:#b3261e}.muted{background:#6b7280}label{display:block;margin-top:8px}.ok{color:green}table{width:100%;border-collapse:collapse}td,th{text-align:right;padding:9px;border-bottom:1px solid #eee;font-size:13px}.inline{display:inline-block;margin:2px}.small{padding:7px 10px;font-size:12px}</style>
<div class="top"><b>پنل مدیریت 5G/4G LTE Mode</b> — <a style="color:white" href="logout.php">خروج</a></div>
<main class="wrap"><p class="ok"><?=h($msg)?></p>
<div class="grid">
 <div class="card"><div class="stat"><?=$stats['notices']?></div>کل اعلان‌ها</div>
 <div class="card"><div class="stat"><?=$stats['ads']?></div>کل تبلیغات</div>
 <div class="card"><div class="stat"><?=$stats['active_ads']?></div>تبلیغات فعال</div>
</div>
<section class="card"><h3>ارسال اعلان</h3><form method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="notice"><input name="title" placeholder="عنوان اعلان" required><textarea name="body" placeholder="متن اعلان" required></textarea><button>ثبت اعلان</button></form></section>
<section class="card"><h3>ثبت تبلیغ</h3><form method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="ad"><input name="title" placeholder="عنوان تبلیغ" required><textarea name="body" placeholder="متن تبلیغ"></textarea><input name="image_url" placeholder="آدرس تصویر HTTPS"><input name="target_url" placeholder="لینک مقصد HTTPS"><label>شروع نمایش <input type="datetime-local" name="starts_at"></label><label>پایان نمایش <input type="datetime-local" name="ends_at"></label><button>ثبت تبلیغ</button></form></section>
<section class="card"><h3>مدیریت اعلان‌ها</h3><table><tr><th>عنوان</th><th>وضعیت</th><th>عملیات</th></tr><?php foreach($notices as $x): ?><tr><td><?=h($x['title'])?></td><td><?=$x['active']?'فعال':'غیرفعال'?></td><td><form class="inline" method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="toggle_notice"><input type="hidden" name="id" value="<?=$x['id']?>"><button class="small muted">تغییر وضعیت</button></form><form class="inline" method="post" onsubmit="return confirm('حذف شود؟')"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="delete_notice"><input type="hidden" name="id" value="<?=$x['id']?>"><button class="small danger">حذف</button></form></td></tr><?php endforeach; ?></table></section>
<section class="card"><h3>مدیریت تبلیغات</h3><table><tr><th>عنوان</th><th>وضعیت</th><th>عملیات</th></tr><?php foreach($ads as $x): ?><tr><td><?=h($x['title'])?></td><td><?=$x['active']?'فعال':'غیرفعال'?></td><td><form class="inline" method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="toggle_ad"><input type="hidden" name="id" value="<?=$x['id']?>"><button class="small muted">تغییر وضعیت</button></form><form class="inline" method="post" onsubmit="return confirm('حذف شود؟')"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="delete_ad"><input type="hidden" name="id" value="<?=$x['id']?>"><button class="small danger">حذف</button></form></td></tr><?php endforeach; ?></table></section>
<section class="card"><h3>نسخه و به‌روزرسانی اجباری</h3><form method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input type="hidden" name="type" value="version"><input name="latest_version" value="<?=h($settings['latest_version'])?>" placeholder="آخرین نسخه"><input name="minimum_version" value="<?=h($settings['minimum_version'])?>" placeholder="حداقل نسخه"><label><input style="width:auto" type="checkbox" name="force_update" value="1" <?=$settings['force_update']?'checked':''?>> فعال‌سازی به‌روزرسانی اجباری</label><input name="update_url" value="<?=h($settings['update_url'])?>" placeholder="لینک دانلود نسخه جدید"><textarea name="update_message"><?=h($settings['update_message'])?></textarea><button>ذخیره تنظیمات</button></form></section>
</main>