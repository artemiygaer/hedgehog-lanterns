package io.github.artemiygaer.hedgehog.letters

enum class LetterVoice(private val id: String) {
    MapRiver("map_river"),
    RouteSix("route_six"),
    RouteAll("route_all"),
    Basket("basket"),
    HomeWelcome("home_welcome"),
    HomeStart("home_start"),
    HomeMeet("home_meet"),
    HomeFind("home_find"),
    HomeShow("home_show"),
    HomeAgain("home_again"),
    HomeRetry("home_retry"),
    HomeFly("home_fly"),
    HomePair("home_pair"),
    HomeTrio("home_trio"),
    HomeNear("home_near"),
    HomeCheer("home_cheer"),
    HomeHighFive("home_high_five"),
    HomeOne("home_one"),
    HomeTwo("home_two"),
    HomeThree("home_three"),
    HomeFour("home_four"),
    HomeEnd("home_end"),
    Intro("intro"),
    Arrow("arrow"),
    FindLetter("find_letter"),
    FindSound("find_sound"),
    GuideLetter("guide_letter"),
    GuideSound("guide_sound"),
    Hint("hint"),
    Welcome("welcome"),
    Greeting("greeting"),
    Lantern("lantern"),
    InviteFirefly("invite_firefly"),
    InviteLeaf("invite_leaf"),
    InviteLantern("invite_lantern"),
    FoundFirefly("found_firefly"),
    FoundLeaf("found_leaf"),
    FoundLantern("found_lantern"),
    InviteMushroom("invite_mushroom"),
    FoundMushroom("found_mushroom"),
    InviteApple("invite_apple"),
    FoundApple("found_apple");

    val clip: String get() = "letters/voice_$id.wav"

    fun forLesson(index: Int): String = when {
        this != Lantern && !id.startsWith("invite_") && !id.startsWith("found_") -> clip
        index % 3 == 0 -> clip
        index % 3 == 1 -> "letters/voice_${id}_2.wav"
        else -> "letters/voice_${id}_3.wav"
    }
}

enum class LetterEffect(private val id: String) {
    Spark("spark"),
    Leaf("leaf"),
    Lantern("lantern"),
    Found("found"),
    Glide("glide"),
    Rustle("rustle"),
    Light("light"),
    Bounce("bounce"),
    Roll("roll"),
    Mushroom("mushroom"),
    Apple("apple");

    val clip: String get() = "letters/fx_$id.wav"
}
