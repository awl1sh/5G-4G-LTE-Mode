<?php
// Public read-only release policy. Do not expose database credentials or admin data here.
require_once __DIR__ . '/../../bootstrap.php';
$row = db()->query("SELECT latest_version,minimum_version,force_update,update_url,update_message FROM app_settings WHERE id=1")->fetch();
json_out(['ok'=>true,'app'=>[
 'latest_version'=>$row['latest_version'],'minimum_version'=>$row['minimum_version'],
 'force_update'=>(bool)$row['force_update'],'update_url'=>$row['update_url'],
 'message'=>$row['update_message']
]]);
