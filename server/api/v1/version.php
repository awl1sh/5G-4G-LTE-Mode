<?php
require_once __DIR__ . '/../../bootstrap.php'; require_api();
$r = db()->query("SELECT latest_version,minimum_version,force_update,update_url,update_message FROM app_settings WHERE id=1")->fetch();
json_out(['ok'=>true,'version'=>$r]);
