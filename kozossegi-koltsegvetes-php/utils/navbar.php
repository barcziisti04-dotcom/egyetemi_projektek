<div class="navbar">
    <div class="navbar-logo"><a href="index.php"><img src="utils/img/logo.png" alt=""></a></div>
    <div class="navbar-links">
        <?php
        if ($auth->is_authenticated()) {
            echo '<div class="navbar-link">Fiók: ' . $_SESSION["user"]["username"] . '</div>';
            echo '<div class="navbar-link"><a href="logout.php">Kijelentkezés</a></div>';
        } else {
            echo '<div class="navbar-link"><a href="login.php">Bejelentkezés</a></div>';
            echo '<div class="navbar-link"><a href="register.php"> Regisztráció</a></div>';
        }
        ?>
    </div>
</div>