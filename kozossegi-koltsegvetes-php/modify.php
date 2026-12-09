<?php
session_start();
include("utils/projectstorage.php");
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');
include('utils/categorystorage.php');

$cs = new CategoryStorage();

$categories = $cs->findMany(function ($c) {
    return $c['id'] != 0;
});




$loggedin = false;
$user_storage = new UserStorage();
$auth = new Auth($user_storage);
$errors = [];
$data = [];


if(!isset($_GET['id'])){redirect("index.php");};

$project_id = $_GET['id'];
$selected_ps = new ProjectStorage();
$selected_project = $selected_ps->findById($project_id);




if ($auth->is_authenticated()) {
    $loggedin = true;

    if (!$selected_project) {
        redirect("index.php");
    }

    if ($_SESSION['user']['username'] !== $selected_project['owner']) {
        redirect("index.php");
    }
} else {
    redirect("index.php");
}


if (!isset($_POST['category']) || $_POST['category'] == '') {
    $selected = $selected_project['category'];
} else {
    $selected = $_POST['category'];
}

if (count($_POST) > 0) {
    if (validate_create($_POST, $data, $errors)) {
        $selected_ps->update( $selected_project['id'],[
            "id" => $selected_project['id'],
            "status" => "pending",
            "title" => $data['title'],
            "description" => $data['description'],
            "category" => $data['category'],
            "postal_code" => $data['postal_code'],
            "image" => $data['image'],
            "owner" => $selected_project['owner'],
            "submitted" => $selected_project['submitted'],
            "approved" => $selected_project['approved']
        ]);

        redirect('index.php');
    }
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
        <div class="input-menu">
            <div>
                <form id="categories" method="post" action="">
                    <h2>Projekt beküldése</h2>
                    <div>Kategória*</div>
                    <select name="category" id="options">
                        <?php foreach ($categories as $c) : ?>
                            <option <?php if ($selected == $c['id']) {
                                        echo 'selected';
                                    }; ?> value="<?= $c['id'] ?>"><?= $c['text'] ?></option>
                        <?php endforeach ?>
                    </select><br><br>

                    <label for="title">Projekt címe*</label><br>
                    <input type="text" name="title" id="title" value="<?= $_POST['title'] ?? $selected_project['title'] ?>"><br>
                    <?php if (isset($errors['title'])) : ?>
                        <span class="error"><?= $errors['title'] ?></span><br>
                    <?php endif; ?>

                    <div>Project leírása*</div>
                    <textarea cols="40" rows="20" name="description" id="desciption"><?= $_POST['description'] ?? $selected_project['description'] ?></textarea><br>
                    <?php if (isset($errors['description'])) : ?>
                        <span class="error"><?= $errors['description'] ?></span><br>
                    <?php endif; ?>

                    <label for="postal">Irányítószám*</label><br>
                    <input type="number" name="postal" id="postal" value="<?= $_POST['postal'] ?? $selected_project['postal_code'] ?>"><br>
                    <?php if (isset($errors['postal_code'])) : ?>
                        <span class="error"><?= $errors['postal_code'] ?></span><br>
                    <?php endif; ?>

                    <label for="image">Kép (link)</label><br>
                    <input type="text" name="image" id="image" value="<?= $_POST['image'] ?? $selected_project['image'] ?>"><br>
                    <?php if (isset($errors['image'])) : ?>
                        <span class="error"><?= $errors['image'] ?></span><br>
                    <?php endif; ?>


                    <button type="submit">Beküld</button>
                    <button><a href="index.php">Vissza</a></button>
                </form>
            </div>
        </div>
    </div>
</body>

</html>