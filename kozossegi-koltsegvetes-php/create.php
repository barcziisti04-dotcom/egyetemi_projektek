<?php
session_start();
include("utils/projectstorage.php");
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');
include('utils/categorystorage.php');

$cs = new CategoryStorage();
$user_storage = new UserStorage();
$auth = new Auth($user_storage);

$categories = $cs->findMany(function ($c) {
    return $c['id'] != 0;
});
if (!isset($_POST['category']) || $_POST['category'] == '') {
    $selected = 0;
} else {
    $selected = $_POST['category'];
}


$loggedin = false;
$errors = [];
$data = [];


if ($auth->is_authenticated()) {

    $loggedin = true;

} else {
    redirect("login.php");
}

if (count($_POST) > 0) {
  if (validate_create($_POST, $data, $errors)) {
    $ps = new ProjectStorage();
    $ps->add([
        "status" => "pending",
        "title" => $data['title'],
        "description" => $data['description'],
        "category" => $data['category'],
        "postal_code" => $data['postal_code'],
        "image" => $data['image'],
        "owner" => $data['owner'],
        "submitted" => date('Y-m-d H:i'),
        "approved" => ""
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
            <?php if (isset($errors['title'])) : ?>
              <span class="error"><?= $errors['title'] ?></span><br>
            <?php endif; ?>
            <input type="text" name="title" id="title" value="<?= $_POST['title'] ?? "" ?>"><br>
            

            <div>Project leírása*</div>
            <?php if (isset($errors['description'])) : ?>
              <span class="error"><?= $errors['description'] ?></span><br>
            <?php endif; ?>
            <textarea cols="40" rows="20" name="description" id="desciption"><?= $_POST['description'] ?? "" ?></textarea><br>
            

            <label for="postal">Irányítószám*</label><br>
            <?php if (isset($errors['postal_code'])) : ?>
              <span class="error"><?= $errors['postal_code'] ?></span><br>
            <?php endif; ?>
            <input type="number" name="postal" id="postal" value="<?= $_POST['postal'] ?? "" ?>"><br>
            

            <label for="image">Kép (link)</label><br>
            <?php if (isset($errors['image'])) : ?>
              <span class="error"><?= $errors['image'] ?></span><br>
            <?php endif; ?>
            <input type="text" name="image" id="image" value="<?= $_POST['image'] ?? "" ?>"><br>
            


            <button type="submit">Beküld</button>
        <button><a href="index.php">Vissza</a></button>
        </form>
    </div>
    </div>
    </div>
</body>

</html>