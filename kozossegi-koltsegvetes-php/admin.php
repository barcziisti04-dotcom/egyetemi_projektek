<?php
session_start();
include("utils/projectstorage.php");
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');
include('utils/categorystorage.php');

$user_storage = new UserStorage();
$auth = new Auth($user_storage);
$pending_ps = new ProjectStorage();



$pending_projects = $pending_ps->findMany(function ($p) {
    return $p['status'] === "pending";
});

if ($auth->is_authenticated()) {
    if ($_SESSION['user']['username'] !== "admin") {
        redirect("index.php");
    }
} else {
    redirect("index.php");
}



?>


<!DOCTYPE html>
<html lang="en">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Admin</title>

    <link rel="stylesheet" href="utils/style.css">
</head>

<body>
    <?php include 'utils/navbar.php'; ?>
    <div class="main">
    <div>
        <?php foreach ($pending_projects as $p) : ?>
            <div class="project">
                <div>
                    <h2><?= $p['title'] ?></h2>
                    <div class="project-data">Státusz: <?= $p['status'] ?></div>
                </div>
                <button><a href="project.php?id=<?= $p['id'] ?>">Részletek</a></button>
            </div>
        <?php endforeach ?>
    </div>
    </div>

</body>

</html>