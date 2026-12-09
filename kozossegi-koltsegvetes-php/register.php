<?php
session_start();
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');

$user_storage = new UserStorage();
$auth = new Auth($user_storage);
$errors = [];
$data = [];

if (count($_POST) > 0) {
  if (validate($_POST, $data, $errors)) {
    if ($auth->user_exists($data['username'])) {
      $errors['global'] = "A felhasználónév foglalt!";
    } else {
      $auth->register($data);
      redirect('login.php');
    }
  }
}

?>


<!DOCTYPE html>
<html lang="en">

<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Regisztráció - Budapesti Közösségi Költségvetés</title>

  <link rel="stylesheet" href="utils/style.css">
</head>

<body>


  <?php include 'utils/navbar.php'; ?>
  <div class="main">
  <div class="input-menu">
    <div>
      <br><span>Regisztráció</span><br><br>
      
      <form action="" method="post">

        <label for="username">Felhasználónév: </label><br>
        <?php if (isset($errors['global'])) : ?>
        <span class="error"><?= $errors['global'] ?></span><br>
      <?php endif; ?>
      <?php if (isset($errors['username'])) : ?>
          <span class="error"><?= $errors['username'] ?></span><br>
        <?php endif; ?>
        <input type="text" name="username" id="username" value="<?= $_POST['username'] ?? "" ?>"><br>
        

        <label for="email">Email cím: </label><br>
        <?php if (isset($errors['email'])) : ?>
          <span class="error"><?= $errors['email'] ?></span><br>
        <?php endif; ?>
        <input type="text" name="email" id="email" value="<?= $_POST['email'] ?? "" ?>"><br>
        

        <label for="password">Jelszó: </label><br>
        <?php if (isset($errors['password'])) : ?>
          <span class="error"><?= $errors['password'] ?></span><br>
        <?php endif; ?>
        <input type="password" name="password" id="password" value="<?= $_POST['password'] ?? "" ?>"><br>
        

        <label for="password">Jelszó megerősítése: </label><br>
        <?php if (isset($errors['password'])) : ?>
          <span class="error"><?= $errors['password'] ?></span><br>
        <?php endif; ?>
        <input type="password" name="password_2" id="password_2" value="<?= $_POST['password_2'] ?? "" ?>"><br>
        

        <button type="submit">Regisztráció</button>
        <button><a href="login.php">Belépés</a></button>
      </form>
    </div>
  </div>
  </div>


</body>

</html>