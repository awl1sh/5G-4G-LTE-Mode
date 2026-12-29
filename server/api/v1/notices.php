<?php
require_once __DIR__ . '/../../bootstrap.php'; require_api();
$q = db()->query("SELECT id,title,body,created_at FROM notices WHERE active=1 ORDER BY id DESC LIMIT 20");
json_out(['ok'=>true,'items'=>$q->fetchAll()]);
