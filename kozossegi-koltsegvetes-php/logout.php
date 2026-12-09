<?php 

include('utils/utils.php');
session_start();
session_unset();
session_destroy();

redirect("index.php");
?>