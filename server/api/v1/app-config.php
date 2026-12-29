<?php
require_once __DIR__ . '/../../bootstrap.php'; require_api();
$row = db()->query("SELECT * FROM app_settings WHERE id=1")->fetch();
json_out(['ok'=>true,'app'=>[
 'latest_version'=>$row['latest_version'],'minimum_version'=>$row['minimum_version'],
 'force_update'=>(bool)$row['force_update'],'update_url'=>$row['update_url'],
 'message'=>$row['update_message']
]]);
