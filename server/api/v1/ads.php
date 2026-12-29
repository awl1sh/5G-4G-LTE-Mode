<?php
// Public read-only endpoint. Only active and currently scheduled ads are returned.
require_once __DIR__ . '/../../bootstrap.php';
$q = db()->query("SELECT id,title,body,image_url,target_url FROM ads WHERE active=1 AND (starts_at IS NULL OR starts_at<=NOW()) AND (ends_at IS NULL OR ends_at>=NOW()) ORDER BY id DESC LIMIT 10");
json_out(['ok'=>true,'items'=>$q->fetchAll()]);
