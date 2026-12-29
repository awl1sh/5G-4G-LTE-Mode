<?php
require_once __DIR__ . '/../bootstrap.php';
$error='';
if ($_SERVER['REQUEST_METHOD']==='POST') {
  if (!hash_equals($_SESSION['csrf'] ?? '', $_POST['csrf'] ?? '')) { $error='درخواست نامعتبر است.'; }
  else {
    $st=db()->prepare('SELECT id,password_hash FROM admins WHERE username=? LIMIT 1'); $st->execute([trim($_POST['username'] ?? '')]); $u=$st->fetch();
    if ($u && password_verify($_POST['password'] ?? '', $u['password_hash'])) { session_regenerate_id(true); $_SESSION['admin_id']=$u['id']; header('Location: index.php'); exit; }
    $error='نام کاربری یا رمز عبور اشتباه است.';
  }
}
$_SESSION['csrf']=bin2hex(random_bytes(32));
?><!doctype html><html lang="fa" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ورود مدیر</title>
<style>body{font-family:Tahoma;background:#f2f3f8;margin:0;display:grid;place-items:center;min-height:100vh}.box{background:white;padding:28px;border-radius:18px;width:min(360px,85vw);box-shadow:0 8px 30px #0001}input,button{box-sizing:border-box;width:100%;padding:13px;margin:8px 0;border:1px solid #ddd;border-radius:9px}button{background:#5b5ce2;color:white;border:0}</style>
<div class="box"><h2>پنل 5G/4G LTE Mode</h2><p style="color:#c33"><?=h($error)?></p><form method="post"><input type="hidden" name="csrf" value="<?=h($_SESSION['csrf'])?>"><input name="username" placeholder="نام کاربری" required><input type="password" name="password" placeholder="رمز عبور" required><button>ورود</button></form></div>
