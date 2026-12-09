<?php
function redirect($page)
{
  header("Location: {$page}");
  exit();
}

function validate($post, &$data, &$errors): bool
{
  $data = [
    'username' => trim($post['username'] ?? ''),
    'email' => trim($post['email'] ?? ''),
    'password' => $post['password'] ?? '',
    'password_2' => $post['password_2'] ?? '',
  ];

  if ($data['username'] === '') {
    $errors['username'] = 'A felhasználónév megadása kötelező.';
  } elseif (str_contains($data['username'], ' ')) {
    $errors['username'] = 'A felhasználónév nem tartalmazhat szóközt!';
  }

  if (!filter_var($data['email'], FILTER_VALIDATE_EMAIL)) {
    $errors['email'] = 'Érvénytelen email cím.';
  }

  if ($data['password'] !== $data['password_2']) {
    $errors['password'] = 'A jelszó nem egyezik.';
  } elseif (!preg_match('/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{9,}$/', $data['password'])) {
    $errors['password'] = 'A jelszó legyen legalább 8 karakter, tartalmazzon kisbetűt, nagybetűt és számjegyet.';
  }

  return count($errors) === 0;
}

function validate_create($post, &$data, &$errors)
{
  $data = [
    "title" => $_POST['title'],
    "description" => $_POST['description'],
    "category" => $_POST['category'],
    "postal_code" => $_POST['postal'],
    "image" => $_POST['image'],
    "owner" => $_SESSION['user']['username']
  ];


  if (!isset($data['title']) || strlen($data['title']) < 10) {
    $errors['title'] = "A cím legyen legalább 10 karakter hosszú!";
  }

  if (!isset($data['description']) || strlen($data['description']) < 150) {
    $errors['description'] = "A leírás legyen legalább 150 karakter hosszú!";
  }

  if (!isset($data['postal_code']) || ($data['postal_code'] < 1000 || $data['postal_code'] > 9999)) {
    $errors['postal_code'] = "Az irányítószám 4 karakter!";
  }

  if ($data['image'] !== "") {
    if(!filter_var($data['image'], FILTER_VALIDATE_URL)){
    $errors['image'] = "A link nem megfelelő formátumú!";
  }
  }

  return count($errors) === 0;
}

function logout()
{
  session_unset();
  session_destroy();
}
