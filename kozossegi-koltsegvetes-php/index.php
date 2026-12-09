<?php
session_start();
include("utils/projectstorage.php");
include('utils/auth.php');
include('utils/userstorage.php');
include('utils/utils.php');
include('utils/categorystorage.php');
include('utils/votestorage.php');

$cs = new CategoryStorage();
$vs = new VoteStorage();
$ps = new ProjectStorage();
$user_storage = new UserStorage();
$auth = new Auth($user_storage);

$categories = $cs->findAll();
if (!isset($_GET['category']) || $_GET['category'] == '') {
    $selected = 0;
} else {
    $selected = $_GET['category'];
}

$categories_no_all = $cs->findMany(function ($c) {
    return $c['id'] != 0;
});


$approved_projects = $ps->findMany(function ($project) {
    return $project["status"] === "approved";
});

$loggedin = false;





if ($auth->is_authenticated()) {
    $loggedin = true;

    $user_projects = $ps->findMany(function ($project) {
        return $project['owner'] === $_SESSION['user']['username'] && $project['status'] !== "approved";
    });

    if (count($_POST) > 0) {
        $voted_project = $ps->findById($_POST['project_id']);
        $vote = $vs->findOne([
            "user" => $_SESSION['user']['username'],
            "vote" => $voted_project['id']
        ]);

        $cat_votes = $vs->findMany(function ($v) use ($voted_project) {
            return $v['category'] == $voted_project['category'] && $_SESSION['user']['username'] === $v['user'];
        });
        $votes_left = 3 - count($cat_votes);

        if ($voted_project['approved'] >= date('Y-m-d H:i', strtotime(date('Y-m-d H:i') . ' - 2 weeks'))) {
            $vote = $vs->findOne([
                "user" => $_SESSION['user']['username'],
                "vote" => $_POST['project_id']
            ]);
            if (!isset($vote) && isset($_POST['vote']) && $votes_left > 0) {

                $vs->add([
                    "user" => $_SESSION['user']['username'],
                    "vote" => $_POST['project_id'],
                    "category" => $ps->findById($_POST["project_id"])['category']
                ]);
            } elseif (!isset($_POST['vote'])) {
                if ($vote) {
                    $vs->delete($vote['id']);
                }
            }

            redirect("index.php");
        }
    }
} else {
    $user_projects = [];
}






?>

<!DOCTYPE html>
<html lang="en">

<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Budapesti Közösségi Költségvetés</title>

    <link rel="stylesheet" href="utils/style.css">

</head>

<body>
    <?php include 'utils/navbar.php'; ?>
    <div class="main">
        <div class="all">
            <?php if ($loggedin && $_SESSION['user']['username'] === "admin") : ?>
                <button><a href="admin.php">Admin oldal</a></button>
            <?php endif ?>
            
            <?php if (count($user_projects) > 0) : ?>
                <h2>Saját projektek</h2>
                <div class="own-projects">

                    <?php foreach ($user_projects as $p) : ?>
                        <div class="project">
                            <div>
                                <h2><?= $p['title'] ?></h2>
                                <div class="project-data">Státusz: <?= $p['status'] ?></div>
                            </div>
                            <?php if($p['status'] === "rework") : ?>
                            <button><a href="modify.php?id=<?= $p['id'] ?>">Módosít</a></button>
                            <?php endif ?>
                            <button><a href="project.php?id=<?= $p['id'] ?>">Részletek</a></button>
                            

                        </div>
                    <?php endforeach ?>
                </div>
            <?php endif ?>
            <button><a href="create.php">Új projekt beküldése</a></button>
            
            <h2>Nyilvános projektek</h2>
            <div class="filter">
                <h2>Kategóriák szűrése</h2>
                <form id="categories" action="post">
                    <select name="category" id="options">
                        <?php foreach ($categories as $c) : ?>
                            <option <?php if ($selected == $c['id']) {
                                        echo 'selected';
                                    }; ?> value="<?= $c['id'] ?>"><?= $c['text'] ?></option>
                        <?php endforeach ?>
                    </select>
                    <button type="submit">Szűrés</button>
                </form>
            </div>

            <?php foreach ($categories_no_all as $c) : ?>

                <?php if (($selected == 0 || $c['id'] == $selected)){
                    echo '<h2>' . $c["text"] . '</h2>';
                    if($loggedin){
                $cat_votes = $vs->findMany(function ($v) use ($c) {
                    return $v['category'] == $c['id'] && $_SESSION['user']['username'] === $v['user'];
                });
                $votes_left = 3 - count($cat_votes);
                echo 'Hátralévő szavazatok: ' . $votes_left . '';
                }
                }
                ?>

                <?php foreach ($approved_projects as $p) : ?>
                    <?php if (($selected == 0 || $p['category'] == $selected) && $p['category'] == $c['id']) : ?>
                        <div class="project">
                            <div>
                                <h2><?= $p['title'] ?></h2>
                                <div class="project-data">Beküldő: <?= $p['owner'] ?></div>
                                <div class="project-data">Irányítószám: <?= $p['postal_code'] ?></div>
                                <div class="project-data">Megjelenés: <?= $p['approved'] ?></div>
                            </div>
                            <div>
                                <button><a href="project.php?id=<?= $p['id'] ?>">Részletek</a></button>
                                <div>
                                    <?php if($loggedin) : ?>
                                    <form action="" method="post">
                                        <input type="hidden" name="project_id" value="<?= $p['id'] ?>">
                                        <label for="vote_<?= $p['id'] ?>">Szavazok</label>
                                        <input type="checkbox" name="vote" id="vote_<?= $p['id'] ?>"
                                            <?php
                                            $vote_exists = $vs->findOne([
                                                "user" => $_SESSION['user']['username'],
                                                "vote" => $p['id']
                                            ]);
                                            if (isset($vote_exists)) {
                                                echo "checked";
                                            };
                                            if ($votes_left === 0 && !isset($vote_exists)) {
                                                echo " disabled";
                                            };
                                            if ($p['approved'] < date('Y-m-d H:i', strtotime(date('Y-m-d H:i') . ' - 2 weeks'))) {
                                                echo " disabled";
                                            };
                                            ?>>
                                        <button type="submit">OK</button>
                                        <?php endif ?>
                                    </form>
                                </div>
                            </div>

                        </div>
                    <?php endif ?>
                <?php endforeach ?>
            <?php endforeach ?>

        </div>

    </div>

</body>

</html>