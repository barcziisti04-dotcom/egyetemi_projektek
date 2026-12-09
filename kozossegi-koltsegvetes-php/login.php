<?php
session_start();
include('utils/auth.php');
include_once("utils/userstorage.php");
include('utils/utils.php');

function validate_login($post, &$data, &$errors): bool
{
  
  $data = [
    'username' => trim($post['username'] ?? ''),
    'password' => $post['password'] ?? '',
  ];

  if ($data['username'] === '') {
    $errors['username'] = 'A felhasználónév megadása kötelező.';
  }

  if ($data['password'] === '') {
    $errors['password'] = 'A jelszó megadása kötelező.';
  }

  return count($errors) === 0;
}

$user_storage = new UserStorage();
$auth = new Auth($user_storage);
$data = [];
$errors = [];

if (count($_POST) > 0) {
  if (validate_login($_POST, $data, $errors)) {
    
    $auth_user = $auth->authenticate($data['username'], $data['password']);
    if (!$auth_user) {
      $errors['global'] = "A usernév-jelszó páros nem megfelelő";
    } else {
      $auth->login($auth_user);
      
      if (isset($_GET["redirect_url"])) {
        redirect($_GET["redirect_url"]);
      } else {
        redirect('index.php');
      }
    }
  }
}
?>


<!DOCTYPE html>
<html lang="en">

<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Belépés - Budapesti Közösségi Költségvetés</title>

  <link rel="stylesheet" href="utils/style.css">

</head>

<body>
  <?php include 'utils/navbar.php'; ?>
  <div class="main">
    <div class="input-menu">
      <div>
        <h2>Bejelentkezés</h2>
        <?php if (isset($errors['global'])) : ?>
          <span class="error"><?= $errors['global'] ?></span>
        <?php endif; ?>
        <form action="" method="post">
          <div>
            <label for="username">Felhasználónév: </label><br>
            <input type="text" name="username" id="username" value="<?= $_POST['username'] ?? "" ?>">
            <?php if (isset($errors['username'])) : ?>
              <br><span class="error"><?= $errors['username'] ?></span>
            <?php endif; ?>
          </div>
          <div>
            <label for="password">Jelszó: </label><br>
            <input type="password" name="password" id="password">
            <?php if (isset($errors['password'])) : ?>
              <br><span class="error"><?= $errors['password'] ?></span>
            <?php endif; ?>
          </div>
          <div>
            <button type="submit">Belépés</button>
        <button><a href="register.php">Regisztáció</a></button>
          </div>
        </form>
      </div>
    </div>
  </div>

</body>

</html>