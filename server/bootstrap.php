<?php
declare(strict_types=1);
$configPath = __DIR__ . '/config.php';
if (!is_file($configPath)) { http_response_code(500); exit('Create config.php from config.example.php'); }
$config = require $configPath;
session_name($config['admin_session_name'] ?? 'lte_admin_session');
session_start();
function db(): PDO {
  static $pdo = null; global $config;
  if ($pdo === null) {
    $d = $config['db'];
    $pdo = new PDO("mysql:host={$d['host']};dbname={$d['name']};charset={$d['charset']}", $d['user'], $d['pass'], [
      PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
      PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
      PDO::ATTR_EMULATE_PREPARES => false
    ]);
  }
  return $pdo;
}
function json_out($data, int $status=200): void {
  http_response_code($status); header('Content-Type: application/json; charset=utf-8');
  header('Cache-Control: no-store'); echo json_encode($data, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES); exit;
}
function require_api(): void {
  global $config; $token = $_SERVER['HTTP_X_API_TOKEN'] ?? '';
  if (!hash_equals((string)$config['api_token'], (string)$token)) json_out(['ok'=>false,'error'=>'unauthorized'], 401);
}
function require_admin(): void {
  if (empty($_SESSION['admin_id'])) { header('Location: login.php'); exit; }
}
function h(string $s): string { return htmlspecialchars($s, ENT_QUOTES, 'UTF-8'); }
