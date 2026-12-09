<?php
session_start();
include("utils/projectstorage.php");
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');
include('utils/categorystorage.php');


$cs = new CategoryStorage();


$project_id = $_GET['id'];

$selected_ps = new ProjectStorage();
$selected_project = $selected_ps->findById($project_id);


$loggedin = false;
$user_storage = new UserStorage();
$auth = new Auth($user_storage);


$admin = false;


if ($auth->is_authenticated() || $selected_project['status'] === "approved") {
    $loggedin = true;

    if ($_SESSION['user']['username'] === "admin") {
        $admin = true;
    }

    if (!$selected_project) {
        redirect("index.php");
    }

    if ($selected_project['status'] !== "approved" && ($_SESSION['user']['username'] !== "admin" && $_SESSION['user']['username'] !== $selected_project['owner'])) {
        redirect("index.php");
    }
} else {
    redirect("index.php");
}



if (isset($_POST['status'])) {

    if($_POST['status'] === "approved"){
        $approved_date = date('Y-m-d H:i');
    }
    else{
        $approved_date = "";
    }

    $selected_ps->update($selected_project['id'], [
        "id" => $selected_project['id'],
        "status" => $_POST['status'],
        "title" => $selected_project['title'],
        "description" => $selected_project['description'],
        "category" => $selected_project['category'],
        "postal_code" => $selected_project['postal_code'],
        "image" => $selected_project['image'],
        "owner" => $selected_project['owner'],
        "submitted" => $selected_project['submitted'],
        "approved" => $approved_date
    ]);

    redirect('admin.php');
}

?>

<!DOCTYPE html>
<html lang="en">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Document</title>

    <link rel="stylesheet" href="utils/style.css">
</head>

<body>
    <?php include 'utils/navbar.php'; ?>
    <div class="main">
        <div class="project">
            <div>
                
                <?php if ($admin) : ?>
                    <form action="" method="post">
                        <label for="approve">Jóváhagy</label>
                        <input type="radio" name="status" id="approve" value="approved"><br>

                        <label for="reject">Visszautasít</label>
                        <input type="radio" name="status" id="reject" value="rejected"><br>

                        <label for="rework">Módosításra küld</label>
                        <input type="radio" name="status" id="rework" value="rework"><br>

                        <button type="submit">Státusz módosítása</button>
                    </form>
                <?php endif ?>
                <h2><?= $selected_project['title'] ?></h2>
                <div class="project-data">Beküldő: <?= $selected_project['owner'] ?></div>
                <div class="project-data">Irányítószám: <?= $selected_project['postal_code'] ?></div>
                <div class="project-data">Kategória: <?= $cs->findById($selected_project['category'])['text'] ?></div>
                <div class="project-text"><?= $selected_project['description'] ?></div>
                <?php if($selected_project['image'] !== "") :?>
                    <div><img src="<?= $selected_project['image'] ?>" alt=""></div>
                <?php endif  ?>
                
                <button><a href="index.php">Vissza</a></button>
            </div>
        </div>
    </div>
</body>

</html>