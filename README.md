# Void

A black-and-white music player for Android that runs on your own Spotify Premium account.

**Void is free, open source and built with [Claude](https://claude.ai).** [Download it for Android](https://github.com/Ni-sh-minimal/void/releases/latest)

Void is the screen and the brain: search, queue, mixes, parties and lyrics. The official Spotify app on your phone makes the sound.

![Home, the player, sing-along lyrics and party controls](docs/screens.png)

The songs and lyrics in these pictures are made up.

## What it solves

| Problem | What Void does |
| --- | --- |
| Adding a song or changing the queue interrupts the music | Added songs go in quietly. Bigger changes wait until the current song ends. |
| Everyone wants to control the music at a party | Friends scan a code and join in their browser. You choose what each person can do. |
| You cannot decide what to play | Roll the dice, or keep scrolling a Home page that does not end. |
| Music stops when the queue runs out | Void picks similar songs and carries on. |
| You only see your listening stats once a year | Your year so far is always there. |

## Features

**Playing**

- Search all of Spotify, or play your playlists, liked songs and top songs
- Dice roll, daily mixes, and a time machine that plays a chosen year
- A queue you can drag, swipe and clear
- Sleep timer by song, number of songs, or time
- 8D mode, which looks for versions already made in 8D on Spotify
- Home screen widget with play, skip and dice

**Sing along**

- Timed lyrics that fill as the song plays
- Tap a line to jump to it, and nudge the timing if it is off

**Party**

- Friends on the same Wi-Fi or your hotspot join by scanning a code. They need no app and no account.
- Separate switches for each person: add, play, pause, skip, move within a song, change the order, remove songs
- The music plays from the host's phone

**Look**

- Black and white, with a liquid glass switch
- Album covers in black and white or their own colours

**Your data**

- Likes, playlists and history stay on your phone, with a backup file you control
- Can also play music files stored on the phone, with real 8D sound and mixing between songs

## What you need

- A phone with Android 8 or newer
- The Spotify app, signed in to **Spotify Premium**
- Your own free Spotify Client ID, which takes about five minutes to set up (below)

Without Premium, Void can still play music files stored on your phone.

**Why your own Client ID?** Spotify limits a personal app to five approved users, so one shared key cannot work for everyone.

## Install

1. Download `Void.apk` from the **Releases** page of this repository.
2. Open it on your phone and allow installs from your browser or file manager if Android asks.

If Play Protect blocks the app, do not turn Play Protect off. Open an issue with a screenshot instead.

## Connect Spotify

1. Sign in to the [Spotify developer dashboard](https://developer.spotify.com/dashboard) and choose **Create app**.
2. Give it any name and description.
3. Add this Redirect URI exactly: `lehar-login://callback`
4. Tick **Web API**, accept the terms and save.
5. Copy the **Client ID** and paste it into Void under **Settings > Connect Spotify**.

Void never needs the client secret. Do not paste it anywhere.

To let someone else use your Client ID, add their Spotify email under **User Management** in the dashboard.

## Good to know

- Void does not download, record or change Spotify's audio. This is why 8D and song mixing apply only to files on your phone.
- Lyrics come from [LRCLIB](https://lrclib.net), a library written by its users. Void asks before using it. Some songs will be missing or slightly out of time.
- Songs already handed to Spotify's queue can be removed but not moved.
- The widget's song name can lag while Void is closed. Its buttons still work.
- This is a personal project. It is tested mostly in a browser with stand-ins for Spotify, so expect rough edges on real phones.
- There is no iPhone app. iPhone users can join a party in Safari.

## Privacy

Void has no server, no ads and no tracking. It talks to:

- Spotify, for your music and covers
- LRCLIB, only if you agree, with the song's name, artist and length
- MusicBrainz and the Cover Art Archive, only in the optional YouTube Music build
- Phones on your own Wi-Fi during a party. This connection is not encrypted, so host parties on networks you trust.

## Build it yourself

On Debian or Ubuntu:

```bash
sudo apt install aapt dalvik-exchange zipalign apksigner default-jdk libandroid-23-java
./build.sh
```

The first build makes a signing key called `lehar.jks`. Keep it safe and never publish it: Android only accepts updates signed with the same key. For the same reason, your own build cannot be installed over the one from Releases.

`desktop/` has an experimental Windows version. It needs Go and MinGW, and is built with `desktop/build.sh`.

The screens are plain HTML, CSS and JavaScript in `assets/`. The Android side is Java in `src/`.

To run the browser tests, install Python's `playwright`, `pillow`, `opencv-python` and `numpy`, then:

```bash
mkdir -p out && python3 test/ui.py
```

### YouTube Music mode

The code can also drive the official YouTube Music app. It needs notification access, and Play Protect blocks downloaded apps that ask for it in some countries. The normal build leaves it out.

## Licence

Void's own code is under the [MIT licence](LICENSE). It also includes, under the licences in `licenses/`:

- [jsQR](https://github.com/cozmo/jsQR), Apache 2.0
- [qrcode-generator](https://github.com/kazuhikoarase/qrcode-generator), MIT
- [Host Grotesk](https://github.com/Element-Type/HostGrotesk) and [Anek](https://github.com/EkType/Anek) fonts, SIL Open Font License 1.1

Void is not made, approved or supported by Spotify, YouTube or Google. Their names belong to them, and you need to follow their terms when you use it.
