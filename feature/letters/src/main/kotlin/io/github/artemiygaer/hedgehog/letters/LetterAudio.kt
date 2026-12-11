package io.github.artemiygaer.hedgehog.letters

enum class LetterVoice(private val id: String) {
    Intro("intro"),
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
}

enum class LetterEffect(private val id: String) {
    Spark("spark"),
    Leaf("leaf"),
    Lantern("lantern"),
    Found("found"),
    Mushroom("mushroom"),
    Apple("apple");

    val clip: String get() = "letters/fx_$id.wav"
}
